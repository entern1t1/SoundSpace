package com.xz1.soundspace;
import android.content.Context;
import android.hardware.usb.*;
import android.media.*;
import android.os.*;
import java.util.*;
final class OutputMode{
 static final int SYSTEM=0,PCM=1,USB_PERFECT=2,USB_DIRECT=3;
 static final int AUTO=0,USB=1,WIRED=2,BLUETOOTH=3,SPEAKER=4;
 static final String[] ENGINES={"系统播放器","AudioTrack PCM","USB 无混音（系统实验）","USB 直连（原道泪实验）"};
 static final String[] ROUTES={"跟随系统","USB DAC","有线耳机","蓝牙媒体","手机扬声器"};
 static int engine(int n){return n<0||n>=ENGINES.length?SYSTEM:n;}static int route(int n){return n<0||n>=ROUTES.length?AUTO:n;}
 static String engineName(int n){return ENGINES[engine(n)];}static String routeName(int n){return ROUTES[route(n)];}
 static boolean matches(int route,int type){switch(route){case USB:return type==AudioDeviceInfo.TYPE_USB_DEVICE||type==AudioDeviceInfo.TYPE_USB_HEADSET||type==AudioDeviceInfo.TYPE_USB_ACCESSORY;case WIRED:return type==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||type==AudioDeviceInfo.TYPE_WIRED_HEADSET||type==AudioDeviceInfo.TYPE_LINE_ANALOG;case BLUETOOTH:return type==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||type==AudioDeviceInfo.TYPE_BLE_HEADSET||type==AudioDeviceInfo.TYPE_BLE_SPEAKER||type==AudioDeviceInfo.TYPE_BLE_BROADCAST;case SPEAKER:return type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER||type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE;default:return true;}}
 static AudioManager manager(Context c){try{Context app=c.getApplicationContext();AudioManager a=app==null?null:app.getSystemService(AudioManager.class);return a!=null?a:c.getSystemService(AudioManager.class);}catch(Exception e){return null;}}
 static AudioAttributes mediaAttributes(){return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();}
 static final class DeviceQuery{
  final List<AudioDeviceInfo> devices;final List<String> otherRoles;final int state,rawCount;final String detail;
  DeviceQuery(Collection<AudioDeviceInfo> raw,int state,String detail){LinkedHashMap<Integer,AudioDeviceInfo> unique=new LinkedHashMap<>();ArrayList<String> other=new ArrayList<>();int count=0;if(raw!=null)for(AudioDeviceInfo d:raw)if(d!=null){count++;if(d.isSink())unique.putIfAbsent(d.getId(),d);else if(other.size()<4)other.add(deviceLine(d));}rawCount=count;otherRoles=Collections.unmodifiableList(other);devices=Collections.unmodifiableList(new ArrayList<>(unique.values()));this.state=devices.isEmpty()?(state==RouteEvidencePolicy.AVAILABLE?RouteEvidencePolicy.EMPTY:state):RouteEvidencePolicy.AVAILABLE;this.detail=detail==null?"":detail;}
  String description(){return RouteEvidencePolicy.stateLabel(state)+(detail.isEmpty()?"":" · "+detail)+(devices.isEmpty()&&rawCount>0?"；返回 "+rawCount+" 项未登记为输出端":"");}
  AudioDeviceInfo first(int route){if(route==AUTO)return null;for(AudioDeviceInfo d:devices)if(matches(route,d.getType()))return d;return null;}
  String lines(){StringBuilder b=new StringBuilder("· "+description());for(AudioDeviceInfo d:devices)b.append("\n· ").append(deviceLine(d));for(String line:otherRoles)b.append("\n· 非输出端（不用于选择）：").append(line);return b.toString();}
 }
 static DeviceQuery empty(int state,String detail){return new DeviceQuery(Collections.emptyList(),state,detail);}
 static String errorType(Throwable e){return e.getClass().getSimpleName();}
 static DeviceQuery inventory(AudioManager a){
  if(a==null)return empty(RouteEvidencePolicy.MISSING,"");
  String first="";boolean failed=false;
  try{AudioDeviceInfo[] raw=a.getDevices(AudioManager.GET_DEVICES_OUTPUTS);DeviceQuery q=new DeviceQuery(raw==null?null:Arrays.asList(raw),RouteEvidencePolicy.AVAILABLE,"GET_DEVICES_OUTPUTS");if(!q.devices.isEmpty())return q;first=q.rawCount==0?"OUTPUTS 返回空":"OUTPUTS 仅返回 "+q.rawCount+" 项非输出端";}
  catch(Exception e){failed=true;first="OUTPUTS "+errorType(e);}
  try{AudioDeviceInfo[] raw=a.getDevices(AudioManager.GET_DEVICES_ALL);DeviceQuery q=new DeviceQuery(raw==null?null:Arrays.asList(raw),RouteEvidencePolicy.AVAILABLE,first+"；ALL 筛选输出");if(!q.devices.isEmpty())return q;return empty(failed?RouteEvidencePolicy.FAILED:RouteEvidencePolicy.EMPTY,first+"；ALL 无输出");}
  catch(Exception e){return empty(RouteEvidencePolicy.FAILED,first+"；ALL "+errorType(e));}
 }
 static DeviceQuery expected(AudioManager a){if(Build.VERSION.SDK_INT<33)return empty(RouteEvidencePolicy.UNSUPPORTED,"API 33+");if(a==null)return empty(RouteEvidencePolicy.MISSING,"");try{return new DeviceQuery(a.getAudioDevicesForAttributes(mediaAttributes()),RouteEvidencePolicy.AVAILABLE,"媒体用途");}catch(Exception e){return empty(RouteEvidencePolicy.FAILED,errorType(e));}}
 /** Public SDK 36 list API when provided by the OS. Reflection is only of this documented public method, since compileSdk is 35. */
 static DeviceQuery actual(AudioRouting player){
  if(player==null)return empty(RouteEvidencePolicy.MISSING,"播放器尚未提供路由");
  String listNote="";
  if(Build.VERSION.SDK_INT>=36)try{
   Object result=AudioRouting.class.getMethod("getRoutedDevices").invoke(player);
   ArrayList<AudioDeviceInfo> list=new ArrayList<>();if(result instanceof Collection<?>)for(Object item:(Collection<?>)result)if(item instanceof AudioDeviceInfo)list.add((AudioDeviceInfo)item);
   DeviceQuery q=new DeviceQuery(list,RouteEvidencePolicy.AVAILABLE,"API 36 多路由");if(!q.devices.isEmpty())return q;listNote=q.rawCount==0?"多路由返回空；":"多路由仅报告非输出端；";
  }catch(Exception|LinkageError e){listNote="多路由 "+errorType(e)+"；";}
  try{AudioDeviceInfo d=player.getRoutedDevice();return new DeviceQuery(d==null?Collections.emptyList():Collections.singletonList(d),RouteEvidencePolicy.AVAILABLE,listNote+"单路由");}catch(Exception e){return empty(RouteEvidencePolicy.FAILED,listNote+errorType(e));}
 }
 static final class Candidate{
  final AudioDeviceInfo device;final int source;Candidate(AudioDeviceInfo d,int s){device=d;source=s;}
 }
 static Candidate candidate(DeviceQuery registered,DeviceQuery observed,DeviceQuery predicted,int route){
  AudioDeviceInfo a=registered.first(route),b=observed.first(route),c=predicted.first(route);int source=RouteEvidencePolicy.source(a!=null,b!=null,c!=null);
  return new Candidate(source==RouteEvidencePolicy.REGISTERED?a:source==RouteEvidencePolicy.ACTUAL?b:source==RouteEvidencePolicy.EXPECTED?c:null,source);
 }
 static Candidate candidate(AudioManager a,DeviceQuery observed,int route){if(route==AUTO)return new Candidate(null,RouteEvidencePolicy.NONE);return candidate(inventory(a),observed,expected(a),route);}
 static AudioDeviceInfo device(AudioManager a,int route){return candidate(a,notPlaying(),route).device;}
 static DeviceQuery notPlaying(){return empty(RouteEvidencePolicy.NOT_PLAYING,"");}
 static List<AudioDeviceInfo> publicCandidates(DeviceQuery inventory,DeviceQuery expected){LinkedHashMap<Integer,AudioDeviceInfo> out=new LinkedHashMap<>();for(AudioDeviceInfo d:inventory.devices)out.put(d.getId(),d);for(AudioDeviceInfo d:expected.devices)out.putIfAbsent(d.getId(),d);return new ArrayList<>(out.values());}
 static List<AudioDeviceInfo> publicCandidates(AudioManager a){return publicCandidates(inventory(a),expected(a));}
 static boolean actualMatches(DeviceQuery actual,int route,AudioDeviceInfo requested,boolean perfect,boolean configured){
  if(route==AUTO)return true;
  int n=actual.devices.size();int[] types=new int[n],ids=new int[n],accepted=new int[n];int k=0;
  for(int i=0;i<n;i++){AudioDeviceInfo d=actual.devices.get(i);types[i]=d.getType();ids[i]=d.getId();if(matches(route,types[i]))accepted[k++]=types[i];}
  return RouteEvidencePolicy.actualMatches(route,types,Arrays.copyOf(accepted,k),perfect,requested==null?-1:requested.getId(),ids,configured);
 }
 static String deviceName(AudioDeviceInfo d){if(d==null)return "尚未确认";String n=String.valueOf(d.getProductName()).trim();for(int r=1;r<ROUTES.length;r++)if(matches(r,d.getType()))return ROUTES[r]+(n.isEmpty()||r==SPEAKER?"":" · "+n);return n.isEmpty()?"系统音频设备":n;}
 static String typeName(int t){
  if(t==AudioDeviceInfo.TYPE_USB_HEADSET)return "USB 耳机";
  if(t==AudioDeviceInfo.TYPE_USB_DEVICE)return "USB 数字音频设备";
  if(t==AudioDeviceInfo.TYPE_USB_ACCESSORY)return "USB 音频附件";
  if(t==AudioDeviceInfo.TYPE_WIRED_HEADSET)return "普通有线耳麦";
  if(t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES)return "普通有线耳机";
  if(t==AudioDeviceInfo.TYPE_LINE_ANALOG)return "模拟音频";
  if(matches(BLUETOOTH,t))return "蓝牙媒体";
  if(matches(SPEAKER,t))return "手机扬声器";
  if(t==AudioDeviceInfo.TYPE_BUILTIN_EARPIECE)return "听筒";
  if(t==AudioDeviceInfo.TYPE_DOCK)return "音频底座";
  return "其他音频设备（类型 "+t+"）";
 }
 static String deviceLine(AudioDeviceInfo d){String n=d.getProductName()==null?"":d.getProductName().toString().trim();String type=typeName(d.getType());n=n.replace('\n',' ').replace('\r',' ').trim();if(n.length()>120)n=n.substring(0,120)+"…";return type+(n.isEmpty()?"":" · "+n);}
 static final class Snapshot{
  final DeviceQuery registered,anticipated,actual;int usbOutputs,profiles;boolean wired,queryFailed,rawAudio,hostRead;
  Snapshot(DeviceQuery r,DeviceQuery e,DeviceQuery a){registered=r;anticipated=e;actual=a;}
  int state(){return UsbRoutePolicy.state(Build.VERSION.SDK_INT,usbOutputs,profiles,queryFailed);}
  boolean actualUsb(){return actual.first(USB)!=null;}
  String capability(){
   if(actualUsb()&&usbOutputs==0)return "实际播放路由报告 USB · 系统连接/预计名单未报告，普通输出可用；未确认无混音能力";
   String base=UsbRoutePolicy.summary(state(),profiles);
   if(usbOutputs>0&&registered.first(USB)==null)return "系统预计媒体路由中有 USB · "+base+(actualUsb()?"；实际播放也确认 USB":"；尚未由实际播放确认");
   if(usbOutputs==0&&rawAudio)return "USB 总线发现数字音频接口 · 尚未由 Android 音频路由确认";
   return base;
  }
  String exclusiveBlock(boolean hasSong,boolean localWav){if(!UsbRoutePolicy.exclusiveAllowed(state()))return capability()+"。选择普通系统输出（跟随系统），不能据此认定 USB 无混音。";return UsbRoutePolicy.exclusiveBlock(state(),hasSong,localWav);}
  String hint(){if(actualUsb()&&usbOutputs==0)return "当前实际路由报告 USB，普通系统播放可继续。系统连接名单异常并不等于耳机故障。";if(usbOutputs==0&&rawAudio)return "USB 总线有数字音频接口，但系统未提供可确认的 USB 音频路由。耳机若已正常出声，请继续跟随系统。不能把总线识别或其他类型路由等同于 USB 独占。";return UsbRoutePolicy.hint(usbOutputs,rawAudio,wired);}
 }
 static Snapshot snapshot(Context c,AudioManager a,DeviceQuery actual){
  Snapshot s=new Snapshot(inventory(a),expected(a),actual);
  for(AudioDeviceInfo d:publicCandidates(s.registered,s.anticipated)){int type=d.getType();if(matches(WIRED,type))s.wired=true;if(matches(USB,type)){s.usbOutputs++;if(Build.VERSION.SDK_INT>=34){int n=Usb34.count(a,d);if(n<0)s.queryFailed=true;else s.profiles+=n;}}}
  // Enumerate interfaces only. Never open, claim, or request USB hardware permission.
  try{UsbManager mgr=(UsbManager)c.getSystemService(Context.USB_SERVICE);if(mgr!=null){s.hostRead=true;for(UsbDevice d:mgr.getDeviceList().values()){if(d.getDeviceClass()==UsbConstants.USB_CLASS_AUDIO)s.rawAudio=true;for(int i=0;i<d.getInterfaceCount();i++)if(d.getInterface(i).getInterfaceClass()==UsbConstants.USB_CLASS_AUDIO)s.rawAudio=true;}}}catch(Exception ignored){s.hostRead=false;}
  return s;
 }
 static AudioDeviceInfo perfectDevice(AudioManager a){if(Build.VERSION.SDK_INT<34)return null;for(AudioDeviceInfo d:publicCandidates(a))if(matches(USB,d.getType())&&Usb34.count(a,d)>0)return d;return null;}
 static String capabilities(AudioManager a){int count=0,profiles=0;boolean failed=false;for(AudioDeviceInfo d:publicCandidates(a))if(matches(USB,d.getType())){count++;if(Build.VERSION.SDK_INT>=34){int n=Usb34.count(a,d);if(n<0)failed=true;else profiles+=n;}}return UsbRoutePolicy.summary(UsbRoutePolicy.state(Build.VERSION.SDK_INT,count,profiles,failed),profiles);}
 static final class Usb34{
  static int count(AudioManager a,AudioDeviceInfo d){try{int n=0;for(AudioMixerAttributes x:a.getSupportedMixerAttributes(d))if(x.getMixerBehavior()==AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT)n++;return n;}catch(Exception e){return -1;}}
  static AudioMixerAttributes match(AudioManager a,AudioDeviceInfo d,AudioFormat f){try{for(AudioMixerAttributes x:a.getSupportedMixerAttributes(d)){AudioFormat m=x.getFormat();if(x.getMixerBehavior()==AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT&&m.getEncoding()==f.getEncoding()&&m.getSampleRate()==f.getSampleRate()&&m.getChannelMask()==f.getChannelMask())return x;}}catch(Exception e){}return null;}
  static AudioDeviceInfo deviceForFormat(AudioManager a,AudioFormat f){for(AudioDeviceInfo d:publicCandidates(a))if(matches(USB,d.getType())&&match(a,d,f)!=null)return d;return null;}
  static boolean request(AudioManager a,AudioDeviceInfo d,AudioAttributes attr,AudioFormat format){AudioMixerAttributes m=match(a,d,format);return m!=null&&a.setPreferredMixerAttributes(attr,d,m)&&m.equals(a.getPreferredMixerAttributes(attr,d));}
  static boolean configured(AudioManager a,AudioDeviceInfo d,AudioAttributes attr,AudioFormat format){try{AudioMixerAttributes actual=a.getPreferredMixerAttributes(attr,d);AudioMixerAttributes expected=match(a,d,format);return actual!=null&&actual.equals(expected);}catch(Exception e){return false;}}
  static void clear(AudioManager a,AudioDeviceInfo d,AudioAttributes attr){try{a.clearPreferredMixerAttributes(attr,d);}catch(Exception ignored){}}
 }
}

package com.xz1.soundspace;
import android.content.Context;
import android.hardware.usb.*;
import android.media.*;
import android.os.*;
import java.util.*;
final class OutputMode{
 static final int SYSTEM=0,PCM=1,USB_PERFECT=2;
 static final int AUTO=0,USB=1,WIRED=2,BLUETOOTH=3,SPEAKER=4;
 static final String[] ENGINES={"系统播放器","AudioTrack PCM","USB 无混音（实验）"};
 static final String[] ROUTES={"跟随系统","USB DAC","有线耳机","蓝牙媒体","手机扬声器"};
 static int engine(int n){return n<0||n>=ENGINES.length?SYSTEM:n;}static int route(int n){return n<0||n>=ROUTES.length?AUTO:n;}
 static String engineName(int n){return ENGINES[engine(n)];}static String routeName(int n){return ROUTES[route(n)];}
 static boolean matches(int route,int type){switch(route){case USB:return type==AudioDeviceInfo.TYPE_USB_DEVICE||type==AudioDeviceInfo.TYPE_USB_HEADSET||type==AudioDeviceInfo.TYPE_USB_ACCESSORY;case WIRED:return type==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||type==AudioDeviceInfo.TYPE_WIRED_HEADSET||type==AudioDeviceInfo.TYPE_LINE_ANALOG;case BLUETOOTH:return type==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||type==AudioDeviceInfo.TYPE_BLE_HEADSET||type==AudioDeviceInfo.TYPE_BLE_SPEAKER||type==AudioDeviceInfo.TYPE_BLE_BROADCAST;case SPEAKER:return type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER||type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE;default:return true;}}
 static AudioDeviceInfo[] outputs(AudioManager a){try{return a==null?new AudioDeviceInfo[0]:a.getDevices(AudioManager.GET_DEVICES_OUTPUTS);}catch(Exception e){return new AudioDeviceInfo[0];}}
 static AudioDeviceInfo device(AudioManager a,int route){if(route==AUTO)return null;for(AudioDeviceInfo d:outputs(a))if(d.isSink()&&matches(route,d.getType()))return d;return null;}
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
 static String deviceLine(AudioDeviceInfo d){
  String n=d.getProductName()==null?"":d.getProductName().toString().trim();
  String type=typeName(d.getType());
  // Product names can contain very long manufacturer text. Keep this local diagnostic readable.
  n=n.replace('\n',' ').replace('\r',' ').trim();
  if(n.length()>120)n=n.substring(0,120)+"…";
  return type+(n.isEmpty()?"":" · "+n);
 }
 static final class Snapshot{
  final ArrayList<String> lines=new ArrayList<>();int usbOutputs,profiles;boolean wired,queryFailed,rawAudio,hostRead;
  int state(){return UsbRoutePolicy.state(Build.VERSION.SDK_INT,usbOutputs,profiles,queryFailed);}
  String capability(){return UsbRoutePolicy.summary(state(),profiles);}
  String hint(){return UsbRoutePolicy.hint(usbOutputs,rawAudio,wired);}
 }
 static Snapshot snapshot(Context c,AudioManager a){
  Snapshot s=new Snapshot();
  for(AudioDeviceInfo d:outputs(a)){
   if(!d.isSink())continue;
   s.lines.add(deviceLine(d));int type=d.getType();
   if(matches(WIRED,type))s.wired=true;
   if(matches(USB,type)){s.usbOutputs++;if(Build.VERSION.SDK_INT>=34){int n=Usb34.count(a,d);if(n<0)s.queryFailed=true;else s.profiles+=n;}}
  }
  // Enumerate interfaces only. Never open, claim, or request USB hardware permission.
  try{
   UsbManager mgr=(UsbManager)c.getSystemService(Context.USB_SERVICE);if(mgr!=null){s.hostRead=true;
    for(UsbDevice d:mgr.getDeviceList().values()){
     if(d.getDeviceClass()==UsbConstants.USB_CLASS_AUDIO)s.rawAudio=true;
     for(int i=0;i<d.getInterfaceCount();i++)if(d.getInterface(i).getInterfaceClass()==UsbConstants.USB_CLASS_AUDIO)s.rawAudio=true;
    }
   }
  }catch(Exception ignored){s.hostRead=false;}
  return s;
 }
 static AudioDeviceInfo perfectDevice(AudioManager a){if(Build.VERSION.SDK_INT<34)return null;for(AudioDeviceInfo d:outputs(a))if(d.isSink()&&matches(USB,d.getType())&&Usb34.count(a,d)>0)return d;return null;}
 static String capabilities(AudioManager a){int count=0,profiles=0;boolean failed=false;for(AudioDeviceInfo d:outputs(a))if(d.isSink()&&matches(USB,d.getType())){count++;if(Build.VERSION.SDK_INT>=34){int n=Usb34.count(a,d);if(n<0)failed=true;else profiles+=n;}}return UsbRoutePolicy.summary(UsbRoutePolicy.state(Build.VERSION.SDK_INT,count,profiles,failed),profiles);}
 static final class Usb34{
  static int count(AudioManager a,AudioDeviceInfo d){try{int n=0;for(AudioMixerAttributes x:a.getSupportedMixerAttributes(d))if(x.getMixerBehavior()==AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT)n++;return n;}catch(Exception e){return -1;}}
  static AudioMixerAttributes match(AudioManager a,AudioDeviceInfo d,AudioFormat f){try{for(AudioMixerAttributes x:a.getSupportedMixerAttributes(d)){AudioFormat m=x.getFormat();if(x.getMixerBehavior()==AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT&&m.getEncoding()==f.getEncoding()&&m.getSampleRate()==f.getSampleRate()&&m.getChannelMask()==f.getChannelMask())return x;}}catch(Exception e){}return null;}
  static AudioDeviceInfo deviceForFormat(AudioManager a,AudioFormat f){for(AudioDeviceInfo d:outputs(a))if(d.isSink()&&matches(USB,d.getType())&&match(a,d,f)!=null)return d;return null;}
  static boolean request(AudioManager a,AudioDeviceInfo d,AudioAttributes attr,AudioFormat format){AudioMixerAttributes m=match(a,d,format);return m!=null&&a.setPreferredMixerAttributes(attr,d,m)&&m.equals(a.getPreferredMixerAttributes(attr,d));}
  static boolean configured(AudioManager a,AudioDeviceInfo d,AudioAttributes attr,AudioFormat format){try{AudioMixerAttributes actual=a.getPreferredMixerAttributes(attr,d);AudioMixerAttributes expected=match(a,d,format);return actual!=null&&actual.equals(expected);}catch(Exception e){return false;}}
  static void clear(AudioManager a,AudioDeviceInfo d,AudioAttributes attr){try{a.clearPreferredMixerAttributes(attr,d);}catch(Exception ignored){}}
 }
}

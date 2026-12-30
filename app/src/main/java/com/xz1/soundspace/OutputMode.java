package com.xz1.soundspace;
import android.media.*;import android.os.*;import java.util.*;
final class OutputMode{
 static final int SYSTEM=0,PCM=1,USB_PERFECT=2;
 static final int AUTO=0,USB=1,WIRED=2,BLUETOOTH=3,SPEAKER=4;
 static final String[] ENGINES={"系统播放器","AudioTrack PCM","USB 无混音（实验）"};
 static final String[] ROUTES={"跟随系统","USB DAC","有线耳机","蓝牙媒体","手机扬声器"};
 static int engine(int n){return n<0||n>=ENGINES.length?SYSTEM:n;}static int route(int n){return n<0||n>=ROUTES.length?AUTO:n;}
 static String engineName(int n){return ENGINES[engine(n)];}static String routeName(int n){return ROUTES[route(n)];}
 static boolean matches(int route,int type){switch(route){case USB:return type==AudioDeviceInfo.TYPE_USB_DEVICE||type==AudioDeviceInfo.TYPE_USB_HEADSET||type==AudioDeviceInfo.TYPE_USB_ACCESSORY;case WIRED:return type==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||type==AudioDeviceInfo.TYPE_WIRED_HEADSET||type==AudioDeviceInfo.TYPE_LINE_ANALOG;case BLUETOOTH:return type==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||type==AudioDeviceInfo.TYPE_BLE_HEADSET||type==AudioDeviceInfo.TYPE_BLE_SPEAKER||type==AudioDeviceInfo.TYPE_BLE_BROADCAST;case SPEAKER:return type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER||type==AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE;default:return true;}}
 static AudioDeviceInfo device(AudioManager a,int route){if(a==null||route==AUTO)return null;for(AudioDeviceInfo d:a.getDevices(AudioManager.GET_DEVICES_OUTPUTS))if(d.isSink()&&matches(route,d.getType()))return d;return null;}
 static String deviceName(AudioDeviceInfo d){if(d==null)return "尚未确认";String n=String.valueOf(d.getProductName()).trim();for(int r=1;r<ROUTES.length;r++)if(matches(r,d.getType()))return ROUTES[r]+(n.isEmpty()||r==SPEAKER?"":" · "+n);return n.isEmpty()?"系统音频设备":n;}
 static String capabilities(AudioManager a){AudioDeviceInfo d=device(a,USB);if(d==null)return "未连接 USB DAC";if(Build.VERSION.SDK_INT<34)return "当前系统低于 Android 14；只支持系统 USB 路由，不提供虚假的独占开关";return Usb34.describe(a,d);}
 static final class Usb34{
  static String describe(AudioManager a,AudioDeviceInfo d){try{int n=0;for(AudioMixerAttributes x:a.getSupportedMixerAttributes(d))if(x.getMixerBehavior()==AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT)n++;return n==0?"USB DAC 未报告 bit-perfect 格式":"USB DAC 报告 "+n+" 种 bit-perfect 格式（需与 WAV 采样参数完全一致）";}catch(Exception e){return "无法读取 USB 无混音能力";}}
  static AudioMixerAttributes match(AudioManager a,AudioDeviceInfo d,AudioFormat f){for(AudioMixerAttributes x:a.getSupportedMixerAttributes(d)){AudioFormat m=x.getFormat();if(x.getMixerBehavior()==AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT&&m.getEncoding()==f.getEncoding()&&m.getSampleRate()==f.getSampleRate()&&m.getChannelMask()==f.getChannelMask())return x;}return null;}
  static boolean request(AudioManager a,AudioDeviceInfo d,AudioAttributes attr,AudioFormat format){AudioMixerAttributes m=match(a,d,format);return m!=null&&a.setPreferredMixerAttributes(attr,d,m)&&m.equals(a.getPreferredMixerAttributes(attr,d));}
  static boolean configured(AudioManager a,AudioDeviceInfo d,AudioAttributes attr,AudioFormat format){try{AudioMixerAttributes actual=a.getPreferredMixerAttributes(attr,d);AudioMixerAttributes expected=match(a,d,format);return actual!=null&&actual.equals(expected);}catch(Exception e){return false;}}
  static void clear(AudioManager a,AudioDeviceInfo d,AudioAttributes attr){try{a.clearPreferredMixerAttributes(attr,d);}catch(Exception ignored){}}
 }
}
package com.xz1.soundspace;
/** Presentation/selection rules independent of Android device discovery. */
final class UsbRoutePolicy {
 static final int NO_USB=0,LEGACY=1,NO_PERFECT=2,AVAILABLE=3,QUERY_FAILED=4;
 static int state(int sdk,int usbOutputs,int profiles,boolean queryFailed){
  if(usbOutputs<=0)return NO_USB;
  if(sdk<34)return LEGACY;
  if(profiles>0)return AVAILABLE;
  return queryFailed?QUERY_FAILED:NO_PERFECT;
 }
 static boolean exclusiveAllowed(int state){return state==AVAILABLE;}
 static String summary(int state,int profiles){
  switch(state){
   case NO_USB:return "系统未登记 USB 音频输出";
   case LEGACY:return "已识别 USB 音频输出 · 普通系统路由；Android 14 以下不支持本软件的 USB 无混音";
   case NO_PERFECT:return "已识别 USB 音频输出 · ROM/DAC 未报告 bit-perfect 格式，仅普通 USB 输出";
   case AVAILABLE:return "已识别 USB 音频输出 · 系统报告 "+profiles+" 种 bit-perfect 格式";
   default:return "已识别 USB 音频输出 · 无法读取无混音能力，仅确认普通 USB 输出";
  }
 }
 static String hint(int usbOutputs,boolean rawAudio,boolean wired){
  if(usbOutputs>0)return "";
  if(rawAudio&&wired)return "USB 总线发现数字音频接口，但 Android 当前仅登记了普通有线耳机等非 USB 输出；不能据此认定 USB 独占。若耳机可正常出声，请先使用跟随系统。";
  if(rawAudio)return "USB 总线发现数字音频接口，但 Android 音频系统尚未登记 USB 输出。请重插并检查系统 USB 音频路由。";
  if(wired)return "系统登记了普通有线耳机（可能是转接线/ROM 的分类），不能据此认定 USB DAC。若耳机能正常播放，请使用跟随系统。";
  return "若已插入耳机：确认其他播放器能否出声，检查开发者选项中的「停用 USB 音频路由」应关闭，重插后刷新。不保证所有 Type-C 附件都兼容。";
 }
 static String exclusiveBlock(int state,boolean hasSong,boolean localWavCandidate){
  if(!exclusiveAllowed(state))return summary(state,0)+"。请选择系统播放器和普通 USB 路由，或跟随系统。";
  if(hasSong&&!localWavCandidate)return "当前歌曲不是完整本地/缓存的整数 PCM WAV 候选。USB 无混音实验模式不支持 FLAC、MP3 或流式云端文件；请选择普通 USB 输出。";
  return "";
 }
 static boolean explicitMediaPlayerRoute(int sdk){return sdk>=28;}
}

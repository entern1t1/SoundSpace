package com.xz1.soundspace;
public final class UsbRoutePolicyTest {
 static int checks;static void check(boolean b,String n){if(!b)throw new AssertionError(n);checks++;}
 public static void main(String[]args){
  check(UsbRoutePolicy.state(36,0,0,false)==UsbRoutePolicy.NO_USB,"no Android audio output");
  check(UsbRoutePolicy.state(36,0,3,false)==UsbRoutePolicy.NO_USB,"no false USB claim");
  check(UsbRoutePolicy.state(26,1,0,false)==UsbRoutePolicy.LEGACY,"old Android audio only");
  check(UsbRoutePolicy.state(33,2,6,false)==UsbRoutePolicy.LEGACY,"old API cannot claim bit-perfect");
  check(UsbRoutePolicy.state(34,1,0,false)==UsbRoutePolicy.NO_PERFECT,"normal USB recognized");
  check(UsbRoutePolicy.state(36,1,0,false)==UsbRoutePolicy.NO_PERFECT,"Android 16 vendor HAL no flag");
  check(UsbRoutePolicy.state(36,1,0,true)==UsbRoutePolicy.QUERY_FAILED,"query failed distinct");
  check(UsbRoutePolicy.state(34,1,2,false)==UsbRoutePolicy.AVAILABLE,"reported formats");
  check(UsbRoutePolicy.state(36,2,2,true)==UsbRoutePolicy.AVAILABLE,"second USB can still report formats");
  for(int state=0;state<=4;state++)check(UsbRoutePolicy.exclusiveAllowed(state)==(state==UsbRoutePolicy.AVAILABLE),"enable only when supported "+state);
  for(int state:new int[]{UsbRoutePolicy.NO_USB,UsbRoutePolicy.LEGACY,UsbRoutePolicy.NO_PERFECT,UsbRoutePolicy.QUERY_FAILED})check(!UsbRoutePolicy.exclusiveBlock(state,false,false).isEmpty(),"gate unavailable before save "+state);
  check(!UsbRoutePolicy.exclusiveBlock(UsbRoutePolicy.AVAILABLE,true,false).isEmpty(),"FLAC or cloud current track rejected");
  check(UsbRoutePolicy.exclusiveBlock(UsbRoutePolicy.AVAILABLE,true,true).isEmpty(),"local WAV candidate permitted for parser");
  check(UsbRoutePolicy.exclusiveBlock(UsbRoutePolicy.AVAILABLE,false,false).isEmpty(),"no active track permitted only supported DAC");
  check(UsbRoutePolicy.hint(1,false,true).isEmpty(),"no contradictory missing hint");
  check(UsbRoutePolicy.hint(0,true,true).contains("仅登记了普通有线耳机"),"USB bus found but ROM reports wired");
  check(UsbRoutePolicy.hint(0,true,false).contains("尚未登记"),"bus separate from routed");
  check(UsbRoutePolicy.hint(0,false,true).contains("不能据此认定"),"wired cannot be falsely USB");
  check(UsbRoutePolicy.hint(0,false,false).contains("停用 USB 音频路由"),"developer settings hint");
  check(!UsbRoutePolicy.explicitMediaPlayerRoute(26)&&!UsbRoutePolicy.explicitMediaPlayerRoute(27)&&UsbRoutePolicy.explicitMediaPlayerRoute(28)&&UsbRoutePolicy.explicitMediaPlayerRoute(36),"MediaPlayer API28 guard");
  check(UsbRoutePolicy.summary(UsbRoutePolicy.NO_PERFECT,0).contains("普通 USB 输出"),"normal output available despite no exclusive");
  check(UsbRoutePolicy.summary(UsbRoutePolicy.AVAILABLE,3).contains("3 种"),"supported profiles count");
  // Synthetic hotplug sequence: re-evaluate current snapshot rather than reusing stale selection.
  int[] states={UsbRoutePolicy.state(36,0,0,false),UsbRoutePolicy.state(36,1,0,false),UsbRoutePolicy.state(36,1,2,false),UsbRoutePolicy.state(36,0,0,false)};
  check(states[0]==UsbRoutePolicy.NO_USB&&states[1]==UsbRoutePolicy.NO_PERFECT&&states[2]==UsbRoutePolicy.AVAILABLE&&states[3]==UsbRoutePolicy.NO_USB,"plug/unsupported/reported/unplug transitions");
  System.out.println(checks+" USB route state checks passed");
 }
}

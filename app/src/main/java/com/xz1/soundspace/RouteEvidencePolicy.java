package com.xz1.soundspace;
/** Device evidence is separate from USB bus discovery or configured route preferences. */
final class RouteEvidencePolicy{
 static final int MISSING=0,AVAILABLE=1,EMPTY=2,FAILED=3,UNSUPPORTED=4,NOT_PLAYING=5;
 static final int NONE=0,REGISTERED=1,ACTUAL=2,EXPECTED=3;
 static int source(boolean registered,boolean actual,boolean expected){return registered?REGISTERED:actual?ACTUAL:expected?EXPECTED:NONE;}
 static String sourceLabel(int source){switch(source){case REGISTERED:return "系统登记";case ACTUAL:return "实际播放观察";case EXPECTED:return "系统预计";default:return "未识别";}}
 static String stateLabel(int state){switch(state){case AVAILABLE:return "已报告";case EMPTY:return "返回空列表";case FAILED:return "查询异常";case UNSUPPORTED:return "此 Android 版本无此公开 API";case NOT_PLAYING:return "未播放，不能确认";default:return "音频服务不可用";}}
 static boolean actualMatches(int route,int[] actual,int[] accepted,boolean perfect,int requestedId,int[] actualIds,boolean configured){
  if(route==0)return true;
  if(actual.length==0)return false;
  for(int i=0;i<actual.length;i++){
   boolean found=false;for(int v:accepted)if(v==actual[i]){found=true;break;}
   if(!found)return false;
   if(perfect&&(i>=actualIds.length||actualIds[i]!=requestedId||!configured))return false;
  }
  return true;
 }
}

package com.xz1.soundspace;
public final class RouteEvidencePolicyTest{
 static int n;static void c(boolean b,String name){if(!b)throw new AssertionError(name);n++;}
 public static void main(String[]args){
  for(int mask=0;mask<8;mask++){boolean r=(mask&1)!=0,a=(mask&2)!=0,e=(mask&4)!=0;int target=r?RouteEvidencePolicy.REGISTERED:a?RouteEvidencePolicy.ACTUAL:e?RouteEvidencePolicy.EXPECTED:RouteEvidencePolicy.NONE;c(RouteEvidencePolicy.source(r,a,e)==target,"source priority "+mask);}
  c(RouteEvidencePolicy.source(false,true,false)==RouteEvidencePolicy.ACTUAL,"ROM empties inventory, actual route retained");
  c(RouteEvidencePolicy.source(false,false,true)==RouteEvidencePolicy.EXPECTED,"expected distinct, not actual");
  c(RouteEvidencePolicy.source(false,false,false)==RouteEvidencePolicy.NONE,"raw bus alone never selection evidence");
  c(!RouteEvidencePolicy.stateLabel(RouteEvidencePolicy.EMPTY).equals(RouteEvidencePolicy.stateLabel(RouteEvidencePolicy.FAILED)),"empty and failure distinct");
  c(!RouteEvidencePolicy.stateLabel(RouteEvidencePolicy.NOT_PLAYING).equals(RouteEvidencePolicy.stateLabel(RouteEvidencePolicy.EMPTY)),"inactive and unknown differ");
  c(!RouteEvidencePolicy.stateLabel(RouteEvidencePolicy.UNSUPPORTED).equals(RouteEvidencePolicy.stateLabel(RouteEvidencePolicy.FAILED)),"old API not failure");
  int[] none={},usb={11},speaker={2},both={11,2},twoUsb={11,22};int[] ids={41};
  c(RouteEvidencePolicy.actualMatches(0,none,none,false,-1,none,false),"follow system succeeds without routing information");
  c(RouteEvidencePolicy.actualMatches(0,speaker,none,false,-1,ids,false),"follow system never blocked by actual route type");
  c(!RouteEvidencePolicy.actualMatches(1,none,usb,false,41,none,false),"explicit route without actual evidence blocked");
  c(RouteEvidencePolicy.actualMatches(1,usb,usb,false,41,ids,false),"explicit USB verified without inventory");
  c(!RouteEvidencePolicy.actualMatches(1,speaker,usb,false,41,ids,false),"speaker fallback rejected");
  c(!RouteEvidencePolicy.actualMatches(1,both,usb,false,41,new int[]{41,2},false),"parallel speaker output rejected");
  c(RouteEvidencePolicy.actualMatches(1,twoUsb,twoUsb,false,41,new int[]{41,42},false),"same category USB routes");
  c(!RouteEvidencePolicy.actualMatches(1,usb,usb,true,41,ids,false),"perfect requires mixer config");
  c(!RouteEvidencePolicy.actualMatches(1,usb,usb,true,40,ids,true),"perfect wrong device rejected");
  c(RouteEvidencePolicy.actualMatches(1,usb,usb,true,41,ids,true),"perfect matching route and mixer");
  c(!RouteEvidencePolicy.actualMatches(1,twoUsb,twoUsb,true,41,new int[]{41,42},true),"perfect cannot claim multi-device mixed routing");
  c(!RouteEvidencePolicy.actualMatches(1,usb,usb,true,41,none,true),"missing ID cannot claim perfect");
  System.out.println(n+" audio route evidence and verification checks passed");
 }
}

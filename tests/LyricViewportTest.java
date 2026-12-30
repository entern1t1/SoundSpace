package com.xz1.soundspace;
public class LyricViewportTest {
 static int n;static void c(boolean b,String text){if(!b)throw new AssertionError(text);n++;}
 public static void main(String[] args){
  LyricViewportPolicy.Size wide=LyricViewportPolicy.base(480,500,1f),xz=LyricViewportPolicy.base(360,420,1f),narrow=LyricViewportPolicy.base(320,340,1f);
  c(wide.primary>xz.primary&&xz.primary>narrow.primary,"responsive primary sizes");
  c(narrow.translation>=12&&narrow.primary>=20&&narrow.horizontal<xz.horizontal,"small phone readable and wider content");
  c(narrow.rowPad>0&&narrow.translationGap>0&&narrow.lineGap>0,"bilingual spacing retained");
  LyricViewportPolicy.Size scaled=LyricViewportPolicy.base(360,420,1.3f);c(scaled.primary>xz.primary&&scaled.translation>xz.translation,"system font scale respected");
  LyricViewportPolicy.Size land=LyricViewportPolicy.base(640,210,1.4f);c(land.primary<=22&&land.translation<=14&&land.edge<wide.edge,"short landscape limits large text");
  c(LyricViewportPolicy.targetTop(400,130,18)==135,"actual block center");
  c(LyricViewportPolicy.targetTop(400,250,18)==75,"bilingual long actual block center");
  c(LyricViewportPolicy.targetTop(200,230,12)==12,"oversized content remains accessible from top");
  c(LyricViewportPolicy.targetTop(300,30,18)==135,"first or final short line centered");
  c(LyricViewportPolicy.smaller(16.5f,16f)==16f&&LyricViewportPolicy.smaller(11.5f,11.5f)==11.5f,"adaptive minimum remains legible");
  c(LyricViewportPolicy.remainingHeight(300,20,10)==240,"safe padding budgets");
  c(LyricViewportPolicy.edgeAlpha(-3,50,300,20,false)==0f&&LyricViewportPolicy.edgeAlpha(260,305,300,20,false)==0f,"partly clipped noncurrent rows fully hidden");
  c(LyricViewportPolicy.edgeAlpha(10,80,300,20,false)==.5f&&LyricViewportPolicy.edgeAlpha(25,100,300,20,false)==1f,"whole rows fade smoothly approaching viewport edge");
  c(LyricViewportPolicy.edgeAlpha(-1,330,300,20,true)==1f,"active row never fades away");
  System.out.println(n+" lyric viewport checks passed");
 }
}

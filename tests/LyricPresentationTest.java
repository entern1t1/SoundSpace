package com.xz1.soundspace;
import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;
public class LyricPresentationTest{
 static int n;static void c(boolean b,String s){if(!b)throw new AssertionError(s);n++;}
 public static void main(String[] args){
  String bilingual="Primary line\n译文";c(LyricPresentation.primary(bilingual).equals("Primary line"),"separate original");c(LyricPresentation.translation(bilingual,true).equals("译文")&&LyricPresentation.translation(bilingual,false).isEmpty(),"translation toggle");
  c(LyricPresentation.primary("独立歌词").equals("独立歌词")&&LyricPresentation.translation("独立歌词",true).isEmpty(),"untranslated preserved");
  c(LyricPresentation.safeWordProgress(bilingual,99)==12&&LyricPresentation.safeWordProgress(bilingual,-2)==0,"word highlight constrained to primary line");
  ArrayList<Lrc.Line> timed=Lrc.parse("[00:01.00]<00:01.00>A<00:01.50>B<00:02.00>".getBytes(StandardCharsets.UTF_8));ArrayList<Lrc.Line> tr=Lrc.parse("[00:01.00]译文".getBytes(StandardCharsets.UTF_8));Lrc.Line l=Lrc.withTranslation(timed,tr).get(0);c(l.wordTimed()&&l.text.equals("AB\n译文")&&LyricPresentation.primary(l.text).equals("AB"),"word-timed translation separate with timestamps intact");
  c(LyricPresentation.safeWordProgress(l.text,Lrc.wordProgress(l,1800))<=2&&Lrc.activeIndex(timed,1200)==0,"word and line timing untouched");
  c(LyricPresentation.lineAlpha(true,3,3)==1f&&LyricPresentation.lineAlpha(true,3,4)>LyricPresentation.lineAlpha(true,3,5)&&LyricPresentation.lineAlpha(true,3,5)>LyricPresentation.lineAlpha(true,3,7),"current and distance alpha hierarchy");
  c(LyricPresentation.lineAlpha(false,-1,10)>.9f&&LyricPresentation.primary("").isEmpty()&&LyricPresentation.translation(null,true).isEmpty(),"plain and empty lyrics");
  System.out.println(n+" lyric presentation checks passed");
 }
}

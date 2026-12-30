package com.xz1.soundspace;
import java.io.*;import java.nio.*;import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.*;
public final class PlaybackUpgradeTest{
 static int checks;static void c(boolean b,String n){if(!b)throw new AssertionError(n);checks++;}
 static byte[] utf(String x){return x.getBytes(StandardCharsets.UTF_8);}
 static WavInfo parse(byte[] b)throws Exception{Path p=Files.createTempFile("soundspace-test-",".wav");try{Files.write(p,b);try(java.nio.channels.FileChannel ch=java.nio.channels.FileChannel.open(p)){return WavInfo.parse(ch,0,b.length);}}finally{Files.deleteIfExists(p);}}
 static byte[] wave(int fmt,int channels,int rate,int bits,int frames){int frame=channels*(bits/8);int n=frames*frame;ByteBuffer b=ByteBuffer.allocate(44+n+(n&1)).order(ByteOrder.LITTLE_ENDIAN);b.put(utf("RIFF")).putInt(b.capacity()-8).put(utf("WAVEfmt ")).putInt(16).putShort((short)fmt).putShort((short)channels).putInt(rate).putInt(rate*frame).putShort((short)frame).putShort((short)bits).put(utf("data")).putInt(n);return b.array();}
 static boolean reject(byte[] b){try{parse(b);return false;}catch(Exception e){return true;}}
 public static void main(String[]args)throws Exception{
  Lrc.Line e=Lrc.parse(utf("[00:01.00]<00:01.00>你好<00:02.00>世界<00:03.00>")).get(0);c(e.text.equals("你好世界")&&e.words.size()==2,"enhanced lyrics parse");c(e.words.get(0).start==1000&&e.words.get(0).end==2000,"exact segment times");c(Lrc.wordProgress(e,999)==0&&Lrc.wordProgress(e,1500)==1&&Lrc.wordProgress(e,2000)==2&&Lrc.wordProgress(e,3000)==4,"word progress follows timing");c(Lrc.activeIndex(Arrays.asList(e),900)==-1,"before line");
  Lrc.Line emoji=Lrc.parse(utf("[00:00.00]<00:00.00>🎵好<00:01.00>")).get(0);c(Lrc.wordProgress(emoji,500)==2,"surrogate-safe progress");
  List<Lrc.Line> y=Lrc.parse(utf("[offset:-100]\n[5000,2000](5000,600,0)示例(5600,1400,0)文本"));c(y.size()==1&&y.get(0).ms==4900,"yrc shift");c(y.get(0).words.size()==2&&y.get(0).words.get(1).start==5500,"yrc time");c(y.get(0).text.equals("示例文本"),"no raw tags visible");c(Lrc.wordProgress(y.get(0),6200)==3,"yrc progress");
  ArrayList<Lrc.Line> translated=Lrc.withTranslation(new ArrayList<>(y),Lrc.parse(utf("[00:04.90]Demo")));c(translated.get(0).text.equals("示例文本\nDemo"),"translation retained");c(Lrc.wordProgress(translated.get(0),10000)==4,"translation not fabricated");
  Lrc.Line regular=Lrc.parse(utf("[00:00.00]普通歌词")).get(0);c(!regular.wordTimed()&&Lrc.wordProgress(regular,1000)==0,"ordinary LRC line fallback");c(Lrc.parse(utf("raw")).get(0).ms==-1,"plain lyrics");
  List<Lrc.Line> repeated=Lrc.parse(utf("[00:01.00][00:04.00]<00:01.00>A<00:02.00>B<00:03.00>"));c(repeated.size()==2&&repeated.get(1).words.get(0).start==4000,"repeated line shifts timing");
  c(Lrc.parse(utf("[00:01.0]x\n[00:01.0]y")).get(0).text.equals("x\ny"),"same-time legacy merge");
  int color=CoverColors.extract(new int[]{0xffbf695d,0xffbf695d,0xffbf695d,0xffffffff,0xff000000});c(color==0xffbf695d,"cover color ignore extreme pixels");c(CoverColors.extract(new int[]{0xffffffff,0xff000000})==CoverColors.FALLBACK,"neutral fallback");
  for(int x:new int[]{0xff000000,0xffffffff,0xffff0000,0xff004c80,0xffdddd00,0xff206c30})for(boolean dark:new boolean[]{true,false}){CoverColors.Palette p=CoverColors.palette(x,dark);c(CoverColors.contrast(p.primary,p.top)>=4.5&&CoverColors.contrast(p.primary,p.bottom)>=4.5,"title contrast");c(CoverColors.contrast(p.accent,p.top)>=4.5&&CoverColors.contrast(p.accent,p.bottom)>=4.5,"accent contrast");c(CoverColors.contrast(p.onButton,p.button)>=4.5,"button contrast");}
  WavInfo w=parse(wave(1,2,48000,16,48000));c(w.bits==16&&w.channels==2&&w.rate==48000&&w.frame==4&&w.duration()==1000,"PCM WAV accepted");
  WavInfo w24=parse(wave(1,2,96000,24,9600));c(w24.bits==24&&w24.frame==6&&w24.duration()==100,"24 bit frame size");c(parse(wave(1,1,44100,32,4410)).bits==32,"32 bit PCM accepted");
  c(reject(wave(3,1,44100,32,100)),"float WAV rejected rather than changed");c(reject(wave(1,6,44100,16,100)),"surround unsupported");
  c(reject(Arrays.copyOf(wave(1,2,48000,16,100),60)),"truncated WAV refused");c(reject(utf("not wav")),"unknown file refused");
  System.out.println(checks+" playback-upgrade checks passed");
 }
}

package com.xz1.soundspace;
import java.nio.file.*;
import java.util.*;
public final class AudioSourceInfoTest {
 static int checks;
 static void ok(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
 static byte[] data(Path p)throws Exception{return Arrays.copyOf(Files.readAllBytes(p),(int)Math.min(Files.size(p),AudioSourceInfo.HEAD_LIMIT));}
 public static void main(String[] args)throws Exception{
  Path dir=Paths.get(args[0]);
  AudioSourceInfo flac=AudioSourceInfo.header(data(dir.resolve("SilentFlac.flac")));
  ok(flac!=null&&flac.verified&&flac.codec.equals("FLAC"),"native streaminfo format");ok(flac.rate==44100&&flac.bits==24,"FLAC source rate/depth");ok(flac.text().equals("FLAC · 44.1 kHz · 24 bit"),"compact format");
  AudioSourceInfo wav=AudioSourceInfo.header(data(dir.resolve("SilentWav.wav")));ok(wav.verified&&wav.codec.equals("WAV PCM"),"WAV PCM");ok(wav.rate==48000&&wav.bits==24,"WAV depth");ok(wav.text().equals("WAV PCM · 48 kHz · 24 bit"),"compact integer rate");
  byte[] flacHead=data(dir.resolve("SilentFlac.flac"));byte[] lead=new byte[10+flacHead.length];lead[0]='I';lead[1]='D';lead[2]='3';lead[3]=3;System.arraycopy(flacHead,0,lead,10,flacHead.length);ok(AudioSourceInfo.header(lead).rate==44100,"leading ID3 safe");
  byte[] invalid=Arrays.copyOf(flacHead,41);ok(AudioSourceInfo.header(invalid)==null,"truncated FLAC ignored");
  byte[] wavHeader=data(dir.resolve("SilentWav.wav"));wavHeader[20]=3;wavHeader[34]=32;ok(AudioSourceInfo.header(wavHeader).codec.equals("WAV 浮点"),"float identified separately");wavHeader[20]=6;ok(AudioSourceInfo.header(wavHeader).codec.equals("WAV 容器")&&AudioSourceInfo.header(wavHeader).bits==0,"compressed WAV no false PCM depth");
  AudioSourceInfo m4a=AudioSourceInfo.inferred("sample.M4A");ok(!m4a.verified&&m4a.text().equals("M4A · 文件后缀"),"M4A never assumed AAC");ok(AudioSourceInfo.track("audio/alac",48000).codec.equals("ALAC"),"actual ALAC");ok(AudioSourceInfo.track("audio/mp4a-latm",44100).codec.equals("AAC"),"actual AAC");
  AudioSourceInfo mp3=AudioSourceInfo.track("audio/mpeg",44100);ok(mp3.verified&&mp3.bits==0&&mp3.text().equals("MP3 · 44.1 kHz"),"compressed source no pretend depth");
  ok(AudioSourceInfo.track("audio/opus",48000).rate==0,"Opus original rate not guessed");ok(AudioSourceInfo.track("video/mp4",44100)==null,"video ignored");ok(AudioSourceInfo.track("audio/unknown",44100)==null,"unknown mime ignored");
  for(String e:new String[]{"MP3","FLAC","WAV","M4A","AAC","OGG","OPUS","WMA","APE","ALAC","AIFF","WV","DSF","DFF","MKA","AMR"}){AudioSourceInfo f=AudioSourceInfo.inferred("name."+e);ok(f.codec.equals(e)&&!f.verified&&f.rate==0&&f.bits==0,"extension "+e);}
  ok(AudioSourceInfo.inferred("song").text().equals("音源格式未知"),"unknown format");ok(AudioSourceInfo.header(new byte[100])==null,"unrecognized bytes");ok(new AudioSourceInfo("FLAC",Integer.MAX_VALUE,99,true).rate==0&&new AudioSourceInfo("FLAC",Integer.MAX_VALUE,99,true).bits==0,"invalid bounds");
  System.out.println("PASS "+checks+" source format metadata checks");
 }
}

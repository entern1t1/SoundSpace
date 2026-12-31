package com.xz1.soundspace;
import android.content.*;import android.content.res.AssetFileDescriptor;import android.net.Uri;import android.media.*;import android.os.*;import java.io.*;import java.nio.*;import java.nio.channels.*;
/** Local/fully cached PCM WAV backend. Bytes go unchanged to AudioTrack, no DSP. */
final class PcmOutput implements AutoCloseable{
 interface Events{void complete();void error(String message);}
 final AudioManager audio;final AudioAttributes attr;final AudioDeviceInfo requested;final boolean perfect;final AudioFormat format;final FileInputStream input;final FileChannel file;final WavInfo wav;final AudioTrack track;final Events events;final Thread worker;final Object lock=new Object();final ByteBuffer buffer;
 boolean closed,playing,finished;long base,sent,readFrames,headZero;float volume=1f;
 static final class Input implements AutoCloseable{final FileInputStream stream;final long offset,length;Input(FileInputStream s,long o,long n){stream=s;offset=o;length=n;}public void close()throws IOException{stream.close();}}
 static Input source(Context c,LibraryStore lib,Song s)throws IOException{String imported=lib.importedSource(s);if(imported!=null){try{AssetFileDescriptor afd=c.getContentResolver().openAssetFileDescriptor(Uri.parse(imported),"r");if(afd==null)throw new IOException("无法打开本地 WAV");try{return new Input(afd.createInputStream(),afd.getStartOffset(),afd.getDeclaredLength());}catch(IOException e){afd.close();throw e;}}catch(IOException|SecurityException e){lib.unavailable(s);if(!s.cloud)throw new IOException("本地文件不可访问",e);}}if(s.cloud){File f=lib.playbackFile(s);if(f==null)throw new IOException("请先完整下载 WAV");return new Input(new FileInputStream(f),0,f.length());}throw new IOException("无法打开本地 WAV");}
 static AudioFormat wavFormat(WavInfo w)throws IOException{
  int enc=w.bits==16?AudioFormat.ENCODING_PCM_16BIT:w.bits==24?AudioFormat.ENCODING_PCM_24BIT_PACKED:AudioFormat.ENCODING_PCM_32BIT;
  if(w.bits!=16&&Build.VERSION.SDK_INT<31)throw new IOException("此系统只支持 16 位 AudioTrack PCM 路径");
  return new AudioFormat.Builder().setEncoding(enc).setSampleRate(w.rate).setChannelMask(w.channels==1?AudioFormat.CHANNEL_OUT_MONO:AudioFormat.CHANNEL_OUT_STEREO).build();
 }
 /** Preflight existing local audio only; no mixer change or hardware access. */
 static void probePerfect(Context c,LibraryStore lib,Song song,AudioManager am)throws Exception{
  if(Build.VERSION.SDK_INT<34||OutputMode.perfectDevice(am)==null)throw new IOException("当前系统没有报告可用 bit-perfect USB 格式");
  if(!song.name.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")||!lib.local(song))throw new IOException("USB 无混音仅支持完整本地整数 PCM WAV");
  try(Input src=source(c,lib,song)){
   WavInfo w=WavInfo.parse(src.stream.getChannel(),src.offset,src.length);
   if(OutputMode.Usb34.deviceForFormat(am,wavFormat(w))==null)throw new IOException("该 WAV 的原始格式与系统报告的 bit-perfect 格式不匹配，请使用普通系统输出");
  }
 }
 static PcmOutput open(Context c,LibraryStore lib,Song song,AudioManager am,AudioAttributes attr,AudioDeviceInfo device,boolean perfect,Events events)throws Exception{
  Input src=source(c,lib,song);AudioTrack track=null;boolean mixer=false;try{WavInfo w=WavInfo.parse(src.stream.getChannel(),src.offset,src.length);AudioFormat f=wavFormat(w);int enc=f.getEncoding(),mask=f.getChannelMask();
   if(perfect){if(Build.VERSION.SDK_INT<34||device==null||!OutputMode.matches(OutputMode.USB,device.getType()))throw new IOException("USB 无混音需要 Android 14+ 与兼容 USB DAC");device=OutputMode.Usb34.deviceForFormat(am,f);if(device==null)throw new IOException("系统未报告与当前整数 PCM WAV 参数完全匹配的 bit-perfect 格式；请切换普通 USB 输出");if(!OutputMode.Usb34.request(am,device,attr,f)){OutputMode.Usb34.clear(am,device,attr);throw new IOException("DAC 不支持此 WAV 的原始格式或系统拒绝无混音请求");}mixer=true;}
   int min=AudioTrack.getMinBufferSize(w.rate,mask,enc);if(min<=0)throw new IOException("设备不支持此 PCM 参数");int frames=Math.max((min+w.frame-1)/w.frame,w.rate/8);int size=frames*w.frame;
   track=new AudioTrack.Builder().setAudioAttributes(attr).setAudioFormat(f).setBufferSizeInBytes(size).setTransferMode(AudioTrack.MODE_STREAM).build();if(track.getState()!=AudioTrack.STATE_INITIALIZED)throw new IOException("AudioTrack 无法初始化");if(device!=null&&!track.setPreferredDevice(device))throw new IOException("系统拒绝指定输出设备");
   if(perfect&&!OutputMode.Usb34.configured(am,device,attr,f))throw new IOException("无混音设置未生效");return new PcmOutput(src,w,track,am,attr,device,perfect,f,events);
  }catch(Exception ex){if(track!=null)try{track.release();}catch(Exception ignored){}if(mixer&&Build.VERSION.SDK_INT>=34)OutputMode.Usb34.clear(am,device,attr);src.close();throw ex;}
 }
 private PcmOutput(Input src,WavInfo w,AudioTrack t,AudioManager a,AudioAttributes at,AudioDeviceInfo d,boolean p,AudioFormat f,Events e)throws IOException{input=src.stream;file=input.getChannel();wav=w;track=t;audio=a;attr=at;requested=d;perfect=p;format=f;events=e;buffer=ByteBuffer.allocateDirect(Math.max(w.frame,32768/w.frame*w.frame));buffer.limit(0);file.position(wav.offset);worker=new Thread(this::pump,"SoundSpace-PCM");worker.setDaemon(true);worker.start();}
 private long playedUnsafe(){long head=Integer.toUnsignedLong(track.getPlaybackHeadPosition());return Math.min(sent,(head-headZero)&0xffffffffL);}
 int position(){synchronized(lock){if(closed)return (int)Math.min(Integer.MAX_VALUE,base*1000L/wav.rate);return (int)Math.min(Integer.MAX_VALUE,(base+playedUnsafe())*1000L/wav.rate);}}
 int duration(){return (int)Math.min(Integer.MAX_VALUE,wav.duration());}
 OutputMode.DeviceQuery routedDevices(){synchronized(lock){return closed?OutputMode.notPlaying():OutputMode.actual(track);}}
 boolean prefer(AudioDeviceInfo d){synchronized(lock){return !closed&&d!=null&&track.setPreferredDevice(d);}}
 String description(){return (perfect?"USB 无混音请求":"AudioTrack PCM")+" · "+wav.rate+"Hz / "+wav.bits+"bit";}
 boolean mixerConfigured(){return perfect&&Build.VERSION.SDK_INT>=34&&OutputMode.Usb34.configured(audio,requested,attr,format);}
 void play(){synchronized(lock){if(closed)return;track.play();playing=true;finished=false;lock.notifyAll();}}
 void pause(){synchronized(lock){if(closed)return;playing=false;track.pause();lock.notifyAll();}}
 void setVolume(float v){synchronized(lock){if(!closed&&!perfect){volume=v;track.setVolume(v);}}}
 void seek(int ms)throws IOException{synchronized(lock){if(closed)return;boolean run=playing;track.pause();track.flush();base=Math.min(wav.frames,Math.max(0,(long)ms*wav.rate/1000));sent=0;readFrames=0;headZero=Integer.toUnsignedLong(track.getPlaybackHeadPosition());buffer.clear();buffer.limit(0);file.position(wav.offset+base*wav.frame);finished=false;if(run)track.play();lock.notifyAll();}}
 private void pump(){try{while(true){boolean done=false; synchronized(lock){if(closed)return;if(!playing||finished){lock.wait(50);continue;}
   if(!buffer.hasRemaining()&&base+readFrames<wav.frames){int n=(int)Math.min(buffer.capacity(),(wav.frames-base-readFrames)*wav.frame);buffer.clear();buffer.limit(n);while(buffer.hasRemaining()){int k=file.read(buffer);if(k<=0)throw new EOFException("WAV 数据中断");}buffer.flip();readFrames+=n/wav.frame;}
   if(buffer.hasRemaining()){int n=track.write(buffer,buffer.remaining(),AudioTrack.WRITE_NON_BLOCKING);if(n<0||n%wav.frame!=0)throw new IOException("AudioTrack 写入失败");sent+=n/wav.frame;}
   else if(base+readFrames>=wav.frames&&playedUnsafe()>=sent){finished=true;playing=false;track.pause();done=true;}
  }if(done)events.complete();else Thread.sleep(8);}}catch(InterruptedException ignored){}catch(Exception e){synchronized(lock){if(closed)return;playing=false;try{track.pause();}catch(Exception ignored){}}events.error(e.getMessage());}}
 public void close(){synchronized(lock){if(closed)return;closed=true;playing=false;lock.notifyAll();try{track.pause();track.flush();track.release();}catch(Exception ignored){}try{input.close();}catch(Exception ignored){}if(perfect&&Build.VERSION.SDK_INT>=34)OutputMode.Usb34.clear(audio,requested,attr);}worker.interrupt();}
}
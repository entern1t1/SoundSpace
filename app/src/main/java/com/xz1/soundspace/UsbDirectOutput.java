package com.xz1.soundspace;
import android.content.Context;import android.hardware.usb.UsbDeviceConnection;import java.io.*;
/** Worker-owned USB connection and decoder. Each pause/seek releases the actual interface.
 * No path to a normal system output exists inside this backend. */
final class UsbDirectOutput implements AutoCloseable {
 static final Object USB_LOCK=new Object();
 interface Events{void complete();void error(String text);void metadata(AudioSourceInfo info,int duration);void confirmed();}
 final Context context;final LibraryStore lib;final Song song;final Events events;final Object lock=new Object();final Thread worker;volatile boolean closed,playing,confirmed;volatile int rate,bits,position,duration,db;private volatile int epoch;
 UsbDirectOutput(Context c,LibraryStore l,Song s,int start,int volumeDb,Events ev)throws IOException{context=c.getApplicationContext();lib=l;song=s;events=ev;position=Math.max(0,start);duration=(int)Math.min(Integer.MAX_VALUE,s.duration);db=Math.min(0,Math.max(-60,volumeDb));if(!lib.local(s))throw new IOException("USB 直连需要先下载完整歌曲");if(!UsbDirectDevice.authorized(c))throw new IOException("请先授权原道泪 USB 设备");worker=new Thread(this::pump,"SoundSpace-USB-direct");worker.setDaemon(true);worker.start();}
 void play(){synchronized(lock){if(closed||playing)return;confirmed=false;playing=true;epoch++;lock.notifyAll();}}
 void pause(){synchronized(lock){if(closed)return;playing=false;confirmed=false;epoch++;lock.notifyAll();}}
 void seek(int ms){synchronized(lock){position=Math.max(0,duration>0?Math.min(ms,duration):ms);confirmed=false;epoch++;lock.notifyAll();}}
 void setDb(int value){db=UsbPcmGain.clamp(value);}
 boolean active(int n){return !closed&&playing&&epoch==n;}
 int position(){return position;}int duration(){return duration;}
 String status(){return "USB 直连（"+(confirmed?"等时传输已确认":"尚未确认传输")+"）"+(rate>0?" · "+rate+"Hz / "+bits+"bit":"")+" · "+(db==0?"无软件衰减":db+" dB");}
 void pump(){while(!closed){int n,start;synchronized(lock){while(!closed&&!playing)try{lock.wait();}catch(InterruptedException ignored){}if(closed)return;n=epoch;start=position;}final int token=n,base=start;try(UsbDirectReader source=UsbDirectReader.open(context,lib,song,start,()->active(token),()->db)){if(!active(token))continue;rate=source.rate;bits=source.bits;if(source.duration>0)duration=source.duration;events.metadata(source.metadata,duration);String result;synchronized(USB_LOCK){if(!active(token))continue;UsbDeviceConnection conn=UsbDirectDevice.open(context);try{result=UsbDirectNative.stream(conn.getFileDescriptor(),source.rate,source.bits,new UsbDirectNative.Source(){public boolean active(){return UsbDirectOutput.this.active(token);}public int read(byte[] data,int length)throws IOException{return source.read(data,length);}public void progress(long frames){if(!active())return;boolean notify=false;synchronized(lock){if(!active())return;position=(int)Math.min(Integer.MAX_VALUE,base+frames*1000/source.rate);if(duration>0)position=Math.min(position,duration);if(!confirmed){confirmed=true;notify=true;}}if(notify)events.confirmed();}});}finally{conn.close();}}if(!active(token))continue;synchronized(lock){if(!active(token))continue;playing=false;confirmed=false;}if(result!=null&&result.startsWith("OK:"))events.complete();else events.error(result==null?"USB 直连未返回传输结果":result);}catch(Exception|LinkageError e){if(!active(token))continue;synchronized(lock){if(!active(token))continue;playing=false;confirmed=false;}events.error(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());}}}
 @Override public void close(){synchronized(lock){closed=true;playing=false;confirmed=false;epoch++;lock.notifyAll();}worker.interrupt();}
}

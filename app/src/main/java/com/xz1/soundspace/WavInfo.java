package com.xz1.soundspace;
import java.io.*;import java.nio.*;import java.nio.channels.*;
/** Strict RIFF/WAVE integer PCM reader. No sample conversion, no resampling. */
final class WavInfo{
 final int rate,channels,bits,frame;final long offset,bytes,frames;
 WavInfo(int r,int c,int b,long o,long n){rate=r;channels=c;bits=b;frame=c*(b/8);offset=o;bytes=n;frames=n/frame;}
 long duration(){return frames*1000L/rate;}
 static byte[] read(FileChannel c,long p,int n)throws IOException{ByteBuffer b=ByteBuffer.allocate(n);c.position(p);while(b.hasRemaining()){int k=c.read(b);if(k<=0)throw new EOFException("WAV 数据不完整");}return b.array();}
 static long u32(byte[] a,int p){return ((long)(a[p]&255))|((long)(a[p+1]&255)<<8)|((long)(a[p+2]&255)<<16)|((long)(a[p+3]&255)<<24);}
 static int u16(byte[] a,int p){return (a[p]&255)|((a[p+1]&255)<<8);}
 static boolean tag(byte[] a,int p,String s){for(int i=0;i<s.length();i++)if(a[p+i]!=(byte)s.charAt(i))return false;return true;}
 static WavInfo parse(FileChannel c,long start,long length)throws IOException{long size=c.size();if(start<0||start>size)throw new IOException("WAV 数据起点无效");long limit=length<0?size:start+Math.min(length,size-start);if(limit-start<12)throw new IOException("WAV 头不完整");byte[] head=read(c,start,12);if(!tag(head,0,"RIFF")||!tag(head,8,"WAVE"))throw new IOException("仅支持 RIFF PCM WAV");long end=start+8+u32(head,4);if(end>limit||end<start+12)throw new IOException("WAV 长度不一致");int fmt=0,channels=0,rate=0,bits=0,align=0;long data=-1,bytes=0;int loops=0;
  for(long p=start+12;p+8<=end&&++loops<=1024;){byte[] h=read(c,p,8);long n=u32(h,4),next=p+8+n+(n&1);if(next>end||next<p+8)throw new IOException("WAV 分块长度无效");if(tag(h,0,"fmt ")){if(n<16)throw new IOException("WAV fmt 无效");byte[] f=read(c,p+8,16);fmt=u16(f,0);channels=u16(f,2);rate=(int)u32(f,4);align=u16(f,12);bits=u16(f,14);if(fmt==0xfffe&&n>=40){byte[] e=read(c,p+8,40);int valid=u16(e,18);byte[] guid={1,0,0,0,0,0,16,0,(byte)128,0,0,(byte)170,0,56,(byte)155,113};boolean pcm=true;for(int i=0;i<16;i++)if(e[24+i]!=guid[i])pcm=false;if(pcm&&(valid==bits||valid==0))fmt=1;}}else if(tag(h,0,"data")&&data<0){data=p+8;bytes=n;}p=next;if(fmt!=0&&data>=0)break;}
  if(fmt!=1||(channels!=1&&channels!=2)||(bits!=16&&bits!=24&&bits!=32)||rate<8000||rate>384000||align!=channels*(bits/8)||data<0||bytes<=0||bytes%align!=0||data+bytes>end)throw new IOException("需要完整的单声道或立体声 16/24/32 位整数 PCM WAV");
  return new WavInfo(rate,channels,bits,data,bytes);
 }
}
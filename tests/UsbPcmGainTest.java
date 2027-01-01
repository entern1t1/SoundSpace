package com.xz1.soundspace;
import java.util.Arrays;
public class UsbPcmGainTest {
 static void check(boolean b,String msg){if(!b)throw new AssertionError(msg);}
 static byte[] pcm(int bits,int n,long s){byte[] out=new byte[n*2*bits/8];for(int i=0;i<out.length;i+=bits/8)for(int k=0;k<bits/8;k++)out[i+k]=(byte)(s>>(8*k));return out;}
 static long sample(byte[] b,int bits,int n){int bytes=bits/8;long v=0;for(int k=0;k<bytes;k++)v|=(long)(b[n*bytes+k]&255)<<(8*k);return (v&(1L<<(bits-1)))!=0?v-(1L<<bits):v;}
 public static void main(String[] args){
  check(UsbPcmGain.saved(0)==-30,"prior full scale not restored");
  check(UsbPcmGain.adjust(-2,1)==-1,"keys cannot reach 0");
  check(UsbPcmGain.adjust(-60,-1)==-60,"minimum");
  for(int bits:new int[]{16,24,32})for(long s:new long[]{-(1L<<(bits-1)),(1L<<(bits-1))-1,0,1234}){
   UsbPcmGain gain=new UsbPcmGain(bits,2,44100,-30);
   byte[] raw=pcm(bits,4410,s);gain.apply(raw,raw.length,-30);check(sample(raw,bits,0)==Math.round(s*UsbPcmGain.factor(-30)),"starting gain");
   raw=pcm(bits,4410,s);gain.apply(raw,raw.length,-6);
   long prev=0;
   for(int n=0;n<8820;n+=2){long v=sample(raw,bits,n);check(v==sample(raw,bits,n+1),"stereo equal");check(Math.abs(v)<=Math.abs(s),"never clips/amplifies");if(n>0)check(Math.abs(v)>=Math.abs(prev),"monotonic ramp");prev=v;}
   check(prev==Math.round(s*UsbPcmGain.factor(-6)),"settles gain");
   raw=pcm(bits,4410,s);gain.apply(raw,raw.length,0);check(sample(raw,bits,8819)==s,"0dB exact");
   raw=pcm(bits,9,s);byte[] orig=raw.clone();gain.apply(raw,raw.length,0);check(Arrays.equals(raw,orig),"0dB bit exact");
   raw=pcm(bits,4410,s);gain.apply(raw,raw.length,-60);check(sample(raw,bits,8819)==Math.round(s*UsbPcmGain.factor(-60)),"minimum settles");
  }System.out.println("PASS: 16/24/32-bit signed little endian, ramp, stereo, clipping, persisted safety, 0dB bit exact");
 }
}

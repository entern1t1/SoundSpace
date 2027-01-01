package com.xz1.soundspace;
/** Non-amplifying attenuation with a 20ms frame-aligned linear gain ramp. */
final class UsbPcmGain {
 static final int MIN=-60,DEFAULT=-30,MAX_UNCONFIRMED=-1;
 static int clamp(int db){return Math.max(MIN,Math.min(0,db));}
 static int saved(int db){return db>=0?DEFAULT:clamp(db);}
 static int adjust(int db,int direction){return direction>0?(db==0?0:Math.min(MAX_UNCONFIRMED,db+3)):direction<0?clamp(db-3):db;}
 static double factor(int db){return Math.pow(10,clamp(db)/20.0);}
 private final int channels,bytes,bits,rampFrames;
 private int targetDb,remaining;private double gain,target,step;
 UsbPcmGain(int bits,int channels,int rate,int db){this.bits=bits;this.bytes=bits/8;this.channels=channels;rampFrames=Math.max(1,rate/50);targetDb=clamp(db);gain=target=factor(targetDb);}
 void apply(byte[] data,int length,int requested){
  requested=clamp(requested);
  if(requested!=targetDb){targetDb=requested;target=factor(requested);remaining=rampFrames;step=(target-gain)/remaining;}
  if(remaining==0&&gain==1)return;
  int frame=bytes*channels;
  for(int off=0;off<length;off+=frame){
   if(remaining>0){gain+=step;if(--remaining==0)gain=target;}
   for(int ch=0;ch<channels;ch++){
    int i=off+ch*bytes;long sample=0;
    for(int k=0;k<bytes;k++)sample|=(long)(data[i+k]&255)<<(8*k);
    if((sample&(1L<<(bits-1)))!=0)sample-=1L<<bits;
    long v=Math.round(sample*Math.max(0,Math.min(1,gain)));
    for(int k=0;k<bytes;k++)data[i+k]=(byte)(v>>(8*k));
   }
  }
 }
}

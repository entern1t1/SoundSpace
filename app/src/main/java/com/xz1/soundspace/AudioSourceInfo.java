package com.xz1.soundspace;

import java.util.Locale;

/** Source metadata only: not the output route, Bluetooth codec, or mixer format. */
final class AudioSourceInfo {
 static final int HEAD_LIMIT=64*1024;
 final String codec;final int rate,bits;final boolean verified;
 AudioSourceInfo(String c,int r,int b,boolean v){codec=c;rate=r>=1000&&r<=768000?r:0;bits=b>=4&&b<=64?b:0;verified=v;}
 static AudioSourceInfo inferred(String name){
  String n=name==null?"":name.toLowerCase(Locale.ROOT);int dot=n.lastIndexOf('.');String ext=dot<0?"":n.substring(dot+1);
  switch(ext){case "mp3":case "flac":case "wav":case "aac":case "ogg":case "opus":case "wma":case "ape":case "alac":case "aiff":case "wv":case "dsf":case "dff":case "mka":case "amr":case "m4a":return new AudioSourceInfo(ext.toUpperCase(Locale.ROOT),0,0,false);case "wave":return new AudioSourceInfo("WAV",0,0,false);case "aif":return new AudioSourceInfo("AIFF",0,0,false);default:return new AudioSourceInfo("",0,0,false);}
 }
 static AudioSourceInfo wav(int rate,int bits){return new AudioSourceInfo("WAV PCM",rate,bits,true);}
 String text(){if(codec.isEmpty())return "音源格式未知";if(!verified)return codec+" · 文件后缀";StringBuilder b=new StringBuilder(codec);if(rate>0)b.append(" · ").append(String.format(Locale.ROOT,"%.3f",rate/1000d).replaceAll("0+$","").replaceAll("\\.$","")).append(" kHz");if(bits>0)b.append(" · ").append(bits).append(" bit");return b.toString();}
 static int u(byte[] a,int i){return a[i]&255;}
 static boolean tag(byte[] a,int i,String s){if(i<0||i+s.length()>a.length)return false;for(int k=0;k<s.length();k++)if(a[i+k]!=(byte)s.charAt(k))return false;return true;}
 static int le16(byte[] a,int p){return u(a,p)|(u(a,p+1)<<8);}
 static long le32(byte[] a,int p){return (long)u(a,p)|((long)u(a,p+1)<<8)|((long)u(a,p+2)<<16)|((long)u(a,p+3)<<24);}
 static AudioSourceInfo header(byte[] a){
  if(a==null||a.length<12)return null;int start=0;
  if(tag(a,0,"ID3")&&a.length>=10){for(int k=6;k<10;k++)if((u(a,k)&128)!=0)return null;long skip=10L+(u(a,6)<<21)+(u(a,7)<<14)+(u(a,8)<<7)+u(a,9);if(u(a,3)==4&&(u(a,5)&16)!=0)skip+=10;if(skip>a.length-12)return null;start=(int)skip;}
  if(tag(a,start,"fLaC")&&a.length-start>=42&&(u(a,start+4)&127)==0&&u(a,start+5)==0&&u(a,start+6)==0&&u(a,start+7)==34){
   int p=start+18;int r=(u(a,p)<<12)|(u(a,p+1)<<4)|(u(a,p+2)>>4);int b=(((u(a,p+2)&1)<<4)|(u(a,p+3)>>4))+1;
   if(r>0&&r<=655350&&b>=4&&b<=32)return new AudioSourceInfo("FLAC",r,b,true);
  }
  if(tag(a,start,"RIFF")&&tag(a,start+8,"WAVE")){
   int end=Math.min(a.length,start+HEAD_LIMIT);long riffEnd=start+8+le32(a,start+4);if(riffEnd<start+12)return null;
   for(int p=start+12;p+8<=end;){long n=le32(a,p+4),next=p+8L+n+(n&1L);if(next>riffEnd||next<p+8L)return null;
    if(tag(a,p,"fmt ")&&n>=16&&p+24<=end){int form=le16(a,p+8),channels=le16(a,p+10);long r=le32(a,p+12);int bits=le16(a,p+22);int valid=bits;boolean pcm=form==1,floating=form==3;
     if(form==0xfffe&&n>=40&&p+48<=end){int sub=le16(a,p+32);byte[] suffix={0,0,0,0,16,0,(byte)128,0,0,(byte)170,0,56,(byte)155,113};boolean guid=true;for(int k=0;k<suffix.length;k++)if(a[p+34+k]!=suffix[k])guid=false;if(guid){pcm=sub==1;floating=sub==3;int v=le16(a,p+26);if(v>0&&v<=bits)valid=v;}}
     if(channels>0&&channels<=64&&r>=1000&&r<=768000){if(pcm&&bits>=8&&bits<=64)return wav((int)r,valid);if(floating&&(bits==32||bits==64))return new AudioSourceInfo("WAV 浮点",(int)r,valid,true);}
     return new AudioSourceInfo("WAV 容器",0,0,true);
    }
    if(next>end)break;p=(int)next;
   }
   return new AudioSourceInfo("WAV 容器",0,0,true);
  }
  return null;
 }
 /** Only recognized audio-track MIME types are called a codec; never infer AAC from M4A. */
 static AudioSourceInfo track(String mime,int rate){
  String m=mime==null?"":mime.toLowerCase(Locale.ROOT);String c;
  switch(m){case "audio/mpeg":c="MP3";break;case "audio/flac":case "audio/x-flac":c="FLAC";break;case "audio/mp4a-latm":case "audio/aac":case "audio/aac-adts":c="AAC";break;case "audio/alac":case "audio/x-alac":c="ALAC";break;case "audio/vorbis":c="Vorbis";break;case "audio/opus":c="Opus";rate=0;break;case "audio/x-ms-wma":c="WMA";break;case "audio/3gpp":c="AMR-NB";break;case "audio/amr-wb":c="AMR-WB";break;case "audio/ac3":c="AC-3";break;case "audio/eac3":c="E-AC-3";break;case "audio/raw":c="PCM";break;case "audio/ape":case "audio/x-ape":c="APE";break;default:return null;}
  return new AudioSourceInfo(c,rate,0,true);
 }
}

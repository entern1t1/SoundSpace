package com.xz1.soundspace;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.nio.*;
import java.nio.channels.*;

/** A bounded local header/track probe. No DAV/network URL or source download is allowed. */
final class AudioFormatProbe {
 static final class Source {
  final String key,name,uri;final File file;final AudioSourceInfo known;
  private Source(String key,String name,String uri,File file,AudioSourceInfo known){this.key=key;this.name=name;this.uri=uri;this.file=file;this.known=known;}
  static Source inferred(String name){return known(name,AudioSourceInfo.inferred(name));}
  static Source known(String name,AudioSourceInfo info){return new Source("known:"+name+":"+info.text(),name,null,null,info);}
  static Source uri(String name,String uri,int generation){return new Source("uri:"+generation+":"+uri,name,uri,null,null);}
  static Source file(String name,File f){return new Source("file:"+f.getAbsolutePath()+":"+f.length()+":"+f.lastModified(),name,null,f,null);}
  AudioSourceInfo fallback(){return known!=null?known:AudioSourceInfo.inferred(name);}
 }
 static byte[] header(FileChannel c,long offset,long length)throws IOException{
  if(offset<0)throw new IOException("invalid offset");c.position(offset);int count=(int)Math.min(AudioSourceInfo.HEAD_LIMIT,length>=0?length:AudioSourceInfo.HEAD_LIMIT);ByteBuffer b=ByteBuffer.allocate(count);while(b.hasRemaining()){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();int n=c.read(b);if(n<=0)break;}return java.util.Arrays.copyOf(b.array(),b.position());
 }
 static AudioSourceInfo extractor(FileDescriptor fd,long offset,long length){
  if(Thread.currentThread().isInterrupted()||offset<0)return null;
  MediaExtractor ex=null;try{ex=new MediaExtractor();if(length>=0)ex.setDataSource(fd,offset,length);else if(offset==0)ex.setDataSource(fd);else return null;for(int i=0;i<ex.getTrackCount();i++){MediaFormat f=ex.getTrackFormat(i);String mime=f.getString(MediaFormat.KEY_MIME);if(mime==null||!mime.startsWith("audio/"))continue;int rate=0;try{if(f.containsKey(MediaFormat.KEY_SAMPLE_RATE))rate=f.getInteger(MediaFormat.KEY_SAMPLE_RATE);}catch(Exception ignored){}AudioSourceInfo result=AudioSourceInfo.track(mime,rate);if(result!=null)return result;}}catch(Exception ignored){}finally{if(ex!=null)try{ex.release();}catch(Exception ignored){}}return null;
 }
 static AudioSourceInfo probe(Context c,Source source){
  if(source.known!=null)return source.known;
  AudioSourceInfo fallback=source.fallback();
  try{
   if(source.file!=null){try(FileInputStream in=new FileInputStream(source.file)){long len=in.getChannel().size();AudioSourceInfo h=AudioSourceInfo.header(header(in.getChannel(),0,len));if(h!=null)return h;AudioSourceInfo x=extractor(in.getFD(),0,len);return x==null?fallback:x;}}
   if(source.uri!=null){Uri uri=Uri.parse(source.uri);String scheme=uri.getScheme();if(!"content".equals(scheme)&&!"file".equals(scheme))return fallback;
    // Unknown virtual-document/cloud providers could download just by opening an FD.
    if("content".equals(scheme)){String authority=uri.getAuthority();if(!java.util.Arrays.asList("media","downloads","com.android.externalstorage.documents","com.android.providers.media.documents","com.android.providers.downloads.documents").contains(authority))return fallback;}
    try(AssetFileDescriptor afd=c.getContentResolver().openAssetFileDescriptor(uri,"r")){if(afd==null)return fallback;long offset=afd.getStartOffset(),len=afd.getDeclaredLength();
     try(ParcelFileDescriptor.AutoCloseInputStream in=new ParcelFileDescriptor.AutoCloseInputStream(ParcelFileDescriptor.dup(afd.getFileDescriptor()))){AudioSourceInfo h=AudioSourceInfo.header(header(in.getChannel(),offset,len));if(h!=null)return h;}
     AudioSourceInfo x=extractor(afd.getFileDescriptor(),offset,len);return x==null?fallback:x;
    }
   }
  }catch(Exception ignored){}
  return fallback;
 }
}

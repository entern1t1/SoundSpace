package com.xz1.soundspace;
import android.media.MediaDataSource;import okhttp3.HttpUrl;import java.io.*;import java.util.*;
final class RangeSource extends MediaDataSource {
 static final int BLOCK=ListenCache.BLOCK;
 final DavClient dav;final HttpUrl url;final long size;String etag;volatile boolean closed;final PlaybackGate gate;final Object stateLock=new Object();PlaybackGate.Lease streamLease;
 ListenCache.Session listening;
 final LinkedHashMap<Long,byte[]> cache=new LinkedHashMap<Long,byte[]>(12,.75f,true){protected boolean removeEldestEntry(Map.Entry<Long,byte[]> e){return size()>8;}};
 RangeSource(DavClient d,HttpUrl u,LibraryStore lib,Song song,ListenCache.Ticket ticket,boolean enabled,ListenCache.Notice notice)throws IOException{
  dav=d;url=u;gate=lib.listen.gate;active(true);DavClient.Range first;try{first=d.range(u,0,BLOCK-1,null);}catch(IOException|RuntimeException e){active(false);throw e;}size=first.total;etag=first.etag;try{cache.put(0L,first.data);if(etag!=null&&!etag.isEmpty())lib.noteVersion(song,etag);
  if(!enabled||!lib.listen.valid(ticket))return;
  String source=song.sourceKey(),tag=etag==null?"":etag;final long length=size;
  if(ListenCache.strong(tag))try{listening=lib.listen.begin(ticket,song.id,source,tag,size,first.data,block->{long start=block*BLOCK;DavClient.Range r=d.range(u,start,Math.min(length-1,start+BLOCK-1),tag);if(r.total!=length)throw new IOException("云端文件已改变");return r.data;});lib.listen.finish(listening,notice);}catch(IOException e){notice.show(e.getMessage());}
  else {final String expected=song.etag==null?"":song.etag;lib.listen.enqueueFull(ticket,song.id,source,expected,size,out->d.downloadVerified(u,out,expected,length),notice);}
  }catch(RuntimeException e){active(false);throw e;}
 }
 void active(boolean on){synchronized(stateLock){if(on&&!closed&&streamLease==null)streamLease=gate.open();else if(!on&&streamLease!=null){streamLease.close();streamLease=null;}}}
 byte[] remote(long block)throws IOException{long start=block*BLOCK;DavClient.Range r=dav.range(url,start,Math.min(size-1,start+BLOCK-1),etag);if(r.total!=size)throw new IOException("云端文件已改变");return r.data;}
 @Override public synchronized int readAt(long position,byte[] target,int offset,int count)throws IOException{if(closed)throw new IOException("已关闭");if(position>=size)return -1;if(position<0||offset<0||count<0||offset>target.length-count)throw new IOException("无效读取范围");int n=0;while(n<count&&position<size){long block=position/BLOCK;byte[] data=cache.get(block);if(data==null){try(PlaybackGate.Lease foreground=gate.open()){data=listening==null?remote(block):listening.block(block);}cache.put(block,data);}int index=(int)(position%BLOCK),take=Math.min(data.length-index,count-n);if(take<=0)throw new EOFException();System.arraycopy(data,index,target,offset+n,take);n+=take;position+=take;}return n;}
 @Override public long getSize(){return size;}@Override public synchronized void close(){closed=true;active(false);cache.clear();}
}

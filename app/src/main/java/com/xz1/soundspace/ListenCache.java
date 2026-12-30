package com.xz1.soundspace;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.LongSupplier;

/** User-managed, durable listening cache. Completed records and manually downloaded files
 * have different directories and lifetimes. No automatic eviction of completed records. */
final class ListenCache {
 static final int BLOCK=256*1024;
 static final long RESERVE=32L*1024*1024, LIMIT=512L*1024*1024;
 static final int NONE=0,MANUAL=1,TEMP=2;
 interface Fetch {byte[] get(long block)throws IOException;}
 interface Whole {Result get(OutputStream out)throws IOException;}
 interface Notice {void show(String message);}
 static final class Result {final long size;final String etag;Result(long n,String e){size=n;etag=e==null?"":e;}}
 static final class Record {final String id,source,etag;final long size;final File file;Record(String i,String s,String e,long n,File f){id=i;source=s;etag=e;size=n;file=f;}
  boolean valid(String src,String tag){if(!file.isFile()||file.length()!=size||size<=0)return false;tag=tag==null?"":tag;return !tag.isEmpty()&&!etag.isEmpty()?tag.equals(etag)&& (source.equals(src)||strong(tag)):source.equals(src)&&tag.isEmpty();}
 }
 static final Map<String,ListenCache> instances=new HashMap<>();
 static synchronized ListenCache get(File directory){String key=directory.getAbsolutePath();return instances.computeIfAbsent(key,k->new ListenCache(directory,()->directory.getUsableSpace()));}
 final File dir;final LongSupplier space;final PlaybackGate gate=new PlaybackGate();final Map<String,Record> records=new HashMap<>();final Map<String,Task> active=new HashMap<>();
 final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,15,TimeUnit.SECONDS,new ArrayBlockingQueue<>(128),r->{Thread t=new Thread(r,"listen-cache");t.setDaemon(true);return t;});
 long revision,epoch;final Map<String,Long> invalidations=new HashMap<>(); static final class Ticket{final String id;final long epoch,version;Ticket(String i,long e,long v){id=i;epoch=e;version=v;}}
 synchronized Ticket ticket(String id){return new Ticket(id,epoch,invalidations.getOrDefault(id,0L));}
 synchronized boolean valid(Ticket t){return t!=null&&t.epoch==epoch&&t.version==invalidations.getOrDefault(t.id,0L);}
 volatile String warning="";
 ListenCache(File d,LongSupplier s){dir=d;space=s;dir.mkdirs();worker.allowCoreThreadTimeOut(true);load();}
 static boolean strong(String tag){return tag!=null&&!tag.isEmpty()&&!tag.startsWith("W/");}
 static int choose(boolean manual,boolean temp){return manual?MANUAL:temp?TEMP:NONE;}
 static boolean fits(long free,long needed){return needed>=0&&free>=RESERVE&&free-RESERVE>=needed;}
 void requireSpace(long needed)throws IOException{if(!fits(space.getAsLong(),needed))throw new IOException("存储空间不足，临时缓存未完成，已有缓存保留");}
 synchronized long revision(){return revision;}
 synchronized long bytes(){long n=0;for(Record r:records.values())if(r.file.isFile())n+=r.file.length();for(Task t:active.values())if(t.part.isFile()){if(t instanceof Session){Session s=(Session)t;long total=(long)s.filled.cardinality()*BLOCK;if(s.filled.get(s.blocks-1))total-=((long)s.blocks*BLOCK-s.size);n+=total;}else n+=t.part.length();}return n;}
 synchronized int count(){int n=0;for(Record r:records.values())if(r.file.isFile()&&r.file.length()==r.size)n++;return n;}
 synchronized Set<String> ids(){Set<String> out=new HashSet<>(records.keySet());out.addAll(active.keySet());return out;}
 synchronized boolean hasRecord(String id){return records.containsKey(id)||active.containsKey(id);}
 synchronized File complete(String id,String sourceHash,String tag){Record r=records.get(id);return r!=null&&r.valid(sourceHash,tag)?r.file:null;}
 synchronized FileInputStream openComplete(String id,String sourceHash,String tag)throws IOException{File f=complete(id,sourceHash,tag);return f==null?null:new FileInputStream(f);}
 static boolean idValid(String id){return id!=null&&id.matches("[0-9a-f]{64}");}
 private File meta(String id){return new File(dir,id+".meta");}
 private void load(){File[] files=dir.listFiles();if(files==null)return;Set<String> live=new HashSet<>();
  for(File f:files)if(f.getName().matches("[0-9a-f]{64}\\.meta"))try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))){String id=f.getName().substring(0,64),source=in.readUTF(),tag=in.readUTF(),name=in.readUTF();long len=in.readLong();if(!name.matches(id+"-[0-9a-f-]+\\.data"))continue;File data=new File(dir,name);if(len>0&&len<=LIMIT&&data.isFile()&&data.length()==len){records.put(id,new Record(id,source,tag,len,data));live.add(name);}}catch(IOException ignored){}
  // Interrupted partials and orphan data never had a committed record.
  for(File f:files){String name=f.getName();if(name.matches("[0-9a-f]{64}-[0-9a-f-]+\\.(part|next)")||name.matches("[0-9a-f]{64}-[0-9a-f-]+\\.data")&&!live.contains(name))f.delete();}
 }
 abstract class Task {final String id,src,tag;final File part;volatile boolean cancelled;boolean queued;Task(String i,String s,String e){id=i;src=s;tag=e==null?"":e;part=new File(dir,id+"-"+UUID.randomUUID()+".part");}
  boolean same(String s,String e){return src.equals(s)&&tag.equals(e==null?"":e);}
 }
 final class Session extends Task {final long size;final int blocks;final BitSet filled;final Fetch fetch;volatile File data;Session(String id,String source,String tag,long n,Fetch f){super(id,source,tag);size=n;blocks=(int)((n+BLOCK-1)/BLOCK);filled=new BitSet(blocks);fetch=f;}
  synchronized byte[] block(long at)throws IOException{if(at<0||at>=blocks)throw new EOFException();int index=(int)at;long offset=at*BLOCK;int expected=(int)Math.min(BLOCK,size-offset);
   synchronized(ListenCache.this){if(!cancelled&&filled.get(index)){File file=data==null?part:data;if(data!=null&&!file.isFile()){cancelled=true;}else try(RandomAccessFile input=new RandomAccessFile(file,"r")){byte[] b=new byte[expected];input.seek(offset);input.readFully(b);return b;}catch(IOException damaged){abort(this,"临时缓存读取失败，已停止本次缓存");}}}
   byte[] b=fetch.get(at);if(b.length!=expected)throw new EOFException("分段不完整");
   synchronized(ListenCache.this){if(!cancelled&&data==null&&active.get(id)==this)try{putBlock(this,index,b);}catch(IOException e){abort(this,e.getMessage());}}
   return b;
  }
 }
 final class Full extends Task {final long expected;final Whole fetch;Full(String i,String s,String e,long n,Whole f){super(i,s,e);expected=n;fetch=f;}}
 synchronized Session begin(Ticket ticket,String id,String src,String tag,long n,byte[] first,Fetch f)throws IOException{
  if(!valid(ticket)||!ticket.id.equals(id))throw new IOException("本次临时缓存已取消");if(!idValid(id)||!strong(tag)||n<=0||n>LIMIT||first.length!=Math.min(BLOCK,n))throw new IOException("暂不能安全分段缓存");
  File existing=complete(id,src,tag);if(existing!=null&&existing.length()==n){Session ready=new Session(id,src,tag,n,f);ready.data=existing;ready.filled.set(0,ready.blocks);return ready;}Task old=active.get(id);if(old instanceof Session&&old.same(src,tag)&&((Session)old).size==n)return (Session)old;
  if(old!=null)cancel(old);requireSpace(n);Session s=new Session(id,src,tag,n,f);active.put(id,s);try{putBlock(s,0,first);return s;}catch(IOException e){abort(s,e.getMessage());throw e;}
 }
 private void putBlock(Session s,int index,byte[] b)throws IOException{if(s.cancelled||s.filled.get(index))return;long at=(long)index*BLOCK;requireSpace(b.length);try(RandomAccessFile out=new RandomAccessFile(s.part,"rw")){out.seek(at);out.write(b);}s.filled.set(index);if(s.filled.cardinality()==s.blocks){if(s.part.length()!=s.size)throw new EOFException("分段长度不符");s.data=commit(s,s.size,s.tag);}}
 private File commit(Task task,long size,String etag)throws IOException{
  if(task.cancelled||active.get(task.id)!=task||size<=0||size>LIMIT||task.part.length()!=size)throw new IOException("缓存未完整或已取消");
  try(RandomAccessFile f=new RandomAccessFile(task.part,"rw")){f.getFD().sync();}
  String token=task.id+"-"+UUID.randomUUID(),name=token+".data";File dest=new File(dir,name),next=new File(dir,token+".next");if(!task.part.renameTo(dest))throw new IOException("缓存保存失败");
  try{try(FileOutputStream fos=new FileOutputStream(next);DataOutputStream out=new DataOutputStream(fos)){out.writeUTF(task.src);out.writeUTF(etag==null?"":etag);out.writeUTF(name);out.writeLong(size);out.flush();fos.getFD().sync();}
   Files.move(next.toPath(),meta(task.id).toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }catch(IOException e){dest.delete();next.delete();throw e;}
  Record prior=records.put(task.id,new Record(task.id,task.src,etag==null?"":etag,size,dest));if(prior!=null&&!prior.file.equals(dest))prior.file.delete();active.remove(task.id);revision++;return dest;
 }
 synchronized void finish(Session session,Notice notice){if(session==null||session.cancelled||session.data!=null||session.queued)return;session.queued=true;try{worker.execute(()->{
   try{for(int i=0;i<session.blocks&&!session.cancelled;i++){synchronized(ListenCache.this){if(session.data!=null)break;if(session.filled.get(i))continue;}if(!gate.awaitIdle(()->session.cancelled||session.data!=null))break;session.block(i);if(session.data!=null)break;Thread.sleep(12);}}
   catch(Exception ex){synchronized(ListenCache.this){if(!session.cancelled&&session.data==null)abort(session,"网络中断或缓存未完整，联网后再次播放可重试");}}
   finally{report(notice);}
  });}catch(RejectedExecutionException e){abort(session,"临时缓存任务过多，稍后重新播放可重试");report(notice);}}
 synchronized void enqueueFull(Ticket ticket,String id,String src,String etag,long expected,Whole fetch,Notice notice){if(!valid(ticket)||!ticket.id.equals(id)||!idValid(id)||complete(id,src,etag)!=null||active.containsKey(id))return;Full t=new Full(id,src,etag,expected,fetch);active.put(id,t);try{worker.execute(()->{try{runIdleFull(t);}catch(Exception e){synchronized(ListenCache.this){if(!t.cancelled)abort(t,e.getMessage());}}finally{if(t.cancelled)t.part.delete();report(notice);}});}catch(RejectedExecutionException e){abort(t,"临时缓存任务过多，稍后重新播放可重试");report(notice);}}
 File fullNow(Ticket ticket,String id,String src,String etag,long expected,Whole fetch)throws IOException{Full task;synchronized(this){if(!valid(ticket)||!ticket.id.equals(id))throw new IOException("本次临时缓存已取消");File f=complete(id,src,etag);if(f!=null)return f;if(!idValid(id))throw new IOException("歌曲索引无效");Task old=active.get(id);if(old!=null)cancel(old);task=new Full(id,src,etag,expected,fetch);active.put(id,task);}try{return runFull(task,false);}catch(IOException e){synchronized(this){if(!task.cancelled)abort(task,e.getMessage());}throw e;}finally{if(task.cancelled)task.part.delete();}}
  static final class Deferred extends IOException{Deferred(){super("等待正在播放的歌曲");}}
 private void runIdleFull(Full task)throws Exception{for(int attempt=0;attempt<4;attempt++){if(!gate.awaitIdle(()->task.cancelled))return;try{runFull(task,true);return;}catch(Deferred deferred){if(task.cancelled)return;task.part.delete();}}
 throw new IOException("播放优先，本次临时缓存稍后重新播放可重试");}
 private File runFull(Full t,boolean background)throws IOException{if(background&&gate.busy())throw new Deferred();final long[] n={0};FileOutputStream raw;synchronized(this){if(t.cancelled)throw new IOException("缓存已取消");if(t.expected>0)requireSpace(t.expected);raw=new FileOutputStream(t.part);}Result result;
  try(FileOutputStream file=raw){result=t.fetch.get(new OutputStream(){public void write(int b)throws IOException{write(new byte[]{(byte)b},0,1);}public void write(byte[] b,int off,int len)throws IOException{if(background&&gate.busy())throw new Deferred();synchronized(ListenCache.this){if(t.cancelled||active.get(t.id)!=t)throw new IOException("缓存已取消");if(n[0]+len>LIMIT)throw new IOException("文件超过缓存上限");requireSpace(len);file.write(b,off,len);n[0]+=len;}}});file.getFD().sync();}
  synchronized(this){if(result==null||n[0]!=result.size||t.expected>0&&t.expected!=n[0]||!t.tag.isEmpty()&&!result.etag.isEmpty()&&!t.tag.equals(result.etag))throw new IOException("音频长度或版本不符，临时缓存未完成");return commit(t,n[0],result.etag.isEmpty()?t.tag:result.etag);}
 }
 private synchronized void abort(Task t,String message){cancel(t);if(message!=null&&!message.isEmpty()){warning=message;revision++;}}
 private void cancel(Task t){t.cancelled=true;if(active.get(t.id)==t)active.remove(t.id);t.part.delete();}
 synchronized void clear(String id){invalidations.put(id,invalidations.getOrDefault(id,0L)+1);Task t=active.get(id);if(t!=null)cancel(t);Record r=records.remove(id);if(r!=null){File m=meta(id);boolean metaGone=!m.exists()||m.delete();boolean dataGone=!r.file.exists()||r.file.delete();if(!metaGone&&!dataGone){records.put(id,r);warning="部分缓存未能删除，请重试";}else if(!dataGone)warning="缓存已取消索引，文件空间将在重新启动后清理";}revision++;}
 synchronized void clearAll(){warning="";epoch++;Set<String> all=ids();for(String id:all)clear(id);}
 synchronized void cancelPending(){epoch++;for(Task t:new ArrayList<>(active.values()))cancel(t);revision++;}
 synchronized String takeWarning(){String s=warning;warning="";return s;}
 void report(Notice n){if(n==null)return;String s=takeWarning();if(!s.isEmpty())n.show(s);}
}

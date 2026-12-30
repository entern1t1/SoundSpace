package com.xz1.soundspace;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.*;
public final class CachePriorityTest{
 static int checks;static void ck(boolean b,String name){if(!b)throw new AssertionError(name);checks++;}
 static byte[] block(){return new byte[ListenCache.BLOCK];}
 static void waitFor(java.util.function.BooleanSupplier p)throws Exception{long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(5);while(!p.getAsBoolean()&&System.nanoTime()<end)Thread.sleep(20);ck(p.getAsBoolean(),"eventual result");}
 static void sleep(long ms)throws IOException{try{Thread.sleep(ms);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}}
 static long latency( Path root,boolean prioritized)throws Exception{
  ListenCache cache=new ListenCache(root.toFile(),()->1024L*1024*1024);String id=Song.hash("latency-"+prioritized),src=Song.hash("fixture"),tag="\"latency\"";
  CountDownLatch backgroundEntered=new CountDownLatch(1);AtomicInteger fetches=new AtomicInteger();
  ListenCache.Session s=cache.begin(cache.ticket(id),id,src,tag,3L*ListenCache.BLOCK,block(),i->{fetches.incrementAndGet();if(i==1){backgroundEntered.countDown();sleep(180);}else sleep(40);return block();});
  PlaybackGate.Lease active=prioritized?cache.gate.open():null;cache.finish(s,x->{});
  if(!prioritized)ck(backgroundEntered.await(3,TimeUnit.SECONDS),"baseline background occupies fetch lock");else ck(!backgroundEntered.await(150,TimeUnit.MILLISECONDS),"playback prevents start of competing background fetch");
  long start=System.nanoTime();s.block(2);long elapsed=TimeUnit.NANOSECONDS.toMillis(System.nanoTime()-start);
  if(prioritized){ck(fetches.get()==1,"only foreground block fetched");ck(cache.complete(id,src,tag)==null,"partial not offline complete");active.close();}
  waitFor(()->cache.complete(id,src,tag)!=null);ck(cache.complete(id,src,tag).length()==3L*ListenCache.BLOCK,"complete exact length");
  cache.worker.shutdownNow();return elapsed;
 }
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("soundspace-priority-synthetic-");try{
   long before=latency(dir.resolve("baseline"),false),after=latency(dir.resolve("priority"),true);
   System.out.println("Synthetic fetch-lock scenario foreground read: concurrent cache "+before+" ms, playback priority "+after+" ms (not network/device timing)");
   ListenCache cache=new ListenCache(dir.resolve("cache").toFile(),()->1024L*1024*1024);String src=Song.hash("source");
   String weak=Song.hash("weak");AtomicInteger wholeCalls=new AtomicInteger();PlaybackGate.Lease active=cache.gate.open();
   cache.enqueueFull(cache.ticket(weak),weak,src,"W/\"a\"",3,out->{wholeCalls.incrementAndGet();out.write(new byte[]{1,2,3});return new ListenCache.Result(3,"W/\"a\"");},x->{});
   Thread.sleep(180);ck(wholeCalls.get()==0&&cache.complete(weak,src,"W/\"a\"")==null,"no concurrent full GET while streaming");active.close();waitFor(()->cache.complete(weak,src,"W/\"a\"")!=null);ck(wholeCalls.get()==1,"one verified whole GET when idle");
   String resume=Song.hash("resume");CountDownLatch entered=new CountDownLatch(1),continued=new CountDownLatch(1),deferred=new CountDownLatch(1);AtomicInteger tries=new AtomicInteger();
   cache.enqueueFull(cache.ticket(resume),resume,src,"W/\"b\"",3,out->{int n=tries.incrementAndGet();if(n==1){out.write(1);entered.countDown();try{continued.await(3,TimeUnit.SECONDS);}catch(InterruptedException e){throw new IOException(e);}try{out.write(new byte[]{2,3});}catch(IOException e){deferred.countDown();throw e;}}else out.write(new byte[]{1,2,3});return new ListenCache.Result(3,"W/\"b\"");},x->{});
   ck(entered.await(3,TimeUnit.SECONDS),"background started while idle");PlaybackGate.Lease next=cache.gate.open();continued.countDown();ck(deferred.await(3,TimeUnit.SECONDS),"new playback defers in-flight whole cache");ck(cache.complete(resume,src,"W/\"b\"")==null,"truncated whole response not committed");
   Thread.sleep(150);ck(tries.get()==1,"no retries while streaming");next.close();waitFor(()->cache.complete(resume,src,"W/\"b\"")!=null);ck(tries.get()==2,"retry from clean file after idle");
   String canceled=Song.hash("cancel");AtomicInteger fetch=new AtomicInteger();PlaybackGate.Lease gate=cache.gate.open();ListenCache.Session s=cache.begin(cache.ticket(canceled),canceled,src,"\"x\"",2L*ListenCache.BLOCK,block(),i->{fetch.incrementAndGet();return block();});cache.finish(s,x->{});cache.clear(canceled);gate.close();Thread.sleep(180);ck(fetch.get()==0&&!cache.hasRecord(canceled),"clear pending idle work cannot resurrect");
   // All blocks actually consumed by foreground can commit even with an active playback lease.
   String consumed=Song.hash("consumed");PlaybackGate.Lease stream=cache.gate.open();ListenCache.Session complete=cache.begin(cache.ticket(consumed),consumed,src,"\"c\"",2L*ListenCache.BLOCK,block(),i->block());cache.finish(complete,x->{});complete.block(1);ck(cache.complete(consumed,src,"\"c\"")!=null,"foreground consumption commits full cache while playing");
   String fallback=Song.hash("fallback");File file=cache.fullNow(cache.ticket(fallback),fallback,src,"",3,out->{out.write(new byte[]{7,8,9});return new ListenCache.Result(3,"");});ck(file.length()==3,"foreground no-range full fallback not blocked by gate");stream.close();
   cache.worker.shutdownNow();cache.worker.awaitTermination(3,TimeUnit.SECONDS);
   System.out.println(checks+" background-cache priority/integrity checks passed");
  }finally{try(java.util.stream.Stream<Path> files=Files.walk(dir)){files.sorted(Comparator.reverseOrder()).forEach(x->{try{Files.deleteIfExists(x);}catch(IOException e){throw new UncheckedIOException(e);}});}}
 }
}

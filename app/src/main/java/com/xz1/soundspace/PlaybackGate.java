package com.xz1.soundspace;
import java.util.function.BooleanSupplier;
/** One lightweight foreground-priority gate; background cache work never waits under the cache lock. */
final class PlaybackGate{
 private int leases;private long until=Long.MIN_VALUE;
 final class Lease implements AutoCloseable{private boolean closed;public void close(){synchronized(PlaybackGate.this){if(closed)return;closed=true;leases=Math.max(0,leases-1);PlaybackGate.this.notifyAll();}}}
 synchronized Lease open(){leases++;notifyAll();return new Lease();}
 synchronized void quiet(long ms){long now=System.nanoTime();until=Math.max(until,now+Math.max(0,Math.min(ms,10000))*1000000L);notifyAll();}
 synchronized boolean busy(){return leases>0||System.nanoTime()<until;}
 synchronized boolean awaitIdle(BooleanSupplier cancelled)throws InterruptedException{while(!cancelled.getAsBoolean()&&busy())wait(100L);return !cancelled.getAsBoolean();}
}

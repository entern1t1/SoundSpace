package com.xz1.soundspace;
import java.text.Normalizer;
import java.util.*;
/** Pair only a uniquely identifiable, originally named source. Never match on display title. */
final class DualSourceIndex {
 static String key(Song s){return Normalizer.normalize(s.name==null?"":s.name,Normalizer.Form.NFC).trim().toLowerCase(Locale.ROOT);}
 static boolean compatible(Song cloud,Song local){
  if(!cloud.cloud||local.cloud||!key(cloud).equals(key(local))||key(cloud).isEmpty())return false;
  if(cloud.bytes>=0&&local.bytes>=0&&cloud.bytes!=local.bytes)return false;
  if(cloud.duration>0&&local.duration>0&&Math.abs(cloud.duration-local.duration)>1500)return false;
  String artist=Song.split(cloud.name)[0];
  if(!Song.unknown(artist))return true; // Complete filename includes performer, exact edition and original order.
  return cloud.bytes>0&&cloud.bytes==local.bytes&&!Song.unknown(cloud.artist)&&!Song.unknown(local.artist)&&Song.eq(cloud.artist,local.artist)&&Song.eq(cloud.displayTitle(),local.displayTitle());
 }
 static boolean rebuild(Collection<Song> source){
  Map<String,List<Song>> cloud=new HashMap<>(),local=new HashMap<>();Map<String,Song> byId=new HashMap<>();boolean changed=false;
  for(Song s:source){s.localPeer=null;byId.put(s.id,s);(s.cloud?cloud:local).computeIfAbsent(key(s),x->new ArrayList<>()).add(s);}
  Set<String> linked=new HashSet<>();
  for(Map.Entry<String,List<Song>> e:local.entrySet()){
   List<Song> ls=e.getValue(),cs=cloud.get(e.getKey());if(ls.size()!=1||cs==null)continue;List<Song> live=new ArrayList<>();for(Song item:cs)if(item.remotePresent)live.add(item);if(!live.isEmpty())cs=live;if(cs.size()!=1)continue;
   Song l=ls.get(0),c=cs.get(0);if(!compatible(c,l))continue;c.localPeer=l;linked.add(l.id);
   // Transfer local logical state once, keeping the local record and persisted alias. No file changes.
   if(!c.id.equals(l.aliasOf)||l.plays!=0||l.favorite||l.last!=0||l.keepNumber){c.favorite|=l.favorite;c.plays=(int)Math.min(Integer.MAX_VALUE,(long)c.plays+l.plays);c.last=Math.max(c.last,l.last);c.keepNumber|=l.keepNumber;if(c.duration<=0)c.duration=l.duration;l.favorite=false;l.plays=0;l.last=0;l.keepNumber=false;l.aliasOf=c.id;changed=true;}
  }
  for(Song s:source)if(!s.cloud&&!linked.contains(s.id)&&!s.aliasOf.isEmpty()){s.aliasOf="";changed=true;}
  return changed;
 }
 static String logicalId(Song song){return song.cloud||song.aliasOf.isEmpty()?song.id:song.aliasOf;}
 static List<String> remap(Collection<String> ids,java.util.function.Function<String,String> resolve){LinkedHashSet<String> out=new LinkedHashSet<>();for(String id:ids){String target=resolve.apply(id);out.add(target==null?id:target);}return new ArrayList<>(out);}
}

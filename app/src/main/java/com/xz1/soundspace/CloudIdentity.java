package com.xz1.soundspace;
import java.util.*;
final class CloudIdentity {
 static String key(String name){return name.trim().toLowerCase(Locale.ROOT);}
 static void reuse(List<Song> old,List<Song> incoming,String root){
  Set<String> currentSources=new HashSet<>();Map<String,Song> exact=new HashMap<>();Map<String,List<Song>> missing=new HashMap<>(),added=new HashMap<>();for(Song s:incoming)currentSources.add(s.source);
  for(Song s:old)if(s.cloud&&s.source.startsWith(root)){exact.put(s.source,s);if(!currentSources.contains(s.source))missing.computeIfAbsent(key(s.name),k->new ArrayList<>()).add(s);}
  for(Song s:incoming)if(s.cloud&&s.source.startsWith(root)){Song existing=exact.get(s.source);if(existing!=null)s.id=existing.id;else added.computeIfAbsent(key(s.name),k->new ArrayList<>()).add(s);}
  for(Map.Entry<String,List<Song>> e:added.entrySet()){List<Song> before=missing.get(e.getKey()),after=e.getValue();if(before!=null&&before.size()==1&&after.size()==1)after.get(0).id=before.get(0).id;}
 }
}
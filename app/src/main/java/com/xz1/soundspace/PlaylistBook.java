package com.xz1.soundspace;
import java.util.*;
import java.nio.charset.StandardCharsets;
/** Portable order-preserving playlist model. IDs are stable cloud-migration/cache IDs. */
final class PlaylistBook {
 static final class ListItem {
  final String id; String name; final ArrayList<String> tracks=new ArrayList<>();
  ListItem(String id,String name){this.id=id;this.name=name;}
 }
 final LinkedHashMap<String,ListItem> lists=new LinkedHashMap<>();
 List<ListItem> all(){return new ArrayList<>(lists.values());}
 ListItem find(String id){return lists.get(id);}
 ListItem create(String name){String clean=clean(name);if(clean.isEmpty())return null;ListItem p=new ListItem(UUID.randomUUID().toString(),clean);lists.put(p.id,p);return p;}
 boolean rename(String id,String name){ListItem p=find(id);String clean=clean(name);if(p==null||clean.isEmpty())return false;p.name=clean;return true;}
 void delete(String id){lists.remove(id);}
 int add(String id,Collection<String> tracks){ListItem p=find(id);if(p==null)return 0;int n=0;for(String t:tracks)if(valid(t)&&!p.tracks.contains(t)){p.tracks.add(t);n++;}return n;}
 boolean remap(java.util.function.Function<String,String> resolve){boolean changed=false;for(ListItem p:lists.values()){List<String> next=DualSourceIndex.remap(p.tracks,resolve);if(!next.equals(p.tracks)){p.tracks.clear();p.tracks.addAll(next);changed=true;}}return changed;}
 void remove(String id,String track){ListItem p=find(id);if(p!=null)p.tracks.remove(track);}
 boolean move(String id,int from,int to){ListItem p=find(id);if(p==null||from<0||to<0||from>=p.tracks.size()||to>=p.tracks.size()||from==to)return false;p.tracks.add(to,p.tracks.remove(from));return true;}
 static String clean(String x){if(x==null)return "";x=x.trim().replace('\r',' ').replace('\n',' ');return x.length()>60?x.substring(0,60):x;}
 static boolean valid(String x){return x!=null&&x.matches("[0-9a-f]{64}");}
 static String encodeText(String x){return Base64.getUrlEncoder().withoutPadding().encodeToString(x.getBytes(StandardCharsets.UTF_8));}
 static String decodeText(String x){return new String(Base64.getUrlDecoder().decode(x),StandardCharsets.UTF_8);}
 String encode(){StringBuilder b=new StringBuilder();for(ListItem p:lists.values())b.append(p.id).append('|').append(encodeText(p.name)).append('|').append(String.join(",",p.tracks)).append('\n');return b.toString();}
 static PlaylistBook decode(String raw){PlaylistBook book=new PlaylistBook();if(raw==null)return book;for(String line:raw.split("\\n"))try{String[] p=line.split("\\|",-1);if(p.length!=3||!p[0].matches("[0-9a-f-]{36}")||book.lists.containsKey(p[0]))continue;String name=clean(decodeText(p[1]));if(name.isEmpty())continue;ListItem item=new ListItem(p[0],name);book.lists.put(item.id,item);book.add(item.id,Arrays.asList(p[2].split(",")));}catch(Exception ignored){}return book;}
}

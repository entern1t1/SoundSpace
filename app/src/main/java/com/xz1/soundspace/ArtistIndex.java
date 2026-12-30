package com.xz1.soundspace;
import java.util.*;
import java.text.Normalizer;
import java.util.regex.Pattern;

/** An artist credit can represent several distinct people. Never interpret punctuation
 * inside a name (AC/DC, Tyler, The Creator, Jay-Z) as an unambiguous separator. */
final class ArtistIndex {
 static final Pattern SEPARATORS=Pattern.compile("(?:[_;；\\x00]+|\\s+/\\s+|\\s+(?:feat\\.|ft\\.|featuring)\\s+)",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
 static String clean(String name){return name==null?"":Normalizer.normalize(name,Normalizer.Form.NFC).trim().replaceAll("\\s+"," ");}
 static String key(String name){return clean(name).toLowerCase(Locale.ROOT);}
 static List<String> parse(String raw){LinkedHashMap<String,String> unique=new LinkedHashMap<>();for(String token:SEPARATORS.split(raw==null?"":raw)){String name=clean(token);if(!Song.unknown(name))unique.putIfAbsent(key(name),name);}return new ArrayList<>(unique.values());}
 /** Explicit filename collaborations can restore a credit that a folder or single-valued tag abbreviated.
  * Distinct local embedded metadata is preferred if unrelated; never infer a second artist from a single filename token. */
 static List<String> credit(String metadata,String filename,boolean cloud){
  List<String> tagged=parse(metadata),named=parse(filename);
  if(tagged.isEmpty())return named.isEmpty()?Collections.singletonList("未知歌手"):named;
  if(named.size()<2)return tagged;
  Set<String> keys=new HashSet<>();for(String artist:tagged)keys.add(key(artist));
  boolean overlap=false;for(String artist:named)if(keys.contains(key(artist))){overlap=true;break;}
  if(!overlap)return cloud&&tagged.size()==1?named:tagged;
  LinkedHashMap<String,String> combined=new LinkedHashMap<>();for(String artist:tagged)combined.put(key(artist),artist);for(String artist:named)combined.putIfAbsent(key(artist),artist);
  return new ArrayList<>(combined.values());
 }
 static boolean matches(List<String> artists,String artistKey){for(String a:artists)if(key(a).equals(artistKey))return true;return false;}
 static final class Group {
  final String key;String name;final LinkedHashMap<String,Song> songs=new LinkedHashMap<>();
  Group(String k,String n){key=k;name=n;}
  void add(String n,Song song){if(name.equals(name.toLowerCase(Locale.ROOT))&&!n.equals(n.toLowerCase(Locale.ROOT)))name=n;songs.putIfAbsent(song.id,song);}
  List<Song> tracks(){return new ArrayList<>(songs.values());}
 }
 static List<Group> search(Collection<Song> tracks,String query){
  String q=key(query);Map<String,Group> groups=new TreeMap<>();
  for(Song song:tracks)for(String a:song.artists()){String k=key(a);if(!k.contains(q))continue;groups.computeIfAbsent(k,x->new Group(k,a)).add(a,song);}
  return new ArrayList<>(groups.values());
 }
}

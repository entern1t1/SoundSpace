package com.xz1.soundspace;
import org.json.*;import java.io.*;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.*;
final class Song {
 String id,source,name,title,artist,album,cover="",lyric="",translation="",etag=""; boolean cloud,favorite,keepNumber;long last;int plays;long duration;long bytes=-1;String aliasOf="";boolean remotePresent=true;transient volatile Song localPeer;transient volatile boolean localAvailable=true;
 Song(String source,String name,boolean cloud){this.source=source;this.name=name;this.cloud=cloud;id=hash(source);String[] p=split(name);title=p[1];artist=p[0].isEmpty()?"未知歌手":p[0];album="未分类专辑";}
 static String[] legacySplit(String file){String n=MusicMeta.base(file).replaceFirst("^\\s*\\d{1,3}(?:\\s*[-–—._]\\s+|\\s+)","").trim();String[] p=n.split("\\s+[-–—－]\\s+|[—－]",2);if(p.length<2){int i=n.indexOf('-');if(i>0&&i<n.length()-1&&!Character.isDigit(n.charAt(0)))p=new String[]{n.substring(0,i),n.substring(i+1)};}return p.length==2&&!p[0].trim().isEmpty()&&!p[1].trim().isEmpty()?new String[]{p[0].trim(),p[1].trim()}:new String[]{"",n};}
 // User's filename convention: song title first, performer after the separator.
 static String[] split(String file){
  String n=MusicMeta.base(file).trim().replaceFirst("^\\s*\\d{1,3}\\s*[-–—._]\\s+(?=.+\\s+[-–—－]\\s+.+)","");
  java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\s+[-–—－]\\s+|[—－]").matcher(n);int start=-1,end=-1;while(m.find()){start=m.start();end=m.end();}
  if(start<0&&n.indexOf('-')==n.lastIndexOf('-')){start=n.indexOf('-');end=start+1;}
  if(start>0&&end<n.length()){String title=n.substring(0,start).trim(),artist=n.substring(end).trim();if(!title.isEmpty()&&!artist.isEmpty())return new String[]{artist,title};}
  return new String[]{"",n};
 }
 // Display-only: retain the original title, source URL, file name and cache identity.
 static String withoutOrder(String title){if(title==null)return "";String original=title.trim();if(original.isEmpty()||original.matches("[\\p{Nd}\\p{Punct}，、．\\s]+"))return original;
  String n=original.replaceFirst("^\\s*[\\[\\(（【]\\s*[0-9]{1,3}\\s*[\\]\\)）】]\\s*[-–—－._、，,．]?\\s*","");
  if(!n.equals(original)&&!n.trim().isEmpty())return n.trim();
  // Separate punctuation, spacing, and joined Chinese download counters. Do not treat decimals or comma-separated numbers as counters.
  n=original.replaceFirst("^\\s*[0-9]{1,3}\\s*(?:[-–—－_、，)）]\\s*|[.,．](?:\\s+|(?=[^0-9]))|\\s+|(?=[\\u3400-\\u9FFF]))(?=\\S)","");
  return n.trim().isEmpty()?original:n.trim();
 }
 String displayTitle(){if(keepNumber||title==null)return title;
  String raw=MusicMeta.base(name).trim();
  if(!split(name)[0].isEmpty()){java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\s+[-–—－]\\s+|[—－]").matcher(raw);int at=-1;while(m.find())at=m.start();if(at<0&&raw.indexOf('-')==raw.lastIndexOf('-'))at=raw.indexOf('-');if(at>0)raw=raw.substring(0,at).trim();}
  String cleaned=withoutOrder(raw);
  // If tags or the parser already removed the ordinal, do not strip the song's real leading number a second time.
  if(!eq(raw,cleaned)&&eq(title,cleaned))return title;
  if(!eq(title,raw)&&!eq(title,split(name)[1]))return title;
  return withoutOrder(title);
 }
 private transient String sourceSnapshot,sourceHash; synchronized String sourceKey(){if(!Objects.equals(sourceSnapshot,source)||sourceHash==null){sourceSnapshot=source;sourceHash=hash(source);}return sourceHash;}
 private transient String artistSnapshot,nameSnapshot;private transient List<String> artistParts; private transient String renderedCredit;
 synchronized List<String> artists(){if(artistParts==null||!Objects.equals(artistSnapshot,artist)||!Objects.equals(nameSnapshot,name)){artistSnapshot=artist;nameSnapshot=name;artistParts=Collections.unmodifiableList(ArtistIndex.credit(artist,split(name)[0],cloud));renderedCredit=String.join(" / ",artistParts);}return artistParts;}
 synchronized String credit(){artists();return renderedCredit;}
 boolean hasOrder(){return !keepNumber&&!eq(displayTitle(),title);}
 static boolean eq(String a,String b){return a!=null&&b!=null&&a.trim().equalsIgnoreCase(b.trim());}
 // Only migrate values that match the old fallback or exact reversed fields; preserve distinct actual tags.
 static void repair(Song s){String[] p=split(s.name),old=legacySplit(s.name);String title=s.title,artist=s.artist;
  if(p[0].isEmpty()){if(!old[0].isEmpty()&&eq(artist,old[0])&&eq(title,old[1])){s.artist="未知歌手";s.title=p[1];}return;}
  boolean formerTitle=eq(title,old[1]),formerArtist=eq(artist,old[0])||unknown(artist);
  boolean correctArtist=eq(artist,p[0]),correctTitle=eq(title,p[1]);
  if(formerTitle&&(formerArtist||correctArtist))s.title=p[1];
  if(formerArtist&&(formerTitle||correctTitle))s.artist=p[0];
 }
 static boolean unknown(String s){return s==null||s.trim().isEmpty()||Arrays.asList("未知歌手","未知艺术家","未分类","未分类专辑","未命名专辑","未知专辑","unknown","unknown artist","unknown album").contains(s.toLowerCase(Locale.ROOT));}
 static String hash(String s){try{byte[] d=MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();for(byte x:d)b.append(String.format(Locale.ROOT,"%02x",x&255));return b.toString();}catch(Exception e){throw new IllegalStateException(e);}}
 JSONObject json()throws JSONException{return new JSONObject().put("namingVersion",2).put("id",id).put("source",source).put("name",name).put("title",title).put("artist",artist).put("album",album).put("cover",cover).put("lyric",lyric).put("translation",translation).put("etag",etag).put("cloud",cloud).put("favorite",favorite).put("keepNumber",keepNumber).put("last",last).put("plays",plays).put("duration",duration).put("bytes",bytes).put("aliasOf",aliasOf).put("remotePresent",remotePresent);}
 static Song read(JSONObject j)throws JSONException{Song s=new Song(j.getString("source"),j.getString("name"),j.optBoolean("cloud"));s.title=j.optString("title",s.title);s.artist=j.optString("artist",s.artist);s.album=j.optString("album",s.album);s.cover=j.optString("cover");s.lyric=j.optString("lyric");s.translation=j.optString("translation");String saved=j.optString("id");if(saved.matches("[0-9a-f]{64}"))s.id=saved;s.etag=j.optString("etag");s.favorite=j.optBoolean("favorite");s.keepNumber=j.optBoolean("keepNumber");s.last=j.optLong("last");s.plays=j.optInt("plays");s.duration=j.optLong("duration");s.bytes=j.optLong("bytes",-1);s.aliasOf=j.optString("aliasOf","");s.remotePresent=j.optBoolean("remotePresent",true);if(j.optInt("namingVersion",1)<2)repair(s);return s;}
 static boolean lyric(String n){return n!=null&&n.toLowerCase(Locale.ROOT).matches(".*\\.(lrc|txt|yrc)$");}
 static boolean yrc(String n){return n!=null&&n.toLowerCase(Locale.ROOT).endsWith(".yrc");}
 static boolean preferLyric(String candidate,String current){return lyric(candidate)&&(current==null||current.isEmpty()||yrc(candidate)&&!yrc(current));}
 static boolean image(String n){return n!=null&&n.toLowerCase(Locale.ROOT).matches(".*\\.(jpg|jpeg|png|webp|bmp)$");}
 static boolean sameStem(String a,String b){return MusicMeta.base(a).equalsIgnoreCase(MusicMeta.base(b));}
}

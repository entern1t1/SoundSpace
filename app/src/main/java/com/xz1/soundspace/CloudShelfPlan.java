package com.xz1.soundspace;
import java.util.*;
/** Bridges the existing export manifest to the player's stable library IDs. */
final class CloudShelfPlan {
 static final class Track{
  final BatchPlan.Entry audio;final Song song;final List<BatchPlan.Entry> extras;
  Track(BatchPlan.Entry e,List<BatchPlan.Entry> attachments){audio=e;extras=attachments;song=new Song(e.url,e.name,true);String[] p=e.parts.toArray(new String[0]);if(p.length>1&&!Song.unknown(p[0])&&!Song.eq(p[0],song.title))song.artist=p[0];if(p.length>2&&!Song.unknown(p[p.length-2]))song.album=p[p.length-2];song.etag=e.etag==null?"":e.etag;song.bytes=e.size;
   for(BatchPlan.Entry a:extras){if(a.name.toLowerCase(Locale.ROOT).endsWith(".tlyric.lrc"))song.translation=a.url;else if(Song.preferLyric(a.name,song.lyric))song.lyric=a.url;else if(Song.image(a.name)&&(song.cover.isEmpty()||Song.sameStem(a.name,e.name)))song.cover=a.url;}
  }
 }
 static List<Track> tracks(BatchPlan plan){Map<String,List<BatchPlan.Entry>> stems=new HashMap<>(),covers=new HashMap<>();for(BatchPlan.Entry e:plan.files)if(!e.audio){String name=BatchPlan.normalized(e.name),stem=BatchPlan.normalized(BatchPlan.stem(e.name));if(name.endsWith(".tlyric.lrc"))stem=name.substring(0,name.length()-".tlyric.lrc".length());stems.computeIfAbsent(e.dir+"\u0000"+stem,k->new ArrayList<>()).add(e);if(BatchPlan.IMAGE.contains(BatchPlan.extension(e.name))&&BatchPlan.COVER.contains(stem))covers.computeIfAbsent(e.dir,k->new ArrayList<>()).add(e);}ArrayList<Track> out=new ArrayList<>();for(BatchPlan.Entry e:plan.files)if(e.audio){LinkedHashSet<BatchPlan.Entry> attachments=new LinkedHashSet<>(stems.getOrDefault(e.dir+"\u0000"+BatchPlan.normalized(BatchPlan.stem(e.name)),Collections.emptyList()));attachments.addAll(covers.getOrDefault(e.dir,Collections.emptyList()));out.add(new Track(e,new ArrayList<>(attachments)));}return out;}
 static BatchPlan single(BatchPlan plan,String url){for(Track t:tracks(plan))if(t.audio.url.equals(url)){ArrayList<BatchPlan.Entry> e=new ArrayList<>();e.add(t.audio);e.addAll(t.extras);return BatchPlan.build(e);}return BatchPlan.build(Collections.emptyList());}
 static boolean uploadRelated(String audio,String extra,boolean uniqueStem,boolean onlyTrack){if(!uniqueStem||!BatchPlan.audio(audio)||!BatchPlan.extra(extra))return false;String stem=BatchPlan.normalized(BatchPlan.stem(audio)),name=BatchPlan.normalized(extra),extraStem=BatchPlan.normalized(BatchPlan.stem(extra));return extraStem.equals(stem)||name.equals(stem+".tlyric.lrc")||onlyTrack&&BatchPlan.IMAGE.contains(BatchPlan.extension(extra))&&BatchPlan.COVER.contains(extraStem);}
 static long add(long a,long b){return b<0?a:a>Long.MAX_VALUE-b?Long.MAX_VALUE:a+b;}
 static boolean room(long free,long estimate){return free<0||ListenCache.fits(free,estimate);}
}

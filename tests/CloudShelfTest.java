package com.xz1.soundspace;
import java.io.*;import java.util.*;
public class CloudShelfTest {
 static int checks;static void c(boolean pass,String text){if(!pass)throw new AssertionError(text);checks++;}
 static BatchPlan.Entry e(String dir,String name,long bytes){return new BatchPlan.Entry("https://fixture.invalid/music/"+dir+"/"+name.replace(" ","%20"),"\"tag\"",Arrays.asList("Artist",dir,name),bytes);}
 public static void main(String[] args)throws Exception{
  BatchPlan.Entry two=e("Album","02 - Sample - Artist.wav",5),ten=e("Album","10 - Sample - Artist.wav",6),one=e("Other","01 - Sample - Artist.wav",3),lyric=e("Album","02 - Sample - Artist.lrc",2),word=e("Album","02 - Sample - Artist.yrc",2),translated=e("Album","02 - Sample - Artist.tlyric.lrc",2),cover=e("Album","cover.png",1),wrong=e("Other","02 - Sample - Artist.lrc",5),orphan=e("Album","unmatched.lrc",2);
  BatchPlan plan=BatchPlan.build(Arrays.asList(ten,orphan,wrong,cover,lyric,one,translated,word,two));
  List<CloudShelfPlan.Track> tracks=CloudShelfPlan.tracks(plan);
  c(tracks.size()==3&&tracks.get(0).audio==one&&tracks.get(1).audio==two&&tracks.get(2).audio==ten,"original number order");
  c(tracks.get(1).song.artist.equals("Artist")&&tracks.get(1).song.album.equals("Album"),"cloud folder classification");
  c(tracks.get(1).extras.containsAll(Arrays.asList(lyric,word,translated,cover))&&!tracks.get(1).extras.contains(wrong),"same-directory lyric/cover matching");
  c(tracks.get(2).extras.size()==1&&tracks.get(2).extras.contains(cover),"shared album cover");
  c(plan.files.stream().filter(x->x==cover).count()==1&&!plan.files.contains(orphan),"export shared asset only once and no orphan");
  c(tracks.get(1).song.lyric.endsWith(".yrc")&&tracks.get(1).song.translation.endsWith(".tlyric.lrc"),"word and translated lyric preserved");
  BatchPlan single=CloudShelfPlan.single(plan,two.url);c(single.songs==1&&single.files.size()==5&&!single.files.contains(ten),"single track and matched attachments");
  Song old=new Song("https://fixture.invalid/music/Album/02%20-%20Sample%20-%20Artist.wav",two.name,true);old.id=Song.hash("stable");old.favorite=true;old.plays=7;Song indexed=tracks.get(1).song;CloudIdentity.reuse(Arrays.asList(old),Arrays.asList(indexed),"https://fixture.invalid/music/");c(indexed.id.equals(old.id),"stable track identity on resync");
  c(CloudShelfPlan.uploadRelated(two.name,lyric.name,true,false)&&CloudShelfPlan.uploadRelated(two.name,translated.name,true,false),"selected lyric matches unique audio");
  c(!CloudShelfPlan.uploadRelated(two.name,lyric.name,false,false)&&!CloudShelfPlan.uploadRelated(two.name,cover.name,true,false)&&CloudShelfPlan.uploadRelated(two.name,cover.name,true,true),"ambiguous attachment rejected, single album cover matched");
  c(!BatchPlan.validPath(Arrays.asList("..","song.wav"))&&!BatchPlan.validSegment("a/b"),"path confinement");
  c(!CloudShelfPlan.room(ListenCache.RESERVE,1)&&CloudShelfPlan.add(Long.MAX_VALUE,2)==Long.MAX_VALUE,"capacity guard and overflow safety");
  Set<String> existing=new HashSet<>();existing.add(one.path);Map<String,byte[]> saved=new LinkedHashMap<>();BatchEngine.Control ctl=new BatchEngine.Control();BatchEngine.Target target=entry->new BatchEngine.Sink(){ByteArrayOutputStream out;boolean committed;
   public boolean exists(){return existing.contains(entry.path);}
   public OutputStream open(){out=new ByteArrayOutputStream();return out;}
   public void commit(long n){saved.put(entry.path,out.toByteArray());committed=true;}
   public void abort(){if(!committed)saved.remove(entry.path);}
  };
  BatchEngine.Result r=BatchEngine.run(plan,(entry,out,control,progress)->{byte[] b=new byte[(int)entry.size];out.write(b);return b.length;},target,ctl,(a,b,n,e,s)->{});
  c(r.skipped==1&&r.failed==0&&saved.size()==plan.files.size()-1&&!saved.containsKey(one.path),"skip existing files without write");
  saved.clear();BatchEngine.Control cancelled=new BatchEngine.Control();BatchEngine.Result result=BatchEngine.run(single,(entry,out,control,progress)->{out.write(1);control.cancel();control.check();return 1;},target,cancelled,(a,b,n,e,s)->{});
  c(result.cancelled&&saved.isEmpty(),"cancel discards partial without affecting completed target");
  BatchEngine.Result corrupt=BatchEngine.run(single,(entry,out,control,progress)->{out.write(1);return 1;},target,new BatchEngine.Control(),(a,b,n,e,s)->{});
  c(corrupt.failed>0&&!saved.containsKey(two.path),"truncated transfer cannot commit");
  System.out.println(checks+" integrated cloud shelf checks passed");
 }
}

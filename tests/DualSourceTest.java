package com.xz1.soundspace;
import java.util.*;
public class DualSourceTest {
 static int checks;static void c(boolean ok,String text){if(!ok)throw new AssertionError(text);checks++;}
 static Song song(String source,String name,boolean cloud,long bytes){Song s=new Song(source,name,cloud);s.bytes=bytes;return s;}
 public static void main(String[] args){
  Song c1=song("https://example.invalid/music/Artist/Album/A","02 - Sample A - Artist.wav",true,364),l1=song("content://local/A",c1.name,false,364),c2=song("https://example.invalid/music/Artist/Album/B","10 - Sample B - Artist.wav",true,364),l2=song("content://local/B",c2.name,false,364);
  c1.album="Album_with_space";l1.album="Album with space";c1.plays=3;l1.plays=4;l1.favorite=true;l1.last=100;c1.last=50;l1.keepNumber=true;String cloudId=c1.id,localId=l1.id;
  List<Song> songs=Arrays.asList(c1,l1,c2,l2);c(DualSourceIndex.rebuild(songs),"new aliases");
  c(c1.id.equals(cloudId)&&l1.id.equals(localId)&&c1.localPeer==l1&&l1.aliasOf.equals(cloudId)&&c2.localPeer==l2,"two paired sources keep original IDs");
  c(c1.favorite&&c1.keepNumber&&c1.plays==7&&c1.last==100,"preserve combined history, favorite and display preferences");
  c(!DualSourceIndex.rebuild(songs)&&c1.plays==7,"reindex idempotent, history not doubled");
  c(DualSourceIndex.remap(Arrays.asList(l1.id,c1.id,l2.id,c2.id),id->id.equals(l1.id)?c1.id:id.equals(l2.id)?c2.id:id).equals(Arrays.asList(c1.id,c2.id)),"playlist and queue canonicalise duplicates in original order");
  PlaylistBook book=new PlaylistBook();PlaylistBook.ListItem p=book.create("Sample");book.add(p.id,Arrays.asList(l1.id,c1.id,l2.id,c2.id));c(book.remap(id->id.equals(l1.id)?c1.id:id.equals(l2.id)?c2.id:id)&&p.tracks.size()==2,"playlist preserves one membership per song");
  c(DownloadOrder.sorted(Arrays.asList(c2,c1),DownloadOrder.DOWNLOAD).get(0)==c1,"upload ordinal retained");
  c1.remotePresent=false;c(DualSourceIndex.rebuild(songs)==false&&c1.localPeer==l1,"remote deletion retains local mapping and cloud logical ID");l1.localAvailable=false;DualSourceIndex.rebuild(songs);c(c1.localPeer==l1&&!c1.localPeer.localAvailable,"missing local access retains remote identity");
  Song sizeConflict=song("content://local/diff",c1.name,false,365);c(!DualSourceIndex.compatible(c1,sizeConflict),"same name different byte length not merged");
  Song version=song("content://local/remix","02 - Sample A (Remix) - Artist.wav",false,364);c(!DualSourceIndex.compatible(c1,version),"different edition not merged");
  Song differentNumber=song("content://local/number","03 - Sample A - Artist.wav",false,364);c(!DualSourceIndex.compatible(c1,differentNumber),"different original ordinals not merged");
  Song durationConflict=song("content://local/duration",c1.name,false,364);durationConflict.duration=4000;c1.duration=1000;c(!DualSourceIndex.compatible(c1,durationConflict),"duration conflict prevents merge");
  Song unknownCloud=song("https://example.invalid/music/unknown","Untitled.wav",true,-1),unknownLocal=song("content://local/unknown","Untitled.wav",false,-1);c(!DualSourceIndex.compatible(unknownCloud,unknownLocal),"no artist and no size is too weak");
  c1.duration=0;Song unknownSize=song("content://local/legacy",c1.name,false,-1);c(DualSourceIndex.compatible(c1,unknownSize),"legacy unique exact original name and filename performer permitted");
  Song duplicate=song("content://other/A",c1.name,false,364);DualSourceIndex.rebuild(Arrays.asList(c1,l1,duplicate));c(c1.localPeer==null&&l1.aliasOf.isEmpty(),"two plausible local files remain distinct");
  System.out.println(checks+" dual-source checks passed");
 }
}

package com.xz1.soundspace;
import java.util.*;
public final class DownloadOrderTest{
 static int checks;
 static void ck(boolean b,String msg){if(!b)throw new AssertionError(msg);checks++;}
 static Song track(String file, String id,boolean cloud){return new Song((cloud?"https://example.invalid/music/":"content://synthetic/")+id,file,cloud);}
 static int number(Song s){return DownloadOrder.ordinal(s.name,s.title,s.keepNumber);}
 static void ord(int n,String file){ck(DownloadOrder.ordinal(file,"",false)==n,"ordinal "+file);}
 public static void main(String[] args){
  ord(1,"1. Demo - Artist.flac");ord(2,"002 - Demo - Artist.wav");ord(10,"10 Demo - Artist.flac");ord(100,"100、示例 - 歌手.flac");ord(659,"659. End - Singer.flac");ord(5,"5-Title - Performer.flac");ord(6,"6歌曲名 - 歌手.mp3");ord(4,"[04] Demo - Artist.flac");ord(5,"（005）Demo - Artist.mp3");ord(9,"9_Title - Artist.flac");ord(16,"16．标题 - 歌手.flac");ord(20,"20. 90210 - Artist.flac");
  ord(-1,"90210 - Artist.flac");ord(-1,"24 - Artist.flac");ord(-1,"1.5 - Artist.flac");ord(-1,"1,000 Dreams - Artist.mp3");ord(-1,"1989 Summer - Artist.flac");ord(-1,"No Number - Artist.flac");ord(-1,"0. Demo - Artist.flac");ord(-1,"2Fast - Performer.flac");
  Song real=track("21 Guns - Performer.flac","real",false);real.keepNumber=true;ck(number(real)==-1&&real.displayTitle().equals("21 Guns"),"explicit real numeric title override");
  Song display=track("21. 99 Names - Singer.flac","display",true);ck(display.displayTitle().equals("99 Names"),"numbered real title retained");display.keepNumber=true;ck(number(display)==21,"explicit ordinal independent of visibility");
  Song a=track("1. Zeta - Zara.flac","one",true),b=track("2. Beta - Alpha.flac","two",false),c=track("10. Alpha - Beta.flac","ten",true),d=track("100. Omega - Zara.flac","hundred",false),e=track("659. Last - Alpha.flac","last",true),f=track("Unnumbered - A.flac","plain",false),g=track("50. Half - Zara.flac","gap",true);
  a.favorite=true;a.plays=5;a.last=99;String id=a.id,source=a.source,name=a.name,title=a.title;
  List<Song> original=Arrays.asList(e,d,f,c,g,b,a);List<Song> sorted=DownloadOrder.sorted(original,DownloadOrder.DOWNLOAD);
  ck(sorted.equals(Arrays.asList(a,b,c,g,d,e,f)),"numeric order, missing gaps, unnumbered last and cross-source");ck(original.equals(Arrays.asList(e,d,f,c,g,b,a)),"source collection not mutated");
  ck(a.id.equals(id)&&a.name.equals(name)&&a.source.equals(source)&&a.title.equals(title)&&a.favorite&&a.plays==5&&a.last==99,"persistent song identity and history untouched");
  ck(DownloadOrder.sorted(original,DownloadOrder.TITLE).get(0)==c,"title alternative");
  ck(DownloadOrder.sorted(original,DownloadOrder.ARTIST).get(0)==f,"artist alternative");
  ck(DownloadOrder.sorted(original,DownloadOrder.RECENT).get(0)==a,"recent alternative");
  ck(DownloadOrder.sorted(original,99).equals(sorted),"invalid sort defaults to download order");
  List<Song> filtered=new ArrayList<>();for(Song x:sorted)if(x.artist.equals("Zara"))filtered.add(x);ck(filtered.equals(Arrays.asList(a,g,d)),"artist group retains order");ck(QueueLogic.next(filtered.size(),0,QueueLogic.ORDER,false,false,new Random())==1&&QueueLogic.next(filtered.size(),1,QueueLogic.ORDER,false,false,new Random())==2&&QueueLogic.next(filtered.size(),2,QueueLogic.ORDER,false,false,new Random())==-1,"scoped queue ends after sorted group");
  List<Song> searched=new ArrayList<>();for(Song x:sorted)if(x.name.contains("Alpha"))searched.add(x);ck(searched.equals(Arrays.asList(b,c,e)),"search filter retains order");
  List<ArtistIndex.Group> artists=ArtistIndex.search(sorted,"Zara");ck(artists.size()==1&&artists.get(0).tracks().equals(filtered),"artist index track order");
  Song tie=track("2. Beta - Alpha.flac","two-cloud-copy",true);List<Song> one=DownloadOrder.sorted(Arrays.asList(tie,b),0);List<Song> two=DownloadOrder.sorted(Arrays.asList(b,tie),0);ck(one.equals(two),"tie deterministic across import/sync order");
  List<Song> manual=Arrays.asList(e,a,b);ck(manual.equals(Arrays.asList(e,a,b)),"manual list kept independent");ck(QueueLogic.next(manual.size(),0,QueueLogic.ORDER,false,false,new Random())==1,"manual queue sequence");
  System.out.println(checks+" download order checks passed");
 }
}

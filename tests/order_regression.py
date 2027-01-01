from pathlib import Path
root=Path(__file__).resolve().parents[1]
base=root/'app/src/main/java/com/xz1/soundspace'
s=(base/'MainActivity.java').read_text(encoding='utf-8')
q=(base/'PlayService.java').read_text(encoding='utf-8')
guards=[
 'getInt("sort",DownloadOrder.DOWNLOAD)' in s,
 'DownloadOrder.sorted(store.all(),sortMode())' in s,
 'filter==5?listSongs(playlists.find(group)):sorted()' in s,
 'play(scopedQueue,s)' in s,
 'songMenu(s,queue)' in s,
 'return new ArrayList<>(cacheAdapter.songs)' in s,
 'player.setSequential();play(queue,s)' in s,
 'void setSequential(){shuffle=false;repeatMode=QueueLogic.ORDER;persistMode();}' in q,
 'queue=store.logicalQueue(songs)' in q,
 'if(filter!=5){TextView sorter=' in s,
 'List<Song> listSongs(PlaylistBook.ListItem p)' in s
]
assert all(guards),[i for i,g in enumerate(guards) if not g]
print(len(guards),'library and queue source regression guards passed')

from pathlib import Path
root=Path(__file__).resolve().parents[1]/'app/src/main/java/com/xz1/soundspace'
m=(root/'MainActivity.java').read_text(encoding='utf-8')
p=(root/'AudioFormatProbe.java').read_text(encoding='utf-8')
s=(root/'PlayService.java').read_text(encoding='utf-8')
a=(root/'AudioSourceInfo.java').read_text(encoding='utf-8')
guard={
"single source row in existing credit area":'credit.addView(playFormat,-1,-2);info.addView(credit,weight())' in m and 'truncate(playFormat)' in m,
"async source I/O":'formatTask=formatWorker.submit' in m,
"token exact current playback":all(x in m for x in ('token!=formatToken','service.generation!=generation','service.sourceInfo!=source','!id.equals(service.current.id)','now!=dialog')),
"cancel old probe on clip/dismiss":'formatTask.cancel(true)' in m and 'now.setOnDismissListener(x->{cancelFormat()' in m,
"local source fingerprint":'f.lastModified()' in p and 'uri:"+generation' in p,
"bounded in-memory cache":'LruCache<>(64)' in m,
"source uses actual selected imported and cached files":'selected=AudioFormatProbe.Source.uri' in s and 'selected=AudioFormatProbe.Source.file(song.name,local)' in s,
"remote reuses download bytes only":'AudioSourceInfo.header(range.cache.get(0L))' in s and s.count('range=new RangeSource(')==1 and 'DavClient' not in p and 'HttpUrl' not in p and 'setDataSource(fd' in p,
"only local providers":'com.android.externalstorage.documents' in p and 'com.android.providers.downloads.documents' in p and '"content".equals(scheme)' in p,
"no decoded fake depth":'KEY_PCM_ENCODING' not in p and 'new AudioSourceInfo(c,rate,0,true)' in a,
"no bitrate estimate or quality conflation":'KEY_BIT_RATE' not in p and 'LDAC' not in a and 'bit-perfect' not in a,
"inferred suffix qualified":'codec+" · 文件后缀"' in a,
"native PCM backend reports validated WAV source":'AudioSourceInfo.wav(nativeOut.wav.rate,nativeOut.wav.bits)' in s,
"stop clears playback source":'current=null;sourceInfo=null' in s,
"landscape two-column visual only":'if(wide){LinearLayout columns=row()' in m and 'detail.addView(ctr' in m,
"small mode labels stay one line":'truncate(shuffleButton)' in m and 'truncate(loopButton)' in m,
}
assert all(guard.values()),[name for name,ok in guard.items() if not ok]
print(len(guard),'audio source metadata safety and UI guards passed')

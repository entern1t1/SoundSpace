from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/com/xz1/soundspace'
r=(p/'RangeSource.java').read_text(encoding='utf-8')
c=(p/'ListenCache.java').read_text(encoding='utf-8')
s=(p/'PlayService.java').read_text(encoding='utf-8')
guards=[
 'gate=lib.listen.gate;active(true)' in r,
 'try(PlaybackGate.Lease foreground=gate.open())' in r,
 'closed=true;active(false)' in r,
 'gate.awaitIdle' in c,
 'runFull(task,false)' in c,
 'if(background&&gate.busy())throw new Deferred()' in c,
 'if(activeRange!=null)activeRange.active(false)' in s,
 'if(activeRange!=null)activeRange.active(true);mp.start()' in s,
 'activeRange.close();activeRange=null' in s,
 'if(remoteAtStart)loadSidecars(lib,song,d,token)' in s,
 'try(PlaybackGate.Lease foregroundDownload=lib.listen.gate.open())' in s
]
assert all(guards),[i for i,g in enumerate(guards) if not g]
print(len(guards),'stream lifecycle/cache priority source guards passed')

from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/com/xz1/soundspace'
r=(p/'UsbDirectReader.java').read_text(encoding='utf-8')
o=(p/'UsbDirectOutput.java').read_text(encoding='utf-8')
s=(p/'PlayService.java').read_text(encoding='utf-8')
m=(p/'MainActivity.java').read_text(encoding='utf-8')
assert 'void setDb(int value){db=UsbPcmGain.clamp(value);}' in o
assert '()->active(token),()->db' in o
assert 'gain.apply(dst,want,gainDb.getAsInt())' in r
assert 'gain.apply(dst,total,gainDb.getAsInt())' in r
assert 'sample=Math.round(sample*gain)' not in r
assert 'if(direct!=null&&playing&&directVolumeActive())' in s
assert 'session.setPlaybackToRemote(usbVolumeProvider)' in s
assert 'session.setPlaybackToLocal(attrs())' in s
assert 'usbVolumeProvider==this&&direct!=null&&playing&&directVolumeActive()' in s
assert 'if(next==0&&!confirmed&&usbDb!=0)return' in s
assert 'if(next<0)getSharedPreferences' in s
assert 'if(usbDb==0)setUsbDb(UsbPcmGain.DEFAULT,false)' in s
assert 'now.setOnKeyListener' in m and 'dispatchKeyEvent' in m
assert 'super.dispatchKeyEvent(event)' in m
assert 'quickVolume.setVisibility(active?View.VISIBLE:View.GONE)' in m
print('PASS 15 USB volume lifecycle/source guards')

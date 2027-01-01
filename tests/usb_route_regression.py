from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/com/xz1/soundspace'
m=(p/'MainActivity.java').read_text(encoding='utf-8')
o=(p/'OutputMode.java').read_text(encoding='utf-8')
s=(p/'PlayService.java').read_text(encoding='utf-8')
a=(p/'PcmOutput.java').read_text(encoding='utf-8')
guards={
 'USB devices/headset/accessory': all(x in o for x in ('TYPE_USB_DEVICE','TYPE_USB_HEADSET','TYPE_USB_ACCESSORY')),
 'two system enumeration paths': 'GET_DEVICES_OUTPUTS' in o and 'GET_DEVICES_ALL' in o and 'd.isSink()' in o,
 'read-only host interface discovery': 'mgr.getDeviceList()' in o and 'getInterfaceClass()==UsbConstants.USB_CLASS_AUDIO' in o and not any(x in o for x in ('openDevice(', 'claimInterface(', 'requestPermission(')),
 'callback added and removed': 'onAudioDevicesAdded' in m and 'onAudioDevicesRemoved' in m and 'am.registerAudioDeviceCallback(cb,h)' in m and 'am.unregisterAudioDeviceCallback(cb)' in m,
 'dialog lifecycle cleanup': 'dlg.setOnDismissListener' in m and 'if(audioDialog!=null)audioDialog.dismiss();cloudShelf.cancel()' in m and 'unregisterReceiver(usbEvents)' in m,
 'explicit refresh with snapshot': 'action("刷新设备",refresh)' in m and 'OutputMode.snapshot(this,am,observedOutput())' in m,
 'ordinary system route explicit': 'changeOutput(OutputMode.SYSTEM,OutputMode.AUTO)' in m,
 'exclusive UI gating before change': 'exclusiveBlock(player!=null' in m and 'if(!reason.isEmpty()){message(reason);return;}' in m,
 'service no unsupported exclusive save': 'if(OutputMode.perfectDevice(audio)==null){outputRejected' in s and 'PcmOutput.probePerfect(this,lib,candidate,audio)' in s and 'else applyOutput(e,r)' in s,
 'sample format exact match': 'm.getEncoding()==f.getEncoding()&&m.getSampleRate()==f.getSampleRate()&&m.getChannelMask()==f.getChannelMask()' in o,
 'local PCM only preflight': 'try(Input src=source(c,lib,song))' in a and 'WavInfo.parse' in a and 'Usb34.deviceForFormat(am,wavFormat(w))' in a,
 'route loss pauses without silent output fallback': 'pause();error="指定输出设备已断开，已暂停"' in s and 'OutputMode.actualMatches(actual,activeRoute' in s,
 'public media expected route API guarded': 'Build.VERSION.SDK_INT<33' in o and 'getAudioDevicesForAttributes(mediaAttributes())' in o,
 'public API36 actual list and API28/24 fallback': 'Build.VERSION.SDK_INT>=36' in o and 'AudioRouting.class.getMethod("getRoutedDevices")' in o and 'player.getRoutedDevice()' in o,
 'actual queried only during playback': 'if(!playing||direct!=null)return OutputMode.notPlaying();' in s,
 'query empty and abnormal distinct': 'RouteEvidencePolicy.FAILED' in o and 'RouteEvidencePolicy.EMPTY' in o and 'errorType(e)' in o,
 'diagnostic reports all three evidence sources': all(x in m for x in ('shot.registered.lines()','shot.anticipated.lines()','shot.actual.lines()')),
 'no unsupported exclusive from raw/actual-only': 'perfectDevice(AudioManager a)' in o and 'for(AudioDeviceInfo d:publicCandidates(a))' in o,
 'ordinary explicit route starts muted and only verified unmute': 'activePreferred=currentDevice;muteExplicit();' in s and 'if(routeMuted){routeMuted=false;applyOutputVolume();publish();}' in s,
 'follow system bypasses mute and verification': 'if(activeRoute!=OutputMode.AUTO)' in s and 'else{routeMuted=false;applyOutputVolume();}' in s and 'if(activeRoute!=OutputMode.AUTO)main.postDelayed' in s,
}
assert all(guards.values()), [k for k,v in guards.items() if not v]
print(len(guards),'USB route evidence, lifecycle and safety source guards passed')

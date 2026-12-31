from pathlib import Path
p=Path(__file__).resolve().parents[1]/'app/src/main/java/com/xz1/soundspace'
m=(p/'MainActivity.java').read_text(encoding='utf-8')
o=(p/'OutputMode.java').read_text(encoding='utf-8')
s=(p/'PlayService.java').read_text(encoding='utf-8')
a=(p/'PcmOutput.java').read_text(encoding='utf-8')
guards={
 'USB devices/headset/accessory': all(x in o for x in ('TYPE_USB_DEVICE','TYPE_USB_HEADSET','TYPE_USB_ACCESSORY')),
 'outputs from Android audio system': 'GET_DEVICES_OUTPUTS' in o and 'd.isSink()' in o,
 'read-only host interface discovery': 'mgr.getDeviceList()' in o and 'getInterfaceClass()==UsbConstants.USB_CLASS_AUDIO' in o and not any(x in o for x in ('openDevice(', 'claimInterface(', 'requestPermission(')),
 'callback added and removed': 'onAudioDevicesAdded' in m and 'onAudioDevicesRemoved' in m and 'am.registerAudioDeviceCallback(cb,h)' in m and 'am.unregisterAudioDeviceCallback(cb)' in m,
 'dialog lifecycle cleanup': 'dlg.setOnDismissListener' in m and 'if(audioDialog!=null)audioDialog.dismiss();cloudShelf.cancel()' in m and 'unregisterReceiver(usbEvents)' in m,
 'explicit refresh with snapshot': 'action("刷新设备",refresh)' in m and 'OutputMode.snapshot(this,am)' in m,
 'ordinary system route explicit': 'changeOutput(OutputMode.SYSTEM,OutputMode.AUTO)' in m,
 'exclusive UI gating before change': 'UsbRoutePolicy.exclusiveBlock' in m and 'if(!reason.isEmpty()){message(reason);return;}' in m,
 'service no unsupported exclusive save': 'if(OutputMode.perfectDevice(audio)==null){outputRejected' in s and 'PcmOutput.probePerfect(this,lib,candidate,audio)' in s and 'else applyOutput(e,r)' in s,
 'sample format exact match': 'm.getEncoding()==f.getEncoding()&&m.getSampleRate()==f.getSampleRate()&&m.getChannelMask()==f.getChannelMask()' in o,
 'local PCM only preflight': 'try(Input src=source(c,lib,song))' in a and 'WavInfo.parse' in a and 'Usb34.deviceForFormat(am,wavFormat(w))' in a,
 'route loss pauses without silent output fallback': 'pause();error="指定输出设备已断开，已暂停"' in s and 'actual.getId()!=pcm.requested.getId()' in s,
}
assert all(guards.values()), [k for k,v in guards.items() if not v]
print(len(guards),'USB lifecycle and routing source guards passed')

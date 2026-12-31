"""Synthetic silent audio fixtures (no protected music or audio retrieval)."""
from pathlib import Path
import sys, wave, hashlib, struct
out=Path(sys.argv[1]);out.mkdir(parents=True,exist_ok=True)
# Valid integer PCM WAV, stereo 48 kHz 24-bit.
with wave.open(str(out/'SilentWav.wav'),'wb') as w:
 w.setnchannels(2);w.setsampwidth(3);w.setframerate(48000);w.writeframes(bytes(48000*12*2*3))
def crc(data,width,poly):
 v=0;mask=(1<<width)-1
 for b in data:
  v^=b<<(width-8)
  for _ in range(8):v=((v<<1)^poly if v&(1<<(width-1)) else v<<1)&mask
 return v
# Native FLAC with fixed blocking, constant zero samples in independent stereo subframes.
# STREAMINFO metadata, actual frame/header CRCs, and MD5 of lossless PCM.
block=4096;count=140;rate=44100;channels=2;bits=24;samples=block*count
frames=[]
for i in range(count):
 hdr=bytes([0xff,0xf8,0x79,0x1c])+chr(i).encode('utf-8')+struct.pack('>H',block-1)
 frame=hdr+bytes([crc(hdr,8,0x07)])+bytes((bits//8+1)*channels)
 frame+=struct.pack('>H',crc(frame,16,0x8005));frames.append(frame)
md5=hashlib.md5(bytes(samples*channels*(bits//8))).digest()
packed=(rate<<44)|((channels-1)<<41)|((bits-1)<<36)|samples
stream=struct.pack('>HH',block,block)+min(map(len,frames)).to_bytes(3,'big')+max(map(len,frames)).to_bytes(3,'big')+packed.to_bytes(8,'big')+md5
assert len(stream)==34
(out/'SilentFlac.flac').write_bytes(b'fLaC'+bytes([0x80,0,0,34])+stream+b''.join(frames))
# Valid MPEG-1 Layer III silent frames: no side-info spectral data, no bit reservoir.
# 128 kb/s, 44.1 kHz, mono; padding is computed from exact rational frame length.
mp3=bytearray()
for i in range(480):
 n=((i+1)*144000*128)//44100-(i*144000*128)//44100
 pad=n-417;mp3.extend(bytes([0xff,0xfb,0x90|(pad<<1),0xc4])+bytes(n-4))
(out/'SilentMp3.mp3').write_bytes(mp3)
print('Generated valid headers and synthetic silent FLAC/WAV/MP3 source fixtures.')

package com.xz1.soundspace;
final class UsbDirectNative {
 static{System.loadLibrary("usb1.0");System.loadLibrary("soundspace_usb");}
 interface Source{boolean active();int read(byte[] data,int length)throws java.io.IOException;void progress(long completedFrames);}
 static native String stream(int authorizedFd,int rate,int bits,Source source);
}

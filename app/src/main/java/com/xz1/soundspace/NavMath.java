package com.xz1.soundspace;
/** Shared geometry for exact input-to-position and visual interpolation. */
final class NavMath {
 static float clamp(float p){return Math.max(0,Math.min(2,p));}
 static float position(float x,float left,float cell){return clamp((x-left-cell/2)/Math.max(1,cell));}
 static int tap(float x,float left,float cell){return Math.max(0,Math.min(2,(int)((x-left)/Math.max(1,cell))));}
 static float weight(int n,float pos){return Math.max(0,1-Math.abs(n-pos));}
 static int tint(int a,int b,float t){int result=0;for(int s=0;s<=24;s+=8){int from=(a>>>s)&255,to=(b>>>s)&255;result|=Math.round(from+t*(to-from))<<s;}return result;}
}

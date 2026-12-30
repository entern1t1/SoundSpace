package com.xz1.soundspace;
/** Width/height policy in visible dp, independent of song or device model.
 * Text measurement on Android chooses a smaller size only for unusually long blocks. */
final class LyricViewportPolicy {
 static final class Size {final float primary,translation;final int horizontal,rowPad,lineGap,translationGap,edge;
  Size(float p,float t,int h,int r,int l,int g,int e){primary=p;translation=t;horizontal=h;rowPad=r;lineGap=l;translationGap=g;edge=e;}}
 static Size base(float width,float height,float fontScale){
  boolean narrow=width<=335,compact=width<=380,shortViewport=height<270;
  float scale=Math.max(.85f,Math.min(1.35f,fontScale));
  float primary=(narrow?20f:compact?22f:24f)*scale,translation=(narrow?12.5f:compact?14f:15f)*scale;
  if(shortViewport){primary=Math.min(primary,22f);translation=Math.min(translation,14f);}
  return new Size(Math.max(16f,primary),Math.max(11.5f,translation),narrow?16:compact?20:25,shortViewport?7:narrow?9:11,shortViewport?2:3,shortViewport?4:6,shortViewport?12:19);
 }
 static float smaller(float size,float minimum){return Math.max(minimum,size-1f);}
 static int targetTop(int viewport,int block,int safeEdge){if(block>viewport-2*safeEdge)return Math.min(safeEdge,Math.max(0,viewport/4));return Math.max(safeEdge,(viewport-block)/2);}
 static float edgeAlpha(int top,int bottom,int viewport,int fade,boolean active){if(active)return 1f;int margin=Math.min(top,viewport-bottom);return Math.max(0f,Math.min(1f,margin/(float)Math.max(1,fade)));}
 static int remainingHeight(int viewport,int edge,int rowPad){return Math.max(1,viewport-2*edge-2*rowPad);}
}

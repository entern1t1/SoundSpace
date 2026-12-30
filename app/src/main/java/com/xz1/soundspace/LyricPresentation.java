package com.xz1.soundspace;
/** Layout-only separation of the original and translated text; timestamps/word offsets stay untouched. */
final class LyricPresentation {
 static int primaryEnd(String text){if(text==null)return 0;int newline=text.indexOf('\n');return newline<0?text.length():newline;}
 static String primary(String text){if(text==null||text.isEmpty())return "";return text.substring(0,primaryEnd(text));}
 static String translation(String text,boolean show){if(!show||text==null)return "";int end=primaryEnd(text);return end<text.length()?text.substring(end+1).trim():"";}
 static int safeWordProgress(String text,int progress){return Math.max(0,Math.min(primaryEnd(text),progress));}
 static float lineAlpha(boolean timed,int active,int position){if(!timed)return .96f;if(active<0)return .55f;int distance=Math.abs(active-position);return distance==0?1f:distance==1?.64f:distance==2?.44f:.34f;}
}

package com.xz1.soundspace;
import java.util.*;
final class QueueLogic {
 static final int ORDER=0, ALL=1, ONE=2;
 static int next(int size,int current,int mode,boolean shuffle,boolean manual,Random random){
  if(size<1)return -1;if(!manual&&mode==ONE&&current>=0&&current<size)return current;
  if(shuffle&&size>1){int base=Math.max(0,current);return (base+1+random.nextInt(size-1))%size;}
  if(current<0)return 0;if(current+1<size)return current+1;
  return manual||mode==ALL?0:-1;
 }
 static int movedIndex(int active,int from,int to){if(active==from)return to;if(from<active&&to>=active)return active-1;if(from>active&&to<=active)return active+1;return active;}
 static int removedIndex(int active,int removed){if(removed==active)return -1;return removed<active?active-1:active;}
 static long deadline(long now,int minutes){return minutes<=0?0:now+minutes*60000L;}
 static boolean expired(long deadline,long now){return deadline>0&&now>=deadline;}
}

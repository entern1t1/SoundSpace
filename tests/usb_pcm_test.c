#include <assert.h>
#include <stdio.h>
#include "../app/src/main/cpp/usb_pcm.h"
int main(void){for(unsigned rate=44100;rate<=48000;rate+=3900)for(unsigned bus=1000;bus<=8000;bus*=8){ss_packet_clock c={0,rate,1,bus};unsigned long n=0;for(unsigned i=0;i<bus*60;i++){unsigned f=ss_next_frames(&c);assert(f<=ss_max_frames(rate,1,bus));n+=f;}assert(n==rate*60UL&&c.phase==0);}unsigned char b[14]={1,0};ss_put32(b+2,44100);ss_put32(b+6,48000);ss_put32(b+10,3900);assert(ss_range_has(b,sizeof b,44100)&&ss_range_has(b,sizeof b,48000));assert(!ss_range_has(b,sizeof b,46000)&&!ss_range_has(b,3,48000));puts("adaptive USB packet schedule and clock range tests passed");}

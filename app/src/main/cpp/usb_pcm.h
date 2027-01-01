#ifndef SOUNDSPACE_USB_PCM_H
#define SOUNDSPACE_USB_PCM_H
#include <stdint.h>
#include <stddef.h>
/* Integer-only packet scheduling preserves every PCM frame. For adaptive/synchronous
 * endpoints, device clock tracks host pacing; async/implicit-feedback endpoints are rejected. */
typedef struct { uint64_t phase; uint32_t rate,interval_ticks,bus_ticks; } ss_packet_clock;
static inline unsigned ss_next_frames(ss_packet_clock *c){c->phase+=(uint64_t)c->rate*c->interval_ticks;unsigned n=(unsigned)(c->phase/c->bus_ticks);c->phase%=c->bus_ticks;return n;}
static inline unsigned ss_max_frames(uint32_t rate,uint32_t interval,uint32_t ticks){return (unsigned)(((uint64_t)rate*interval+ticks-1)/ticks);}
static inline uint32_t ss_le32(const unsigned char *b){return (uint32_t)b[0]|(uint32_t)b[1]<<8|(uint32_t)b[2]<<16|(uint32_t)b[3]<<24;}
static inline uint16_t ss_le16(const unsigned char *b){return (uint16_t)(b[0]|(uint16_t)b[1]<<8);}
static inline void ss_put32(unsigned char*b,uint32_t n){for(int i=0;i<4;i++)b[i]=(unsigned char)(n>>(8*i));}
static inline int ss_range_has(const unsigned char*b,size_t len,uint32_t rate){if(len<2)return 0;unsigned n=ss_le16(b);if(n>256||len<2+12u*n)return 0;for(unsigned i=0;i<n;i++){const unsigned char*p=b+2+12*i;uint32_t lo=ss_le32(p),hi=ss_le32(p+4),step=ss_le32(p+8);if(rate>=lo&&rate<=hi&&(lo==hi||step==0||(rate-lo)%step==0))return 1;}return 0;}
#endif

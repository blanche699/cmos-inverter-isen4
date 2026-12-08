#include "stm32_lcd.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
sFONT Font12={7,12}, Font16={11,16};
uint32_t fb[272][480]; static sFONT*f; static uint32_t fg,bg; FILE*txt;
typedef struct{int x,y,h;uint32_t c;char s[40];int on;}T; static T tt[400]; static int nt=0;
static void evict(int x,int y,int w,int h){for(int i=0;i<nt;i++)if(tt[i].on&&tt[i].x>=x&&tt[i].x<x+w&&tt[i].y>=y&&tt[i].y<y+h)tt[i].on=0;}
static void px(int x,int y,uint32_t c){ if(x>=0&&x<480&&y>=0&&y<272) fb[y][x]=c; }
void UTIL_LCD_SetFont(sFONT*a){f=a;} void UTIL_LCD_SetTextColor(uint32_t c){fg=c;} void UTIL_LCD_SetBackColor(uint32_t c){bg=c;}
void UTIL_LCD_DisplayStringAt(uint32_t x,uint32_t y,uint8_t*s,int m){ int n=strlen((char*)s);
  for(int j=0;j<f->Height;j++)for(int i=0;i<n*f->Width;i++)px(x+i,y+j,bg);
  evict(x,y,1,1); {int k=0;while(k<nt&&tt[k].on)k++; if(k==nt){if(nt>=400)return;nt++;} T*t=&tt[k];t->x=x;t->y=y;t->h=f->Height;t->c=fg;strncpy(t->s,(char*)s,39);t->s[39]=0;t->on=1;} }
void UTIL_LCD_DrawLine(uint32_t x1,uint32_t y1,uint32_t x2,uint32_t y2,uint32_t c){int dx=abs((int)x2-(int)x1),dy=-abs((int)y2-(int)y1),sx=x1<x2?1:-1,sy=y1<y2?1:-1,e=dx+dy;int x=x1,y=y1;for(;;){px(x,y,c);if(x==(int)x2&&y==(int)y2)break;int e2=2*e;if(e2>=dy){e+=dy;x+=sx;}if(e2<=dx){e+=dx;y+=sy;}}}
void UTIL_LCD_DrawHLine(uint32_t x,uint32_t y,uint32_t l,uint32_t c){for(uint32_t i=0;i<l;i++)px(x+i,y,c);}
void UTIL_LCD_DrawVLine(uint32_t x,uint32_t y,uint32_t l,uint32_t c){for(uint32_t i=0;i<l;i++)px(x,y+i,c);}
void UTIL_LCD_DrawRect(uint32_t x,uint32_t y,uint32_t w,uint32_t h,uint32_t c){UTIL_LCD_DrawHLine(x,y,w,c);UTIL_LCD_DrawHLine(x,y+h-1,w,c);UTIL_LCD_DrawVLine(x,y,h,c);UTIL_LCD_DrawVLine(x+w-1,y,h,c);}
void UTIL_LCD_FillRect(uint32_t x,uint32_t y,uint32_t w,uint32_t h,uint32_t c){evict(x,y,w,h);for(uint32_t j=0;j<h;j++)UTIL_LCD_DrawHLine(x,y+j,w,c);}
void UTIL_LCD_FillCircle(uint32_t x,uint32_t y,uint32_t r,uint32_t c){for(int j=-(int)r;j<=(int)r;j++)for(int i=-(int)r;i<=(int)r;i++)if(i*i+j*j<=(int)(r*r))px(x+i,y+j,c);}
void UTIL_LCD_Clear(uint32_t c){UTIL_LCD_FillRect(0,0,480,272,c);}
void dump(const char*p){FILE*o=fopen(p,"wb");fprintf(o,"P6 480 272 255\n");for(int y=0;y<272;y++)for(int x=0;x<480;x++){uint32_t c=fb[y][x];fputc(c>>16&255,o);fputc(c>>8&255,o);fputc(c&255,o);}fclose(o); FILE*t=fopen("screen_text.txt","w"); for(int i=0;i<nt;i++)if(tt[i].on)fprintf(t,"%d|%d|%d|%08x|%s\n",tt[i].x,tt[i].y,tt[i].h,tt[i].c,tt[i].s); fclose(t);}

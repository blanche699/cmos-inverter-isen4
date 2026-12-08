/* Carte WB55 simulée sur PC (test) : même code cmos_app.c, sortie sur un pseudo-terminal */
#define _DEFAULT_SOURCE
#define _XOPEN_SOURCE 600
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <fcntl.h>
#include <unistd.h>
#include <termios.h>
#include "cmos_app.h"
static int fd;
uint32_t CMOS_HW_ReadVin_mV(void){return 1200;} uint32_t CMOS_HW_ReadVout_mV(void){return 2900;}
void CMOS_HW_SendBle(const char*s,uint16_t n){(void)s;(void)n;}
void CMOS_HW_SendSerial(const char*s,uint16_t n){ if(write(fd,s,n)<0||write(fd,"\n",1)<0){} }
void CMOS_HW_Leds(int a,int b){(void)a;(void)b;}
int main(void){ fd=posix_openpt(O_RDWR|O_NOCTTY); grantpt(fd); unlockpt(fd);
  struct termios t; tcgetattr(fd,&t); cfmakeraw(&t); tcsetattr(fd,TCSANOW,&t);
  printf("%s\n",ptsname(fd)); fflush(stdout); fcntl(fd,F_SETFL,O_NONBLOCK); CMOS_Init();
  for(;;){ uint8_t c; while(read(fd,&c,1)==1){ CMOS_OnUartByte(c); if(c=='\n'){fprintf(stderr,"cmd recue\n");} } CMOS_Tick(); usleep(100000);} }

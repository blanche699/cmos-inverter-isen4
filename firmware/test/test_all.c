#include <stdio.h>
#include <string.h>
#include <assert.h>
#include "cmos_model.h"
#include "cmos_app.h"
#include "cmos_display.h"
extern FILE*txt; void dump(const char*);
static char last_serial[64], last_ble[64]; static int ble_count=0, serial_count=0, pot=1200, vout_meas=2900, leds[2];
uint32_t CMOS_HW_ReadVin_mV(void){return pot;} uint32_t CMOS_HW_ReadVout_mV(void){return vout_meas;}
void CMOS_HW_SendBle(const char*s,uint16_t n){memcpy(last_ble,s,n);last_ble[n]=0;ble_count++;}
void CMOS_HW_SendSerial(const char*s,uint16_t n){memcpy(last_serial,s,n);last_serial[n]=0;serial_count++; CMOS_Display_OnLine(last_serial);}
void CMOS_HW_Leds(int a,int b){leds[0]=a;leds[1]=b;}
static void cmd(const char*c){CMOS_OnCommand((const uint8_t*)c,strlen(c));}
int main(void){
  cmos_state_t s; cmos_solve(&CMOS_DEFAULT_PARAMS,1.65,&s);
  printf("modele: Vout(1.65)=%.3f Id=%.1fuA VM=%.3f reg=%s/%s\n",s.vout,s.id*1e6,cmos_switching_point(&CMOS_DEFAULT_PARAMS),cmos_region_label(s.reg_n),cmos_region_label(s.reg_p));
  CMOS_Display_Init();
  CMOS_Init(); printf("init -> %s\n", last_serial); assert(!strcmp(last_serial,"INFO,SIM,SWEEP"));
  for(int i=0;i<35;i++){CMOS_Tick();}
  printf("apres 35 ticks: serial=%s ble=%s leds=%d,%d\n",last_serial,last_ble,leds[0],leds[1]);
  assert(!strcmp(last_serial,last_ble));
  for(int i=35;i<120;i++){CMOS_Tick();}
  dump("screen_balayage.ppm");   /* courbe jaune complète après un balayage */
  /* commande depuis le PC par l'UART, octet par octet */
  const char*pc="set,high\r\n"; for(const char*p=pc;*p;p++) CMOS_OnUartByte(*p);
  CMOS_Tick(); printf("PC set,high -> %s ; mesure suivante: ", last_serial); CMOS_Tick(); printf("%s\n", last_serial); assert(!strcmp(last_serial,"CMOS,3300,0"));
  /* commande depuis le telephone (BLE) */
  cmd("SET,V,1650"); CMOS_Tick(); CMOS_Tick(); printf("tel SET,V,1650 -> %s\n", last_serial);
  cmd("MODE,MES"); CMOS_Tick(); CMOS_Tick(); printf("MODE,MES (pot=1200, A1=2900) -> %s\n", last_serial); assert(!strcmp(last_serial,"CMOS,1200,2900"));
  cmd("BLA"); CMOS_Tick(); printf("commande inconnue -> ble=%s\n", last_ble);
  cmd("MODE,SIM"); CMOS_Tick(); cmd("SET,SWEEP"); for(int i=0;i<3;i++)CMOS_Tick();
  printf("BLE envoyes=%d serie=%d\n", ble_count, serial_count);
  CMOS_Display_ToggleTheory(); CMOS_Display_ToggleTheory(); CMOS_Display_Clear(); /* theorie off/on puis Effacer (bouton) */
  for(int i=0;i<62;i++) CMOS_Tick();
  cmd("SET,V,1450"); CMOS_Tick(); CMOS_Tick(); dump("screen.ppm");
  printf("OK\n"); return 0; }

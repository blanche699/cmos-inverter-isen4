/* Simulation hôte de stm32_lcd.h (tests uniquement) */
#include <stdint.h>
typedef struct { int Width, Height; } sFONT;
extern sFONT Font12, Font16;
#define LEFT_MODE 0
void UTIL_LCD_SetFont(sFONT*); void UTIL_LCD_SetTextColor(uint32_t); void UTIL_LCD_SetBackColor(uint32_t);
void UTIL_LCD_DisplayStringAt(uint32_t,uint32_t,uint8_t*,int);
void UTIL_LCD_DrawLine(uint32_t,uint32_t,uint32_t,uint32_t,uint32_t);
void UTIL_LCD_DrawHLine(uint32_t,uint32_t,uint32_t,uint32_t); void UTIL_LCD_DrawVLine(uint32_t,uint32_t,uint32_t,uint32_t);
void UTIL_LCD_DrawRect(uint32_t,uint32_t,uint32_t,uint32_t,uint32_t); void UTIL_LCD_FillRect(uint32_t,uint32_t,uint32_t,uint32_t,uint32_t);
void UTIL_LCD_FillCircle(uint32_t,uint32_t,uint32_t,uint32_t); void UTIL_LCD_Clear(uint32_t);

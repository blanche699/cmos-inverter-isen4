/**
 * cmos_main_h750.c – À appeler depuis main.c du projet STM32H750B-DK.
 * Point de départ conseillé : l'exemple ST « BSP » de STM32CubeH7
 *   Projects/STM32H750B-DK/Examples/BSP  (LCD, tactile et SDRAM déjà configurés).
 * USART1 : 115200 8N1 sur PB6 (D1, TX) / PB7 (D0, RX), interruption activée.
 *
 * Dans main.c :
 *   #include "cmos_main_h750.h"   ->  ou déclarer : void CMOS_H750_Start(void); void CMOS_H750_Loop(void);
 *   après les initialisations :  CMOS_H750_Start();
 *   dans while (1)            :  CMOS_H750_Loop();
 */
#include "main.h"
#include "stm32h750b_discovery_lcd.h"
#include "stm32h750b_discovery_ts.h"
#include "stm32_lcd.h"
#include "cmos_display.h"

extern UART_HandleTypeDef huart1;

#define RX_SIZE 256
static volatile uint16_t rx_head = 0, rx_tail = 0;
static uint8_t rx_ring[RX_SIZE], rx_byte;
static char line[40];
static uint8_t line_len = 0;
static int ts_ok = 0, was_touched = 0;

void CMOS_H750_Start(void)
{
    BSP_LCD_Init(0, LCD_ORIENTATION_LANDSCAPE);
    UTIL_LCD_SetFuncDriver(&LCD_Driver);
    UTIL_LCD_SetLayer(0);

    TS_Init_t ts = { .Width = 480, .Height = 272, .Orientation = TS_SWAP_NONE, .Accuracy = 5 };
    ts_ok = (BSP_TS_Init(0, &ts) == BSP_ERROR_NONE);

    CMOS_Display_Init();
    HAL_UART_Receive_IT(&huart1, &rx_byte, 1);
}

void CMOS_H750_Loop(void)
{
    /* 1. lignes reçues de la WB55 */
    while (rx_tail != rx_head) {
        char c = (char)rx_ring[rx_tail];
        rx_tail = (uint16_t)((rx_tail + 1) % RX_SIZE);
        if (c == '\r') continue;
        if (c == '\n') { line[line_len] = 0; if (line_len) CMOS_Display_OnLine(line); line_len = 0; }
        else if (line_len < sizeof line - 1) line[line_len++] = c;
    }
    /* 2. écran tactile : un appui = une action */
    if (ts_ok) {
        TS_State_t st;
        if (BSP_TS_GetState(0, &st) == BSP_ERROR_NONE) {
            if (st.TouchDetected && !was_touched) CMOS_Display_OnTouch((uint16_t)st.TouchX, (uint16_t)st.TouchY);
            was_touched = st.TouchDetected != 0;
        }
    }
    /* 3. surveillance de la liaison */
    CMOS_Display_Tick(HAL_GetTick());
    HAL_Delay(10);
}

void HAL_UART_RxCpltCallback(UART_HandleTypeDef *huart)
{
    if (huart == &huart1) {
        uint16_t next = (uint16_t)((rx_head + 1) % RX_SIZE);
        if (next != rx_tail) { rx_ring[rx_head] = rx_byte; rx_head = next; }
        HAL_UART_Receive_IT(&huart1, &rx_byte, 1);
    }
}

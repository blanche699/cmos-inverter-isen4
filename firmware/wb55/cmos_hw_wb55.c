/**
 * cmos_hw_wb55.c – Partie matérielle de la maquette sur NUCLEO-WB55RG (projet BLE_p2pServer modifié).
 *   ADC1 IN1 = PC0 = A0 : potentiomètre (Vin)      ADC1 IN2 = PC1 = A1 : sortie de l'inverseur (Vout, mode MES)
 *   USART1  (PB6/PB7)   : port COM du ST-LINK -> application PC, 115200 8N1
 *   SPI1 (PA5 SCK, PA7 MOSI, PA4 CS) + 2 broches DC/RESET : écran TFT ILI9341 320 x 240 (voir ecran/ili9341.h)
 *   LED bleue = entrée (Vin) haute, LED rouge = sortie (Vout) haute, LED verte = téléphone connecté (code ST)
 */
#include "main.h"
#include <string.h>
#include "app_common.h"
#include "hw_if.h"
#include "cmos_app.h"
#include "stm32wbxx_nucleo.h"
#include "ili9341.h"
#include "cmos_display.h"

extern UART_HandleTypeDef huart1;
extern uint8_t CMOS_BLE_IsSubscribed(void);
extern void    CMOS_BLE_Notify(const uint8_t *data, uint16_t len);

static ADC_HandleTypeDef hadc1;
static int adc_ok = 0;
static uint8_t rx_byte;
static int lcd_ok = 0;

static void adc_init(void)
{
    RCC_PeriphCLKInitTypeDef clk = {0};
    clk.PeriphClockSelection = RCC_PERIPHCLK_ADC;
    clk.AdcClockSelection = RCC_ADCCLKSOURCE_SYSCLK;
    if (HAL_RCCEx_PeriphCLKConfig(&clk) != HAL_OK) return;
    __HAL_RCC_ADC_CLK_ENABLE();
    __HAL_RCC_GPIOC_CLK_ENABLE();
    GPIO_InitTypeDef g = {0};
    g.Pin = GPIO_PIN_0 | GPIO_PIN_1;
    g.Mode = GPIO_MODE_ANALOG;
    g.Pull = GPIO_NOPULL;
    HAL_GPIO_Init(GPIOC, &g);

    hadc1.Instance = ADC1;
    hadc1.Init.ClockPrescaler = ADC_CLOCK_ASYNC_DIV4;
    hadc1.Init.Resolution = ADC_RESOLUTION_12B;
    hadc1.Init.DataAlign = ADC_DATAALIGN_RIGHT;
    hadc1.Init.ScanConvMode = ADC_SCAN_DISABLE;
    hadc1.Init.EOCSelection = ADC_EOC_SINGLE_CONV;
    hadc1.Init.LowPowerAutoWait = DISABLE;
    hadc1.Init.ContinuousConvMode = DISABLE;
    hadc1.Init.NbrOfConversion = 1;
    hadc1.Init.DiscontinuousConvMode = DISABLE;
    hadc1.Init.ExternalTrigConv = ADC_SOFTWARE_START;
    hadc1.Init.ExternalTrigConvEdge = ADC_EXTERNALTRIGCONVEDGE_NONE;
    hadc1.Init.DMAContinuousRequests = DISABLE;
    hadc1.Init.Overrun = ADC_OVR_DATA_OVERWRITTEN;
    hadc1.Init.OversamplingMode = DISABLE;
    if (HAL_ADC_Init(&hadc1) != HAL_OK) return;
    HAL_ADCEx_Calibration_Start(&hadc1, ADC_SINGLE_ENDED);
    adc_ok = 1;
}

static uint32_t read_adc_mV(uint32_t channel)
{
    if (!adc_ok) return 0;
    ADC_ChannelConfTypeDef c = {0};
    c.Channel = channel;
    c.Rank = ADC_REGULAR_RANK_1;
    c.SamplingTime = ADC_SAMPLETIME_47CYCLES_5;
    c.SingleDiff = ADC_SINGLE_ENDED;
    c.OffsetNumber = ADC_OFFSET_NONE;
    if (HAL_ADC_ConfigChannel(&hadc1, &c) != HAL_OK) return 0;
    HAL_ADC_Start(&hadc1);
    uint32_t raw = 0;
    if (HAL_ADC_PollForConversion(&hadc1, 5) == HAL_OK) raw = HAL_ADC_GetValue(&hadc1);
    HAL_ADC_Stop(&hadc1);
    return raw * 3300u / 4095u;
}

uint32_t CMOS_HW_ReadVin_mV(void)  { return read_adc_mV(ADC_CHANNEL_1); }
uint32_t CMOS_HW_ReadVout_mV(void) { return read_adc_mV(ADC_CHANNEL_2); }

void CMOS_HW_SendBle(const char *s, uint16_t n)
{
    if (CMOS_BLE_IsSubscribed()) CMOS_BLE_Notify((const uint8_t *)s, n);
}

void CMOS_HW_SendSerial(const char *s, uint16_t n)
{
    static uint8_t nl = '\n';
    HAL_UART_Transmit(&huart1, (uint8_t *)s, n, 10);   HAL_UART_Transmit(&huart1, &nl, 1, 2);   /* PC */
    if (lcd_ok) {                                                                              /* écran ILI9341 */
        char line[64];
        if (n >= sizeof line) n = sizeof line - 1;
        memcpy(line, s, n); line[n] = 0;
        CMOS_Display_OnLine(line);
    }
}

void CMOS_HW_Leds(int vin_high, int vout_high)
{
    if (vin_high)  BSP_LED_On(LED_BLUE); else BSP_LED_Off(LED_BLUE);
    if (vout_high) BSP_LED_On(LED_RED);  else BSP_LED_Off(LED_RED);
}

static void rx_cb(void)
{
    CMOS_OnUartByte(rx_byte);
    HW_UART_Receive_IT(hw_uart1, &rx_byte, 1, rx_cb);
}

/* À appeler une fois au démarrage (dans P2PS_APP_Init) */
void CMOS_HW_Init(void)
{
    MX_USART1_UART_Init();
    adc_init();
    if (ILI9341_Init() == 0) { CMOS_Display_Init(); lcd_ok = 1; }
    HW_UART_Receive_IT(hw_uart1, &rx_byte, 1, rx_cb);
}

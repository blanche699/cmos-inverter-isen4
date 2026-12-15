/* ili9341.c – voir ili9341.h. Fournit gfx_hw_fill() et gfx_hw_blit1() pour gfx.c. */
#include "main.h"
#include "ili9341.h"
#include "gfx.h"

static SPI_HandleTypeDef hspi;
static int ready = 0;

#define CS_LOW()   HAL_GPIO_WritePin(ILI9341_CS_PORT, ILI9341_CS_PIN, GPIO_PIN_RESET)
#define CS_HIGH()  HAL_GPIO_WritePin(ILI9341_CS_PORT, ILI9341_CS_PIN, GPIO_PIN_SET)
#define DC_CMD()   HAL_GPIO_WritePin(ILI9341_DC_PORT, ILI9341_DC_PIN, GPIO_PIN_RESET)
#define DC_DATA()  HAL_GPIO_WritePin(ILI9341_DC_PORT, ILI9341_DC_PIN, GPIO_PIN_SET)

static void spi_send(const uint8_t *p, uint16_t n) { HAL_SPI_Transmit(&hspi, (uint8_t *)p, n, 50); }

static void cmd(uint8_t c, const uint8_t *data, uint16_t n)
{
    CS_LOW();
    DC_CMD(); spi_send(&c, 1);
    if (n) { DC_DATA(); spi_send(data, n); }
    CS_HIGH();
}

static void gpio_out(GPIO_TypeDef *port, uint16_t pin)
{
    GPIO_InitTypeDef g = {0};
    g.Pin = pin; g.Mode = GPIO_MODE_OUTPUT_PP; g.Pull = GPIO_NOPULL; g.Speed = GPIO_SPEED_FREQ_HIGH;
    HAL_GPIO_Init(port, &g);
}

static int spi_init(void)
{
    __HAL_RCC_GPIOA_CLK_ENABLE();
    __HAL_RCC_GPIOC_CLK_ENABLE();
    __HAL_RCC_SPI1_CLK_ENABLE();

    GPIO_InitTypeDef g = {0};
    g.Pin = GPIO_PIN_5 | GPIO_PIN_6 | GPIO_PIN_7;      /* SCK, MISO, MOSI */
    g.Mode = GPIO_MODE_AF_PP; g.Pull = GPIO_NOPULL; g.Speed = GPIO_SPEED_FREQ_VERY_HIGH;
    g.Alternate = GPIO_AF5_SPI1;
    HAL_GPIO_Init(GPIOA, &g);
    gpio_out(ILI9341_CS_PORT, ILI9341_CS_PIN);  CS_HIGH();
    gpio_out(ILI9341_DC_PORT, ILI9341_DC_PIN);
    gpio_out(ILI9341_RST_PORT, ILI9341_RST_PIN);

    hspi.Instance = SPI1;
    hspi.Init.Mode = SPI_MODE_MASTER;
    hspi.Init.Direction = SPI_DIRECTION_2LINES;
    hspi.Init.DataSize = SPI_DATASIZE_8BIT;
    hspi.Init.CLKPolarity = SPI_POLARITY_LOW;
    hspi.Init.CLKPhase = SPI_PHASE_1EDGE;
    hspi.Init.NSS = SPI_NSS_SOFT;
    hspi.Init.BaudRatePrescaler = SPI_BAUDRATEPRESCALER_4;   /* 64 MHz / 4 = 16 MHz (32 MHz / 4 = 8 MHz) */
    hspi.Init.FirstBit = SPI_FIRSTBIT_MSB;
    hspi.Init.TIMode = SPI_TIMODE_DISABLE;
    hspi.Init.CRCCalculation = SPI_CRCCALCULATION_DISABLE;
    hspi.Init.CRCPolynomial = 7;
    hspi.Init.CRCLength = SPI_CRC_LENGTH_DATASIZE;
    hspi.Init.NSSPMode = SPI_NSS_PULSE_DISABLE;
    return HAL_SPI_Init(&hspi) == HAL_OK;
}

int ILI9341_Init(void)
{
    if (!spi_init()) return -1;
    HAL_GPIO_WritePin(ILI9341_RST_PORT, ILI9341_RST_PIN, GPIO_PIN_RESET); HAL_Delay(10);
    HAL_GPIO_WritePin(ILI9341_RST_PORT, ILI9341_RST_PIN, GPIO_PIN_SET);   HAL_Delay(120);

    static const uint8_t pwr1[] = {0x23}, pwr2[] = {0x10}, vcom1[] = {0x3E, 0x28}, vcom2[] = {0x86};
    static const uint8_t madctl[] = {ILI9341_MADCTL}, pixfmt[] = {0x55}, frmctr[] = {0x00, 0x18};
    static const uint8_t dfunc[] = {0x08, 0x82, 0x27}, gamma[] = {0x01};
    cmd(0x01, 0, 0); HAL_Delay(5);          /* reset logiciel */
    cmd(0xC0, pwr1, 1);                     /* alimentation */
    cmd(0xC1, pwr2, 1);
    cmd(0xC5, vcom1, 2);
    cmd(0xC7, vcom2, 1);
    cmd(0x36, madctl, 1);                   /* orientation paysage */
    cmd(0x3A, pixfmt, 1);                   /* 16 bits par pixel (RGB565) */
    cmd(0xB1, frmctr, 2);
    cmd(0xB6, dfunc, 3);
    cmd(0x26, gamma, 1);
    cmd(0x11, 0, 0); HAL_Delay(120);        /* sortie de veille */
    cmd(0x29, 0, 0);                        /* écran allumé */
    ready = 1;
    return 0;
}

static void window(int x, int y, int w, int h)
{
    uint8_t ca[4] = {(uint8_t)(x >> 8), (uint8_t)x, (uint8_t)((x + w - 1) >> 8), (uint8_t)(x + w - 1)};
    uint8_t pa[4] = {(uint8_t)(y >> 8), (uint8_t)y, (uint8_t)((y + h - 1) >> 8), (uint8_t)(y + h - 1)};
    cmd(0x2A, ca, 4);
    cmd(0x2B, pa, 4);
    CS_LOW(); DC_CMD(); { uint8_t c = 0x2C; spi_send(&c, 1); } DC_DATA();   /* écriture mémoire, CS reste bas */
}

void gfx_hw_fill(int x, int y, int w, int h, uint16_t c)
{
    if (!ready) return;
    static uint8_t buf[128];
    for (int i = 0; i < (int)sizeof buf; i += 2) { buf[i] = (uint8_t)(c >> 8); buf[i + 1] = (uint8_t)c; }
    window(x, y, w, h);
    uint32_t n = (uint32_t)w * (uint32_t)h * 2u;
    while (n) { uint16_t k = n > sizeof buf ? sizeof buf : (uint16_t)n; spi_send(buf, k); n -= k; }
    CS_HIGH();
}

void gfx_hw_blit1(int x, int y, int w, int h, const uint8_t *rows, int scale, uint16_t fg, uint16_t bg)
{
    if (!ready) return;
    uint8_t line[2 * 8 * 2];   /* une ligne de pixels (w <= 8, scale <= 2) */
    window(x, y, w * scale, h * scale);
    for (int j = 0; j < h; j++) {
        int k = 0;
        for (int i = 0; i < w; i++) {
            uint16_t c = (rows[j] & (0x80 >> i)) ? fg : bg;
            for (int s = 0; s < scale; s++) { line[k++] = (uint8_t)(c >> 8); line[k++] = (uint8_t)c; }
        }
        for (int s = 0; s < scale; s++) spi_send(line, (uint16_t)k);
    }
    CS_HIGH();
}

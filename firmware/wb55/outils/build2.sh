#!/bin/bash
# build.sh <projdir> <out-name>
set -e
R=/home/claude/cubewb; PJ=$1; OUT=$2
INC="-I$PJ/extra -I$PJ/Core/Inc -I$PJ/STM32_WPAN/App -I$R/Drivers/STM32WBxx_HAL_Driver/Inc -I$R/Drivers/STM32WBxx_HAL_Driver/Inc/Legacy -I$R/Utilities/lpm/tiny_lpm -I$R/Middlewares/ST/STM32_WPAN -I$R/Middlewares/ST/STM32_WPAN/interface/patterns/ble_thread -I$R/Middlewares/ST/STM32_WPAN/interface/patterns/ble_thread/tl -I$R/Middlewares/ST/STM32_WPAN/interface/patterns/ble_thread/shci -I$R/Middlewares/ST/STM32_WPAN/utilities -I$R/Middlewares/ST/STM32_WPAN/ble/core -I$R/Middlewares/ST/STM32_WPAN/ble/core/auto -I$R/Middlewares/ST/STM32_WPAN/ble/core/template -I$R/Middlewares/ST/STM32_WPAN/ble/svc/Inc -I$R/Middlewares/ST/STM32_WPAN/ble/svc/Src -I$R/Drivers/CMSIS/Device/ST/STM32WBxx/Include -I$R/Utilities/sequencer -I$R/Middlewares/ST/STM32_WPAN/ble -I$R/Drivers/CMSIS/Include -I$R/Drivers/BSP/P-NUCLEO-WB55.Nucleo"
CF="-mcpu=cortex-m4 -mthumb -mfpu=fpv4-sp-d16 -mfloat-abi=hard -Os -g -ffunction-sections -fdata-sections -Wall -DUSE_HAL_DRIVER -DSTM32WB55xx -DUSE_STM32WBXX_NUCLEO $INC"
O=$PJ/obj; rm -rf $O; mkdir -p $O
SRCS=$(sed "s#^PROJ#$PJ#" /home/claude/wb55_build/${SRCLIST:-sources.txt}; ls $PJ/STM32CubeIDE/Application/User/Core/*.c; ls $PJ/extra/*.c 2>/dev/null || true)
OBJS=""
for s in $SRCS; do o=$O/$(basename ${s%.c}).o; arm-none-eabi-gcc $CF -c $s -o $o 2>>$O/warn.txt; OBJS="$OBJS $o"; done
arm-none-eabi-gcc $CF -x assembler-with-cpp -c $PJ/STM32CubeIDE/Application/User/Startup/startup_stm32wb55rgvx.s -o $O/startup.o
arm-none-eabi-gcc -mcpu=cortex-m4 -mthumb -mfpu=fpv4-sp-d16 -mfloat-abi=hard -T$PJ/STM32CubeIDE/STM32WB55RGVX_FLASH.ld --specs=nano.specs -Wl,--gc-sections -Wl,-Map=$O/out.map $OBJS $O/startup.o -lm -o $OUT.elf
arm-none-eabi-objcopy -O binary $OUT.elf $OUT.bin; arm-none-eabi-objcopy -O ihex $OUT.elf $OUT.hex
arm-none-eabi-size $OUT.elf

# Flashe la NUCLEO-WB55RG avec CMOS_WB55.hex puis lit le port COM du ST-LINK (log dans flash_log.txt)
$dir = Split-Path -Parent $MyInvocation.MyCommand.Path
$log = Join-Path $dir 'flash_log.txt'
Set-Content -Path $log -Value "=== Flash CMOS WB55 $(Get-Date)"
function L($m) { Write-Host $m; Add-Content -Path $log -Value $m }

$cli = $null
foreach ($r in @('C:\ST', 'C:\Program Files\STMicroelectronics', 'C:\Program Files (x86)\STMicroelectronics', "$env:LOCALAPPDATA\Programs", 'C:\Program Files')) {
  if (Test-Path $r) {
    $c = Get-ChildItem $r -Recurse -Filter STM32_Programmer_CLI.exe -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($c) { $cli = $c.FullName; break }
  }
}
L "CLI: $cli"
if (-not $cli) { L 'ERREUR: STM32_Programmer_CLI.exe introuvable'; exit 1 }

$hex = Join-Path $dir 'CMOS_WB55.hex'
L "--- Programmation de $hex"
& $cli -c port=SWD mode=UR -w $hex -v -rst 2>&1 | ForEach-Object { L $_ }
Start-Sleep -Seconds 3

$port = $null
Get-CimInstance Win32_PnPEntity | Where-Object { $_.Name -match 'STLink.*\((COM\d+)\)' } | ForEach-Object { if ($_.Name -match '\((COM\d+)\)') { if (-not $port) { $port = $Matches[1] } } }
L "--- Port COM du ST-LINK : $port"
if ($port) {
  try {
    $sp = New-Object System.IO.Ports.SerialPort $port, 115200, 'None', 8, 'One'
    $sp.ReadTimeout = 500; $sp.NewLine = "`n"
    $sp.Open()
    $sw = [Diagnostics.Stopwatch]::StartNew()
    while ($sw.ElapsedMilliseconds -lt 4000) { try { L ('RX: ' + $sp.ReadLine().Trim()) } catch {} }
    L '--- Envoi de la commande SET,HIGH'
    $sp.Write("SET,HIGH`n")
    $sw.Restart()
    while ($sw.ElapsedMilliseconds -lt 1500) { try { L ('RX: ' + $sp.ReadLine().Trim()) } catch {} }
    $sp.Write("SET,SWEEP`n")
    $sp.Close()
  } catch { L "ERREUR port COM : $_" }
}
L '=== FIN'

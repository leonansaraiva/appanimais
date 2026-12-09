$adb = "C:\Users\leona\Downloads\platform-tools\adb.exe"
$serial = "0123456789ABCDEF"

Write-Host "1. Zerando animacoes e efeitos pesados de GPU..." -ForegroundColor Cyan
& $adb -s $serial shell settings put global window_animation_scale 0
& $adb -s $serial shell settings put global transition_animation_scale 0
& $adb -s $serial shell settings put global animator_duration_scale 0
& $adb -s $serial shell settings put global disable_window_blurs 1

Write-Host "2. Limitando processos em segundo plano e sincronizacao..." -ForegroundColor Cyan
& $adb -s $serial shell settings put global background_process_limit 2
& $adb -s $serial shell settings put global auto_sync 0

Write-Host "3. Desativando servicos pesados da MediaTek e Google Go..." -ForegroundColor Cyan
$alvos = @(
    "com.mediatek.mtklogger",
    "com.mediatek.duraspeed",
    "com.google.android.apps.speechservices",
    "com.google.android.apps.mapslite",
    "com.google.android.apps.navlite",
    "com.google.android.gm.lite",
    "com.google.android.marvin.talkback",
    "com.google.android.printservice.recommendation",
    "com.android.bips",
    "com.android.quicksearchbox",
    "com.android.traceur",
    "com.android.bookmarkprovider",
    "com.android.providers.partnerbookmarks",
    "com.android.wallpaperbackup",
    "com.android.calllogbackup",
    "com.android.sharedstoragebackup",
    "com.google.android.backuptransport"
)

foreach ($p in $alvos) {
    & $adb -s $serial shell pm disable-user --user 0 $p
}

Write-Host "4. Reiniciando o tablet para limpar a memoria..." -ForegroundColor Green
& $adb -s $serial reboot
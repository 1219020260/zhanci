# build.ps1 - manual Android APK build (no Gradle)
$ErrorActionPreference = 'Continue'
if ($PSScriptRoot) { $ROOT = $PSScriptRoot } else { $ROOT = (Get-Location).Path }
$TOOLCHAIN = Join-Path $ROOT '.toolchain'
$SDK = Join-Path $TOOLCHAIN 'sdk'
$JDK = (Get-ChildItem -Path $TOOLCHAIN -Directory -Filter 'jdk-17*' | Select-Object -First 1).FullName
$BT = Join-Path $SDK 'build-tools\35.0.0'
$PLATFORM = Join-Path $SDK 'platforms\android-35\android.jar'
$PY = $env:PYTHON
if (-not $PY) { $PY = 'python' }
$APP = Join-Path $ROOT 'app'
$BUILD = Join-Path $ROOT 'build'
$DIST = Join-Path $ROOT 'dist'
$NL = [Environment]::NewLine

Write-Host "JDK: $JDK"
Write-Host "SDK: $SDK"

$finalDeck = Join-Path $ROOT 'content\final\deck.json'
if (Test-Path $finalDeck) {
    Copy-Item $finalDeck (Join-Path $APP 'src\main\assets\deck.json') -Force
    Write-Host 'deck.json: using content/final/deck.json'
} else {
    Write-Host 'deck.json: using sample assets/deck.json'
}
$examDeck = Join-Path $ROOT 'content\exam\kaoyan2.json'
if (Test-Path $examDeck) {
    Copy-Item $examDeck (Join-Path $APP 'src\main\assets\exam2.json') -Force
    Write-Host 'exam2.json: using content/exam/kaoyan2.json'
}
$examSentences = Join-Path $ROOT 'content\exam\exam_sentences.json'
if (Test-Path $examSentences) {
    Copy-Item $examSentences (Join-Path $APP 'src\main\assets\exam_sentences.json') -Force
    Write-Host 'exam_sentences.json: using content/exam/exam_sentences.json'
}
$translationDeck = Join-Path $ROOT 'content\translation\items.json'
if (Test-Path $translationDeck) {
    Copy-Item $translationDeck (Join-Path $APP 'src\main\assets\translation.json') -Force
    Write-Host 'translation.json: using content/translation/items.json'
}
$workbookDeck = Join-Path $ROOT 'content\workbook\deck.json'
if (Test-Path $workbookDeck) {
    Copy-Item $workbookDeck (Join-Path $APP 'src\main\assets\workbook.json') -Force
    Write-Host 'workbook.json: using content/workbook/deck.json'
}

if (Test-Path $BUILD) { Remove-Item $BUILD -Recurse -Force }
New-Item -ItemType Directory -Force -Path $BUILD, (Join-Path $BUILD 'gen'), (Join-Path $BUILD 'classes'), (Join-Path $BUILD 'dex'), $DIST | Out-Null

$aapt2 = Join-Path $BT 'aapt2.exe'
$resDir = Join-Path $APP 'src\main\res'
$resZip = Join-Path $BUILD 'res.zip'
$unsigned = Join-Path $BUILD 'app-unsigned.apk'
$manifest = Join-Path $APP 'src\main\AndroidManifest.xml'
$gen = Join-Path $BUILD 'gen'
$assets = Join-Path $APP 'src\main\assets'

Write-Host '== aapt2 compile =='
& $aapt2 compile --dir $resDir -o $resZip
if ($LASTEXITCODE -ne 0) { throw 'aapt2 compile failed' }

Write-Host '== aapt2 link =='
$linkArgs = @('link', '-o', $unsigned, '-I', $PLATFORM, '--manifest', $manifest, '--java', $gen,
    '--min-sdk-version', '23', '--target-sdk-version', '35', '--version-code', '14',
    '--version-name', '1.9.3-hyperos', '-A', $assets, '--auto-add-overlay', $resZip)
& $aapt2 @linkArgs
if ($LASTEXITCODE -ne 0) { throw 'aapt2 link failed' }

Write-Host '== javac =='
$sources = @()
$sources += Get-ChildItem (Join-Path $APP 'src\main\java') -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$sources += Get-ChildItem $gen -Recurse -Filter *.java | ForEach-Object { $_.FullName }
Set-Content -Path (Join-Path $BUILD 'sources.txt') -Value ([string]::Join($NL, $sources)) -Encoding Ascii
$classesDir = Join-Path $BUILD 'classes'
& (Join-Path $JDK 'bin\javac.exe') -encoding UTF-8 -source 8 -target 8 -bootclasspath $PLATFORM -d $classesDir ("@" + (Join-Path $BUILD 'sources.txt')) 2>&1 | Tee-Object -FilePath (Join-Path $BUILD 'javac.log')
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }

Write-Host '== d8 =='
$classFiles = Get-ChildItem $classesDir -Recurse -Filter *.class | ForEach-Object { $_.FullName }
Set-Content -Path (Join-Path $BUILD 'classes.txt') -Value ([string]::Join($NL, $classFiles)) -Encoding Ascii
$dexDir = Join-Path $BUILD 'dex'
$d8Args = @('--release', '--min-api', '23', '--lib', $PLATFORM, '--output', $dexDir, ('@' + (Join-Path $BUILD 'classes.txt')))
& (Join-Path $BT 'd8.bat') @d8Args 2>&1 | Tee-Object -FilePath (Join-Path $BUILD 'd8.log')
if ($LASTEXITCODE -ne 0) { throw 'd8 failed' }

Write-Host '== package dex =='
& $PY (Join-Path $ROOT 'tools\add_dex.py') $unsigned (Join-Path $dexDir 'classes.dex') (Join-Path $BUILD 'app-unaligned.apk')
if ($LASTEXITCODE -ne 0) { throw 'add dex failed' }

Write-Host '== zipalign =='
& (Join-Path $BT 'zipalign.exe') -p -f 4 (Join-Path $BUILD 'app-unaligned.apk') (Join-Path $BUILD 'app-aligned.apk')
if ($LASTEXITCODE -ne 0) { throw 'zipalign failed' }

# Signing key is not committed; kept in .toolchain/keystore/zhanci.jks (ignored).
$ksPass = $env:ZHANCI_KS_PASS
if (-not $ksPass) { throw 'Set env:ZHANCI_KS_PASS before building (keystore password)' }
$keystoreDir = Join-Path $TOOLCHAIN 'keystore'
New-Item -ItemType Directory -Force -Path $keystoreDir | Out-Null
$ks = Join-Path $keystoreDir 'zhanci.jks'
if (-not (Test-Path $ks)) {
    if ($env:ZHANCI_ALLOW_NEW_KEY -ne '1') {
        throw "Signing key not found: $ks. Refusing to create a new key because it would break over-the-air updates. Set ZHANCI_ALLOW_NEW_KEY=1 to generate a new key intentionally."
    }
    Write-Host '== generate signing key (new key: existing installs cannot be upgraded) =='
    & (Join-Path $JDK 'bin\keytool.exe') -genkeypair -keystore $ks -storepass $ksPass -keypass $ksPass -alias 'zhanci' -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=ZhanCi, OU=Study, O=ZhanCi, L=Beijing, ST=Beijing, C=CN' 2>&1
    if ($LASTEXITCODE -ne 0) { throw 'keytool failed' }
}

$outApk = Join-Path $DIST 'ciya-1.9.3-hyperos.apk'
Write-Host '== apksigner =='
& (Join-Path $BT 'apksigner.bat') sign --ks $ks --ks-key-alias 'zhanci' --ks-pass "pass:$ksPass" --key-pass "pass:$ksPass" --out $outApk (Join-Path $BUILD 'app-aligned.apk')
if ($LASTEXITCODE -ne 0) { throw 'apksigner failed' }

Write-Host '== verify =='
& (Join-Path $BT 'apksigner.bat') verify --verbose $outApk
if ($LASTEXITCODE -ne 0) { throw 'apksigner verify failed' }
& $aapt2 dump badging $outApk | Select-Object -First 8

Write-Host ''
Write-Host "APK: $outApk"
Write-Host "SIZE: $((Get-Item $outApk).Length) bytes"
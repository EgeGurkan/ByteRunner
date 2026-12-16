param(
    [string]$SdkRoot = "$env:LOCALAPPDATA\Android\Sdk",
    [string]$KeystorePath = ".\release.jks",
    [string]$KeyAlias = "runner",
    [string]$StorePass = "runner123"
)

$ErrorActionPreference = 'Stop'
$proj = $PSScriptRoot
$build = Join-Path $proj "build"
$outDir = Join-Path $proj "releases"
$outApk = Join-Path $outDir "ByteRunner.apk"

$aapt2 = (Get-ChildItem "$SdkRoot\build-tools" -Recurse -Filter "aapt2.exe" | Sort-Object FullName -Descending | Select-Object -First 1).FullName
if (-not $aapt2) { throw "aapt2.exe not found under $SdkRoot\build-tools" }
$btDir = Split-Path $aapt2 -Parent
$d8Jar = Join-Path $btDir "lib\d8.jar"
$apksignerJar = Join-Path $btDir "lib\apksigner.jar"
$zipalign = Join-Path $btDir "zipalign.exe"
$androidJar = (Get-ChildItem "$SdkRoot\platforms" -Recurse -Filter "android.jar" | Sort-Object FullName -Descending | Select-Object -First 1).FullName
if (-not $androidJar) { throw "android.jar not found under $SdkRoot\platforms" }

if (Test-Path $build) { Remove-Item -Recurse -Force $build }
New-Item -ItemType Directory -Force -Path "$build\gen", "$build\classes", "$build\dex", $outDir | Out-Null

& $aapt2 compile --dir "$proj\res" -o "$build\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

& $aapt2 link -I $androidJar --manifest "$proj\AndroidManifest.xml" --java "$build\gen" -o "$build\unaligned.apk" "$build\res.zip"
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

$javaFiles = @(Get-ChildItem "$proj\src", "$build\gen" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName)
& javac --release 11 -encoding UTF-8 -classpath $androidJar -d "$build\classes" $javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

$classFiles = @(Get-ChildItem "$build\classes" -Recurse -Filter "*.class" | Select-Object -ExpandProperty FullName)
& java -cp $d8Jar com.android.tools.r8.D8 --min-api 26 --release --lib $androidJar --output "$build\dex" $classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open("$build\unaligned.apk", 'Update')
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, "$build\dex\classes.dex", "classes.dex", [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
$zip.Dispose()

& $zipalign -f -p 4 "$build\unaligned.apk" "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

if (-not (Test-Path $KeystorePath)) {
    throw "Keystore not found at $KeystorePath"
}

& java -jar $apksignerJar sign --ks $KeystorePath --ks-key-alias $KeyAlias --ks-pass "pass:$StorePass" --key-pass "pass:$StorePass" --out $outApk "$build\aligned.apk"
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }

& java -jar $apksignerJar verify --verbose $outApk
Write-Output "Built: $outApk"

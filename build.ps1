param(
    [switch]$Package,
    [string]$SigningCertificateThumbprint,
    [string]$TimestampServer = "http://timestamp.digicert.com"
)

$ErrorActionPreference = "Stop"
$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$OutDir = Join-Path $ProjectDir "build"
$ClassesDir = Join-Path $OutDir "classes"
$AppDir = Join-Path $OutDir "app"
$GeneratedAssetsDir = Join-Path $OutDir "generated-assets"
$DistDir = Join-Path $ProjectDir "dist"
$AssetsDir = Join-Path $ProjectDir "assets"
$LogoPng = Join-Path $AssetsDir "lumacode-logo.png"
$LogoIco = Join-Path $AssetsDir "lumacode-logo.ico"

if (-not (Test-Path -LiteralPath $LogoPng)) { throw "Logo image was not found: $LogoPng" }
if ($Package -and -not (Test-Path -LiteralPath $LogoIco)) { throw "Windows icon was not found: $LogoIco" }

function Reset-BuildDirectory([string]$Path) {
    $ResolvedOut = [IO.Path]::GetFullPath($OutDir).TrimEnd([IO.Path]::DirectorySeparatorChar) + [IO.Path]::DirectorySeparatorChar
    $ResolvedTarget = [IO.Path]::GetFullPath($Path)
    if (-not $ResolvedTarget.StartsWith($ResolvedOut, [StringComparison]::OrdinalIgnoreCase)) {
        throw "Refusing to reset a directory outside build: $ResolvedTarget"
    }
    if (Test-Path -LiteralPath $ResolvedTarget) { Remove-Item -LiteralPath $ResolvedTarget -Recurse -Force }
    New-Item -ItemType Directory -Force -Path $ResolvedTarget | Out-Null
}

function Resolve-CodeSigningCertificate([string]$Thumbprint) {
    $NormalizedThumbprint = ($Thumbprint -replace '\s', '').ToUpperInvariant()
    $Certificate = Get-ChildItem -Path Cert:\CurrentUser\My -CodeSigningCert |
        Where-Object { $_.Thumbprint -eq $NormalizedThumbprint } |
        Select-Object -First 1
    if (-not $Certificate) {
        throw "コード署名証明書が見つかりません: $NormalizedThumbprint"
    }
    if (-not $Certificate.HasPrivateKey) {
        throw "コード署名証明書に秘密鍵がありません: $NormalizedThumbprint"
    }
    if ($Certificate.NotBefore -gt (Get-Date) -or $Certificate.NotAfter -lt (Get-Date)) {
        throw "コード署名証明書が有効期間外です: $NormalizedThumbprint"
    }
    if ($Certificate.PublicKey.Oid.Value -ne "1.2.840.113549.1.1.1") {
        throw "Smart App ControlにはRSAコード署名証明書が必要です。"
    }
    return $Certificate
}

function Sign-LumaCodeBinary([string]$Path, $Certificate) {
    $Signature = Set-AuthenticodeSignature -LiteralPath $Path -Certificate $Certificate `
        -HashAlgorithm SHA256 -TimestampServer $TimestampServer
    if ($Signature.Status -ne [System.Management.Automation.SignatureStatus]::Valid) {
        throw "署名の検証に失敗しました: $Path ($($Signature.Status): $($Signature.StatusMessage))"
    }
    Write-Host "Signed: $Path"
}

function New-LumaCodeShortcut([string]$LauncherPath) {
    $ShortcutPath = Join-Path $ProjectDir "LumaCode.lnk"
    $Shell = New-Object -ComObject WScript.Shell
    $Shortcut = $null
    try {
        $Shortcut = $Shell.CreateShortcut($ShortcutPath)
        $Shortcut.TargetPath = $LauncherPath
        $Shortcut.WorkingDirectory = Split-Path -Parent $LauncherPath
        $Shortcut.IconLocation = "$LauncherPath,0"
        $Shortcut.Description = "LumaCodeを起動"
        $Shortcut.Save()
    } finally {
        if ($Shortcut) { [void][Runtime.InteropServices.Marshal]::ReleaseComObject($Shortcut) }
        [void][Runtime.InteropServices.Marshal]::ReleaseComObject($Shell)
    }
    Write-Host "Shortcut: $ShortcutPath"
}

if ($SigningCertificateThumbprint -and -not $Package) {
    throw "コード署名は -Package と同時に指定してください。"
}

$SigningCertificate = $null
if ($SigningCertificateThumbprint) {
    $SigningCertificate = Resolve-CodeSigningCertificate $SigningCertificateThumbprint
}

Reset-BuildDirectory $ClassesDir
Reset-BuildDirectory $AppDir
Reset-BuildDirectory $GeneratedAssetsDir

# The original artwork is packaging quality (1254 px). The UI only needs 64 px;
# embedding a generated thumbnail avoids decoding several megabytes at startup.
Add-Type -AssemblyName System.Drawing
$GeneratedLogo = Join-Path $GeneratedAssetsDir "lumacode-logo.png"
$SourceImage = [Drawing.Image]::FromFile($LogoPng)
$UiImage = New-Object Drawing.Bitmap 64, 64, ([Drawing.Imaging.PixelFormat]::Format32bppArgb)
$Canvas = [Drawing.Graphics]::FromImage($UiImage)
try {
    $Canvas.CompositingMode = [Drawing.Drawing2D.CompositingMode]::SourceCopy
    $Canvas.CompositingQuality = [Drawing.Drawing2D.CompositingQuality]::HighQuality
    $Canvas.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $Canvas.DrawImage($SourceImage, 0, 0, 64, 64)
    $UiImage.Save($GeneratedLogo, [Drawing.Imaging.ImageFormat]::Png)
} finally {
    $Canvas.Dispose()
    $UiImage.Dispose()
    $SourceImage.Dispose()
}

$Sources = Get-ChildItem -Path (Join-Path $ProjectDir "src") -Recurse -Filter "*.java" | ForEach-Object FullName
& javac --release 21 -encoding UTF-8 -Xlint:all -d $ClassesDir $Sources
if ($LASTEXITCODE -ne 0) { throw "Java compilation failed." }

$JarPath = Join-Path $AppDir "lumacode.jar"
& jar --create --file $JarPath --main-class io.lumacode.LumaCode -C $ClassesDir . -C $GeneratedAssetsDir "lumacode-logo.png"
if ($LASTEXITCODE -ne 0) { throw "JAR creation failed." }

$CscCandidates = @(
    "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe",
    "C:\Windows\Microsoft.NET\Framework\v4.0.30319\csc.exe"
)
$Csc = $CscCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
if (-not $Csc) { throw "Windows native dialog compiler (csc.exe) was not found." }
$NativePicker = Join-Path $AppDir "NativeFilePicker.exe"
& $Csc /nologo /target:winexe /optimize+ /reference:System.Windows.Forms.dll /reference:System.Drawing.dll "/out:$NativePicker" (Join-Path $ProjectDir "native\NativeFilePicker.cs")
if ($LASTEXITCODE -ne 0) { throw "Native Windows file picker compilation failed." }
if ($SigningCertificate) { Sign-LumaCodeBinary $NativePicker $SigningCertificate }
Write-Host "Built: $JarPath"

if ($Package) {
    New-Item -ItemType Directory -Force -Path $DistDir | Out-Null
    $Existing = Join-Path $DistDir "LumaCode"
    if (Test-Path -LiteralPath $Existing) {
        $ResolvedDist = (Resolve-Path -LiteralPath $DistDir).Path
        $ResolvedExisting = (Resolve-Path -LiteralPath $Existing).Path
        if (-not $ResolvedExisting.StartsWith($ResolvedDist, [System.StringComparison]::OrdinalIgnoreCase)) {
            throw "Refusing to replace a package outside dist."
        }
        Remove-Item -LiteralPath $ResolvedExisting -Recurse -Force
    }
    & jpackage --type app-image --name LumaCode --app-version 1.0.0 --vendor "LumaCode" --description "超絶軽量・爆速起動のコードエディタ" --input $AppDir --main-jar "lumacode.jar" --main-class io.lumacode.LumaCode --icon $LogoIco --dest $DistDir --add-modules "java.base,java.desktop" --java-options "-Xms16m" --java-options "-Xmx256m" --java-options "-XX:+UseSerialGC" --java-options "-XX:TieredStopAtLevel=1" --java-options "-XX:-UsePerfData" --java-options "-Dfile.encoding=UTF-8"
    if ($LASTEXITCODE -ne 0) { throw "Windows packaging failed." }
    $Launcher = Join-Path $DistDir "LumaCode\LumaCode.exe"
    if ($SigningCertificate) {
        Sign-LumaCodeBinary $Launcher $SigningCertificate
    } else {
        Write-Warning "コード署名証明書が指定されていません。Smart App Controlによりブロックされる可能性があります。"
    }
    New-LumaCodeShortcut $Launcher
    Write-Host "Packaged: $Launcher"
}

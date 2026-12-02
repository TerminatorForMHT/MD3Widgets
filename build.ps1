$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

$javaHome = Join-Path $projectRoot ".tooling\jdk-extract\jdk-17.0.21.1+2"
if (-not (Test-Path (Join-Path $javaHome "bin\java.exe"))) {
    $javaHome = "C:\Users\wangc\Documents\Code\MaterialMarkDown\.tooling\jdk-extract\jdk-17.0.21.1+2"
}
if (-not (Test-Path (Join-Path $javaHome "bin\java.exe"))) {
    throw "未找到 JDK：$javaHome"
}

$sdk = Join-Path $projectRoot ".tooling\android-sdk"
if (-not (Test-Path $sdk)) {
    $sdk = "C:\Users\wangc\Documents\Code\MaterialMarkDown\.tooling\android-sdk"
}
if (-not (Test-Path $sdk)) {
    throw "未找到 Android SDK：$sdk"
}

$env:JAVA_HOME = $javaHome
$env:ANDROID_HOME = $sdk
$env:ANDROID_SDK_ROOT = $sdk
$env:PATH = "$javaHome\bin;$sdk\platform-tools;$env:PATH"

$ErrorActionPreference = "Continue"
& (Join-Path $projectRoot "gradlew.bat") @args
exit $LASTEXITCODE

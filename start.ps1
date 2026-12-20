$ErrorActionPreference = "Stop"
chcp 65001 | Out-Null
Set-Location -Path $PSScriptRoot

$javaExe = $null
$preferred = "D:\tools\JAVA\JDK17\bin\java.exe"
if (Test-Path $preferred) {
    $javaExe = $preferred
    Write-Host "使用指定 JDK: $javaExe"
} else {
    $javaExe = "java"
    Write-Host "未找到 D:\tools\JAVA\JDK17\bin\java.exe，改用 PATH 中的 java"
    & java -version
}

$jarFile = $null
if (Test-Path ".\release\chengxu-erp.jar") {
    $jarFile = ".\release\chengxu-erp.jar"
} elseif (Test-Path ".\target\chengxu-erp.jar") {
    $jarFile = ".\target\chengxu-erp.jar"
} else {
    Write-Host "未找到可运行的 jar，请先执行 mvn -DskipTests package，或确认 release\chengxu-erp.jar 存在。"
    exit 1
}

Write-Host "正在启动 澄序进销存 ..."
Write-Host "http://127.0.0.1:8082"
& $javaExe "-Dfile.encoding=UTF-8" -jar $jarFile

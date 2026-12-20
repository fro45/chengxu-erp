@echo off
chcp 65001 >nul
cd /d "%~dp0"

set "JAVA_EXE="
if exist "D:\tools\JAVA\JDK17\bin\java.exe" (
    set "JAVA_EXE=D:\tools\JAVA\JDK17\bin\java.exe"
    echo 使用指定 JDK: %JAVA_EXE%
) else (
    set "JAVA_EXE=java"
    echo 未找到 D:\tools\JAVA\JDK17\bin\java.exe，改用 PATH 中的 java
    java -version
)

set "JAR_FILE="
if exist "release\chengxu-erp.jar" (
    set "JAR_FILE=release\chengxu-erp.jar"
) else if exist "target\chengxu-erp.jar" (
    set "JAR_FILE=target\chengxu-erp.jar"
) else (
    echo 未找到可运行的 jar，请先执行 mvn -DskipTests package，或确认 release\chengxu-erp.jar 存在。
    pause
    exit /b 1
)

echo 正在启动 澄序进销存 ...
echo http://127.0.0.1:8082
"%JAVA_EXE%" -Dfile.encoding=UTF-8 -jar "%JAR_FILE%"
pause

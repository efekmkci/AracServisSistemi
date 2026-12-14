@echo off
setlocal EnableDelayedExpansion

set "PROJECT_DIR=%~dp0"
set "MVN_VERSION=3.9.9"
set "MVN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VERSION%/apache-maven-%MVN_VERSION%-bin.zip"
set "MVN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MVN_VERSION%\apache-maven-%MVN_VERSION%"
set "MVN_CMD=%MVN_HOME%\bin\mvn.cmd"

if not exist "%MVN_CMD%" (
    echo Maven %MVN_VERSION% indiriliyor...
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
        "$distDir = Join-Path $env:USERPROFILE '.m2\wrapper\dists\apache-maven-%MVN_VERSION%';" ^
        "New-Item -ItemType Directory -Force -Path $distDir | Out-Null;" ^
        "$zip = Join-Path $distDir 'apache-maven-%MVN_VERSION%-bin.zip';" ^
        "Invoke-WebRequest -Uri '%MVN_URL%' -OutFile $zip -UseBasicParsing;" ^
        "Expand-Archive -Path $zip -DestinationPath $distDir -Force;" ^
        "Remove-Item -Path $zip -Force;"
    if errorlevel 1 (
        echo Maven indirilemedi!
        exit /b 1
    )
)

if not defined JAVA_HOME (
    if exist "%USERPROFILE%\.jdks\openjdk-25\bin\javac.exe" (
        set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-25"
    )
)

call "%MVN_CMD%" %*
exit /b %ERRORLEVEL%

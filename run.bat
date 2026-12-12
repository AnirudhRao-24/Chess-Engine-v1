@echo off
if not exist "%~dp0out\Main.class" (
    if not exist "%~dp0out" mkdir "%~dp0out"
    pushd "%~dp0"
    javac -d out src\*.java || (popd & exit /b 1)
    popd
)
java -cp "%~dp0out" Main

@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo === Worlds Beyond build ===
java -version
if errorlevel 1 (
  echo Java не найдена. Установи JDK 17 и добавь её в PATH.
  pause
  exit /b 1
)
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle не найден. Установи Gradle 8.x и добавь папку bin в PATH.
  echo Инструкция: https://gradle.org/install/
  pause
  exit /b 1
)
gradle build
if errorlevel 1 (
  echo Сборка завершилась с ошибкой. Сохрани текст ошибки и отправь его мне.
  pause
  exit /b 1
)
echo Готово! Ищи JAR в build\libs\
pause

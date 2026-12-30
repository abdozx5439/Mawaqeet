@echo off
chcp 65001 >nul
title Mawaqeet Desktop - بناء ملف EXE لويندوز
cd /d "%~dp0"

if not exist "node_modules\electron-builder" (
  echo [*] جاري تثبيت المكتبات أولاً...
  call npm install
)

echo [*] جاري بناء ملف EXE لويندوز...
call npm run dist
if %errorlevel% equ 0 (
  echo.
  echo [OK] تم البناء بنجاح! هتلاقي ملف التثبيت والنسخة الـ Portable جوه فولدر dist\
  explorer "dist"
) else (
  echo [!] حصل خطأ أثناء البناء.
)
pause

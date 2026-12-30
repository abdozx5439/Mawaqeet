@echo off
chcp 65001 >nul
title Mawaqeet Desktop - تشغيل مواقيت
cd /d "%~dp0"

where node >nul 2>nul
if %errorlevel% neq 0 (
  echo [!] Node.js مش متثبت على جهازك.
  echo نزله من: https://nodejs.org (النسخة LTS) وبعدين شغّل الملف ده تاني.
  pause
  exit /b 1
)

if not exist "node_modules\electron" (
  echo [*] أول مرة تشغيل: جاري تحميل Electron والمكتبات...
  call npm install
  if %errorlevel% neq 0 (
    echo [!] حصل خطأ أثناء npm install.
    pause
    exit /b 1
  )
)

echo [*] جاري تشغيل تطبيق مواقيت وودجت سطح المكتب...
start "" cmd /c "npm start"

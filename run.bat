@echo off
rem Kompilasi dan jalankan aplikasi (Windows). Butuh JDK 17 atau lebih baru.
rem Jendela tidak langsung tertutup: pesan error tetap terbaca.
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
  echo [ERROR] javac tidak ditemukan. JDK belum terpasang atau belum masuk PATH.
  echo         Install JDK 17 atau lebih baru, tutup cmd ini, buka cmd baru, lalu cek: javac -version
  echo.
  pause
  exit /b 1
)

echo Versi JDK:
javac -version
echo.

if not exist data\dataset.csv (
  echo [ERROR] File data\dataset.csv tidak ditemukan.
  echo         Pastikan zip sudah di-extract penuh dan run.bat dijalankan dari folder hasil extract.
  echo.
  pause
  exit /b 1
)

if not exist out mkdir out
javac -encoding UTF-8 -d out -sourcepath src src\tubes\Main.java
if errorlevel 1 (
  echo.
  echo [ERROR] Kompilasi gagal. Biasanya karena versi JDK di bawah 17 atau ada kode yang salah.
  echo.
  pause
  exit /b 1
)

echo Menjalankan server. Setelah muncul tulisan "Server berjalan", buka http://localhost:8080
echo Tekan Ctrl+C untuk berhenti.
echo.
java -cp out tubes.Main %*

echo.
echo Program berhenti. Kalau ada pesan error di atas, kirim ke sini.
pause

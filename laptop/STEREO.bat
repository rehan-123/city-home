@echo off
setlocal EnableExtensions DisableDelayedExpansion
title City Home for the stereo
cd /d "%~dp0"
set "PKG=com.rehan.cityhome"
set "ONS=/data/local/tmp/on-stereo.sh"
set "REP=/data/local/tmp/cityhome-report.txt"
set "T=%TEMP%\cityhome-out.txt"
set "SER="
echo.
echo   CITY HOME 5.5.1 FOR THE STEREO
echo   Park the car first. Nothing here is a firmware flash, and everything can be undone.
echo.
if not exist "CityHome.apk" goto :notextracted
if not exist "on-stereo.sh" goto :notextracted

rem ---------- ADB: a copy next to this file, or one already on the laptop, or Google's own download ----------
if exist "%~dp0platform-tools\adb.exe" set "PATH=%~dp0platform-tools;%PATH%"
if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "PATH=%PATH%;%LOCALAPPDATA%\Android\Sdk\platform-tools"
adb version >nul 2>&1
if not errorlevel 1 goto :connect
echo   This laptop has no ADB. It can be downloaded from Google: about 7 MB, into this folder, no admin rights.
echo   Downloading it means accepting Google's Android SDK terms: developer.android.com/studio/terms
set "ANS="
set /p "ANS=  Download it now? (y/N) "
if /i not "%ANS%"=="y" goto :stopped
curl.exe -fL --retry 2 -o platform-tools.zip https://dl.google.com/android/repository/platform-tools-latest-windows.zip
if errorlevel 1 goto :blocked
tar.exe -xf platform-tools.zip
if not exist "%~dp0platform-tools\adb.exe" goto :blocked
del platform-tools.zip >nul 2>&1
set "PATH=%~dp0platform-tools;%PATH%"
adb version >nul 2>&1
if errorlevel 1 goto :blocked

:connect
adb start-server >nul 2>&1
set "IP="
if exist "stereo-address.txt" set /p IP=<"stereo-address.txt"
echo   On the stereo:
echo     1. Join the same hotspot as this laptop. Turn any work VPN off on the laptop, if you're allowed to.
echo     2. Open Termux and run  adbon  until it says OPEN.
echo     3. Find its address: City Home, sliders icon, Connectivity, Address.
echo.
set /a Q=0
:ask
set /a Q+=1
if %Q% GTR 8 goto :stopped
set "ANS="
if defined IP set /p "ANS=  Stereo address, or Enter for %IP%: "
if not defined IP set /p "ANS=  Stereo address, like 192.168.1.20: "
if not defined ANS if defined IP set "ANS=%IP%"
if not defined ANS goto :ask
set "ANS=%ANS:"=%"
set "ANS=%ANS: =%"
set "ANS=%ANS::5555=%"
set "OKIP="
for /f "tokens=1-5 delims=." %%A in ("%ANS%") do call :ipcheck "%%A" "%%B" "%%C" "%%D" "%%E"
if defined OKIP goto :haveip
echo   That isn't an address. It is four numbers with dots.
set "IP="
goto :ask
:haveip
set "IP=%ANS%"
set "SER=%IP%:5555"
echo   Connecting to %SER%
adb disconnect %SER% >nul 2>&1
adb connect %SER% >nul 2>&1
set /a N=0
set /a M=0
set "TOLD="
:wait
adb -s %SER% get-state >"%T%" 2>&1
if not errorlevel 1 goto :connected
findstr /i "unauthorized authorizing" "%T%" >nul
if errorlevel 1 goto :notyet
if not defined TOLD echo   Look at the stereo: tick Always allow, then tap Allow.
set "TOLD=1"
set /a N-=1
:notyet
set /a N+=1
set /a M+=1
if %N% GEQ 6 goto :noanswer
if %M% GEQ 70 goto :noanswer
ping -n 2 127.0.0.1 >nul
if not defined TOLD adb connect %SER% >nul 2>&1
goto :wait
:connected
adb -s %SER% shell getprop ro.product.model >"%T%" 2>&1
findstr /b /c:"A133" "%T%" >nul
if errorlevel 1 goto :wrongdevice
>"stereo-address.txt" echo %IP%
adb -s %SER% shell rm -f %REP% <nul >nul 2>&1
adb -s %SER% push on-stereo.sh %ONS% >nul 2>&1
if errorlevel 1 goto :dropped
echo   Connected to the stereo.

set /a Q=0
:menu
set /a Q+=1
if %Q% GTR 12 goto :end
echo.
echo     1  Install City Home and set everything up
echo     2  Check: only reads, and saves a report and a picture
echo     3  Undo: apps back on, factory home screen
echo     4  Close
echo.
set "ANS="
set /p "ANS=  Choose 1, 2, 3 or 4: "
if "%ANS%"=="1" goto :go
if "%ANS%"=="2" goto :check
if "%ANS%"=="3" goto :undo
if "%ANS%"=="4" goto :end
goto :menu

:go
echo.
echo   This will:
echo     - save the City Home that is on the stereo now, then install 5.5.1 over it (your settings stay)
echo     - turn the factory USB Network Sharing switch off, so the cable is free for TLink
echo     - switch off, not remove: AutoLauncher, ADB OTG, printing, screen saver, old bookmarks, factory bug reporter
echo     - open Android Auto and turn Wi-Fi off each time the car starts, so TLink can make its hotspot
echo     - make City Home the home screen
echo.
set "ANS="
set /p "ANS=  Go ahead? (y/N) "
if /i not "%ANS%"=="y" goto :menu
if not exist "old" mkdir "old"
set "OLD="
adb -s %SER% shell dumpsys package %PKG% >"%T%" 2>&1
for /f "tokens=2 delims==" %%V in ('findstr /c:"versionName=" "%T%"') do if not defined OLD set "OLD=%%V"
if not defined OLD goto :install
set "AP="
adb -s %SER% shell pm path %PKG% >"%T%" 2>&1
for /f "tokens=1* delims=:" %%A in ('findstr /b /c:"package:" "%T%"') do if not defined AP set "AP=%%B"
if exist "old\CityHome-%OLD%.apk" goto :install
if defined AP adb -s %SER% pull "%AP%" "old\CityHome-%OLD%.apk" >nul 2>&1
if exist "old\CityHome-%OLD%.apk" echo   Version %OLD% is saved in the old folder.
:install
echo   Installing. This takes about a minute.
adb -s %SER% install -r CityHome.apk >"%T%" 2>&1
findstr /c:"Success" "%T%" >nul
if errorlevel 1 goto :notinstalled
echo   Installed.
adb -s %SER% shell sh %ONS% go <nul
adb -s %SER% shell cat %REP% >"%T%" 2>&1
findstr /c:"RESULT:" "%T%" >nul
if errorlevel 1 goto :dropped
copy /y "%T%" "stereo-report.txt" >nul
adb -s %SER% exec-out screencap -p >"stereo-screen.png" 2>nul
findstr /c:"RESULT: OK" "%T%" >nul
if errorlevel 1 echo.& echo   Something needs a look. Send Claude stereo-report.txt from this folder.& goto :menu
echo.
echo   DONE. One restart finishes it. After that the stereo's Wi-Fi and ADB are off, so this laptop
echo   can't reach it until you turn Wi-Fi on in City Home and run adbon again.
set "ANS="
set /p "ANS=  Restart the stereo now? (y/N) "
if /i not "%ANS%"=="y" goto :menu
adb -s %SER% reboot >nul 2>&1
echo   Restarting. When it's back: phone hotspot OFF, phone Wi-Fi and Bluetooth ON.
goto :end

:check
adb -s %SER% shell sh %ONS% check <nul
adb -s %SER% shell cat %REP% >"%T%" 2>&1
findstr /c:"RESULT:" "%T%" >nul
if errorlevel 1 goto :dropped
copy /y "%T%" "stereo-report.txt" >nul
adb -s %SER% exec-out screencap -p >"stereo-screen.png" 2>nul
echo   Saved in this folder: stereo-report.txt and stereo-screen.png
goto :menu

:undo
set "ANS="
set /p "ANS=  Put the apps and the factory home screen back? (y/N) "
if /i not "%ANS%"=="y" goto :menu
adb -s %SER% shell sh %ONS% undo <nul
adb -s %SER% shell cat %REP% >"%T%" 2>&1
findstr /c:"RESULT:" "%T%" >nul
if errorlevel 1 goto :dropped
goto :menu

:notextracted
echo   STOPPED: right-click the zip, choose Extract All, then open STEREO.bat from the extracted folder.
goto :end
:blocked
echo   STOPPED: the laptop didn't get ADB. If your company blocks it, leave it at that and use your Mac or a pen drive.
goto :end
:noanswer
echo.
type "%T%"
echo   STOPPED: no answer from %SER%. Check that Termux says OPEN, the address is right (it changes after a restart),
echo   and both are on the same hotspot. Then open STEREO.bat again.
goto :end
:wrongdevice
echo   STOPPED: that isn't the stereo. Nothing was changed.
goto :end
:notinstalled
type "%T%"
echo   STOPPED: it didn't install, and nothing else was changed. Send Claude a photo of this window.
goto :end
:dropped
echo   STOPPED: the connection dropped. Run adbon again, then open STEREO.bat again. It carries on from where it was.
goto :end
:stopped
echo   Nothing was changed.
:end
del "%T%" >nul 2>&1
if defined SER adb disconnect %SER% >nul 2>&1
adb kill-server >nul 2>&1
echo.
pause
goto :eof

rem Four parts, digits only.
:ipcheck
if "%~4"=="" goto :eof
if not "%~5"=="" goto :eof
for /f "delims=0123456789" %%X in ("%~1%~2%~3%~4") do goto :eof
set "OKIP=1"
goto :eof

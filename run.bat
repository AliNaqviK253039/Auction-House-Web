@echo off
echo ============================================
echo   AUREUM Auction House - Build and Run
echo ============================================

set JAVAC="C:\Program Files\Java\latest\jdk-25\jdk\bin\javac.exe"
set JAVA="C:\Program Files\Java\latest\jdk-25\jdk\bin\java.exe"
set SRC=backend\src

echo.
echo [1/3] Cleaning old data...
if exist "%SRC%\data" rmdir /s /q "%SRC%\data"

echo [2/3] Compiling Java backend...
cd %SRC%
%JAVAC% -d . models\Identifiable.java models\Serializable.java models\Biddable.java models\Authenticatable.java models\User.java models\AuctionItem.java models\Bid.java services\FileHandler.java services\AuctionService.java server\AuctionServer.java
if %ERRORLEVEL% neq 0 (
    echo COMPILATION FAILED!
    pause
    exit /b 1
)
echo Compilation successful!

echo [3/3] Starting server...
echo.
%JAVA% server.AuctionServer
pause

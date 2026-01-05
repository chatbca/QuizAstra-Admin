@echo off
echo Cleaning Android project...
cd /d "C:\Users\ASUS\AndroidStudioProjects\user_p"

echo.
echo Step 1: Cleaning project...
call gradlew clean

echo.
echo Step 2: Building project...
call gradlew build

echo.
echo Build completed!
pause

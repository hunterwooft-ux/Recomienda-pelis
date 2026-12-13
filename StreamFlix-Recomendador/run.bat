@echo off
chcp 65001 >nul
if not exist out mkdir out
javac -encoding UTF-8 -d out src\main\java\streamflix\*.java
if errorlevel 1 exit /b 1
java -Dfile.encoding=UTF-8 -cp out streamflix.Main

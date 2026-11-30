@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\ConflictFinder.java
jar --create --file ConflictFinder.jar --main-class ConflictFinder -C out .
echo Built ConflictFinder.jar
pause
@echo off
cd /d "%~dp0"
javac -encoding UTF-8 -d build/classes-test src/main/java/cn/lwf/interval/Routine.java PlanTest.java || exit /b 1
java -ea -cp build/classes-test cn.lwf.interval.PlanTest || exit /b 1
call gradlew.bat assembleDebug

@echo off

echo === Compilando API ===
call gradlew.bat bootJar

if %ERRORLEVEL% NEQ 0 (
    echo ERROR: fallo la compilacion.
    pause
    exit /b 1
)

echo === Subiendo API ===
scp -i  C:\Users\Max\.ssh\noblex build\libs\api-0.0.1-SNAPSHOT.jar max@192.168.0.236:/home/colectiva/service/api.jar
scp -i C:\Users\Max\.ssh\noblex .env max@192.168.0.236:/home/colectiva/service/.env

if %ERRORLEVEL% NEQ 0 (
    echo ERROR: fallo la subida.
    pause
    exit /b 1
)

echo === Reiniciando API ===
ssh -i  C:\Users\Max\.ssh\noblex max@192.168.0.236 "sudo systemctl restart colectiva-api"

echo === Deploy terminado ===
pause
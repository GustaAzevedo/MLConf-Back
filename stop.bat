@echo off
cd /d "%~dp0"
docker compose stop
if errorlevel 1 (
  echo Nao foi possivel parar. O Docker Desktop esta aberto?
) else (
  echo MLConf parado. Seus dados continuam salvos. Para abrir de novo, use start.bat.
)
pause

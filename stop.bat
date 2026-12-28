@echo off
cd /d "%~dp0"
docker compose stop
if errorlevel 1 (
  echo Could not stop. Is Docker Desktop open?
  echo Nao foi possivel parar. O Docker Desktop esta aberto?
) else (
  echo MLConf stopped. Your data stays saved. To open it again, use start.bat.
  echo MLConf parado. Seus dados continuam salvos. Para abrir de novo, use start.bat.
)
pause

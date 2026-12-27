# Sobe o MLConf inteiro neste computador e abre no navegador.
Set-Location (Split-Path $PSScriptRoot)

function Stop-WithMessage($text) {
    Write-Host "`n$text" -ForegroundColor Yellow
    exit 1
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Stop-WithMessage "Falta o Docker Desktop. Instale por https://www.docker.com/products/docker-desktop/ , abra o programa e rode este arquivo de novo."
}
cmd /c "docker info >nul 2>&1"
if ($LASTEXITCODE -ne 0) {
    Stop-WithMessage "O Docker Desktop esta fechado ou ainda iniciando. Abra o programa, espere ficar 'running' e rode este arquivo de novo."
}

if (-not (Test-Path .env)) {
    cmd /c "docker volume inspect mlconf_pgdata >nul 2>&1"
    if ($LASTEXITCODE -eq 0) {
        Stop-WithMessage "Ja existem dados salvos do MLConf, mas o arquivo .env com a senha deles nao esta nesta pasta. Copie o .env da pasta antiga para ca."
    }
    $bytes = New-Object byte[] 24
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $password = -join ($bytes | ForEach-Object { $_.ToString('x2') })
    [IO.File]::WriteAllText((Join-Path (Get-Location) '.env'), "MLCONF_DB_PASSWORD=$password`nMLCONF_PORT=8088`n")
    Write-Host "Senha do banco criada e guardada em .env. Nao apague esse arquivo."
}

Write-Host "Preparando o sistema. A primeira vez baixa tudo e leva alguns minutos..."
docker compose up -d --build --wait
if ($LASTEXITCODE -ne 0) {
    Stop-WithMessage "Nao foi possivel iniciar. Se a mensagem acima falar em 'port is already allocated', troque MLCONF_PORT no arquivo .env e tente de novo."
}

$address = 'http://' + ((docker compose port app 8080) -replace '^127\.0\.0\.1', 'localhost')
Write-Host "`nPronto! Abra $address" -ForegroundColor Green
if (-not $env:MLCONF_NO_BROWSER) { Start-Process $address }

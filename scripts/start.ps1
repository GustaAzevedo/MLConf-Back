# Starts the whole system on this computer and opens it in the browser.
Set-Location (Split-Path $PSScriptRoot)
$portuguese = (Get-UICulture).Name -like 'pt*'

# Messages in Portuguese have no accents because older consoles break them.
function Say($english, $inPortuguese) { if ($portuguese) { $inPortuguese } else { $english } }
function Stop-WithMessage($text) {
    Write-Host "`n$text" -ForegroundColor Yellow
    exit 1
}

function New-Password($size) {
    $bytes = New-Object byte[] $size
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    -join ($bytes | ForEach-Object { $_.ToString('x2') })
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Stop-WithMessage (Say "Docker Desktop is missing. Install it from https://www.docker.com/products/docker-desktop/ , open it and run this file again." `
        "Falta o Docker Desktop. Instale por https://www.docker.com/products/docker-desktop/ , abra o programa e rode este arquivo de novo.")
}
cmd /c "docker info >nul 2>&1"
if ($LASTEXITCODE -ne 0) {
    Stop-WithMessage (Say "Docker Desktop is closed or still starting. Open it, wait until it is running and run this file again." `
        "O Docker Desktop esta fechado ou ainda iniciando. Abra o programa, espere ele terminar e rode este arquivo de novo.")
}

$settings = Join-Path (Get-Location) '.env'
if (-not (Test-Path $settings)) {
    cmd /c "docker volume inspect mlconf_pgdata >nul 2>&1"
    if ($LASTEXITCODE -eq 0) {
        Stop-WithMessage (Say "There is saved data from MLConf, but the .env file with its password is not in this folder. Copy the .env from the old folder to this one." `
            "Ja existem dados salvos do MLConf, mas o arquivo .env com a senha deles nao esta nesta pasta. Copie o .env da pasta antiga para ca.")
    }
    [IO.File]::WriteAllText($settings, "MLCONF_DB_PASSWORD=$(New-Password 24)`nMLCONF_APP_DB_PASSWORD=$(New-Password 24)`nMLCONF_MANAGER_PASSWORD=$(New-Password 6)`nMLCONF_PORT=8088`n")
    Write-Host (Say "Passwords created and saved in .env. Do not delete this file." "Senhas criadas e guardadas em .env. Nao apague esse arquivo.")
}
# Settings from an older version get only what they lack.
foreach ($need in @(@('MLCONF_APP_DB_PASSWORD', 24), @('MLCONF_MANAGER_PASSWORD', 6))) {
    if (-not (Select-String -Path $settings -Pattern "^$($need[0])=." -Quiet)) {
        [IO.File]::AppendAllText($settings, "`n$($need[0])=$(New-Password $need[1])`n")
    }
}

Write-Host (Say "Preparing the system. The first time downloads everything and takes a few minutes..." "Preparando o sistema. A primeira vez baixa tudo e leva alguns minutos...")
docker compose up -d --build --wait db api app
if ($LASTEXITCODE -ne 0) {
    Stop-WithMessage (Say "Could not start. If the message above says 'port is already allocated', change MLCONF_PORT in the .env file and try again." `
        "Nao foi possivel iniciar. Se a mensagem acima falar em 'port is already allocated', troque MLCONF_PORT no arquivo .env e tente de novo.")
}

$address = 'http://' + ((docker compose port app 8080) -replace '^127\.0\.0\.1', 'localhost')
Write-Host (Say "`nReady! Open $address" "`nPronto! Abra $address") -ForegroundColor Green
Write-Host (Say "Sign in as manager. The password is in the .env file, in MLCONF_MANAGER_PASSWORD." `
    "Entre como manager. A senha esta no arquivo .env, em MLCONF_MANAGER_PASSWORD.")
if (-not $env:MLCONF_NO_BROWSER) { Start-Process $address }

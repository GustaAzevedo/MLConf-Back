#!/usr/bin/env sh
# Sobe o MLConf inteiro neste computador e abre no navegador.
set -eu
cd "$(dirname "$0")"

fail() { printf '\n%s\n' "$1" >&2; exit 1; }

command -v docker >/dev/null 2>&1 || fail "Falta o Docker. Instale por https://docs.docker.com/get-docker/ e rode este arquivo de novo."
docker info >/dev/null 2>&1 || fail "O Docker está fechado ou ainda iniciando. Abra o programa e rode este arquivo de novo."

if [ ! -f .env ]; then
  if docker volume inspect mlconf_pgdata >/dev/null 2>&1; then
    fail "Já existem dados salvos do MLConf, mas o arquivo .env com a senha deles não está nesta pasta. Copie o .env da pasta antiga para cá."
  fi
  password=$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')
  (umask 077; printf 'MLCONF_DB_PASSWORD=%s\nMLCONF_PORT=8088\n' "$password" > .env)
  echo "Senha do banco criada e guardada em .env. Não apague esse arquivo."
fi

echo "Preparando o sistema. A primeira vez baixa tudo e leva alguns minutos..."
docker compose up -d --build --wait || fail "Não foi possível iniciar. Se a mensagem acima falar em 'port is already allocated', troque MLCONF_PORT no arquivo .env e tente de novo."

address="http://$(docker compose port app 8080 | sed 's/^127\.0\.0\.1/localhost/')"
printf '\nPronto! Abra %s\n' "$address"
if [ -z "${MLCONF_NO_BROWSER:-}" ]; then
  if command -v open >/dev/null 2>&1; then open "$address" || true
  elif command -v xdg-open >/dev/null 2>&1; then xdg-open "$address" >/dev/null 2>&1 || true
  fi
fi

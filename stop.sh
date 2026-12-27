#!/usr/bin/env sh
cd "$(dirname "$0")" && docker compose stop && echo "MLConf parado. Seus dados continuam salvos. Para abrir de novo, use ./start.sh"

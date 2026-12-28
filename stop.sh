#!/usr/bin/env sh
cd "$(dirname "$0")" && docker compose stop || exit 1
case "${LANG:-}" in
  pt*) echo "MLConf parado. Seus dados continuam salvos. Para abrir de novo, use sh start.sh" ;;
  *) echo "MLConf stopped. Your data stays saved. To open it again, use sh start.sh" ;;
esac

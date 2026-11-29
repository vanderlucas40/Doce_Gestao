#!/usr/bin/env sh
# Restaura um backup gerado por deploy/backup.sh. SOBRESCREVE os dados atuais.
# Uso:  deploy/restore.sh backups/docegestao-2026-12-05-0300.sql.gz
set -eu
ARQUIVO="${1:?informe o arquivo .sql.gz}"
[ -s "$ARQUIVO" ] || { echo "arquivo não encontrado: $ARQUIVO" >&2; exit 1; }
COMPOSE="docker compose -f docker-compose.prod.yml"

printf 'Isto substitui os dados atuais por %s. Digite RESTAURAR para continuar: ' "$ARQUIVO"
read -r RESPOSTA
[ "$RESPOSTA" = "RESTAURAR" ] || { echo "cancelado"; exit 1; }

$COMPOSE stop backend
gzip -dc "$ARQUIVO" | $COMPOSE exec -T db sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" "$MYSQL_DATABASE"'
$COMPOSE start backend
echo "restaurado: $ARQUIVO"

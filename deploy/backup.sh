#!/usr/bin/env sh
# Gera uma cópia compactada do banco em backups/ e apaga as com mais de RETENCAO_DIAS.
# Uso (na raiz do projeto, no servidor):  deploy/backup.sh
# Agendado pelo cron:  0 3 * * * cd /caminho/Doce_Gestao && deploy/backup.sh >> backups/backup.log 2>&1
set -eu
COMPOSE="docker compose -f docker-compose.prod.yml"
DESTINO="${BACKUP_DIR:-backups}"
RETENCAO_DIAS="${RETENCAO_DIAS:-14}"
mkdir -p "$DESTINO"
ARQUIVO="$DESTINO/docegestao-$(date +%Y-%m-%d-%H%M).sql.gz"

# --single-transaction: cópia consistente sem travar as vendas em andamento
$COMPOSE exec -T db sh -c 'exec mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --triggers --no-tablespaces "$MYSQL_DATABASE"' \
  | gzip > "$ARQUIVO"

# Um dump vazio indica falha (ex.: banco fora do ar)
if [ ! -s "$ARQUIVO" ] || [ "$(gzip -dc "$ARQUIVO" | head -c 1 | wc -c)" -eq 0 ]; then
  echo "ERRO: backup vazio, removido: $ARQUIVO" >&2; rm -f "$ARQUIVO"; exit 1
fi
find "$DESTINO" -name 'docegestao-*.sql.gz' -mtime +"$RETENCAO_DIAS" -delete
echo "$(date '+%F %T') backup ok: $ARQUIVO ($(du -h "$ARQUIVO" | cut -f1))"

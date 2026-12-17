#!/usr/bin/env bash
# ==============================================================================
# Backup diario automatico do MySQL em producao (Docker) com retencao de 14 dias.
# Agendamento sugerido no crontab da VPS (todo dia as 03:00):
#   0 3 * * * /opt/Projeto-advogado/deploy/scripts/backup-mysql.sh >> /var/log/projetoadvogado-backup.log 2>&1
# ==============================================================================
set -euo pipefail

BACKUP_DIR="${BACKUP_DIR:-/var/backups/projetoadvogado}"
CONTAINER_NAME="${CONTAINER_NAME:-projetoadvogado-mysql-prod}"
ENV_FILE="${ENV_FILE:-/opt/Projeto-advogado/.env.prod}"
RETENCAO_DIAS="${RETENCAO_DIAS:-14}"

if [[ -f "$ENV_FILE" ]]; then
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
fi

mkdir -p "$BACKUP_DIR"
DATA="$(date +%Y-%m-%d_%H-%M-%S)"
ARQUIVO="$BACKUP_DIR/projetoadvogado_${DATA}.sql.gz"

echo "[$(date -Iseconds)] Iniciando backup do banco ${DB_NAME}..."
docker exec "$CONTAINER_NAME" mysqldump \
  -u"$DB_USER" \
  -p"$DB_PASSWORD" \
  --single-transaction \
  --routines \
  --triggers \
  "$DB_NAME" | gzip > "$ARQUIVO"

find "$BACKUP_DIR" -name "projetoadvogado_*.sql.gz" -mtime +"$RETENCAO_DIAS" -delete
echo "[$(date -Iseconds)] Backup concluido: $ARQUIVO ($(du -h "$ARQUIVO" | cut -f1))"

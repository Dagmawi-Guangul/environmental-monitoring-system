#!/bin/bash
# Database Backup Script for Environmental Monitoring System
# Usage: ./backup-database.sh [backup_dir]

set -e

# Configuration
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-environmental_monitoring}"
DB_USER="${DB_USER:-envmonitor}"
BACKUP_DIR="${1:-./backups}"
RETENTION_DAYS="${RETENTION_DAYS:-30}"
DATE=$(date +%Y%m%d_%H%M%S)
BACKUP_FILE="$BACKUP_DIR/backup_${DB_NAME}_${DATE}.dump"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

log_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if pg_dump is available
if ! command -v pg_dump &> /dev/null; then
    log_error "pg_dump command not found. Please install PostgreSQL client tools."
    exit 1
fi

# Create backup directory if it doesn't exist
if [ ! -d "$BACKUP_DIR" ]; then
    log_info "Creating backup directory: $BACKUP_DIR"
    mkdir -p "$BACKUP_DIR"
fi

# Perform backup
log_info "Starting backup of database: $DB_NAME"
log_info "Backup file: $BACKUP_FILE"

PGPASSWORD="${DB_PASSWORD}" pg_dump \
    -h "$DB_HOST" \
    -p "$DB_PORT" \
    -U "$DB_USER" \
    -d "$DB_NAME" \
    -F c \
    -b \
    -v \
    -f "$BACKUP_FILE"

if [ $? -eq 0 ]; then
    # Get file size
    BACKUP_SIZE=$(du -h "$BACKUP_FILE" | cut -f1)
    log_info "Backup completed successfully!"
    log_info "Backup size: $BACKUP_SIZE"

    # Compress backup
    log_info "Compressing backup..."
    gzip "$BACKUP_FILE"
    COMPRESSED_FILE="${BACKUP_FILE}.gz"
    COMPRESSED_SIZE=$(du -h "$COMPRESSED_FILE" | cut -f1)
    log_info "Compressed size: $COMPRESSED_SIZE"

    # Create latest symlink
    ln -sf "$COMPRESSED_FILE" "$BACKUP_DIR/latest.dump.gz"

    # Clean up old backups
    log_info "Cleaning up backups older than $RETENTION_DAYS days..."
    find "$BACKUP_DIR" -name "backup_*.dump.gz" -mtime +$RETENTION_DAYS -delete

    # List remaining backups
    BACKUP_COUNT=$(ls -1 "$BACKUP_DIR"/backup_*.dump.gz 2>/dev/null | wc -l)
    log_info "Total backups: $BACKUP_COUNT"

    echo ""
    log_info "Backup details:"
    echo "  - File: $COMPRESSED_FILE"
    echo "  - Size: $COMPRESSED_SIZE"
    echo "  - Database: $DB_NAME"
    echo "  - Host: $DB_HOST:$DB_PORT"
else
    log_error "Backup failed!"
    exit 1
fi

# Verify backup
log_info "Verifying backup integrity..."
if gzip -t "$COMPRESSED_FILE" 2>/dev/null; then
    log_info "Backup verification passed!"
else
    log_error "Backup verification failed!"
    exit 1
fi

echo ""
log_info "Backup completed at $(date)"

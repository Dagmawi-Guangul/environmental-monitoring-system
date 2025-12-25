#!/bin/bash
# Database Restore Script for Environmental Monitoring System
# Usage: ./restore-database.sh <backup_file> [--drop-existing]

set -e

# Configuration
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-environmental_monitoring}"
DB_USER="${DB_USER:-envmonitor}"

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

# Check arguments
if [ -z "$1" ]; then
    echo "Usage: $0 <backup_file> [--drop-existing]"
    echo ""
    echo "Options:"
    echo "  backup_file     Path to the backup file (.dump or .dump.gz)"
    echo "  --drop-existing Drop existing database objects before restore"
    echo ""
    echo "Environment variables:"
    echo "  DB_HOST         Database host (default: localhost)"
    echo "  DB_PORT         Database port (default: 5432)"
    echo "  DB_NAME         Database name (default: environmental_monitoring)"
    echo "  DB_USER         Database user (default: envmonitor)"
    echo "  DB_PASSWORD     Database password (required)"
    exit 1
fi

BACKUP_FILE="$1"
DROP_EXISTING=false

if [ "$2" == "--drop-existing" ]; then
    DROP_EXISTING=true
fi

# Check if pg_restore is available
if ! command -v pg_restore &> /dev/null; then
    log_error "pg_restore command not found. Please install PostgreSQL client tools."
    exit 1
fi

# Check if backup file exists
if [ ! -f "$BACKUP_FILE" ]; then
    log_error "Backup file not found: $BACKUP_FILE"
    exit 1
fi

# Decompress if needed
RESTORE_FILE="$BACKUP_FILE"
if [[ "$BACKUP_FILE" == *.gz ]]; then
    log_info "Decompressing backup file..."
    RESTORE_FILE="${BACKUP_FILE%.gz}"
    gunzip -k "$BACKUP_FILE"
fi

# Confirm restore
echo ""
log_warn "WARNING: This will restore the database from backup!"
echo ""
echo "  Source: $BACKUP_FILE"
echo "  Target: $DB_NAME @ $DB_HOST:$DB_PORT"
echo "  Drop existing: $DROP_EXISTING"
echo ""
read -p "Are you sure you want to continue? (yes/no): " CONFIRM

if [ "$CONFIRM" != "yes" ]; then
    log_info "Restore cancelled."
    # Clean up decompressed file if we created it
    if [[ "$BACKUP_FILE" == *.gz ]] && [ -f "$RESTORE_FILE" ]; then
        rm "$RESTORE_FILE"
    fi
    exit 0
fi

# Perform restore
log_info "Starting database restore..."

RESTORE_OPTS="-h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -v"

if [ "$DROP_EXISTING" = true ]; then
    RESTORE_OPTS="$RESTORE_OPTS --clean --if-exists"
fi

PGPASSWORD="${DB_PASSWORD}" pg_restore $RESTORE_OPTS "$RESTORE_FILE"

RESTORE_STATUS=$?

# Clean up decompressed file
if [[ "$BACKUP_FILE" == *.gz ]] && [ -f "$RESTORE_FILE" ]; then
    rm "$RESTORE_FILE"
fi

if [ $RESTORE_STATUS -eq 0 ]; then
    log_info "Database restore completed successfully!"
else
    # pg_restore returns non-zero for warnings too, check if critical
    if [ $RESTORE_STATUS -eq 1 ]; then
        log_warn "Restore completed with warnings (some objects may have been skipped)"
    else
        log_error "Restore failed with exit code: $RESTORE_STATUS"
        exit $RESTORE_STATUS
    fi
fi

# Verify restore
log_info "Verifying restore..."
PGPASSWORD="${DB_PASSWORD}" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -c "SELECT COUNT(*) FROM sensors;" > /dev/null 2>&1

if [ $? -eq 0 ]; then
    log_info "Database verification passed!"

    # Show table counts
    log_info "Table row counts:"
    PGPASSWORD="${DB_PASSWORD}" psql -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -c "
        SELECT 'sensors' as table_name, COUNT(*) as rows FROM sensors
        UNION ALL SELECT 'sensor_data', COUNT(*) FROM sensor_data
        UNION ALL SELECT 'users', COUNT(*) FROM users
        UNION ALL SELECT 'alerts', COUNT(*) FROM alerts
        UNION ALL SELECT 'alert_rules', COUNT(*) FROM alert_rules
        UNION ALL SELECT 'reports', COUNT(*) FROM reports
        ORDER BY table_name;
    "
else
    log_warn "Could not verify restore (database may not have expected tables)"
fi

echo ""
log_info "Restore completed at $(date)"

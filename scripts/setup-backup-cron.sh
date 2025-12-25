#!/bin/bash
# Setup Automated Database Backups with Cron
# Usage: ./setup-backup-cron.sh

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKUP_SCRIPT="$SCRIPT_DIR/backup-database.sh"
BACKUP_DIR="/var/backups/environmental-monitoring"
LOG_DIR="/var/log/environmental-monitoring"

# Colors
GREEN='\033[0;32m'
NC='\033[0m'

log_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

# Create directories
log_info "Creating backup and log directories..."
sudo mkdir -p "$BACKUP_DIR"
sudo mkdir -p "$LOG_DIR"

# Make backup script executable
chmod +x "$BACKUP_SCRIPT"

# Create cron job file
CRON_FILE="/etc/cron.d/env-monitoring-backup"

log_info "Creating cron job: $CRON_FILE"

sudo tee "$CRON_FILE" > /dev/null << EOF
# Environmental Monitoring System - Automated Database Backups
# Daily backup at 2:00 AM
0 2 * * * root DB_PASSWORD="\${DB_PASSWORD}" $BACKUP_SCRIPT $BACKUP_DIR >> $LOG_DIR/backup.log 2>&1

# Weekly full backup on Sunday at 3:00 AM (with different retention)
0 3 * * 0 root DB_PASSWORD="\${DB_PASSWORD}" RETENTION_DAYS=90 $BACKUP_SCRIPT $BACKUP_DIR/weekly >> $LOG_DIR/backup-weekly.log 2>&1
EOF

# Set correct permissions
sudo chmod 644 "$CRON_FILE"

log_info "Cron job installed successfully!"
echo ""
echo "Backup schedule:"
echo "  - Daily backups: 2:00 AM (30-day retention)"
echo "  - Weekly backups: Sunday 3:00 AM (90-day retention)"
echo ""
echo "Backup location: $BACKUP_DIR"
echo "Log location: $LOG_DIR/backup.log"
echo ""
echo "To test the backup manually:"
echo "  DB_PASSWORD=your_password $BACKUP_SCRIPT $BACKUP_DIR"

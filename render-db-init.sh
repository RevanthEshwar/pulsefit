#!/bin/bash
# ============================================================
# render-db-init.sh
# Run this ONCE after Render creates the managed PostgreSQL.
# It creates the 6 application databases inside the instance.
#
# Usage:
#   chmod +x render-db-init.sh
#   ./render-db-init.sh "postgres://user:pass@host:port/postgres?sslmode=require"
# ============================================================

set -euo pipefail

if [ -z "${1:-}" ]; then
  echo "Usage: $0 <RENDER_POSTGRES_CONNECTION_STRING>"
  echo "Example: $0 'postgres://pulsefit_user:xxx@dpg-xxx.render.com/postgres'"
  exit 1
fi

CONN="$1"

echo "Creating PulseFit databases..."

for DB in auth_db member_db facility_db subscription_db attendance_db notification_db; do
  echo "  → Creating $DB ..."
  psql "$CONN" -c "CREATE DATABASE $DB;" 2>/dev/null \
    && echo "    ✓ $DB created" \
    || echo "    ℹ $DB already exists, skipping"
done

echo ""
echo "Done! All PulseFit databases are ready."

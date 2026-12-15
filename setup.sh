#!/usr/bin/env bash
# Creates .env with random secrets and the local MySQL user. Run once.
set -euo pipefail
cd "$(dirname "$0")"
if [ -f .env ]; then echo ".env already exists, nothing changed"; exit 0; fi
db=$(openssl rand -hex 12); admin=$(openssl rand -hex 8)
sed -e "s/^DB_PASSWORD=.*/DB_PASSWORD=$db/" \
    -e "s/^JWT_SECRET=.*/JWT_SECRET=$(openssl rand -hex 32)/" \
    -e "s/^ADMIN_PASSWORD=.*/ADMIN_PASSWORD=$admin/" .env.example > .env
chmod 600 .env
echo "Enter your MySQL root password to create the database user:"
mysql -u root -p <<SQL
CREATE DATABASE IF NOT EXISTS nexus;
CREATE USER IF NOT EXISTS 'nexus'@'localhost' IDENTIFIED BY '$db';
ALTER USER 'nexus'@'localhost' IDENTIFIED BY '$db';
GRANT ALL PRIVILEGES ON nexus.* TO 'nexus'@'localhost';
SQL
echo "Done. Admin login: admin@example.com / $admin (also stored in .env)"

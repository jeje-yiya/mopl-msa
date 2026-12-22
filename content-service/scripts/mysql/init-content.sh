#!/usr/bin/env bash
set -eu

password=${CONTENT_DB_PASSWORD:?}
password=${password//\'/\'\'}

MYSQL_PWD="${MOPL_LOCAL_MYSQL_ROOT_PASSWORD:?}" mysql --protocol=socket --user=root --binary-mode <<SQL
SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';
CREATE DATABASE IF NOT EXISTS mopl_content CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'mopl_content'@'%' IDENTIFIED BY '$password';
GRANT ALL PRIVILEGES ON \`mopl\\_content\`.* TO 'mopl_content'@'%';
SQL

if ! MYSQL_PWD="$CONTENT_DB_PASSWORD" mysql --protocol=TCP --host=127.0.0.1 --user=mopl_content \
    --database=mopl_content --execute='SELECT 1' >/dev/null; then
    printf '%s\n' 'The local mopl_content account did not accept CONTENT_DB_PASSWORD. Check the existing account password.' >&2
    exit 1
fi

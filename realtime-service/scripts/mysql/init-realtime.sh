#!/bin/bash
set -eu

password=${REALTIME_DB_PASSWORD//\'/\'\'}
MYSQL_PWD="${MOPL_LOCAL_MYSQL_ROOT_PASSWORD:?}" mysql --protocol=socket --user=root --binary-mode <<SQL
SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';
CREATE DATABASE IF NOT EXISTS mopl_realtime;
CREATE USER IF NOT EXISTS 'mopl_realtime'@'%' IDENTIFIED BY '$password';
GRANT ALL PRIVILEGES ON \`mopl\\_realtime\`.* TO 'mopl_realtime'@'%';
SQL

if ! MYSQL_PWD="$REALTIME_DB_PASSWORD" mysql --protocol=TCP --host=127.0.0.1 --user=mopl_realtime \
  --database=mopl_realtime --execute='SELECT 1' >/dev/null; then
  printf '%s\n' 'The realtime database did not accept REALTIME_DB_PASSWORD. Check the existing realtime account password.' >&2
  exit 1
fi

#!/usr/bin/env bash
set -eu

password=${USER_DB_PASSWORD:?}
password=${password//\'/\'\'}

MYSQL_PWD="${MOPL_LOCAL_MYSQL_ROOT_PASSWORD:?}" mysql --protocol=socket --user=root --binary-mode <<SQL
SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';
CREATE DATABASE IF NOT EXISTS mopl_user CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'mopl_user'@'%' IDENTIFIED BY '$password';
GRANT ALL PRIVILEGES ON \`mopl\\_user\`.* TO 'mopl_user'@'%';
SQL

if ! MYSQL_PWD="$USER_DB_PASSWORD" mysql --protocol=TCP --host=127.0.0.1 --user=mopl_user \
    --database=mopl_user --execute='SELECT 1' >/dev/null; then
    printf '%s\n' 'The local mopl_user account did not accept USER_DB_PASSWORD. Check the existing account password.' >&2
    exit 1
fi

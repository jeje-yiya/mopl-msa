#!/bin/bash
set -eu

bash /usr/local/bin/mopl-mysql-entrypoint.sh --check-names
database=${REALTIME_DB_NAME:-mopl_realtime}
username=${REALTIME_DB_ACCOUNT:-mopl_realtime}
grant_database=${database//_/\\_}

run_as_root() {
  MYSQL_PWD="${MOPL_LOCAL_MYSQL_ROOT_PASSWORD:?}" mysql --protocol=socket --user=root --binary-mode
}

check_realtime_connection() {
  local authenticated_account
  authenticated_account=$(MYSQL_PWD="$REALTIME_DB_PASSWORD" mysql --protocol=TCP --host=127.0.0.1 \
    --user="$username" --batch --skip-column-names "$@" --execute='SELECT CURRENT_USER()') || return 1
  if [[ "$authenticated_account" != "$username@%" ]]; then
    printf 'MySQL selected a different account than %s@%%. Check for a host-specific account.\n' "$username" >&2
    return 1
  fi
}

password=${REALTIME_DB_PASSWORD//\'/\'\'}
run_as_root <<SQL
SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';
CREATE USER IF NOT EXISTS '$username'@'%' IDENTIFIED BY '$password';
SQL

if ! check_realtime_connection; then
  printf '%s\n' 'The realtime database did not accept REALTIME_DB_PASSWORD. Check the existing realtime account password.' >&2
  exit 1
fi

run_as_root <<SQL
CREATE DATABASE IF NOT EXISTS \`$database\`;
GRANT ALL PRIVILEGES ON \`$grant_database\`.* TO '$username'@'%';
SQL

check_realtime_connection --database="$database"

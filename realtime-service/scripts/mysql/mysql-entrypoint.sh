#!/bin/bash
set -eu

validate_mysql_names() {
  local database=$1 username=$2 realtime_database=$3 realtime_username=$4

  if [[ ! "$realtime_database" =~ ^[a-z][a-z0-9_]{0,63}$ || ! "$realtime_username" =~ ^[a-z][a-z0-9_]{0,31}$ ]]; then
    printf '%s\n' 'Use lowercase MySQL identifiers for REALTIME_DB_NAME (up to 64 characters) and REALTIME_DB_ACCOUNT (up to 32 characters).' >&2
    return 2
  fi
  if [[ "$database" == "$realtime_database" || "$username" == "$realtime_username" ]]; then
    printf '%s\n' 'Shared and realtime MySQL database names and usernames must be distinct.' \
      'Keep the shared settings for an initialized volume and set REALTIME_DB_NAME or REALTIME_DB_ACCOUNT to unused names.' >&2
    return 2
  fi
}

if [[ "${1:-}" == --check-compose-config ]]; then
  names=$(awk -F '"' '
    $2 == "MYSQL_DATABASE" { database = $4 }
    $2 == "MYSQL_USER" { username = $4 }
    $2 == "REALTIME_DB_NAME" { realtime_database = $4 }
    $2 == "REALTIME_DB_ACCOUNT" { realtime_username = $4 }
    END { printf "%s\n%s\n%s\n%s\n", database, username, realtime_database, realtime_username }
  ')
  { IFS= read -r database; IFS= read -r username; IFS= read -r realtime_database; IFS= read -r realtime_username; } <<< "$names"
  validate_mysql_names "$database" "$username" "$realtime_database" "$realtime_username"
  exit 0
fi

validate_mysql_names "${MYSQL_DATABASE:-}" "${MYSQL_USER:-}" "${REALTIME_DB_NAME:-mopl_realtime}" "${REALTIME_DB_ACCOUNT:-mopl_realtime}"
[[ "${1:-}" != --check-names ]] || exit 0
exec /usr/local/bin/docker-entrypoint.sh "$@"

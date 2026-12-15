#!/bin/bash
set -eu

if (( $# > 1 )); then
  printf '%s\n' 'Specify at most one option. Use --help for usage.' >&2
  exit 2
fi

mode=${1:-}
case "$mode" in
  --help|-h)
    printf '%s\n' 'Usage: bash realtime-service/scripts/mysql/prepare-realtime.sh [--recover-root | --copy-data]' \
      'Use the same REALTIME_DB_PASSWORD as the realtime service when preparing the local volume.' \
      'With no flag, use the current MySQL root password to prepare the realtime database.' \
      '--recover-root stops local MySQL, sets a new root password, and prepares the database.' \
      '--copy-data copies the legacy realtime rows after Flyway creates the destination tables.' \
      'Stop writes to the original and destination tables before copying.'
    exit 0
    ;;
  ''|--recover-root|--copy-data) ;;
  *) printf 'Unknown option: %s\n' "$mode" >&2; exit 2 ;;
esac

script_dir=$(cd "$(dirname "$0")" && pwd)
cd "$script_dir/../../.."

if [[ "$mode" != --copy-data ]]; then
  if [[ -z ${REALTIME_DB_PASSWORD:-} ]]; then
    read -rsp 'Realtime MySQL account password: ' REALTIME_DB_PASSWORD
    printf '\n'
  fi
  [[ -n "$REALTIME_DB_PASSWORD" ]] || { printf '%s\n' 'A realtime MySQL account password is required.' >&2; exit 2; }
  export REALTIME_DB_PASSWORD
fi

if [[ -z ${MOPL_LOCAL_MYSQL_ROOT_PASSWORD:-} ]]; then
  prompt='Current local MySQL root password: '
  if [[ "$mode" == --recover-root ]]; then
    prompt='New local MySQL root password: '
  fi
  read -rsp "$prompt" MOPL_LOCAL_MYSQL_ROOT_PASSWORD
  printf '\n'
fi
[[ -n "$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" && "$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" != *$'\n'* && "$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" != *$'\r'* ]] || {
  printf '%s\n' 'A non-empty, single-line MySQL root password is required.' >&2
  exit 2
}
export MOPL_LOCAL_MYSQL_ROOT_PASSWORD

if [[ "$mode" == --recover-root ]]; then
  docker compose stop mysql
  recovery_status=0
  docker compose run --rm --no-deps -T -e MOPL_LOCAL_MYSQL_ROOT_PASSWORD --entrypoint /bin/bash mysql -s <<'RECOVERY' || recovery_status=$?
set -eu
[[ -d /var/lib/mysql/mysql ]] || { printf '%s\n' 'An initialized local MySQL volume is required.' >&2; exit 1; }

recovery_dir=$(mktemp -d)
mysql_pid=
cleanup() {
  if [[ -n "$mysql_pid" ]]; then
    kill -TERM "$mysql_pid" 2>/dev/null || true
    wait "$mysql_pid" 2>/dev/null || true
  fi
  rm -rf -- "$recovery_dir"
}
trap cleanup EXIT

password=${MOPL_LOCAL_MYSQL_ROOT_PASSWORD//\'/\'\'}
umask 077
printf "SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';\nALTER USER 'root'@'localhost' IDENTIFIED BY '%s';\n" "$password" \
  > "$recovery_dir/reset.sql"
chown -R mysql:mysql "$recovery_dir"
/usr/local/bin/docker-entrypoint.sh mysqld --skip-networking --socket="$recovery_dir/mysql.sock" \
  --init-file="$recovery_dir/reset.sql" &
mysql_pid=$!

for ((attempt = 0; attempt < 60; attempt++)); do
  if MYSQL_PWD="$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" mysql --protocol=socket --socket="$recovery_dir/mysql.sock" \
    --user=root --execute='SELECT 1' >/dev/null 2>&1; then
    exit 0
  fi
  kill -0 "$mysql_pid" 2>/dev/null || break
  sleep 1
done
printf '%s\n' 'MySQL did not accept the new root password.' >&2
exit 1
RECOVERY
  if [[ "$recovery_status" -ne 0 ]]; then
    docker compose up -d mysql
    exit "$recovery_status"
  fi
fi

docker compose up -d --wait --wait-timeout 300 mysql
if [[ "$mode" == --copy-data ]]; then
  docker compose exec -T -e MOPL_LOCAL_MYSQL_ROOT_PASSWORD mysql bash -ec '
    MYSQL_PWD="$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" mysql --protocol=socket --user=root --database="$MYSQL_DATABASE"
  ' < "$script_dir/migrate-realtime-data.sql"
  exit
fi

docker compose exec -T -e MOPL_LOCAL_MYSQL_ROOT_PASSWORD -e REALTIME_DB_PASSWORD mysql bash -s < "$script_dir/init-realtime.sh"

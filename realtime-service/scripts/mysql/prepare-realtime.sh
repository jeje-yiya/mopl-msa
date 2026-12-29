#!/bin/bash
set -euo pipefail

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
      '--recover-root stops local MySQL, resets the root password for localhost and % (if present), and prepares the database.' \
      '--copy-data copies the legacy realtime rows after Flyway creates the destination tables.' \
      'Copying requires a different source schema and stops if rows with the same ID contain different values.' \
      'Copying keeps existing destination follows for matching pairs.' \
      'For a new follow pair, copying prefers the earliest timestamped row and uses the lowest ID for ties or missing timestamps.' \
      'Stop writes to the original and destination tables before copying.'
    exit 0
    ;;
  ''|--recover-root|--copy-data) ;;
  *) printf 'Unknown option: %s\n' "$mode" >&2; exit 2 ;;
esac

script_dir=$(cd "$(dirname "$0")" && pwd)
cd "$script_dir/../../.."

docker compose config --format json mysql | bash "$script_dir/mysql-entrypoint.sh" --check-compose-config

if [[ "$mode" != --copy-data ]]; then
  if [[ -z ${REALTIME_DB_PASSWORD:-} ]]; then
    IFS= read -rsp 'Realtime MySQL account password: ' REALTIME_DB_PASSWORD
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
  IFS= read -rsp "$prompt" MOPL_LOCAL_MYSQL_ROOT_PASSWORD
  printf '\n'
fi
[[ -n "$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" && "$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" != *$'\n'* && "$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" != *$'\r'* ]] || {
  printf '%s\n' 'A non-empty, single-line MySQL root password is required.' >&2
  exit 2
}
export MOPL_LOCAL_MYSQL_ROOT_PASSWORD

if [[ "$mode" == --recover-root ]]; then
  mysql_state=
  mysql_containers=$(docker compose ps --all --quiet mysql)
  while IFS= read -r container; do
    [[ -n "$container" ]] || continue
    container_state=$(docker inspect --format '{{index .Config.Labels "com.docker.compose.oneoff"}} {{.State.Status}}' "$container")
    case "$container_state" in
      'True created'|'True exited'|'True dead') continue ;;
      'True '*)
        printf '%s\n' 'Stop the active one-off MySQL container before recovering the root password.' >&2
        exit 1
        ;;
    esac
    if [[ -n "$mysql_state" ]]; then
      printf '%s\n' 'Root password recovery requires a single MySQL service container.' >&2
      exit 1
    fi
    mysql_state=${container_state#* }
  done <<< "$mysql_containers"
  case "$mysql_state" in
    running) docker compose stop mysql ;;
    ''|created|exited|dead) ;;
    paused)
      printf '%s\n' 'MySQL is paused. Run docker compose unpause mysql before recovering the root password.' >&2
      exit 1
      ;;
    *)
      printf 'MySQL is not ready for root password recovery (state: %s). Stop MySQL and retry.\n' "$mysql_state" >&2
      exit 1
      ;;
  esac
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
{
  printf '%s\n' "SET SESSION sql_mode = 'NO_BACKSLASH_ESCAPES';"
  printf "ALTER USER IF EXISTS 'root'@'localhost' IDENTIFIED BY '%s', 'root'@'%%' IDENTIFIED BY '%s';\n" \
    "$password" "$password"
} > "$recovery_dir/reset.sql"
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
    if [[ "$mysql_state" == running ]] && ! docker compose start mysql; then
      printf '%s\n' 'MySQL was running before recovery. Start it again with docker compose start mysql.' >&2
    fi
    exit "$recovery_status"
  fi
  printf '%s\n' 'The local MySQL root password was reset.'
fi

docker compose up -d --wait --wait-timeout 300 mysql
if [[ "$mode" == --copy-data ]]; then
  docker compose exec -T -e MOPL_LOCAL_MYSQL_ROOT_PASSWORD mysql bash -ec '
    bash /usr/local/bin/mopl-mysql-entrypoint.sh --check-names
    destination=${REALTIME_DB_NAME:-mopl_realtime}
    copy_sql=$(cat)
    MYSQL_PWD="$MOPL_LOCAL_MYSQL_ROOT_PASSWORD" mysql --protocol=socket --user=root --database="$MYSQL_DATABASE" \
      <<< "${copy_sql//mopl_realtime/$destination}"
  ' < "$script_dir/migrate-realtime-data.sql"
  exit
fi

preparation_status=0
docker compose exec -T -e MOPL_LOCAL_MYSQL_ROOT_PASSWORD -e REALTIME_DB_PASSWORD \
  mysql bash -s < "$script_dir/init-realtime.sh" || preparation_status=$?
if [[ "$mode" == --recover-root && "$preparation_status" -ne 0 ]]; then
  printf '%s\n' 'Realtime database preparation failed. Retry preparation with the new MySQL root password.' >&2
fi
exit "$preparation_status"

#!/usr/bin/env bash
set -euo pipefail

if (( $# > 1 )); then
    printf '%s\n' 'Specify at most one option. Use --help for usage.' >&2
    exit 2
fi

case "${1:-}" in
    '') ;;
    --help|-h)
        printf '%s\n' 'Usage: bash user-service/scripts/mysql/prepare-user.sh' \
            'Prepare mopl_user using the same USER_DB_PASSWORD as user-service.'
        exit 0
        ;;
    *)
        printf 'Unknown option: %s\n' "$1" >&2
        exit 2
        ;;
esac

script_dir=$(cd "$(dirname "$0")" && pwd)
cd "$script_dir/../../.."

docker compose up -d --wait --wait-timeout 300 mysql

if [[ -z ${MOPL_LOCAL_MYSQL_ROOT_PASSWORD:-} ]]; then
    printf '%s\n' 'For a new MySQL volume, find the generated root password with docker compose logs mysql.'
    read -rsp 'Current local MySQL root password: ' MOPL_LOCAL_MYSQL_ROOT_PASSWORD
    printf '\n'
fi
if [[ -z $MOPL_LOCAL_MYSQL_ROOT_PASSWORD ]]; then
    printf '%s\n' 'A MySQL root password is required.' >&2
    exit 2
fi
export MOPL_LOCAL_MYSQL_ROOT_PASSWORD

if [[ -z ${USER_DB_PASSWORD:-} ]]; then
    read -rsp 'User service MySQL account password (USER_DB_PASSWORD): ' USER_DB_PASSWORD
    printf '\n'
fi
if [[ -z $USER_DB_PASSWORD ]]; then
    printf '%s\n' 'A user service MySQL account password is required.' >&2
    exit 2
fi
export USER_DB_PASSWORD

docker compose exec -T -e MOPL_LOCAL_MYSQL_ROOT_PASSWORD -e USER_DB_PASSWORD mysql bash -s < "$script_dir/init-user.sh"

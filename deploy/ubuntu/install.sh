#!/usr/bin/env bash
set -euo pipefail
umask 077

[[ $EUID == 0 ]] || { echo "Run this installer with sudo." >&2; exit 1; }
cd -- "$(dirname -- "$0")"

readonly config_dir=/etc/odyssey
readonly postgres=postgres-postgres-1
readonly github_repo_api=https://api.github.com/repos/seulgae/seulgae-odyssey
install -d -m 0700 "$config_dir"

github_status() {
    printf 'Authorization: Bearer %s\n' "$github_token" |
        curl --silent --show-error --max-time 15 --output /dev/null --write-out '%{http_code}' \
            --header @- "$github_repo_api/$1"
}

if [[ ! -s $config_dir/github-token ]]; then
    echo 'Create a fine-grained token at https://github.com/settings/personal-access-tokens/new'
    echo 'Select seulgae/seulgae-odyssey with Contents: Read and Actions: Read.'
    while true; do
        read -rsp 'Paste the github_pat_ token (input is hidden, Ctrl+C cancels): ' github_token </dev/tty
        printf '\n'
        if [[ ! $github_token =~ ^[[:space:]]*(github_pat_[[:alnum:]_]+)[[:space:]]*$ ]]; then
            echo 'Paste the full generated token beginning with github_pat_.' >&2
            continue
        fi
        github_token=${BASH_REMATCH[1]}
        if ! contents_status=$(github_status 'git/ref/heads/main') ||
            ! actions_status=$(github_status 'actions/workflows?per_page=1'); then
            echo 'Could not reach the GitHub API. Re-run the installer after checking connectivity.' >&2
            exit 1
        fi
        if [[ $contents_status == 200 && $actions_status == 200 ]]; then
            printf '%s\n' "$github_token" >"$config_dir/github-token"
            unset github_token BASH_REMATCH
            break
        fi
        echo "GitHub denied the check (Contents HTTP $contents_status, Actions HTTP $actions_status)." >&2
        echo 'Check the token expiry, selected repository, and read permissions, then paste the token again.' >&2
    done
fi

# 새 Nginx 설치에서는 패키지 기본 사이트가 모든 인터페이스의 80 포트를 열지 않게 한다.
if ! command -v nginx >/dev/null && [[ ! -e /etc/nginx/sites-enabled/default && ! -L /etc/nginx/sites-enabled/default ]]; then
    install -d -m 0755 /etc/nginx/sites-enabled
    ln -s /dev/null /etc/nginx/sites-enabled/default
fi
apt-get update
apt-get install -y openjdk-17-jre-headless nginx gh jq curl openssl

if [[ ! -s $config_dir/odyssey.env ]]; then
    db_admin=$(docker exec "$postgres" printenv POSTGRES_USER)
    psql=(docker exec -i "$postgres" psql -X -v ON_ERROR_STOP=1 -U "$db_admin")
    exists=$("${psql[@]}" -At -d postgres -c "SELECT 1 FROM pg_database WHERE datname = 'odyssey_prod'")
    if [[ -z $exists ]]; then
        "${psql[@]}" -d postgres <create-production-db.sql
    fi
    tables=$("${psql[@]}" -At -d odyssey_prod -c "SELECT count(*) FROM pg_tables WHERE schemaname = 'odyssey'")
    if [[ $tables != 0 ]]; then
        echo "Existing Odyssey database has tables. Provide its credentials in $config_dir/odyssey.env." >&2
        exit 1
    fi

    app_password=$(openssl rand -hex 32)
    migrator_password=$(openssl rand -hex 32)
    printf '%s\n' "SET password_encryption = 'scram-sha-256';" \
        "\\password odyssey_prod_app" "$app_password" "$app_password" \
        "\\password odyssey_prod_migrator" "$migrator_password" "$migrator_password" |
        "${psql[@]}" -q -d odyssey_prod
    {
        printf '%s\n' 'DB_URL=jdbc:postgresql://127.0.0.1:5432/odyssey_prod'
        printf '%s\n' 'DB_USERNAME=odyssey_prod_app' "DB_PASSWORD=$app_password"
        printf '%s\n' 'DB_MIGRATOR_USERNAME=odyssey_prod_migrator' "DB_MIGRATOR_PASSWORD=$migrator_password"
    } >"$config_dir/.odyssey.env.pending"
    mv -Tf "$config_dir/.odyssey.env.pending" "$config_dir/odyssey.env"
fi

if ! id odyssey >/dev/null 2>&1; then
    useradd --system --user-group --no-create-home --shell /usr/sbin/nologin odyssey
fi
install -d -m 0755 /srv/odyssey /srv/odyssey/releases /usr/local/lib/odyssey
install -m 0755 odyssey-deploy.sh /usr/local/lib/odyssey/odyssey-deploy.sh
install -m 0644 odyssey.service odyssey-deploy.service odyssey-deploy.timer /etc/systemd/system/
install -m 0644 nginx-odyssey.conf /etc/nginx/conf.d/odyssey.conf
nginx -t
systemctl enable --now nginx
systemctl reload nginx
systemctl daemon-reload
systemctl enable odyssey.service

echo "Installation complete. Start odyssey-deploy.service after the first main build succeeds."

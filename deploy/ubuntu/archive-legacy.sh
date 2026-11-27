#!/usr/bin/env bash
set -euo pipefail
umask 077

[[ $EUID == 0 ]] || { echo 'Run this script with sudo.' >&2; exit 1; }

readonly image_timer=odyssey-images-deploy.timer
readonly image_service=odyssey-images-deploy.service
readonly app_dir=/opt/homeserver/apps/seulgae-odyssey
readonly nginx_config=/etc/nginx/conf.d/odyssey.conf
readonly archive_root=/opt/homeserver/backups/odyssey-legacy

check_docker() {
    systemctl is-active --quiet "$image_timer"
    systemctl show "$image_service" -p ExecStart --value | grep -F "$app_dir/odyssey-images-deploy.sh" >/dev/null
    docker inspect --format '{{index .Config.Labels "com.docker.compose.project.config_files"}} {{.State.Status}}' \
        odyssey-frontend-1 odyssey-backend-1 |
        awk -v expected="$app_dir/compose.images.yml running" '$0 == expected { count++ } END { exit count != 2 }'
    curl -fsS --max-time 5 http://127.0.0.1:18085/actuator/health | jq -e '.status == "UP"' >/dev/null
    curl -fsS --max-time 5 https://seulgae-home-server.tailac4b36.ts.net:8443/api/v1/health | jq -e '.status == "UP"' >/dev/null
}

check_docker
for unit in odyssey.service odyssey-deploy.service odyssey-deploy.timer; do
    state=$(systemctl show "$unit" -p ActiveState --value)
    [[ $state == inactive || $state == failed ]] || { echo "Legacy unit still active: $unit" >&2; exit 1; }
done
if [[ -f $nginx_config ]]; then
    systemctl is-active --quiet nginx
    grep -Eq '^[[:space:]]*listen 127\.0\.0\.1:18083;' "$nginx_config"
    grep -Eq '^[[:space:]]*root /srv/odyssey/current/web;' "$nginx_config"
fi

install -d -m 0700 "$archive_root"
archive=$(mktemp -d "$archive_root/archive.XXXXXXXX")
moved=()

restore_on_failure() {
    local status=$? path index
    if (( status == 0 )); then
        return
    fi
    set +e
    for (( index=${#moved[@]}-1; index>=0; index-- )); do
        path=${moved[index]}
        mv -T -- "$archive$path" "$path"
    done
    systemctl daemon-reload
    if [[ -f $nginx_config ]]; then
        nginx -t && systemctl reload nginx
    fi
    exit "$status"
}
trap restore_on_failure EXIT

for path in "$nginx_config" \
    /etc/systemd/system/odyssey.service /etc/systemd/system/odyssey-deploy.service \
    /etc/systemd/system/odyssey-deploy.timer /srv/odyssey /usr/local/lib/odyssey \
    /opt/homeserver/apps/.odyssey-cicd-bootstrap; do
    if [[ -e $path || -L $path ]]; then
        install -d -m 0700 "$archive$(dirname -- "$path")"
        mv -T -- "$path" "$archive$path"
        moved+=("$path")
    fi
done
systemctl daemon-reload
if [[ -f $archive$nginx_config ]]; then
    nginx -t
    systemctl reload nginx
fi
check_docker
echo "Archived legacy Odyssey deployment in $archive."

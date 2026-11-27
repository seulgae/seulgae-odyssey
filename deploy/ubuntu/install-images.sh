#!/usr/bin/env bash
set -euo pipefail
umask 077

[[ $EUID == 0 ]] || { echo "Run this installer with sudo." >&2; exit 1; }
cd -- "$(dirname -- "$0")"
readonly app_dir=/opt/homeserver/apps/seulgae-odyssey
readonly old_state=/srv/odyssey/images
readonly state_dir=$app_dir/images
readonly service=odyssey-images-deploy.service
readonly timer=odyssey-images-deploy.timer
readonly unit_dir=/etc/systemd/system
test -s /etc/odyssey/odyssey.env
test -s /etc/odyssey/github-token
docker compose version >/dev/null

if [[ ! -s /etc/odyssey/ghcr-token ]]; then
    read -rsp 'GitHub classic token with read:packages: ' token </dev/tty
    printf '\n'
    [[ $token =~ ^[[:space:]]*(ghp_[[:alnum:]_]+)[[:space:]]*$ ]] ||
        { echo 'Expected a classic GitHub token beginning with ghp_.' >&2; exit 1; }
    printf '%s\n' "${BASH_REMATCH[1]}" >/etc/odyssey/ghcr-token
    unset token BASH_REMATCH
fi

test ! -L "$app_dir"
test ! -L "$state_dir"
install -d -m 0755 "$app_dir"
install -d -m 0700 "$state_dir"
install -m 0755 odyssey-images-deploy.sh "$app_dir/"
install -m 0644 compose.images.yml "$app_dir/"

previous_unit=$(mktemp)
timer_running=false
if [[ -f $unit_dir/$service ]]; then
    cp -- "$unit_dir/$service" "$previous_unit"
fi
if systemctl is-active --quiet "$timer"; then
    timer_running=true
fi

finish() {
    status=$?
    if (( status != 0 )) && [[ -s $previous_unit ]]; then
        install -m 0644 "$previous_unit" "$unit_dir/$service"
        systemctl daemon-reload
    fi
    if [[ $timer_running == true ]]; then
        systemctl start "$timer" || status=1
    fi
    rm -f -- "$previous_unit"
    exit "$status"
}
trap finish EXIT
if [[ $timer_running == true ]]; then
    systemctl stop "$timer"
fi

if [[ -d $old_state ]] &&
    { [[ ! -e $state_dir/current.env ]] || grep -Fq '/usr/local/lib/odyssey/odyssey-images-deploy.sh' "$previous_unit"; }; then
    exec 8>"$old_state/deploy.lock"
    flock -w 120 8
    if [[ -e $old_state/pending.env ]]; then
        echo 'The previous deployment has a pending release. Resolve it before migrating.' >&2
        exit 1
    fi
    if [[ -f $old_state/failed-sha ]]; then
        install -m 0600 "$old_state/failed-sha" "$state_dir/failed-sha"
    else
        rm -f -- "$state_dir/failed-sha"
    fi
    if [[ -s $old_state/current.env ]]; then
        install -m 0600 "$old_state/current.env" "$state_dir/current.env"
    fi
fi

install -m 0644 "$service" "$timer" "$unit_dir/"
systemctl daemon-reload
systemctl start "$service"
test -s "$state_dir/current.env"
curl -fsS --max-time 5 http://127.0.0.1:18085/actuator/health | jq -e '.status == "UP"' >/dev/null
curl -fsS --max-time 5 http://127.0.0.1:18084/api/v1/health | jq -e '.status == "UP"' >/dev/null
echo "Verified image deployment in $app_dir."

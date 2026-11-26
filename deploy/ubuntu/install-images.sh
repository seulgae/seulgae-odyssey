#!/usr/bin/env bash
set -euo pipefail
umask 077

[[ $EUID == 0 ]] || { echo "Run this installer with sudo." >&2; exit 1; }
cd -- "$(dirname -- "$0")"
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

install -d -m 0700 /srv/odyssey/images
install -d -m 0755 /usr/local/lib/odyssey
install -m 0755 odyssey-images-deploy.sh /usr/local/lib/odyssey/
install -m 0644 compose.images.yml /usr/local/lib/odyssey/
install -m 0644 odyssey-images-deploy.service odyssey-images-deploy.timer /etc/systemd/system/
systemctl daemon-reload
systemctl start odyssey-images-deploy.service
test -s /srv/odyssey/images/current.env
echo 'Verified image deployment. Odyssey container frontend is on 127.0.0.1:18084.'

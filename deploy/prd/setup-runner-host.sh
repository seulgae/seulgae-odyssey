#!/bin/bash
# 운영 서버(seulgae-lab)에서 한 번 실행한다: sudo bash setup-runner-host.sh
#  1. 예전 SSH 배포 경로(odyssey-deploy 계정, sudoers, /usr/local/sbin/odyssey-*, state/)를 지운다.
#  2. github-runner 가 운영 폴더의 compose·.env 를 읽고 secrets 폴더를 지나갈 수 있게 그룹 권한을 준다.
#     secrets 파일 자체는 root:10001 0440 그대로라 runner 가 내용을 읽지 못한다(마운트는 Docker 데몬이 한다).
#  3. 이 저장소 전용 self-hosted runner 를 등록하고 서비스로 띄운다.
#     등록 토큰은 미리 /tmp/odyssey-runner.token 에 둔다(1시간 유효, 실행 후 지운다).
set -euo pipefail

readonly root=/var/lib/seulgae-odyssey
readonly runner_user=github-runner
readonly runner_dir=/opt/seulgae-lab/runner/odyssey-runner
readonly existing_runner=/opt/seulgae-lab/runner/actions-runner
readonly token_file=/tmp/odyssey-runner.token
readonly repo_url=https://github.com/seulgae/seulgae-odyssey

fail() { echo "$*" >&2; exit 1; }
[[ $EUID == 0 && $(hostname -s) == seulgae-lab ]] || fail 'seulgae-lab 에서 sudo 로 실행하세요.'
id "$runner_user" >/dev/null 2>&1 || fail "$runner_user 계정이 없습니다."
[[ -d $root/control && -d $root/secrets && -f $root/.env ]] || fail "$root 구성이 예상과 다릅니다."

echo '== 1. 예전 SSH 배포 경로 정리'
if id odyssey-deploy >/dev/null 2>&1; then userdel odyssey-deploy; fi
rm -rf /home/odyssey-deploy "$root/state"
rm -f /etc/sudoers.d/odyssey-deploy /usr/local/sbin/odyssey-apply-release /usr/local/sbin/odyssey-ssh-deploy
visudo -c >/dev/null

echo '== 2. runner 읽기 권한'
chgrp "$runner_user" "$root" "$root/control" "$root/secrets" "$root/.env" "$root/control/compose.yaml"
chmod 0750 "$root" "$root/control" "$root/secrets"
chmod 0640 "$root/.env" "$root/control/compose.yaml"

echo '== 3. 오디세이 runner 등록'
if [[ -f $runner_dir/.runner ]]; then
    echo '이미 등록돼 있어 건너뜁니다.'
else
    [[ -s $token_file ]] || fail "$token_file 에 등록 토큰이 없습니다."
    token=$(<"$token_file")
    rm -f -- "$token_file"
    version=$("$existing_runner/bin/Runner.Listener" --version)
    [[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "runner 버전을 읽지 못했습니다: $version"
    install -d -o "$runner_user" -g "$runner_user" -m 0750 "$runner_dir"
    curl -fsSL "https://github.com/actions/runner/releases/download/v$version/actions-runner-linux-x64-$version.tar.gz" |
        runuser -u "$runner_user" -- tar -xz -C "$runner_dir"
    runuser -u "$runner_user" -- bash -c 'cd "$1" && ./config.sh --unattended --url "$2" --token "$3" \
        --name seulgae-lab --labels seulgae-lab --work _work --replace' _ "$runner_dir" "$repo_url" "$token"
    (cd "$runner_dir" && ./svc.sh install "$runner_user" && ./svc.sh start)
fi

echo '== 확인'
runuser -u "$runner_user" -- docker compose -p odyssey --project-directory "$root/control" \
    --env-file "$root/.env" -f "$root/control/compose.yaml" ps
systemctl --no-pager --plain list-units 'actions.runner.*'

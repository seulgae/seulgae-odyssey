#!/usr/bin/env bash
set -euo pipefail

usage() {
    printf '사용법: %s {odyssey|stlab} [backend|frontend] [줄 수]\n' "${0##*/}"
}

if [[ ${1:-} == --help || ${1:-} == -h ]]; then
    usage
    exit 0
fi

case ${1:-} in
    odyssey)
        project=odyssey
        app_dir=/var/lib/seulgae-odyssey
        ;;
    stlab)
        project=seulgae-tech-lab
        app_dir=/opt/seulgae-lab/apps/seulgae-tech-lab
        ;;
    *)
        usage >&2
        exit 2
        ;;
esac

service=${2:-backend}
lines=${3:-100}
if [[ $# -gt 3 || ( $service != backend && $service != frontend ) || ! $lines =~ ^[0-9]+$ ]]; then
    usage >&2
    exit 2
fi

docker=(docker)
if (( EUID != 0 )); then
    docker=(sudo docker)
fi

# 배포 설정과 시크릿을 읽지 않고 실행 중인 Compose 컨테이너의 라벨을 확인한다.
rows=$("${docker[@]}" ps --all \
    --filter "label=com.docker.compose.project=$project" \
    --filter "label=com.docker.compose.service=$service" \
    --filter 'label=com.docker.compose.oneoff=False' \
    --format '{{.ID}} {{.Label "com.docker.compose.project.working_dir"}}')

while read -r container work_dir; do
    if [[ -n $container && ( $work_dir == "$app_dir" || $work_dir == "$app_dir/"* ) ]]; then
        printf '%s / %s [%s]\n' "$project" "$service" "$app_dir" >&2
        exec "${docker[@]}" logs --follow --timestamps --tail "$lines" "$container"
    fi
done <<< "$rows"

printf '%s에서 %s 컨테이너를 찾지 못했습니다.\n' "$app_dir" "$service" >&2
exit 1

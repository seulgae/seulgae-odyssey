#!/bin/bash
set -euo pipefail
umask 077

readonly root=/opt/seulgae-lab/apps/seulgae-odyssey
readonly state=$root/state
readonly repo=seulgae/seulgae-odyssey
readonly api=https://api.github.com/repos/$repo

fail() { echo "$*" >&2; exit 1; }
request_run=${1:-}
request_sha=${2:-}
mode=${3:-deploy}
[[ $# -ge 2 && $# -le 3 && $request_run =~ ^[1-9][0-9]*$ && $request_sha =~ ^[0-9a-f]{40}$ ]] ||
    fail 'Expected a CI run ID and SHA.'
[[ $mode == deploy || $mode == baseline ]] || fail 'Invalid mode.'
[[ -f $root/.env ]] || fail 'Missing root-managed .env.'
[[ $mode == baseline || -f $state/baseline-verified ]] || fail 'Complete the approved baseline verification first.'
[[ ! -f $state/recovery-required ]] || fail 'Resolve the previous deployment failure first.'

exec 9>"$state/deploy.lock"
flock -w 120 9 || fail 'Another Odyssey deployment is active.'
[[ ! -f $state/recovery-required ]] || fail 'Resolve the previous deployment failure first.'
stage=$(mktemp -d "$state/.release.XXXXXXXX")
trap 'rm -rf -- "$stage"' EXIT
mkdir "$stage/docker"
export DOCKER_CONFIG="$stage/docker"

api_get() { curl -fsS --max-time 30 -H 'Accept: application/vnd.github+json' "$api/$1"; }
main_sha() { api_get 'git/ref/heads/main' | jq -er '.object.sha'; }
[[ $(main_sha) == "$request_sha" ]] || fail 'Deployment request is no longer the head of main.'
workflow_id=$(api_get 'actions/workflows/ci.yml' | jq -er '.id')
api_get "actions/runs/$request_run" |
    jq -e --arg repo "$repo" --arg sha "$request_sha" --argjson workflow "$workflow_id" \
        '.head_repository.full_name == $repo and .head_sha == $sha and
        .head_branch == "main" and .event == "push" and .conclusion == "success" and
        .workflow_id == $workflow' >/dev/null || fail 'Unverified CI run.'
tag="odyssey-$request_sha"
[[ $(api_get "git/ref/tags/$tag" | jq -er 'select(.object.type == "commit") | .object.sha') == "$request_sha" ]] ||
    fail 'Release tag does not match the commit.'
asset="https://github.com/$repo/releases/download/$tag/images.json"
api_get "releases/tags/$tag" | jq -e --arg asset "$asset" \
    '.draft == false and any(.assets[]; .name == "images.json" and .browser_download_url == $asset)' >/dev/null ||
    fail 'Release manifest is unavailable.'
curl -fsSL --max-time 30 "$asset" -o "$stage/images.json"
jq -e --arg sha "$request_sha" --arg run "$request_run" '.sha == $sha and .run_id == $run' "$stage/images.json" >/dev/null ||
    fail 'Release manifest does not match CI.'
schema=$(jq -er '.schema' "$stage/images.json")
[[ $schema =~ ^[1-9][0-9]*$ ]] || fail 'Invalid schema version.'
for service in backend frontend migration; do
    ref=$(jq -er --arg service "$service" '.[$service]' "$stage/images.json")
    [[ $ref =~ ^ghcr\.io/seulgae/seulgae-odyssey-$service@sha256:[0-9a-f]{64}$ ]] || fail 'Invalid image digest.'
    printf '%s_IMAGE=%s\n' "${service^^}" "$ref" >> "$stage/candidate.env"
done
printf 'DEPLOYED_SHA=%s\nSCHEMA_VERSION=%s\n' "$request_sha" "$schema" >> "$stage/candidate.env"

if [[ -f $root/secrets/ghcr-token ]]; then
    ghcr_user=$(<"$root/secrets/ghcr-user")
    docker login ghcr.io --username "$ghcr_user" --password-stdin <"$root/secrets/ghcr-token"
fi

compose() {
    local env_file=$1
    shift
    docker compose --env-file "$root/.env" --env-file "$env_file" -f "$root/control/compose.yaml" "$@"
}

candidate=$stage/candidate.env
compose "$candidate" --profile migration pull backend frontend migration
[[ $(main_sha) == "$request_sha" ]] || fail 'A newer main commit arrived while pulling.'

if [[ $mode == baseline ]]; then
    [[ $schema == 8 && ! -e $state/current.env && ! -e $state/baseline-verified ]] ||
        fail 'Baseline requires a verified V8 release and an uninitialized deployment.'
    compose "$candidate" run --rm --no-deps migration baseline
    printf '%s\n' "$request_sha" >"$stage/baseline"
    mv -T "$stage/baseline" "$state/baseline-verified"
    exit 0
fi

if [[ -f $state/current.env ]] && grep -Fxq "DEPLOYED_SHA=$request_sha" "$state/current.env"; then
    echo 'Release already deployed.'
    exit 0
fi

port=$(compose "$candidate" config --format json | jq -er '.services.frontend.ports[0] | select(.host_ip == "127.0.0.1") | .published')
[[ $port =~ ^[0-9]{1,5}$ ]] || fail 'Invalid loopback frontend port.'
healthy() {
    local env_file=$1
    for ((attempt = 0; attempt < 45; attempt++)); do
        if compose "$env_file" exec -T backend wget -q -T 2 -O - http://127.0.0.1:8080/actuator/health |
            jq -e '.status == "UP"' >/dev/null &&
            curl -fsS --max-time 2 "http://127.0.0.1:$port/api/v1/health" | jq -e '.status == "UP"' >/dev/null &&
            curl -fsS --max-time 2 -o /dev/null "http://127.0.0.1:$port/todos"; then
            return 0
        fi
        sleep 2
    done
    return 1
}

cp "$candidate" "$state/recovery-required"
compose "$candidate" run --rm --no-deps migration deploy || fail 'Migration failed. App containers were not replaced.'

if compose "$candidate" up -d --pull never backend frontend && healthy "$candidate"; then
    mv -Tf "$candidate" "$state/current.env"
    rm -f "$state/recovery-required"
    echo "Deployed $request_sha from GitHub Actions run $request_run."
elif [[ -f $state/current.env ]] && grep -Fxq "SCHEMA_VERSION=$schema" "$state/current.env" &&
    compose "$state/current.env" up -d --pull never backend frontend && healthy "$state/current.env"; then
    rm -f "$state/recovery-required"
    fail 'New release failed health checks. Restored the preceding compatible images.'
else
    fail 'New release failed health checks. Review recovery state and schema compatibility.'
fi

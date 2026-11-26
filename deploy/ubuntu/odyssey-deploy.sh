#!/usr/bin/env bash
set -euo pipefail

readonly repo=seulgae/seulgae-odyssey
readonly base=/srv/odyssey
readonly service=odyssey.service
export GH_TOKEN
GH_TOKEN=$(<"${CREDENTIALS_DIRECTORY:?}/github-token")
[[ -n $GH_TOKEN ]]

exec 9>"$base/deploy.lock"
flock -n 9 || exit 0

stage=$(mktemp -d "$base/.deploy.XXXXXXXX")
trap 'rm -rf -- "$stage"' EXIT

switch_link() {
    ln -s -- "$1" "$stage/link"
    mv -Tf -- "$stage/link" "$2"
}

wait_for_health() {
    local attempt
    for ((attempt = 0; attempt < 45; attempt++)); do
        if curl -fsS --max-time 2 http://127.0.0.1:8080/actuator/health 2>/dev/null |
            jq -e '.status == "UP"' >/dev/null; then
            return 0
        fi
        sleep 2
    done
    return 1
}

activate() {
    systemctl restart "$service" && wait_for_health
}

restore() {
    if [[ -n $previous ]]; then
        switch_link "$previous" "$base/current"
        activate
    else
        systemctl stop "$service" || return
        rm -f -- "$base/current"
    fi
}

main_sha() {
    gh api "repos/$repo/git/ref/heads/main" --jq '.object.sha'
}

previous=$(readlink "$base/last-good" || true)
current=$(readlink "$base/current" || true)
if [[ $current != "$previous" ]]; then
    echo "Recovering the last confirmed release before checking GitHub."
    restore
fi

sha=$(main_sha)
[[ $sha =~ ^[0-9a-f]{40}$ ]]
release="releases/$sha"
if [[ $release == "$previous" || $(cat "$base/failed-sha" 2>/dev/null || true) == "$sha" ]]; then
    exit 0
fi

run_id=$(gh api --method GET "repos/$repo/actions/workflows/ci.yml/runs" \
    -f branch=main -f event=push -f head_sha="$sha" -f status=success -F per_page=1 \
    --jq '.workflow_runs[0].id // empty')
[[ -n $run_id ]] || exit 0
[[ $run_id =~ ^[0-9]+$ ]]

if [[ ! -d $base/$release ]]; then
    gh run download "$run_id" --repo "$repo" --name "odyssey-$sha" --dir "$stage/payload"
    test -s "$stage/payload/app.jar"
    test -s "$stage/payload/web/index.html"
    mv -T -- "$stage/payload" "$base/$release"
fi

# 다운로드 도중 main이 변경됐으면 다음 타이머 실행에서 다시 조회한다.
latest=$(main_sha)
[[ $latest == "$sha" ]] || exit 0

switch_link "$release" "$base/current"
if activate; then
    switch_link "$release" "$base/last-good"
    rm -f -- "$base/failed-sha"
    echo "Deployed $sha from GitHub Actions run $run_id."
    exit 0
fi

printf '%s\n' "$sha" >"$stage/failed-sha"
mv -Tf -- "$stage/failed-sha" "$base/failed-sha"
echo "Health check failed for $sha. Restoring the last confirmed release." >&2
if ! restore; then
    echo "The previous release did not recover. Review the service log and database schema." >&2
fi
exit 1

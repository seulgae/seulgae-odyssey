#!/usr/bin/env bash
set -euo pipefail

readonly repo=seulgae/seulgae-odyssey
readonly app_dir=/opt/homeserver/apps/seulgae-odyssey
readonly base=$app_dir/images
readonly compose_file=$app_dir/compose.images.yml
export GH_TOKEN
GH_TOKEN=$(<"${CREDENTIALS_DIRECTORY:?}/github-token")
[[ -n $GH_TOKEN ]]

exec 9>"$base/deploy.lock"
flock -n 9 || exit 0
stage=$(mktemp -d "$base/.deploy.XXXXXXXX")
trap 'rm -rf -- "$stage"' EXIT
mkdir "$stage/docker"
compose=(docker --config "$stage/docker" compose -p odyssey -f "$compose_file")

healthy() {
    local attempt
    for ((attempt = 0; attempt < 45; attempt++)); do
        if curl -fsS --max-time 2 http://127.0.0.1:18085/actuator/health 2>/dev/null |
            jq -e '.status == "UP"' >/dev/null &&
            curl -fsS --max-time 2 http://127.0.0.1:18084/api/v1/health 2>/dev/null |
            jq -e '.status == "UP"' >/dev/null &&
            curl -fsS --max-time 2 -o /dev/null http://127.0.0.1:18084/todos; then
            return 0
        fi
        sleep 2
    done
    return 1
}

restore() {
    if [[ -s $base/current.env ]]; then
        "${compose[@]}" --env-file "$base/current.env" up -d --pull never && healthy || return 1
    else
        "${compose[@]}" --env-file "$base/pending.env" down || return 1
    fi
    rm -f "$base/pending.env"
}

main_sha() {
    gh api "repos/$repo/git/ref/heads/main" --jq '.object.sha'
}

if [[ -s $base/pending.env ]]; then
    echo "Recovering the last confirmed deployment."
    restore
fi

sha=$(main_sha)
[[ $sha =~ ^[0-9a-f]{40}$ ]]
if [[ -f $base/current.env ]] && grep -qx "DEPLOYED_SHA=$sha" "$base/current.env"; then
    exit 0
fi
[[ $(cat "$base/failed-sha" 2>/dev/null || true) != "$sha" ]] || exit 0

run_id=$(gh api --method GET "repos/$repo/actions/workflows/ci.yml/runs" \
    -f branch=main -f event=push -f head_sha="$sha" -f status=success -F per_page=1 \
    --jq '.workflow_runs[0].id // empty')
[[ -n $run_id ]] || exit 0
[[ $run_id =~ ^[0-9]+$ ]]

gh run download "$run_id" --repo "$repo" --name "odyssey-images-$sha" --dir "$stage"
jq -e --arg sha "$sha" --arg run "$run_id" '.sha == $sha and .run_id == $run' "$stage/images.json" >/dev/null
backend=$(jq -er '.backend' "$stage/images.json")
frontend=$(jq -er '.frontend' "$stage/images.json")
[[ $backend =~ ^ghcr\.io/seulgae/seulgae-odyssey-backend@sha256:[0-9a-f]{64}$ ]]
[[ $frontend =~ ^ghcr\.io/seulgae/seulgae-odyssey-frontend@sha256:[0-9a-f]{64}$ ]]
printf '%s\n' "BACKEND_IMAGE=$backend" "FRONTEND_IMAGE=$frontend" "DEPLOYED_SHA=$sha" >"$stage/candidate.env"

docker --config "$stage/docker" login ghcr.io --username seulgae --password-stdin <"$CREDENTIALS_DIRECTORY/ghcr-token"
"${compose[@]}" --env-file "$stage/candidate.env" pull
latest=$(main_sha)
[[ $latest == "$sha" ]] || exit 0

mv -T "$stage/candidate.env" "$base/pending.env"
if "${compose[@]}" --env-file "$base/pending.env" up -d --pull never && healthy; then
    mv -Tf "$base/pending.env" "$base/current.env"
    rm -f "$base/failed-sha"
    echo "Deployed $sha from GitHub Actions run $run_id."
    exit 0
fi

printf '%s\n' "$sha" >"$stage/failed-sha"
mv -Tf "$stage/failed-sha" "$base/failed-sha"
echo "Health check failed for $sha. Restoring the last confirmed images." >&2
restore
exit 1

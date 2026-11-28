#!/bin/bash
set -euo pipefail
umask 077

readonly root=/var/lib/seulgae-odyssey
readonly app_link=/opt/seulgae-lab/apps/seulgae-odyssey
readonly account=odyssey-deploy
readonly home_dir=/home/odyssey-deploy
source_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)

fail() { echo "$*" >&2; exit 1; }
[[ $EUID == 0 && $(hostname -s) == seulgae-lab && $# == 1 && -t 0 ]] ||
    fail 'Run interactively as root on seulgae-lab with the Odyssey ED25519 public key file.'
key=$(<"$1")
[[ $key != *$'\n'* ]] || fail 'Expected one public key.'
read -r type data _ <<< "$key"
[[ $type == ssh-ed25519 && $data =~ ^[A-Za-z0-9+/]+={0,2}$ ]] || fail 'Expected an ED25519 public key.'
printf '%s\n' "$type $data" | ssh-keygen -lf /dev/stdin >/dev/null

protected_path() {
    local path=$1
    [[ ! -L $path && -e $path && $(stat -c %u "$path") == 0 ]] || fail "Untrusted path: $path"
    (( (8#$(stat -c %a "$path") & 022) == 0 )) || fail "Non-root writable path: $path"
}

for path in /var /var/lib /home /usr/local /usr/local/sbin /etc/sudoers.d; do
    protected_path "$path"
done
[[ -d /opt/seulgae-lab/apps && ! -L /opt/seulgae-lab && ! -L /opt/seulgae-lab/apps ]] ||
    fail 'Review the shared application directory.'
if [[ -e $app_link || -L $app_link ]]; then
    [[ -L $app_link && $(readlink "$app_link") == "$root" ]] ||
        fail 'Existing Odyssey app entry differs; inspect it before continuing.'
fi
for path in "$root" "$root/control" "$root/secrets" "$root/state"; do
    if [[ ! -e $path && ! -L $path ]]; then install -d -m 0700 "$path"; fi
    protected_path "$path"
done

install_file() {
    local source=$1 target=$2 mode=$3
    if [[ -e $target || -L $target ]]; then
        protected_path "$target"
        cmp -s "$source" "$target" || fail "Existing file differs; review before changing: $target"
    else
        install -o root -g root -m "$mode" -- "$source" "$target"
    fi
}

save_secret() {
    local name=$1 optional=$2 value target="$root/secrets/$1"
    if [[ -e $target || -L $target ]]; then
        protected_path "$target"
        [[ $(stat -c '%g %a' "$target") == '10001 440' ]] || fail "Review secret permissions for $name."
        return
    fi
    IFS= read -rsp "Production $name: " value
    printf '\n'
    [[ $optional == yes || -n $value ]] || fail 'A nonempty production credential is required.'
    printf '%s' "$value" >"$target"
    chown root:10001 "$target"
    chmod 0440 "$target"
}

install_file "$source_dir/compose.yaml" "$root/control/compose.yaml" 0600
if [[ -e $root/.env || -L $root/.env ]]; then
    protected_path "$root/.env"
else
    install -m 0600 "$source_dir/production.env.example" "$root/.env"
fi
save_secret odyssey_app.password no
save_secret odyssey_migrator.password no
save_secret kakao-client-secret yes

if ! id "$account" >/dev/null 2>&1; then
    useradd --no-create-home --home-dir "$home_dir" --shell /bin/bash "$account"
    install -d -o root -g root -m 0755 "$home_dir"
fi
[[ $(id -nG "$account") == "$account" ]] || fail 'The deployment account has unexpected groups.'
[[ $(getent passwd "$account" | cut -d: -f6) == "$home_dir" ]] || fail 'Unexpected home directory.'
protected_path "$home_dir"
if [[ ! -e $home_dir/.ssh && ! -L $home_dir/.ssh ]]; then install -d -m 0755 "$home_dir/.ssh"; fi
protected_path "$home_dir/.ssh"

tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
printf 'restrict,command="/usr/local/sbin/odyssey-ssh-deploy" %s %s\n' "$type" "$data" >"$tmp/authorized_keys"
printf '%s\n' 'odyssey-deploy ALL=(root) NOPASSWD: /usr/local/sbin/odyssey-apply-release ^[1-9][0-9]* [0-9a-f]{40}$' >"$tmp/sudoers"
visudo -cf "$tmp/sudoers"
install_file "$source_dir/ssh-deploy-gateway.sh" /usr/local/sbin/odyssey-ssh-deploy 0755
install_file "$source_dir/apply-release.sh" /usr/local/sbin/odyssey-apply-release 0755
install_file "$tmp/sudoers" /etc/sudoers.d/odyssey-deploy 0440
visudo -c
install_file "$tmp/authorized_keys" "$home_dir/.ssh/authorized_keys" 0644
if [[ ! -L $app_link ]]; then
    app_owner=$(stat -c %U /opt/seulgae-lab/apps)
    if [[ $app_owner == root ]]; then
        protected_path /opt/seulgae-lab
        protected_path /opt/seulgae-lab/apps
        ln -sT -- "$root" "$app_link"
    else
        runuser -u "$app_owner" -- ln -sT -- "$root" "$app_link"
    fi
fi
echo 'Odyssey host directories and restricted SSH deployment are ready.'

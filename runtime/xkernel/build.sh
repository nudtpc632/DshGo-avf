#!/usr/bin/env bash
# Builds the X-Kernel guest kernel for the DSHGO-AVF xkernel variant.
#
# Source is pinned in runtime/locks/xkernel.json (Gitee openkylin/x-kernel,
# agentos-dev branch). runtime/xkernel/avf_defconfig is copied into the
# checkout as .config: the exact configuration for the AVF guest (non-protected
# VM, one raw virtio-blk root, ns16550 console, vsock). Patches in
# runtime/xkernel/patches/ are applied in order; their hashes are pinned too.
#
# Outputs (--out directory):
#   kernel.bin    raw arm64 Image, copied into assets/runtime-avf/
#   kernel.json   commit/config/patch hashes and the built image's sha256
#
# Host tools: git, make, cargo/rustc (rust-toolchain.toml pins the version),
# rust-objcopy (cargo install cargo-binutils), python3. See runtime/xkernel/README.md.
#
# Environment overrides:
#   XKERNEL_SRC    existing checkout at the pinned commit (patches applied in place)
#   XKERNEL_REPO   default from the lock
#   XKERNEL_REF    commit to build; default from the lock
#   XKERNEL_CACHE  source cache; default runtime/.cache/xkernel
set -euo pipefail

HERE="$(CDPATH= cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(CDPATH= cd "$HERE/../.." && pwd)"
LOCK="$ROOT/runtime/locks/xkernel.json"
OUT="${XKERNEL_OUT:-$ROOT/runtime/out-vm/kernel}"
CACHE="${XKERNEL_CACHE:-$ROOT/runtime/.cache/xkernel}"

log() { printf '[xkernel] %s\n' "$*" >&2; }
die() { printf '[xkernel] error: %s\n' "$*" >&2; exit 1; }
sha256() { sha256sum "$1" | cut -d' ' -f1; }
lock_get() { python3 -I -c 'import json,sys; print(json.load(open(sys.argv[1]))[sys.argv[2]])' "$LOCK" "$1"; }

while [[ $# -gt 0 ]]; do
  case "$1" in
    --out) OUT="$2"; shift 2 ;;
    -h|--help) sed -n '2,20p' "$0"; exit 0 ;;
    *) die "unknown argument: $1" ;;
  esac
done

[[ -f "$LOCK" ]] || die "missing lock file: $LOCK"

# The committed defconfig and patches must stay in sync with the lock, the
# same way runtime/patches/pins.json pins the engine patches.
python3 -I - "$LOCK" "$ROOT" <<'PY'
import hashlib, json, os, sys
lock = json.load(open(sys.argv[1]))
root = sys.argv[2]
def check(rel, want):
    path = os.path.join(root, rel)
    got = hashlib.sha256(open(path, "rb").read()).hexdigest()
    if got != want:
        raise SystemExit(f"{rel}: sha256 {got} != locked {want}; update runtime/locks/xkernel.json")
check(lock["defconfig"], lock["defconfigSha256"])
for patch in lock["patches"]:
    check(patch["file"], patch["sha256"])
PY

for tool in git make cargo rustc rust-objcopy python3; do
  command -v "$tool" >/dev/null || die "missing host tool: $tool (see runtime/xkernel/README.md)"
done

repo="${XKERNEL_REPO:-$(lock_get repo)}"
ref="${XKERNEL_REF:-$(lock_get commit)}"

if [[ -n "${XKERNEL_SRC:-}" ]]; then
  src="$XKERNEL_SRC"
  [[ -d "$src/.git" ]] || die "XKERNEL_SRC is not a git checkout: $src"
else
  src="$CACHE/src-${ref:0:12}"
  mkdir -p "$CACHE"
  if [[ ! -d "$src/.git" ]]; then
    git init -q "$src"
    git -C "$src" remote add origin "$repo"
  else
    git -C "$src" remote set-url origin "$repo"
  fi
  log "fetching $repo @ ${ref:0:12}"
  git -C "$src" fetch --depth 1 -q origin "$ref"
  git -C "$src" checkout -q --detach FETCH_HEAD
  git -C "$src" reset --hard -q
  git -C "$src" clean -qfd -e target
fi

got="$(git -C "$src" rev-parse HEAD)"
[[ "$got" == "$ref" ]] || die "X-Kernel checkout is $got, expected $ref"

for patch in "$HERE"/patches/*.patch; do
  [[ -e "$patch" ]] || continue
  if git -C "$src" apply --check "$patch" 2>/dev/null; then
    log "applying ${patch#"$HERE"/}"
    git -C "$src" apply "$patch"
  elif git -C "$src" apply --reverse --check "$patch" 2>/dev/null; then
    log "already applied: ${patch#"$HERE"/}"
  else
    die "patch does not apply: $patch"
  fi
done

cp "$ROOT/$(lock_get defconfig)" "$src/.config"
log "building (make build)"
make -C "$src" build >&2

built="$src/target/xkmake/kplat-aarch64/release/kernel.bin"
[[ -f "$built" ]] || die "build produced no kernel.bin at $built"

mkdir -p "$OUT"
cp "$built" "$OUT/kernel.bin"
img_sha="$(sha256 "$OUT/kernel.bin")"
img_bytes="$(stat -c %s "$OUT/kernel.bin")"
python3 -I - "$OUT/kernel.json" "$ref" "$img_sha" "$img_bytes" "$LOCK" <<'PY'
import json, sys
out, commit, sha, size, lock_path = sys.argv[1:6]
lock = json.load(open(lock_path))
json.dump({
    "commit": commit,
    "repo": lock["repo"],
    "branch": lock["branch"],
    "defconfigSha256": lock["defconfigSha256"],
    "patches": lock["patches"],
    "sha256": sha,
    "bytes": int(size),
}, open(out, "w"), indent=2)
print("wrote " + out)
PY
log "kernel.bin: $img_bytes bytes, sha256 $img_sha, commit ${ref:0:12}"

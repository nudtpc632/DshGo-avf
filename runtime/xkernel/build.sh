#!/usr/bin/env bash
# Builds the X-Kernel guest kernel used by the AVF VM backend.
#
# Source is pinned in runtime/locks/xkernel.json and built from the Gitee
# openkylin/x-kernel repository (agentos-dev branch). runtime/xkernel/avf_defconfig
# is copied into the checkout as .config; it is the exact configuration used for
# the AVF guest (non-protected VM, one raw root disk, ns16550 console, virtio
# PCI block and vsock).
#
# Outputs (--out directory):
#   kernel.bin    raw arm64 Image, copied into assets/runtime-avf/
#   kernel.json   commit/config/patch hashes and the built image's sha256
#
# Usage:
#   runtime/xkernel/build.sh [--out DIR]
#
# Environment overrides:
#   XKERNEL_SRC    existing X-Kernel git checkout at the pinned commit
#                  (patches are applied in place; the checkout is not reset)
#   XKERNEL_REPO   default from runtime/locks/xkernel.json
#   XKERNEL_REF    commit (or ref) to build; default from runtime/locks/xkernel.json
#   XKERNEL_CACHE  source/build cache; default runtime/.cache/xkernel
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
    -h|--help) sed -n '1,30p' "$0"; exit 0 ;;
    *) die "unknown argument: $1" ;;
  esac
done

[[ -f "$LOCK" ]] || die "missing lock file: $LOCK"

# The committed .config and patches must stay in sync with the lock, the same
# way runtime/patches/pins.json pins the engine patches.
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
branch="$(lock_get branch)"

if [[ -n "${XKERNEL_SRC:-}" ]]; then
  src="$XKERNEL_SRC"
  [[ -d "$src/.git" ]] || die "XKERNEL_SRC is not a git checkout: $src"
else
  # One checkout and one target/ cache per pinned commit. The checkout is a
  # normal shallow git tree so git apply and Cargo's incremental build both work.
  src="$CACHE/src-${ref:0:12}"
  mkdir -p "$CACHE"
  if [[ ! -d "$src/.git" ]]; then
    git init -q "$src"
    git -C "$src" remote add origin "$repo"
  else
    git -C "$src" remote set-url origin "$repo"
  fi
  log "fetching $repo @ ${ref:0:12} ($branch)"
  git -C "$src" fetch --depth 1 -q origin "$ref"
  git -C "$src" checkout -q --detach FETCH_HEAD
  git -C "$src" reset --hard -q
  git -C "$src" clean -qfd -e target
fi

got="$(git -C "$src" rev-parse HEAD)"
[[ "$got" == "$ref" ]] || die "X-Kernel checkout is $got, expected $ref"

shopt -s nullglob
for patch in "$HERE"/patches/*.patch; do
  if git -C "$src" apply --check "$patch" 2>/dev/null; then
    log "applying ${patch#"$HERE"/}"
    git -C "$src" apply "$patch"
  elif git -C "$src" apply --reverse --check "$patch" 2>/dev/null; then
    log "already applied: ${patch#"$HERE"/}"
  else
    die "patch does not apply cleanly: ${patch#"$HERE"/}"
  fi
done

cp -f "$HERE/avf_defconfig" "$src/.config"
log "configuring X-Kernel"
make -C "$src" defconfig >/dev/null

check_config() {
  grep -qE "$1" "$src/.config" || die "unexpected .config: missing '$1'"
}
check_config '^KFEAT_VSOCK=y$'
check_config '^KFEAT_VIRTIO_BUS_PCI=y$'
check_config '^KFEAT_DRIVER_VIRTIO_BLK=y$'
check_config '^KFEAT_DRIVER_CONSOLE_NS16550_MMIO=y$'
check_config '^BOOT_CONSOLE_ADDR=0x3f8$'
check_config '^# KFEAT_ROOTFS_SECONDARY_BLOCK is not set$'
check_config '^# KFEAT_KVM_MMIO_GUARD is not set$'

log "building X-Kernel (${ref:0:12})"
make -C "$src" build

kernel="$src/target/xkmake/kplat-aarch64/release/kernel.bin"
[[ -f "$kernel" ]] || die "build did not produce $kernel"

mkdir -p "$OUT"
cp -f "$kernel" "$OUT/kernel.bin"
ker_sha="$(sha256 "$OUT/kernel.bin")"
ker_bytes="$(stat -c %s "$OUT/kernel.bin")"
defconfig_sha="$(sha256 "$HERE/avf_defconfig")"

KERNEL_JSON_OUT="$OUT/kernel.json" \
KERNEL_REPO="$repo" \
KERNEL_BRANCH="$branch" \
KERNEL_COMMIT="$ref" \
KERNEL_DEFCONFIG="$(basename "$HERE/avf_defconfig")" \
KERNEL_DEFCONFIG_SHA="$defconfig_sha" \
KERNEL_PATCH_DIR="$HERE/patches" \
KERNEL_SHA="$ker_sha" \
KERNEL_BYTES="$ker_bytes" \
python3 -I <<'PY'
import hashlib, json, os
patch_dir = os.environ["KERNEL_PATCH_DIR"]
patches = []
for name in sorted(os.listdir(patch_dir)):
    if not name.endswith(".patch"):
        continue
    path = os.path.join(patch_dir, name)
    patches.append({
        "file": name,
        "sha256": hashlib.sha256(open(path, "rb").read()).hexdigest(),
    })
data = {
    "project": "openkylin/x-kernel",
    "repo": os.environ["KERNEL_REPO"],
    "branch": os.environ["KERNEL_BRANCH"],
    "commit": os.environ["KERNEL_COMMIT"],
    "defconfig": os.environ["KERNEL_DEFCONFIG"],
    "defconfigSha256": os.environ["KERNEL_DEFCONFIG_SHA"],
    "patches": patches,
    "file": "kernel.bin",
    "sha256": os.environ["KERNEL_SHA"],
    "bytes": int(os.environ["KERNEL_BYTES"]),
    "license": "Apache-2.0",
}
json.dump(data, open(os.environ["KERNEL_JSON_OUT"], "w"), indent=2)
PY

log "kernel: $OUT/kernel.bin ($ker_bytes bytes, sha256 ${ker_sha:0:12})"
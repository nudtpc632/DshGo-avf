# X-Kernel guest kernel (xkernel variant)

The `v1.8.1-avf.1-xkernel` variant boots the AVF guest with the
[X-Kernel](https://gitee.com/openkylin/x-kernel) (`agentos-dev` branch)
instead of the device's virt APEX `microdroid_kernel`. The kernel binary
ships inside the APK (`assets/runtime-avf/kernel.bin`), so the variant runs
on devices whose APEX lacks a usable guest kernel.

This directory exists only on the `variant/xkernel` line; the mainline
(microdroid) build does not use it.

## Pinned inputs

`runtime/locks/xkernel.json` pins the source commit, the defconfig hash and
every patch hash — the same contract as `runtime/patches/pins.json` for the
engine. `build.sh` refuses to build when any committed input drifts from the
lock; update the lock together with the input.

- commit `2778bf14a` (`agentos-dev`): merge of !1636 (DMA32 allocation fix),
  containing !1611 (9p dotl file-operation surface) — the 9p client feature
  set a live workspace share needs. Same kernel content as #57's on-device
  verified pin (pre-merge head `774e7a97e`). The AVF custom-VM path stays a
  non-protected VM; the 3072 MiB restoration is #57's scope, this line keeps
  2048 MiB to isolate the 9p variable.
- `avf_defconfig`: full `.config` (olddefconfig-expanded from
  `qemu_crosvm_defconfig`), protected-VM features off (no MMIO guard / DICE /
  TEE), one raw virtio-blk root (`KFEAT_ROOT_BLOCK="vda"`), ns16550 console,
  vsock on, virtio-9p client on (`KFEAT_FS_9P`, `KFEAT_DRIVER_VIRTIO_9P`).
- `patches/0001-init-cmdline.patch`: honor `init=` from the kernel command
  line so the rootfs `/init` runs as PID 1. Temporary — drop it and update
  the lock once upstream grows the handoff.

## Host tools

- git, make, python3
- Rust via rustup; the checkout's `rust-toolchain.toml` pins the exact
  version and targets (1.95.0 at the pinned commit)
- `rust-objcopy`: `rustup component add llvm-tools-preview && cargo install cargo-binutils`

## Build

```bash
runtime/xkernel/build.sh                 # → runtime/out-vm/kernel/{kernel.bin,kernel.json}
runtime/xkernel/build.sh --out /tmp/xk   # elsewhere
XKERNEL_SRC=~/xk/x-kernel runtime/xkernel/build.sh   # reuse an existing checkout
```

`runtime/build-vm-image.sh` calls this automatically and packs
`kernel.bin` into `assets/runtime-avf/`.

## Guest memory: 2048 MiB (not 3072)

X-Kernel's DMA streaming pool needs pages below the 4 GiB DMA32 limit. The
AVF guest RAM base is 2 GiB: 3072 MiB ends at 5 GiB and boot panics in
`dma_alloc` before the root block device probes (`No block device found!`,
observed on pd2508). 2048 MiB keeps the guest at or below 4 GiB. The
workspace tmpfs is sized accordingly (1536m). Restoring 3 GiB requires
fixing X-Kernel's DMA32 allocation first.

## 9p workspace (opt-in, pending device probe)

With the 9p client enabled, the guest can mount a host directory as
`/root/workspace` over virtio-9p: agent files are shared with the host live,
no save/restore round trip. `runtime/vm/init` tries the 9p mount first (tag
from `dsh.workspace_tag=` on the kernel cmdline, default `hostshare`) and
falls back to the session tmpfs when no share is present — the same init
still boots the microdroid mainline unchanged.

Persistence boundary: the share is a host directory — workspace contents
survive force-stop, process kill and VM crash, and outlive the session-scoped
authorization model (#4). DSH_HOME is not covered by the share: it stays
tmpfs + vm-ctl save/restore in both modes. Cache semantics (X-Kernel client):
guest writes reach the host eventually (background writeback, ~5 s idle scan,
faster under backlog; fsync is synchronous); host-created files are visible
to the guest immediately (negative dentry TTL is zero).

Build opt-in:

```bash
VM_9P_SHARE=/data/local/tmp/dsh-workspace runtime/build-vm-image.sh
# VM_9P_TAG=hostshare (default) — must match the share tag in vm-config.json
```

**Provisional:** the `shared_folders` entry emitted into `vm-config.json` is
a placeholder schema. Whether this device's `vm` tool / virtmgr passes a 9p
share through to a custom VM at all is unverified; the mainline rejection of
9p was guest-side (microdroid has no 9p driver), not a documented VMM verdict.
`VM_9P_SHARE` defaults to empty: no config change, no behavior change.

On-device probe (pd2508, needs device access):

1. Build with `VM_9P_SHARE` pointing at a device directory, push the ext4 /
   kernel.bin / vm-config.json as usual, `vm run`.
2. Console shows `workspace: 9p share tag=hostshare` → the share passed
   through; verify a file created in the guest workspace appears in the host
   directory and vice versa.
3. Mount falls back to tmpfs → virtmgr ignored or rejected the share entry.
   Check the device's `vm` tool config schema (`vm run --help`, virtmgr
   vendor docs) and adjust the key; if the device virtmgr has no share
   support for custom VMs, the 9p workspace needs a virtmgr-side change
   first (coordinate with the device/maintainer side).

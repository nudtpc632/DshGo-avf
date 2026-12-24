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

- commit `4ae603f` (`agentos-dev`): the last commit before the Gunyah
  protected-VM series; the AVF custom-VM path is a non-protected VM.
- `avf_defconfig`: full `.config` (olddefconfig-expanded from
  `qemu_crosvm_defconfig`), protected-VM features off (no MMIO guard / DICE /
  TEE), one raw virtio-blk root (`KFEAT_ROOT_BLOCK="vda"`), ns16550 console,
  vsock on.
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

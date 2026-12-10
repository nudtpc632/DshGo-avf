# X-Kernel guest kernel

`runtime/xkernel/build.sh` builds the AVF guest kernel from
[openkylin/x-kernel](https://gitee.com/openkylin/x-kernel) and stages
`kernel.bin` for `runtime/build-vm-image.sh` (which copies it into
`out-vm/assets/runtime-avf/`).

## Pinned source

- Repository: `https://gitee.com/openkylin/x-kernel`
- Branch: `agentos-dev`
- Commit + file hashes: `runtime/locks/xkernel.json`

The lock stores the defconfig and patch hashes. Changing
`avf_defconfig` or a patch requires updating the lock; the build fails
otherwise.

## Build

```bash
runtime/xkernel/build.sh --out runtime/out-vm/kernel
```

Host requirements:

- Rust toolchain from the X-Kernel `rust-toolchain.toml` (1.95.0) with the
  `aarch64-unknown-none-softfloat` target;
- `rust-objcopy` (cargo-binutils);
- `git`, `make`, `python3`;
- network access to Gitee on the first run (the checkout is cached under
  `runtime/.cache/xkernel/`).

Set `XKERNEL_SRC=/path/to/x-kernel` to build an existing checkout instead of
fetching; patches are applied to that checkout and it is not reset.

## Configuration

`avf_defconfig` is the exact `.config` used for the guest. It is derived from
`platforms/kplat-aarch64/gunyah_crosvm_defconfig` with
`KFEAT_ROOTFS_SECONDARY_BLOCK` off:

- non-protected VM (no `KFEAT_KVM_MMIO_GUARD`);
- one raw root disk (X-Kernel does not parse GPT, so the VM config uses
  `{"image": ...}` and `root=/dev/vda`);
- ns16550 console at `0x3f8`, virtio-pci block and vsock;
- `NR_CPUS=2` (the AVF VM may describe more vCPUs; the kernel caps them).

## Guest memory

Keep the VM at **2048 MiB or less**. X-Kernel's DMA streaming pool needs pages
below the 4 GiB DMA32 limit, and the AVF guest RAM base is 2 GiB: 3072 MiB ends
at 5 GiB and boot panics in `dma_alloc()` (`No block device found!`). 2048 MiB
was validated on the GreatWall pd2508.

## Patches

`patches/0001-init-cmdline.patch` teaches the embedded init to honor
`init=` from the kernel command line, so the VM's `/init` runs as PID 1.
The AVF config already passes `init=/init`. The patch is kept here until
the change is merged into `agentos-dev`; after that, pin the merge commit
and drop the patch (and its lock entry).
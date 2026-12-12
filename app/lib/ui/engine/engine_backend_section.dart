import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../l10n/l10n.dart';
import '../../runtime/runtime_bridge.dart';
import '../../runtime/runtime_state.dart';
import '../../state/android_features.dart';
import '../../state/engine_control.dart';
import '../common/app_dialog.dart';
import '../common/brief_notice.dart';
import '../settings/settings_widgets.dart';

/// 「运行方式」 on the engine page: compatible launch (PRoot) or the AVF
/// virtual machine, with a one-way DSH_HOME copy on switch so providers and
/// conversations follow. The developer-options switch stays for diagnostics;
/// this is the ordinary user's entry.
class EngineBackendSection extends ConsumerStatefulWidget {
  const EngineBackendSection({super.key});

  @override
  ConsumerState<EngineBackendSection> createState() => _EngineBackendSectionState();
}

class _EngineBackendSectionState extends ConsumerState<EngineBackendSection> {
  bool _saving = false;

  @override
  Widget build(BuildContext context) {
    final l10n = context.l10n;
    final runtime = ref.watch(localRuntimeProvider);
    final status = runtime.status;
    // Only builds that ship both backends offer the choice; an AVF-only build
    // has nothing to switch to, and other platforms have no PRoot at all.
    if (!ref.watch(androidSystemFeaturesProvider) ||
        status.avfOnly ||
        !status.avfEngineAvailable ||
        status.bundledVersion == null) {
      return const SizedBox.shrink();
    }
    final stopped = !status.phase.isBusy && status.phase != RuntimePhase.running;
    final enabled = runtime.loaded && stopped && !_saving;
    final avf = status.avfEngineEnabled;
    final subtitle = !stopped
        ? l10n.phoneDirectStopFirst
        : avf
        ? l10n.engineBackendAvfOn
        : l10n.engineBackendAvfOff;
    return SettingsSection(
      title: l10n.engineBackendTitle,
      children: [
        SettingsSwitchTile(
          title: l10n.phoneLaunchAvf,
          subtitle: subtitle,
          value: avf,
          onChanged: enabled ? (next) => unawaited(_switch(next)) : null,
        ),
      ],
    );
  }

  Future<void> _switch(bool toAvf) async {
    final l10n = context.l10n;
    final status = ref.read(localRuntimeProvider).status;
    // The switch itself needs the engine down; offer to stop it right here.
    // A still-stopping engine counts as running: the switch must wait for it.
    if (status.phase == RuntimePhase.running || status.phase.isBusy) {
      final stop = await showAppDialog<bool>(
        context: context,
        builder: (dialog) => AlertDialog(
          title: Text(l10n.engineBackendStopTitle),
          content: Text(l10n.engineBackendStopBody),
          actions: [
            TextButton(onPressed: () => Navigator.pop(dialog, false), child: Text(l10n.commonCancel)),
            FilledButton(onPressed: () => Navigator.pop(dialog, true), child: Text(l10n.commonStop)),
          ],
        ),
      );
      if (stop != true || !mounted) return;
      // Wait for the native teardown: switching while the old backend still
      // holds its vsock listeners makes the next AVF start fail with
      // "Address already in use" and latch the failed-runtime flag.
      final container = ProviderScope.containerOf(context, listen: false);
      if (!await EngineControl.stopAndWait(container)) {
        if (mounted) showBriefNotice(context, l10n.engineBackendFailed);
        return;
      }
      if (!mounted) return;
    }
    // Three outcomes: 'migrate', 'skip', or cancelled (cancel button / barrier).
    final choice = await showAppDialog<String>(
      context: context,
      builder: (dialog) => AlertDialog(
        title: Text(toAvf ? l10n.engineBackendToAvfTitle : l10n.engineBackendToProotTitle),
        content: Text(l10n.engineBackendMigrateBody),
        actions: [
          TextButton(onPressed: () => Navigator.pop(dialog), child: Text(l10n.commonCancel)),
          TextButton(
            onPressed: () => Navigator.pop(dialog, 'skip'),
            child: Text(l10n.engineBackendSkipMigrate),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(dialog, 'migrate'),
            child: Text(l10n.engineBackendMigrateConfirm),
          ),
        ],
      ),
    );
    if (!mounted || choice == null) return;
    setState(() => _saving = true);
    try {
      await ref.read(runtimeBridgeProvider).setAvfEngine(toAvf, migrate: choice == 'migrate');
      if (!mounted) return;
      showBriefNotice(context, l10n.engineBackendSwitched);
      // The backend being entered may have no runtime installed yet (e.g. an
      // AVF-only history): install first, then start. One gesture either way.
      final container = ProviderScope.containerOf(context, listen: false);
      unawaited(() async {
        await ref.read(runtimeBridgeProvider).install();
        await EngineControl.restart(container);
      }());
    } catch (_) {
      if (mounted) showBriefNotice(context, l10n.engineBackendFailed);
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }
}
// An AVF-only build (VM image bundled, no PRoot rootfs archive) offers no
// PRoot/AVF choice: first run goes straight to AVF, and the engine page and
// developer options hide the backend switch (issue #42).

import 'package:dsh_app/app.dart';
import 'package:dsh_app/l10n/l10n.dart';
import 'package:dsh_app/performance/performance_state.dart';
import 'package:dsh_app/runtime/local_footprint.dart';
import 'package:dsh_app/runtime/runtime_bridge.dart';
import 'package:dsh_app/runtime/runtime_state.dart';
import 'package:dsh_app/state/android_features.dart';
import 'package:dsh_app/state/locale_state.dart';
import 'package:dsh_app/ui/engine/engine_backend_section.dart';
import 'package:dsh_app/ui/onboarding/runtime_choice.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import '../performance/support.dart';

RuntimeStatus _status({required bool avfOnly}) => RuntimeStatus(
      phase: RuntimePhase.notInstalled,
      bundledVersion: 'r15-vm-test',
      avfEngineAvailable: true,
      avfEngineEnabled: avfOnly,
      avfOnly: avfOnly,
    );

class _FixedRuntime extends LocalRuntimeController {
  _FixedRuntime(this.fixed);
  final LocalRuntimeState fixed;
  @override
  LocalRuntimeState build() => fixed;
}

Future<void> _mount(WidgetTester tester, Widget home, {required bool avfOnly}) async {
  final native = FakePerformanceChannel(Future.value(snapshot(DeviceTier.high)));
  final container = ProviderContainer(
    overrides: [
      performanceChannelProvider.overrideWithValue(native),
      appLanguageProvider.overrideWith(() => AppLanguageController()),
      androidSystemFeaturesProvider.overrideWithValue(true),
      localFootprintProvider.overrideWith((ref) async => const LocalFootprint(totalMemoryMb: 8192)),
      localRuntimeProvider.overrideWith(() => _FixedRuntime(
            LocalRuntimeState(loaded: true, status: _status(avfOnly: avfOnly)),
          )),
    ],
  );
  addTearDown(() async {
    await tester.pumpWidget(const SizedBox.shrink());
    container.dispose();
    await native.events.close();
  });
  await tester.pumpWidget(UncontrolledProviderScope(
    container: container,
    child: DshApp(home: home),
  ));
  await tester.pumpAndSettle();
}

void main() {
  testWidgets('a standard build offers the backend choice on first run', (tester) async {
    await _mount(tester, RuntimeChoiceView(onLocal: () {}, onRemote: () {}), avfOnly: false);
    expect(find.text(appL10n.engineBackendTitle), findsOneWidget);
    expect(find.text(appL10n.localEnvBackendProot), findsOneWidget);
  });

  testWidgets('an AVF-only build offers no backend choice on first run', (tester) async {
    await _mount(tester, RuntimeChoiceView(onLocal: () {}, onRemote: () {}), avfOnly: true);
    expect(find.text(appL10n.engineBackendTitle), findsNothing);
    expect(find.text(appL10n.localEnvBackendProot), findsNothing);
  });

  testWidgets('an AVF-only build hides the engine-page backend switch', (tester) async {
    await _mount(tester, const Scaffold(body: EngineBackendSection()), avfOnly: true);
    expect(find.text(appL10n.engineBackendTitle), findsNothing);
  });

  testWidgets('a standard build shows the engine-page backend switch', (tester) async {
    await _mount(tester, const Scaffold(body: EngineBackendSection()), avfOnly: false);
    expect(find.text(appL10n.engineBackendTitle), findsOneWidget);
  });
}

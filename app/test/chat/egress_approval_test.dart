// Host-side network approvals (dsh/egress channel) feed the same ApprovalCard
// as file/tool approvals and answer back allow_once / allow_always / deny.
import 'package:dsh_app/l10n/l10n.dart';
import 'package:dsh_app/state/egress_approval_state.dart';
import 'package:dsh_app/ui/chat/widgets/approval_card.dart';
import 'package:dsh_client/dsh_client.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/harness.dart';

void main() {
  tearDown(() => AppLocale.use(AppLocale.zhCN));

  test('egress approval channel feeds the provider and answers back', () async {
    TestWidgetsFlutterBinding.ensureInitialized();
    const channel = MethodChannel('dsh/egress');
    final calls = <MethodCall>[];
    final messenger = TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger;
    messenger.setMockMethodCallHandler(channel, (call) async {
      calls.add(call);
      return true;
    });
    addTearDown(() => messenger.setMockMethodCallHandler(channel, null));
    final container = ProviderContainer();
    addTearDown(container.dispose);

    expect(container.read(egressApprovalsProvider), isEmpty);
    Future<Object?> send(MethodCall call) => messenger.handlePlatformMessage(
      'dsh/egress',
      const StandardMethodCodec().encodeMethodCall(call),
      (_) {},
    );
    await send(const MethodCall('approvalRequest', {'id': 'a1', 'host': 'gitee.com'}));
    final pending = container.read(egressApprovalsProvider);
    expect(pending, hasLength(1));
    expect(pending.single.host, 'gitee.com');
    final eventId = pending.single.eventId;
    expect(container.read(egressApprovalsProvider.notifier).byEventId(eventId)?.host, 'gitee.com');

    await container.read(egressApprovalsProvider.notifier).respond(eventId, 'allow_once');
    expect(container.read(egressApprovalsProvider), isEmpty);
    expect(calls.single.method, 'approvalRespond');
    expect(calls.single.arguments, {'id': 'a1', 'decision': 'allow_once'});

    // An unanswered request is withdrawn by the host after its timeout.
    await send(const MethodCall('approvalRequest', {'id': 'a2', 'host': 'example.com'}));
    expect(container.read(egressApprovalsProvider), hasLength(1));
    await send(const MethodCall('approvalWithdrawn', {'id': 'a2'}));
    expect(container.read(egressApprovalsProvider), isEmpty);
  });

  testWidgets('network approval renders the shared ApprovalCard with host and 始终允许', (tester) async {
    AppLocale.use(AppLocale.zhCN);
    var answered = '';
    await tester.pumpWidget(
      testApp(
        Scaffold(
          body: ApprovalCard(
            request: const ApprovalRequest(eventId: 'egress:a1', sessionId: 's1', toolName: 'network', reason: 'gitee.com'),
            titleOverride: '允许访问 gitee.com？',
            subject: 'gitee.com',
            onRespond: (_, decision) async => answered = decision.name,
            onAllowAll: (_) async => answered = 'allow_always',
            allowAllLabel: '始终允许',
            confirmAllowAll: false,
          ),
        ),
      ),
    );
    expect(find.text('允许访问 gitee.com？'), findsOneWidget);
    expect(find.text('允许本次'), findsOneWidget);
    expect(find.text('始终允许'), findsOneWidget);
    expect(find.text('拒绝'), findsOneWidget);

    await tester.tap(find.text('始终允许'));
    await tester.pumpAndSettle();
    expect(answered, 'allow_always');
  });
}

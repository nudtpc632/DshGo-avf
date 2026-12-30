import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

/// One pending host-side network approval from the AVF egress proxy: the VM
/// tried to reach [host], which the person has not allowed yet.
class EgressApproval {
  const EgressApproval({required this.id, required this.host});

  final String id;
  final String host;

  /// Synthetic [ApprovalRequest.eventId] the chat uses to show and answer it.
  String get eventId => '${EgressApprovalController.eventPrefix}$id';
}

/// Receives `approvalRequest` calls from Android's `dsh/egress` channel (the
/// host-side egress proxy) and answers them over the same channel. Pending
/// requests are rendered inline in the open chat as ordinary ApprovalCards, so
/// network approvals look and behave like file/tool approvals.
class EgressApprovalController extends Notifier<List<EgressApproval>> {
  static const eventPrefix = 'egress:';
  static const _channel = MethodChannel('dsh/egress');
  final _pending = <EgressApproval>[];

  @override
  List<EgressApproval> build() {
    _channel.setMethodCallHandler(_onCall);
    ref.onDispose(() => _channel.setMethodCallHandler(null));
    return const [];
  }

  Future<Object?> _onCall(MethodCall call) async {
    final args = (call.arguments as Map).cast<String, Object?>();
    final id = args['id'] as String?;
    if (call.method == 'approvalRequest') {
      final host = args['host'] as String?;
      if (id != null && host != null && !_pending.any((p) => p.id == id)) {
        _pending.add(EgressApproval(id: id, host: host));
        state = List.unmodifiable(_pending);
      }
    } else if (call.method == 'approvalWithdrawn') {
      // The host-side request expired unanswered; take the card back down.
      final before = _pending.length;
      if (id != null) _pending.removeWhere((p) => p.id == id);
      if (_pending.length != before) {
        state = List.unmodifiable(_pending);
      }
    }
    return null;
  }

  EgressApproval? byEventId(String eventId) {
    if (!eventId.startsWith(eventPrefix)) return null;
    final id = eventId.substring(eventPrefix.length);
    for (final p in _pending) {
      if (p.id == id) return p;
    }
    return null;
  }

  /// Answers [eventId] with allow_once | allow_always | deny and drops it from
  /// the pending list; a failed channel call leaves it retryable.
  Future<void> respond(String eventId, String decision) async {
    final approval = byEventId(eventId);
    if (approval == null) return;
    await _channel.invokeMethod<Object?>('approvalRespond', {'id': approval.id, 'decision': decision});
    _pending.removeWhere((p) => p.id == approval.id);
    state = List.unmodifiable(_pending);
  }
}

final egressApprovalsProvider = NotifierProvider<EgressApprovalController, List<EgressApproval>>(
  EgressApprovalController.new,
);

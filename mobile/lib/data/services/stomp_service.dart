import "dart:convert";
import "package:stomp_dart_client/stomp_dart_client.dart";
import "../../core/constants/api_constants.dart";
import "../../core/storage/token_storage.dart";

typedef StompMessageHandler = void Function(Map<String, dynamic> payload);

/// Handle returned by StompService.subscribe(). Call cancel() in dispose()
/// instead of calling StompService.unsubscribe(destination) directly --
/// cancel() only clears this handler if it is still the current owner of
/// the destination, which matters when two screens subscribe to the same
/// topic in quick succession during a pushReplacement navigation (see
/// StompService class doc for the full race explanation).
class StompSubscription {
  final String destination;
  final StompMessageHandler handler;
  final StompService _service;
  StompSubscription._(this.destination, this.handler, this._service);
  void cancel() => _service._cancelSubscription(this);
}

/// Singleton STOMP-over-WebSocket connection, matching the backend's
/// WebSocketConfig: endpoint is /ws at the server root (NOT under
/// /api/v1), auth is a Bearer token on the STOMP CONNECT frame itself
/// (not the HTTP handshake) -- see WebSocketAuthInterceptor.
///
/// Ownership-aware handler registration: when two screens subscribe to
/// the identical topic string during a pushReplacement navigation (e.g.
/// WaitingForRiderScreen -> CustomerTrackingScreen, both on
/// /topic/rides/{id}/status), the new screen's initState() runs and
/// registers its handler BEFORE the old screen's dispose() runs. If
/// dispose() then unconditionally cleared the handler for that
/// destination, it would wipe out the new screen's handler that was
/// just registered a moment earlier -- silently killing all further
/// updates on that topic. StompSubscription.cancel() avoids this by only
/// clearing a destination's handler if the handler being cancelled is
/// still the one currently registered.
class StompService {
  StompService._();
  static final StompService instance = StompService._();

  StompClient? _client;
  bool _connected = false;

  final Map<String, StompMessageHandler> _handlers = {};
  final Map<String, void Function()> _networkSubs = {};
  final List<_PendingSubscription> _pending = [];

  bool get isConnected => _connected;

  String _deriveWsUrl() {
    final base = ApiConstants.baseUrl;
    final withoutApiPath = base.replaceFirst(RegExp(r"/api/v\d+/?$"), "");
    final isSecure = withoutApiPath.startsWith("https");
    final hostAndPort = withoutApiPath.replaceFirst(RegExp(r"^https?://"), "");
    return "${isSecure ? 'wss' : 'ws'}://$hostAndPort/ws";
  }

  Future<void> connect() async {
    if (_connected) return;

    final token = await TokenStorage.instance.getAccessToken();
    if (token == null || token.isEmpty) {
      throw StateError("Cannot connect to live updates: not logged in.");
    }

    final client = StompClient(
      config: StompConfig(
        url: _deriveWsUrl(),
        onConnect: _onConnect,
        onWebSocketError: (dynamic error) => _connected = false,
        onStompError: (StompFrame frame) => _connected = false,
        onDisconnect: (StompFrame frame) => _connected = false,
        stompConnectHeaders: {"Authorization": "Bearer $token"},
        webSocketConnectHeaders: {"Authorization": "Bearer $token"},
        reconnectDelay: const Duration(seconds: 5),
      ),
    );

    _client = client;
    client.activate();
  }

  void _onConnect(StompFrame frame) {
    _connected = true;
    for (final p in _pending) {
      _doSubscribe(p.destination, p.handler);
    }
    _pending.clear();
  }

  /// Always overwrites the active handler for this destination -- see
  /// class doc. Returns a StompSubscription; call .cancel() on it in
  /// dispose() rather than using a destination string directly.
  StompSubscription subscribe(String destination, StompMessageHandler handler) {
    _handlers[destination] = handler;
    if (_connected) {
      _doSubscribe(destination, handler);
    } else {
      _pending.add(_PendingSubscription(destination, handler));
    }
    return StompSubscription._(destination, handler, this);
  }

  void _doSubscribe(String destination, StompMessageHandler handler) {
    if (_networkSubs.containsKey(destination)) return;
    final unsubscribe = _client!.subscribe(
      destination: destination,
      callback: (StompFrame frame) {
        if (frame.body == null) return;
        final currentHandler = _handlers[destination];
        if (currentHandler == null) return;
        try {
          final decoded = jsonDecode(frame.body!) as Map<String, dynamic>;
          currentHandler(decoded);
        } catch (_) {
          // Malformed payload -- ignore rather than crash the listener.
        }
      },
    );
    _networkSubs[destination] = unsubscribe;
  }

  /// Only clears the destination's handler/network subscription if [sub]
  /// is still the current owner -- if a newer subscribe() call already
  /// replaced it, this is a no-op, leaving the newer subscription intact.
  void _cancelSubscription(StompSubscription sub) {
    if (identical(_handlers[sub.destination], sub.handler)) {
      _handlers.remove(sub.destination);
      _networkSubs.remove(sub.destination)?.call();
    }
  }

  void disconnect() {
    for (final unsub in _networkSubs.values) {
      unsub();
    }
    _networkSubs.clear();
    _handlers.clear();
    _pending.clear();
    _client?.deactivate();
    _connected = false;
  }
}

class _PendingSubscription {
  final String destination;
  final StompMessageHandler handler;
  _PendingSubscription(this.destination, this.handler);
}

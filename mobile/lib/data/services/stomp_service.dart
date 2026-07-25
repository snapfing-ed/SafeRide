import 'dart:convert';
import 'package:stomp_dart_client/stomp_dart_client.dart';
import '../../core/constants/api_constants.dart';
import '../../core/storage/token_storage.dart';

typedef StompMessageHandler = void Function(Map<String, dynamic> payload);

/// Singleton STOMP-over-WebSocket connection, matching the backend's
/// WebSocketConfig: endpoint is /ws at the server root (NOT under
/// /api/v1), auth is a Bearer token on the STOMP CONNECT frame itself
/// (not the HTTP handshake) — see WebSocketAuthInterceptor.
class StompService {
  StompService._();
  static final StompService instance = StompService._();

  StompClient? _client;
  bool _connected = false;
  final Map<String, void Function()> _subscriptions = {};
  final List<_PendingSubscription> _pending = [];

  bool get isConnected => _connected;

  /// baseUrl is e.g. http://localhost:8080/api/v1 — /ws lives at the
  /// server root, so the /api/v1 suffix must be stripped, not appended to.
  String _deriveWsUrl() {
    final base = ApiConstants.baseUrl;
    final withoutApiPath = base.replaceFirst(RegExp(r'/api/v\d+/?$'), '');
    final isSecure = withoutApiPath.startsWith('https');
    final hostAndPort = withoutApiPath.replaceFirst(RegExp(r'^https?://'), '');
    return '${isSecure ? 'wss' : 'ws'}://$hostAndPort/ws';
  }

  Future<void> connect() async {
    if (_connected) return;

    final token = await TokenStorage.instance.getAccessToken();
    if (token == null || token.isEmpty) {
      throw StateError('Cannot connect to live updates: not logged in.');
    }

    final client = StompClient(
      config: StompConfig(
        url: _deriveWsUrl(),
        onConnect: _onConnect,
        onWebSocketError: (dynamic error) => _connected = false,
        onStompError: (StompFrame frame) => _connected = false,
        onDisconnect: (StompFrame frame) => _connected = false,
        stompConnectHeaders: {'Authorization': 'Bearer $token'},
        webSocketConnectHeaders: {'Authorization': 'Bearer $token'},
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

  /// Safe to call before connect() finishes — queued and flushed on CONNECT.
  void subscribe(String destination, StompMessageHandler handler) {
    if (_connected) {
      _doSubscribe(destination, handler);
    } else {
      _pending.add(_PendingSubscription(destination, handler));
    }
  }

  void _doSubscribe(String destination, StompMessageHandler handler) {
    if (_subscriptions.containsKey(destination)) return;
    final unsubscribe = _client!.subscribe(
      destination: destination,
      callback: (StompFrame frame) {
        if (frame.body == null) return;
        try {
          final decoded = jsonDecode(frame.body!) as Map<String, dynamic>;
          handler(decoded);
        } catch (_) {
          // Malformed payload — ignore rather than crash the listener.
        }
      },
    );
    _subscriptions[destination] = unsubscribe;
  }

  void unsubscribe(String destination) {
    _subscriptions.remove(destination)?.call();
  }

  void disconnect() {
    for (final unsub in _subscriptions.values) {
      unsub();
    }
    _subscriptions.clear();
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
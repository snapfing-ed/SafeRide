# SafeRide WebSocket API

STOMP over WebSocket, backed by Spring's in-memory simple broker.

## Endpoint

ws://<host>:8080/ws

No SockJS fallback — clients connect natively (Flutter's stomp_dart_client
or equivalent). Production deployments should use wss:// behind TLS.

## Authentication

The HTTP handshake itself is public (/ws/** is permitted in
SecurityConfig) because the JWT is not available as a standard header at
handshake time on most STOMP client libraries. Instead, authentication
happens on the STOMP CONNECT frame:

CONNECT
Authorization:Bearer <access_token>

WebSocketAuthInterceptor validates the token on every CONNECT:
- Missing/malformed Authorization header -> connection rejected
- Invalid/expired token -> connection rejected
- Refresh token used instead of access token -> connection rejected
- Valid access token -> connection accepted, user attached as STOMP Principal

Reconnection: the simple broker does not queue or replay messages sent
while a client was disconnected. Verified by live test (reconnect_test.js):
a status broadcast sent while the client was offline was never delivered
after reconnect, and new broadcasts after reconnect arrived normally.
Clients must re-subscribe on every reconnect and should not assume they
will "catch up" on missed broadcasts — if a client needs current state
after a reconnect, call the corresponding REST endpoint once (e.g.
GET /api/v1/rides/{id}), then resume listening to the topic.

## Topics (server to client, read-only)

### /topic/rides/{rideId}/status

Broadcast whenever a ride's status changes: on accept, start, complete, or
cancel. Payload is the full RideResponse shape (same as GET /rides/{id}).

Subscribe once a ride exists (either as the customer who requested it or
the rider who accepted it) to receive live status updates without polling.

### /topic/rides/{rideId}/location

Broadcast when the assigned rider posts a location update while that
update is tied to this ride (i.e. POST /location/update included this
rideId). Pings not tied to any ride are not broadcast here. Payload
matches LocationResponse.

### /topic/riders/{riderId}/requests

Broadcast to a specific rider (riderId = the rider's user ID, not their
rider-profile ID) when a new ride request appears within their
configured search radius (saferide.ride.search-radius-km, default 5km)
of the pickup point. Payload is NewRideRequestEvent — a slimmer shape
than RideResponse, deliberately omitting the customer's name/contact
details until the rider actually accepts.

## Load testing results (Week 7)

Tested with 50 concurrent STOMP connections, all subscribed to one
ride's status topic, then one real accept triggered:
- 50/50 connections established successfully (avg connect time ~252ms,
  308ms total wall time to open all 50)
- 50/50 subscribers received the broadcast (100% delivery)
- Fan-out spread: 23ms between first and last delivery

## Known limitations (Week 7)

- No message acknowledgment system — broadcasts are fire-and-forget
  pub/sub, not guaranteed delivery. A client that is briefly disconnected
  will silently miss any broadcasts sent during that window.
- Single-instance broker only. If SafeRide runs multiple app instances
  behind a load balancer, the in-memory simple broker will not relay
  messages across instances. Would require an external STOMP broker
  (e.g. RabbitMQ) before horizontal scaling.
- CORS on the WebSocket endpoint is currently setAllowedOriginPatterns("*")
  — must be restricted to real origins before production.

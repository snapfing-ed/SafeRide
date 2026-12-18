import { Client, type IMessage } from '@stomp/stompjs';
import { useAuthStore } from '../auth/authStore';

const WS_URL = (import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080').replace(/^http/, 'ws') + '/ws';

let client: Client | null = null;

/**
 * Backend's WebSocketAuthInterceptor validates the JWT as a STOMP header on
 * the CONNECT frame itself (connectHeaders), not as an HTTP Authorization
 * header -- the WS handshake is intentionally public per SecurityConfig, so
 * auth happens at the STOMP layer instead.
 */
function getClient(): Client {
  if (client) return client;

  const { accessToken } = useAuthStore.getState();

  client = new Client({
    brokerURL: WS_URL,
    connectHeaders: {
      Authorization: `Bearer ${accessToken ?? ''}`,
    },
    reconnectDelay: 5000,
    debug: () => {}, // silence verbose frame logs; flip to console.log for debugging
  });

  client.activate();
  return client;
}

export function subscribeToTopic(topic: string, onMessage: (body: unknown) => void): () => void {
  const c = getClient();

  let subscription: { unsubscribe: () => void } | null = null;

  const trySubscribe = () => {
    subscription = c.subscribe(topic, (message: IMessage) => {
      try {
        onMessage(JSON.parse(message.body));
      } catch {
        onMessage(message.body);
      }
    });
  };

  if (c.connected) {
    trySubscribe();
  } else {
    c.onConnect = trySubscribe;
  }

  return () => {
    subscription?.unsubscribe();
  };
}

export function disconnectStomp() {
  client?.deactivate();
  client = null;
}

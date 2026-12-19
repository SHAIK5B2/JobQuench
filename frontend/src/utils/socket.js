import { Client } from '@stomp/stompjs';
import { getToken } from '../api/client';

function brokerUrl() {
  if (import.meta.env.VITE_WS_URL) return import.meta.env.VITE_WS_URL;
  const proto = window.location.protocol === 'https:' ? 'wss' : 'ws';
  return `${proto}://${window.location.host}/ws`;
}

/**
 * Connects a STOMP client authenticated with the JWT and subscribes to the given user queues.
 * `handlers` maps a destination (e.g. '/user/queue/notifications') to a callback receiving the parsed JSON body.
 * Returns { send(destination, body), disconnect() }.
 */
export function connectSocket(handlers) {
  const client = new Client({
    brokerURL: brokerUrl(),
    connectHeaders: { Authorization: `Bearer ${getToken()}` },
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
  });
  client.onConnect = () => {
    Object.entries(handlers).forEach(([dest, cb]) => {
      client.subscribe(dest, (msg) => {
        try { cb(JSON.parse(msg.body)); } catch { /* ignore malformed frames */ }
      });
    });
  };
  client.activate();
  return {
    isConnected: () => client.connected,
    send: (destination, body) => client.publish({ destination, body: JSON.stringify(body) }),
    disconnect: () => client.deactivate(),
  };
}

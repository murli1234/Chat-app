import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

class WsClient {
  constructor() {
    this.client = null;
    this.subscriptions = new Map();
  }

  connect(onConnect) {
    const token = localStorage.getItem('token');
    this.client = new Client({
      webSocketFactory: () => new SockJS(import.meta.env.VITE_WS_URL || 'http://localhost:8081/ws'),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      onConnect: () => onConnect && onConnect(),
      onStompError: (err) => console.error('STOMP Error', err)
    });
    this.client.activate();
  }

  disconnect() {
    this.subscriptions.forEach(sub => sub.unsubscribe());
    this.subscriptions.clear();
    if (this.client) this.client.deactivate();
  }

  subscribe(destination, callback) {
    if (!this.client?.connected) return null;
    const sub = this.client.subscribe(destination, (msg) => callback(JSON.parse(msg.body)));
    this.subscriptions.set(destination, sub);
    return sub;
  }

  send(destination, body) {
    if (this.client?.connected) {
      this.client.publish({ destination, body: JSON.stringify(body) });
    }
  }
}

export const wsClient = new WsClient();

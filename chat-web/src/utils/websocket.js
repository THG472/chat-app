let ws = null;
let heartbeatTimer = null;
let reconnectTimer = null;
let messageHandler = null;

const WS_URL = 'ws://localhost:8088/chat-server/ws/chat/';

export function connectWebSocket(userId, onMessage) {
  if (ws && ws.readyState === WebSocket.OPEN) {
    return;
  }

  messageHandler = onMessage;

  try {
    ws = new WebSocket(WS_URL + userId);

    ws.onopen = () => {
      console.log('WebSocket 连接成功');
      startHeartbeat();
      clearReconnect();
    };

    ws.onmessage = (event) => {
      try {
        const data = JSON.parse(event.data);
        if (data.type === 'heartbeat' && data.msg === 'pong') {
          return; // 心跳响应忽略
        }
        if (messageHandler) {
          messageHandler(data);
        }
      } catch (e) {
        console.error('解析消息失败:', e);
      }
    };

    ws.onclose = () => {
      console.log('WebSocket 连接关闭');
      stopHeartbeat();
      tryReconnect(userId);
    };

    ws.onerror = (e) => {
      console.error('WebSocket 连接错误:', e);
      stopHeartbeat();
    };
  } catch (e) {
    console.error('创建WebSocket失败:', e);
    tryReconnect(userId);
  }
}

export function sendMessage(data) {
  if (ws && ws.readyState === WebSocket.OPEN) {
    ws.send(JSON.stringify(data));
  } else {
    console.warn('WebSocket 未连接');
  }
}

export function disconnectWebSocket() {
  stopHeartbeat();
  clearReconnect();
  if (ws) {
    ws.close();
    ws = null;
  }
  messageHandler = null;
}

function startHeartbeat() {
  stopHeartbeat();
  heartbeatTimer = setInterval(() => {
    sendMessage({ type: 'heartbeat' });
  }, 30000);
}

function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer);
    heartbeatTimer = null;
  }
}

function tryReconnect(userId) {
  clearReconnect();
  reconnectTimer = setTimeout(() => {
    console.log('尝试重新连接 WebSocket...');
    connectWebSocket(userId, messageHandler);
  }, 3000);
}

function clearReconnect() {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer);
    reconnectTimer = null;
  }
}

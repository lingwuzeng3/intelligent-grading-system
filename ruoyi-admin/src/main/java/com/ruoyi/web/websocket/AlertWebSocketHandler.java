package com.ruoyi.web.websocket;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import com.alibaba.fastjson2.JSON;
/** Broadcasts newly created agriculture alerts to authenticated mobile sessions. */
@Component
public class AlertWebSocketHandler extends TextWebSocketHandler
{
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
    {
        sessions.put(session.getId(), session);
        System.out.println("[WebSocket] 新连接建立 | sessionId=" + session.getId() + " | 当前连接数=" + sessions.size());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message)
    {
        String payload = message.getPayload();
        if (payload.contains("\"ping\""))
        {
            try
            {
                session.sendMessage(new TextMessage("{\"type\":\"pong\"}"));
            }
            catch (IOException ignored)
            {
            }
            return;
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status)
    {
        sessions.remove(session.getId());
        System.out.println("[WebSocket] 连接关闭 | sessionId=" + session.getId() + " | status=" + status + " | 剩余连接数=" + sessions.size());
    }


    private void send(WebSocketSession session, TextMessage message)
    {
        if (!session.isOpen())
        {
            sessions.remove(session.getId());
            return;
        }
        try
        {
            synchronized (session)
            {
                session.sendMessage(message);
            }
        }
        catch (IOException e)
        {
            sessions.remove(session.getId());
            try
            {
                session.close(CloseStatus.SERVER_ERROR);
            }
            catch (IOException ignored)
            {
                // Session is already unusable.
            }
        }
    }
}

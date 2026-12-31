package com.ruoyi.web.websocket;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.framework.web.service.TokenService;

/** Validates the token query parameter before upgrading the connection. */
@Component
public class AlertWebSocketAuthInterceptor implements HandshakeInterceptor
{
    private final TokenService tokenService;

    public AlertWebSocketAuthInterceptor(TokenService tokenService)
    {
        this.tokenService = tokenService;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler wsHandler, Map<String, Object> attributes)
    {
        String token = queryParameter(request.getURI(), "token");
        if (token == null || token.isEmpty())
        {
            System.out.println("[WebSocket Auth] 拒绝连接: token为空 | URI=" + request.getURI());
            return false;
        }
        LoginUser loginUser = tokenService.getLoginUser(token);
        if (loginUser == null)
        {
            System.out.println("[WebSocket Auth] 拒绝连接: token无效或已过期 | token=" + token.substring(0, Math.min(20, token.length())) + "...");
            return false;
        }
        tokenService.verifyToken(loginUser);
        attributes.put("userId", loginUser.getUserId());
        System.out.println("[WebSocket Auth] 认证成功 | userId=" + loginUser.getUserId());
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
            WebSocketHandler wsHandler, Exception exception)
    {
    }

    private String queryParameter(URI uri, String name)
    {
        String query = uri.getRawQuery();
        if (query == null)
        {
            return null;
        }
        for (String item : query.split("&"))
        {
            String[] pair = item.split("=", 2);
            if (pair.length == 2 && name.equals(pair[0]))
            {
                return URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}

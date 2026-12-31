package com.ruoyi.web.websocket;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

@Configuration
@EnableWebSocket
public class AlertWebSocketConfig implements WebSocketConfigurer
{
    private final AlertWebSocketHandler handler;
    private final AlertWebSocketAuthInterceptor authInterceptor;

    public AlertWebSocketConfig(AlertWebSocketHandler handler, AlertWebSocketAuthInterceptor authInterceptor)
    {
        this.handler = handler;
        this.authInterceptor = authInterceptor;
    }

    /**
     * 配置 WebSocket 容器：设置空闲超时为无限（0），防止连接被服务器自动关闭
     */
    @Bean
    public ServletServerContainerFactoryBean createWebSocketContainer()
    {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxSessionIdleTimeout(0L);
        container.setMaxTextMessageBufferSize(8192);
        container.setMaxBinaryMessageBufferSize(8192);
        return container;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry)
    {
        registry.addHandler(handler, "/ws/alerts")
                .addInterceptors(authInterceptor)
                .setAllowedOriginPatterns("*");
    }
}

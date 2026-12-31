package com.ruoyi.web.service.agent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 应用启动后根据系统参数同步智能体运行状态。
 */
@Component
public class AgentRuntimeBootstrap
{
    private static final Logger log = LoggerFactory.getLogger(AgentRuntimeBootstrap.class);
    private static final String CONFIG_KEY = "ims.agent.enabled";

    private final ISysConfigService configService;
    private final AgentRuntimeManager runtimeManager;

    public AgentRuntimeBootstrap(ISysConfigService configService, AgentRuntimeManager runtimeManager)
    {
        this.configService = configService;
        this.runtimeManager = runtimeManager;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void syncAfterStartup()
    {
        String configValue = configService.selectConfigByKey(CONFIG_KEY);
        AgentRuntimeStatus status = runtimeManager.syncWithConfigValue(configValue);
        log.info("应用启动后同步AI助手状态: enabled={}, running={}, healthy={}, message={}",
                status.isEnabled(), status.isRunning(), status.isHealthy(), status.getMessage());
    }
}

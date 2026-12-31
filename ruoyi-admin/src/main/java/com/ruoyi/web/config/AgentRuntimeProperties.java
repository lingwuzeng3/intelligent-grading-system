package com.ruoyi.web.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 智能体服务端托管运行时配置。
 */
@Component
@ConfigurationProperties(prefix = "ims.agent.runtime")
public class AgentRuntimeProperties
{
    /**
     * 是否启用后端托管模式。
     */
    private boolean manageEnabled = true;

    /**
     * Python Agent HTTP 基础地址。
     */
    private String baseUrl = "http://127.0.0.1:18081";

    /**
     * Python Agent 工作目录，未配置时自动推断。
     */
    private String workingDir;

    /**
     * Python 可执行命令，未配置时自动探测。
     */
    private String pythonCommand;

    /**
     * 启动脚本名。
     */
    private String scriptName = "serve_agent.py";

    /**
     * 启动等待秒数。
     */
    private int startupTimeoutSeconds = 20;

    public boolean isManageEnabled()
    {
        return manageEnabled;
    }

    public void setManageEnabled(boolean manageEnabled)
    {
        this.manageEnabled = manageEnabled;
    }

    public String getBaseUrl()
    {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl)
    {
        this.baseUrl = baseUrl;
    }

    public String getWorkingDir()
    {
        return workingDir;
    }

    public void setWorkingDir(String workingDir)
    {
        this.workingDir = workingDir;
    }

    public String getPythonCommand()
    {
        return pythonCommand;
    }

    public void setPythonCommand(String pythonCommand)
    {
        this.pythonCommand = pythonCommand;
    }

    public String getScriptName()
    {
        return scriptName;
    }

    public void setScriptName(String scriptName)
    {
        this.scriptName = scriptName;
    }

    public int getStartupTimeoutSeconds()
    {
        return startupTimeoutSeconds;
    }

    public void setStartupTimeoutSeconds(int startupTimeoutSeconds)
    {
        this.startupTimeoutSeconds = startupTimeoutSeconds;
    }
}

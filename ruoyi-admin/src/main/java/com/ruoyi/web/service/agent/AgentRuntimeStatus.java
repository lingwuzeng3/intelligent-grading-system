package com.ruoyi.web.service.agent;

/**
 * 智能体运行状态快照。
 */
public class AgentRuntimeStatus
{
    private boolean enabled;
    private boolean manageEnabled;
    private boolean running;
    private boolean healthy;
    private boolean managed;
    private Long processId;
    private String message;
    private String baseUrl;
    private String workingDir;

    public static AgentRuntimeStatus of(boolean enabled, boolean manageEnabled, boolean running, boolean healthy,
            boolean managed, Long processId, String message, String baseUrl, String workingDir)
    {
        AgentRuntimeStatus status = new AgentRuntimeStatus();
        status.setEnabled(enabled);
        status.setManageEnabled(manageEnabled);
        status.setRunning(running);
        status.setHealthy(healthy);
        status.setManaged(managed);
        status.setProcessId(processId);
        status.setMessage(message);
        status.setBaseUrl(baseUrl);
        status.setWorkingDir(workingDir);
        return status;
    }

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public boolean isManageEnabled()
    {
        return manageEnabled;
    }

    public void setManageEnabled(boolean manageEnabled)
    {
        this.manageEnabled = manageEnabled;
    }

    public boolean isRunning()
    {
        return running;
    }

    public void setRunning(boolean running)
    {
        this.running = running;
    }

    public boolean isHealthy()
    {
        return healthy;
    }

    public void setHealthy(boolean healthy)
    {
        this.healthy = healthy;
    }

    public boolean isManaged()
    {
        return managed;
    }

    public void setManaged(boolean managed)
    {
        this.managed = managed;
    }

    public Long getProcessId()
    {
        return processId;
    }

    public void setProcessId(Long processId)
    {
        this.processId = processId;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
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
}

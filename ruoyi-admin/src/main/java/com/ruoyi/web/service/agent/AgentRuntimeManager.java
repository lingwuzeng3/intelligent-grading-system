package com.ruoyi.web.service.agent;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.web.config.AgentRuntimeProperties;

/**
 * 负责托管 Python Agent 进程生命周期。
 */
@Service
public class AgentRuntimeManager
{
    private static final Logger log = LoggerFactory.getLogger(AgentRuntimeManager.class);

    private final AgentRuntimeProperties properties;
    private final Object lifecycleMonitor = new Object();

    private volatile Process managedProcess;

    public AgentRuntimeManager(AgentRuntimeProperties properties)
    {
        this.properties = properties;
    }

    public AgentRuntimeStatus syncWithConfigValue(String configValue)
    {
        boolean enabled = isEnabledValue(configValue);
        if (!enabled)
        {
            return stopManagedProcess("系统参数关闭智能体");
        }
        return ensureRunning();
    }

    public AgentRuntimeStatus ensureRunning()
    {
        if (!properties.isManageEnabled())
        {
            return snapshot(true, isHealthy(), false, resolveKnownProcessId(), "后端托管模式未启用");
        }

        synchronized (lifecycleMonitor)
        {
            if (isHealthy())
            {
                Long pid = resolveKnownProcessId();
                return snapshot(true, true, pid != null, pid, pid != null ? "智能体已运行" : "检测到外部智能体已运行");
            }

            Optional<ProcessHandle> staleProcess = findManagedProcessHandle();
            if (staleProcess.isPresent() && !staleProcess.get().isAlive())
            {
                clearPidFileQuietly();
            }

            if (managedProcess != null && managedProcess.isAlive())
            {
                boolean healthy = waitUntilHealthy(Duration.ofSeconds(properties.getStartupTimeoutSeconds()));
                Long pid = managedProcess.pid();
                if (healthy)
                {
                    return snapshot(true, true, true, pid, "智能体已运行");
                }
                destroyProcess(managedProcess);
                managedProcess = null;
                clearPidFileQuietly();
                return snapshot(true, false, false, pid, "智能体进程已启动但健康检查未通过");
            }

            Path workingDir = resolveWorkingDir();
            if (workingDir == null || !Files.isDirectory(workingDir))
            {
                return snapshot(true, false, false, null, "未找到 python-agent 工作目录，请检查 ims.agent.runtime.working-dir");
            }

            List<String> command = resolveCommand(workingDir);
            if (command.isEmpty())
            {
                return snapshot(true, false, false, null, "未找到可用的 Python 启动命令，请检查 ims.agent.runtime.python-command");
            }

            try
            {
                Files.createDirectories(resolveLogFile(workingDir).getParent());
                ProcessBuilder builder = new ProcessBuilder(command);
                builder.directory(workingDir.toFile());
                builder.environment().putIfAbsent("PYTHONUNBUFFERED", "1");
                builder.redirectErrorStream(true);
                builder.redirectOutput(ProcessBuilder.Redirect.appendTo(resolveLogFile(workingDir).toFile()));
                managedProcess = builder.start();
                writePidFile(managedProcess.pid());
                log.info("智能体进程已启动，pid={}, command={}", managedProcess.pid(), command);
            }
            catch (IOException e)
            {
                log.error("启动智能体进程失败", e);
                managedProcess = null;
                clearPidFileQuietly();
                return snapshot(true, false, false, null, "启动智能体失败: " + e.getMessage());
            }

            boolean healthy = waitUntilHealthy(Duration.ofSeconds(properties.getStartupTimeoutSeconds()));
            Long pid = managedProcess != null ? managedProcess.pid() : resolveKnownProcessId();
            if (healthy)
            {
                return snapshot(true, true, true, pid, "智能体已启动");
            }

            return snapshot(true, false, true, pid, "智能体进程已启动，但健康检查未通过，请检查日志");
        }
    }

    public AgentRuntimeStatus stopManagedProcess(String reason)
    {
        synchronized (lifecycleMonitor)
        {
            boolean stopped = false;
            Long pid = null;
            if (managedProcess != null)
            {
                pid = managedProcess.pid();
                stopped = destroyProcess(managedProcess);
                managedProcess = null;
            }
            else
            {
                Optional<ProcessHandle> handle = findManagedProcessHandle();
                if (handle.isPresent())
                {
                    pid = handle.get().pid();
                    stopped = destroyProcess(handle.get());
                }
            }
            clearPidFileQuietly();

            if (stopped)
            {
                log.info("智能体进程已停止，pid={}, reason={}", pid, reason);
                return snapshot(false, false, false, pid, "智能体已停止");
            }
            if (isHealthy())
            {
                return snapshot(false, true, false, pid, "配置已关闭，但检测到外部智能体仍在运行，请手工停止");
            }
            return snapshot(false, false, false, pid, "智能体已关闭");
        }
    }

    public boolean isHealthy()
    {
        HttpURLConnection connection = null;
        try
        {
            URL url = URI.create(normalizeBaseUrl() + "/health").toURL();
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(1200);
            connection.setReadTimeout(2000);
            connection.setRequestMethod("GET");
            return connection.getResponseCode() >= 200 && connection.getResponseCode() < 300;
        }
        catch (Exception e)
        {
            return false;
        }
        finally
        {
            if (connection != null)
            {
                connection.disconnect();
            }
        }
    }

    public String getBaseUrl()
    {
        return normalizeBaseUrl();
    }

    public static boolean isEnabledValue(String raw)
    {
        if (StringUtils.isEmpty(raw))
        {
            return false;
        }
        String lowered = raw.trim().toLowerCase();
        return !("0".equals(lowered) || "false".equals(lowered) || "off".equals(lowered) || "disabled".equals(lowered));
    }

    private boolean waitUntilHealthy(Duration timeout)
    {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline))
        {
            if (isHealthy())
            {
                return true;
            }
            try
            {
                Thread.sleep(500);
            }
            catch (InterruptedException e)
            {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return isHealthy();
    }

    private List<String> resolveCommand(Path workingDir)
    {
        List<String> command = new ArrayList<>();
        String pythonCommand = properties.getPythonCommand();
        if (StringUtils.isNotEmpty(pythonCommand))
        {
            Path candidate = workingDir.resolve(pythonCommand).normalize();
            command.add(Files.exists(candidate) ? candidate.toString() : pythonCommand);
            command.add(properties.getScriptName());
            return command;
        }

        List<Path> fileCandidates = List.of(
                workingDir.resolve(".venv/bin/python"),
                workingDir.resolve(".venv/Scripts/python.exe"));
        for (Path candidate : fileCandidates)
        {
            if (Files.isRegularFile(candidate))
            {
                command.add(candidate.toString());
                command.add(properties.getScriptName());
                return command;
            }
        }

        command.add("python3");
        command.add(properties.getScriptName());
        return command;
    }

    private Path resolveWorkingDir()
    {
        if (StringUtils.isNotEmpty(properties.getWorkingDir()))
        {
            return Path.of(properties.getWorkingDir()).toAbsolutePath().normalize();
        }
        String userDir = System.getProperty("user.dir");
        Path current = Path.of(userDir).toAbsolutePath().normalize();
        Path direct = current.resolve("python-agent");
        if (Files.isDirectory(direct))
        {
            return direct;
        }
        Path sibling = current.resolve("../python-agent").normalize();
        if (Files.isDirectory(sibling))
        {
            return sibling;
        }
        return direct;
    }

    private Path resolveLogFile(Path workingDir) throws IOException
    {
        Path logDir = workingDir.resolve("logs");
        Files.createDirectories(logDir);
        return logDir.resolve("agent-runtime.log");
    }

    private Path resolvePidFile()
    {
        Path workingDir = resolveWorkingDir();
        return workingDir.resolve(".agent-runtime.pid");
    }

    private void writePidFile(long pid) throws IOException
    {
        Files.writeString(resolvePidFile(), String.valueOf(pid), StandardCharsets.UTF_8);
    }

    private Optional<ProcessHandle> findManagedProcessHandle()
    {
        Path pidFile = resolvePidFile();
        if (!Files.isRegularFile(pidFile))
        {
            return Optional.empty();
        }
        try
        {
            String raw = Files.readString(pidFile, StandardCharsets.UTF_8).trim();
            if (raw.isEmpty())
            {
                return Optional.empty();
            }
            long pid = Long.parseLong(raw);
            Optional<ProcessHandle> handle = ProcessHandle.of(pid);
            if (handle.isPresent() && handle.get().isAlive())
            {
                return handle;
            }
        }
        catch (Exception e)
        {
            log.warn("读取智能体 PID 文件失败", e);
        }
        return Optional.empty();
    }

    private Long resolveKnownProcessId()
    {
        if (managedProcess != null && managedProcess.isAlive())
        {
            return managedProcess.pid();
        }
        return findManagedProcessHandle().map(ProcessHandle::pid).orElse(null);
    }

    private void clearPidFileQuietly()
    {
        try
        {
            Files.deleteIfExists(resolvePidFile());
        }
        catch (Exception e)
        {
            log.warn("清理智能体 PID 文件失败", e);
        }
    }

    private boolean destroyProcess(Process process)
    {
        return process != null && destroyProcess(process.toHandle());
    }

    private boolean destroyProcess(ProcessHandle handle)
    {
        try
        {
            handle.destroy();
            handle.onExit().get(Duration.ofSeconds(8).toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
            return true;
        }
        catch (Exception e)
        {
            try
            {
                handle.destroyForcibly();
                handle.onExit().get(Duration.ofSeconds(5).toMillis(), java.util.concurrent.TimeUnit.MILLISECONDS);
                return true;
            }
            catch (Exception ex)
            {
                log.warn("强制停止智能体进程失败, pid={}", handle.pid(), ex);
                return false;
            }
        }
    }

    private AgentRuntimeStatus snapshot(boolean enabled, boolean healthy, boolean managed, Long processId, String message)
    {
        return AgentRuntimeStatus.of(enabled, properties.isManageEnabled(), healthy || processId != null, healthy,
                managed, processId, message, normalizeBaseUrl(),
                resolveWorkingDir() != null ? resolveWorkingDir().toString() : null);
    }

    private String normalizeBaseUrl()
    {
        String baseUrl = properties.getBaseUrl();
        return StringUtils.isEmpty(baseUrl) ? "http://127.0.0.1:18081" : baseUrl.replaceAll("/+$", "");
    }
}

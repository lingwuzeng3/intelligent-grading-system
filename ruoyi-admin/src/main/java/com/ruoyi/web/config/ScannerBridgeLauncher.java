package com.ruoyi.web.config;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 后端启动后自动拉起「扫描仪本地桥接服务」（python-service/scanner-bridge/scanner_bridge.py）。
 *
 * 这样启动项目时无需再手动双击 start.bat；应用关闭时同步结束该进程。
 * 仅 Windows 生效（桥接服务依赖 WIA COM），端口已在监听时跳过，避免重复启动。
 * 可通过 application.yml 的 scanner.bridge.enabled=false 关闭。
 *
 * @author ruoyi
 */
@Component
@ConditionalOnProperty(prefix = "scanner.bridge", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ScannerBridgeLauncher implements ApplicationRunner, DisposableBean
{
    private static final Logger log = LoggerFactory.getLogger(ScannerBridgeLauncher.class);

    /** python 可执行文件（也可配置绝对路径） */
    @Value("${scanner.bridge.python:python}")
    private String python;

    /** 桥接服务 WebSocket 端口 */
    @Value("${scanner.bridge.port:9090}")
    private int port;

    /** 脚本路径（可选，留空自动查找） */
    @Value("${scanner.bridge.script:}")
    private String scriptPath;

    /** 桥接服务输出日志 */
    @Value("${scanner.bridge.log-file:logs/scanner-bridge.log}")
    private String logFile;

    private Process process;

    @Override
    public void run(ApplicationArguments args)
    {
        if (!isWindows())
        {
            log.info("[扫描桥] 当前不是 Windows 环境，跳过自动启动");
            return;
        }
        if (isPortOpen())
        {
            log.info("[扫描桥] 端口 {} 已在监听，跳过自动启动", port);
            return;
        }
        File script = resolveScript();
        if (script == null)
        {
            log.warn("[扫描桥] 未找到 scanner_bridge.py，跳过自动启动（可配置 scanner.bridge.script 指定路径）");
            return;
        }
        try
        {
            List<String> command = new ArrayList<>();
            command.add(python);
            command.add("-u");
            command.add(script.getName());
            command.add(String.valueOf(port));

            ProcessBuilder builder = new ProcessBuilder(command);
            builder.directory(script.getParentFile());
            builder.redirectErrorStream(true);
            File target = new File(logFile).getAbsoluteFile();
            File parent = target.getParentFile();
            if (parent != null && !parent.exists())
            {
                parent.mkdirs();
            }
            builder.redirectOutput(ProcessBuilder.Redirect.appendTo(target));

            process = builder.start();
            Thread.sleep(1500L);
            if (process.isAlive())
            {
                log.info("[扫描桥] 已启动 ws://127.0.0.1:{}/scan，日志：{}", port, target);
            }
            else
            {
                log.error("[扫描桥] 启动失败，请查看日志：{}", target);
            }
        }
        catch (IOException e)
        {
            log.warn("[扫描桥] 启动失败（python 是否可用？）：{}", e.getMessage());
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 查找 scanner_bridge.py：优先配置路径，其次从工作目录/代码位置向上逐级查找。
     */
    private File resolveScript()
    {
        if (scriptPath != null && !scriptPath.trim().isEmpty())
        {
            File configured = new File(scriptPath.trim());
            if (configured.isFile())
            {
                return configured;
            }
            log.warn("[扫描桥] 配置的脚本不存在：{}", configured.getAbsolutePath());
        }
        List<File> bases = new ArrayList<>();
        bases.add(new File(System.getProperty("user.dir", ".")));
        try
        {
            File code = new File(ScannerBridgeLauncher.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            bases.add(code.isDirectory() ? code : code.getParentFile());
        }
        catch (Exception ignored)
        {
            // 取不到代码位置时忽略
        }
        for (File base : bases)
        {
            File current = base;
            for (int i = 0; i < 5 && current != null; i++)
            {
                File candidate = new File(current, "python-service/scanner-bridge/scanner_bridge.py");
                if (candidate.isFile())
                {
                    return candidate;
                }
                current = current.getParentFile();
            }
        }
        return null;
    }

    /** 端口是否已被监听 */
    private boolean isPortOpen()
    {
        try (Socket socket = new Socket())
        {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 500);
            return true;
        }
        catch (IOException e)
        {
            return false;
        }
    }

    private boolean isWindows()
    {
        return System.getProperty("os.name", "").toLowerCase().contains("win");
    }

    /** 应用关闭时结束桥接服务进程 */
    @Override
    public void destroy()
    {
        if (process == null)
        {
            return;
        }
        try
        {
            process.descendants().forEach(ProcessHandle::destroy);
        }
        catch (Exception ignored)
        {
            // 忽略
        }
        if (process.isAlive())
        {
            process.destroy();
        }
        log.info("[扫描桥] 已随应用停止");
    }
}

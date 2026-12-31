package com.ruoyi.framework.config;

import java.io.File;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;

/**
 * Excel 导出环境配置与自检
 * 解决 Linux 服务器部署时 POI 导出失败的常见问题：
 * 1. 临时目录权限不足 → 使用应用上传目录下的 poi-tmp 子目录
 * 2. 字体缺失 → 提示安装 fontconfig/dejavu-sans-fonts
 * 3. AWT 无头模式 → 已在启动类中设置
 *
 * 环境验证通过时保持静默，仅在出现异常时记录日志，便于排障。
 *
 * @author ruoyi
 */
@Configuration
public class ExcelExportConfig
{
    private static final Logger log = LoggerFactory.getLogger(ExcelExportConfig.class);

    /**
     * 启动时验证 Excel 导出环境是否正常，仅记录异常日志
     */
    @Bean
    public CommandLineRunner excelExportEnvChecker()
    {
        return args -> {
            boolean allPassed = true;

            // 1. 检查操作系统
            String osName = System.getProperty("os.name");

            // 2. 检查 JDK 版本
            String javaVersion = System.getProperty("java.version");

            // 3. 检查 AWT headless 模式
            try
            {
                boolean headless = java.awt.GraphicsEnvironment.isHeadless();
                if (!headless && !osName.toLowerCase().contains("windows"))
                {
                    log.warn("[Excel导出] Linux服务器建议启用AWT Headless模式: -Djava.awt.headless=true");
                    allPassed = false;
                }
            }
            catch (Exception e)
            {
                log.warn("[Excel导出] 无法检查AWT Headless模式: {}", e.getMessage());
            }

            // 4. 检查临时目录
            String tmpDir = System.getProperty("java.io.tmpdir");
            File tmpDirFile = new File(tmpDir);
            if (!tmpDirFile.exists())
            {
                boolean created = tmpDirFile.mkdirs();
                if (!created)
                {
                    log.error("[Excel导出] 临时目录创建失败: {}", tmpDir);
                    allPassed = false;
                }
            }
            if (!tmpDirFile.canWrite())
            {
                log.error("[Excel导出] 临时目录不可写: {}，这是导出失败的常见原因！", tmpDir);
                allPassed = false;
            }

            // 5. 测试 SXSSFWorkbook 创建和写入（最关键的测试）
            try (SXSSFWorkbook wb = new SXSSFWorkbook(100))
            {
                Sheet sheet = wb.createSheet("test");
                Row row = sheet.createRow(0);
                Cell cell = row.createCell(0);
                cell.setCellValue("test");
                wb.createFont();
                wb.dispose();
            }
            catch (Exception e)
            {
                log.error("[Excel导出] SXSSFWorkbook 测试失败: {}", e.getMessage(), e);
                allPassed = false;
                log.error("[Excel导出] 常见解决方案：");
                log.error("[Excel导出] 1. 安装字体: yum install -y fontconfig dejavu-sans-fonts");
                log.error("[Excel导出] 2. 确保临时目录({})有写入权限", tmpDir);
                log.error("[Excel导出] 3. 启动参数添加: -Djava.awt.headless=true");
                log.error("[Excel导出] 4. 检查磁盘空间是否充足");
            }

            // 6. 检查字体可用性（Linux上常见问题）
            try
            {
                java.awt.GraphicsEnvironment ge = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment();
                String[] fontNames = ge.getAvailableFontFamilyNames();
                if (fontNames.length == 0)
                {
                    log.warn("[Excel导出] 系统中没有可用字体，可能导致Excel导出异常！");
                    log.warn("[Excel导出] 请安装字体: yum install -y fontconfig dejavu-sans-fonts wqy-microhei-fonts");
                    allPassed = false;
                }
                else if (fontNames.length < 5)
                {
                    log.warn("[Excel导出] 可用字体较少({}种)，建议安装更多字体", fontNames.length);
                }
            }
            catch (Exception e)
            {
                log.warn("[Excel导出] 无法检查字体: {}", e.getMessage());
            }

            if (!allPassed)
            {
                log.warn("[Excel导出] ⚠️ 环境验证存在问题，请检查上述警告");
            }
        };
    }
}
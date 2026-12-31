
package com.ruoyi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启动程序
 * 
 * @author ruoyi
 */
@SpringBootApplication(scanBasePackages = { "com.ruoyi" }, exclude = { DataSourceAutoConfiguration.class })
@EnableScheduling
public class RuoYiApplication {
    public static void main(String[] args) {// 生成指定url对应的二维码到文件，宽和高都是300像素
        // 设置 AWT 无头模式，解决 Linux 服务器上 POI 导出 Excel 时报错的问题
        System.setProperty("java.awt.headless", "true");
        // 设置 POI 临时文件目录，避免默认临时目录权限不足导致 SXSSF 导出失败
        String poiTmpDir = System.getProperty("poi.tmpdir", System.getProperty("java.io.tmpdir"));
        System.setProperty("java.io.tmpdir", poiTmpDir);

        // System.setProperty("spring.devtools.restart.enabled", "false");
        SpringApplication.run(RuoYiApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  若依启动成功   ლ(´ڡ`ლ)ﾞ  \n" +
                " .-------.       ____     __        \n" +
                " |  _ _   \\      \\   \\   /  /    \n" +
                " | ( ' )  |       \\  _. /  '       \n" +
                " |(_ o _) /        _( )_ .'         \n" +
                " | (_,_).' __  ___(_ o _)'          \n" +
                " |  |\\ \\  |  ||   |(_,_)'         \n" +
                " |  | \\ `'   /|   `-'  /           \n" +
                " |  |  \\    /  \\      /           \n" +
                " ''-'   `'-'    `-..-'              ");
    }

}

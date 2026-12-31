package com.ruoyi.common.config;

import java.io.File;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 读取项目相关配置
 * 
 * @author ruoyi
 */
@Component
@ConfigurationProperties(prefix = "ruoyi")
public class RuoYiConfig
{
    /** 项目名称 */
    private String name;

    /** 版本 */
    private String version;

    /** 版权年份 */
    private String copyrightYear;

    /** 上传路径 */
    private static String profile;

    /** 获取地址开关 */
    private static boolean addressEnabled;

    /** 验证码类型 */
    private static String captchaType;

    public String getName()
    {
        return name;
    }

    public void setName(String name)
    {
        this.name = name;
    }

    public String getVersion()
    {
        return version;
    }

    public void setVersion(String version)
    {
        this.version = version;
    }

    public String getCopyrightYear()
    {
        return copyrightYear;
    }

    public void setCopyrightYear(String copyrightYear)
    {
        this.copyrightYear = copyrightYear;
    }

    public static String getProfile()
    {
        return profile;
    }

    public void setProfile(String profile)
    {
        if (profile != null && !profile.trim().isEmpty() && !new File(profile).isAbsolute())
        {
            profile = resolveBaseDir() + File.separator + profile;
        }
        RuoYiConfig.profile = profile;
    }

    /**
     * 解析相对路径的基准目录：生产环境为 jar 所在目录，开发环境为项目根目录
     */
    private static String resolveBaseDir()
    {
        try
        {
            String location = RuoYiConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI().getPath();
            int idx = location.indexOf("!/");
            if (idx >= 0)
            {
                location = location.substring(0, idx);
            }
            File codeFile = new File(location);
            if (codeFile.isFile())
            {
                return codeFile.getParentFile().getAbsolutePath();
            }
            File dir = codeFile;
            while (dir != null)
            {
                if (new File(dir, "ruoyi-ui").isDirectory() && new File(dir, "ruoyi-admin").isDirectory())
                {
                    return dir.getAbsolutePath();
                }
                dir = dir.getParentFile();
            }
        }
        catch (Exception ignored)
        {
        }
        return System.getProperty("user.dir");
    }

    public static boolean isAddressEnabled()
    {
        return addressEnabled;
    }

    public void setAddressEnabled(boolean addressEnabled)
    {
        RuoYiConfig.addressEnabled = addressEnabled;
    }

    public static String getCaptchaType() {
        return captchaType;
    }

    public void setCaptchaType(String captchaType) {
        RuoYiConfig.captchaType = captchaType;
    }

    /**
     * 获取导入上传路径
     */
    public static String getImportPath()
    {
        return getProfile() + "/import";
    }

    /**
     * 获取头像上传路径
     */
    public static String getAvatarPath()
    {
        return getProfile() + "/avatar";
    }

    /**
     * 获取下载路径
     */
    public static String getDownloadPath()
    {
        return getProfile() + "/download/";
    }

    /**
     * 获取上传路径
     */
    public static String getUploadPath()
    {
        return getProfile() + "/upload";
    }

    /**
     * 获取图片上传路径（专门存储图片的文件夹）
     */
    public static String getImagePath()
    {
        return getProfile() + "/images";
    }
}

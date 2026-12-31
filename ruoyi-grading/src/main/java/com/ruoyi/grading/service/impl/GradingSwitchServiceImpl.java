package com.ruoyi.grading.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.grading.service.IGradingSwitchService;
import com.ruoyi.system.service.ISysConfigService;

/**
 * 阅卷业务开关Service业务层处理
 *
 * 从 sys_config 读取，参数值由「系统管理 → 参数设置」维护，
 * 读取走 RuoYi 的 Redis 缓存，修改后即时生效。
 *
 * @author swz
 * @date 2026-10-30
 */
@Service
public class GradingSwitchServiceImpl implements IGradingSwitchService
{
    private static final Logger log = LoggerFactory.getLogger(GradingSwitchServiceImpl.class);

    @Autowired
    private ISysConfigService configService;

    @Override
    public boolean isSmartEnabled()
    {
        try
        {
            String value = configService.selectConfigByKey(KEY_SMART_ENABLED);
            // 未配置时按开启处理，保持系统原有行为
            if (StringUtils.isEmpty(value))
            {
                return true;
            }
            return "true".equalsIgnoreCase(value.trim());
        }
        catch (Exception e)
        {
            // 参数读取异常不应阻断阅卷，退回原有行为
            log.warn("读取参数 {} 失败，按开启处理: {}", KEY_SMART_ENABLED, e.getMessage());
            return true;
        }
    }
}

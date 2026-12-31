package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.SiteConfig;
import com.ruoyi.system.mapper.SysSiteConfigMapper;
import com.ruoyi.system.service.ISysSiteConfigService;

/**
 * 站点配置 服务层实现
 *
 * @author ruoyi
 */
@Service
public class SysSiteConfigServiceImpl implements ISysSiteConfigService
{
    @Autowired
    private SysSiteConfigMapper siteConfigMapper;

    @Override
    public List<SiteConfig> selectSiteConfigList(SiteConfig siteConfig)
    {
        return siteConfigMapper.selectSiteConfigList(siteConfig);
    }

    @Override
    public SiteConfig selectSiteConfigById(Long id)
    {
        return siteConfigMapper.selectSiteConfigById(id);
    }

    @Override
    public SiteConfig selectActiveSiteConfig()
    {
        return siteConfigMapper.selectActiveSiteConfig();
    }

    @Override
    public int insertSiteConfig(SiteConfig siteConfig)
    {
        return siteConfigMapper.insertSiteConfig(siteConfig);
    }

    @Override
    public int updateSiteConfig(SiteConfig siteConfig)
    {
        return siteConfigMapper.updateSiteConfig(siteConfig);
    }
}
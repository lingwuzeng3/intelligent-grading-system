package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.SiteConfig;

/**
 * 站点配置 服务层
 *
 * @author ruoyi
 */
public interface ISysSiteConfigService
{
    /**
     * 查询站点配置列表
     *
     * @param siteConfig 站点配置信息
     * @return 站点配置集合
     */
    public List<SiteConfig> selectSiteConfigList(SiteConfig siteConfig);

    /**
     * 根据ID查询站点配置
     *
     * @param id 站点配置ID
     * @return 站点配置信息
     */
    public SiteConfig selectSiteConfigById(Long id);

    /**
     * 查询当前（默认）生效的站点配置
     *
     * @return 站点配置信息，无则返回 null
     */
    public SiteConfig selectActiveSiteConfig();

    /**
     * 新增站点配置
     *
     * @param siteConfig 站点配置信息
     * @return 结果
     */
    public int insertSiteConfig(SiteConfig siteConfig);

    /**
     * 修改站点配置
     *
     * @param siteConfig 站点配置信息
     * @return 结果
     */
    public int updateSiteConfig(SiteConfig siteConfig);
}
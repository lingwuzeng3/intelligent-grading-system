package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.SiteConfig;
import com.ruoyi.system.service.ISysSiteConfigService;

/**
 * 站点配置 信息操作处理
 * 官网 / PC后台 / 移动端的标题、Logo、版权、技术支持、联系方式等品牌信息统一由此接口下发给各端动态展示。
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/siteConfig")
public class SysSiteConfigController extends BaseController
{
    @Autowired
    private ISysSiteConfigService siteConfigService;

    /**
     * 获取站点配置列表
     */
    @PreAuthorize("@ss.hasPermi('system:siteconfig:list')")
    @GetMapping("/list")
    public TableDataInfo list(SiteConfig siteConfig)
    {
        startPage();
        List<SiteConfig> list = siteConfigService.selectSiteConfigList(siteConfig);
        return getDataTable(list);
    }

    /**
     * 根据编号获取站点配置详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:siteconfig:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(siteConfigService.selectSiteConfigById(id));
    }

    /**
     * 获取当前（默认）生效的站点配置
     * PC官网、登录页、移动端等无需登录即可读取品牌信息。
     */
    @Anonymous
    @GetMapping("/active")
    public AjaxResult active()
    {
        return success(siteConfigService.selectActiveSiteConfig());
    }

    /**
     * 新增站点配置
     */
    @PreAuthorize("@ss.hasPermi('system:siteconfig:add')")
    @Log(title = "站点配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody SiteConfig siteConfig)
    {
        siteConfig.setCreateBy(getUsername());
        return toAjax(siteConfigService.insertSiteConfig(siteConfig));
    }

    /**
     * 修改站点配置
     */
    @PreAuthorize("@ss.hasPermi('system:siteconfig:edit')")
    @Log(title = "站点配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody SiteConfig siteConfig)
    {
        siteConfig.setUpdateBy(getUsername());
        return toAjax(siteConfigService.updateSiteConfig(siteConfig));
    }
}
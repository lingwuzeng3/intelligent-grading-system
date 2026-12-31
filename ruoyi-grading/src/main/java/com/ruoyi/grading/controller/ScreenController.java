package com.ruoyi.grading.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.grading.service.IScreenService;

/**
 * 数字大屏
 *
 * @author swz
 * @date 2026-11-04
 */
@RestController
@RequestMapping("/grading/screen")
public class ScreenController extends BaseController
{
    @Autowired
    private IScreenService screenService;

    /**
     * 大屏总览数据：一次返回全部看板所需的聚合结果
     */
    @PreAuthorize("@ss.hasPermi('grading:screen:list')")
    @GetMapping("/overview")
    public AjaxResult overview()
    {
        return success(screenService.selectOverview());
    }
}

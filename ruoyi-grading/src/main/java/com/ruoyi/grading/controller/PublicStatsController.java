package com.ruoyi.grading.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.grading.service.IPublicStatsService;

/**
 * 首页公开统计Controller
 * <p>
 * 供官网/落地页匿名展示系统规模，只返回聚合计数，不含明细与个人信息。
 * 该路径已在 SecurityConfig 中放行匿名访问（/public/stats）。
 *
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/public")
public class PublicStatsController extends BaseController
{
    @Autowired
    private IPublicStatsService publicStatsService;

    /**
     * 系统规模统计（匿名可访问）
     */
    @GetMapping("/stats")
    public AjaxResult stats()
    {
        Map<String, Object> overview = publicStatsService.selectOverview();
        return success(overview);
    }
}
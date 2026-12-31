package com.ruoyi.grading.service;

import java.util.Map;

/**
 * 首页公开统计Service接口
 *
 * @author swz
 * @date 2026-10-23
 */
public interface IPublicStatsService
{
    /**
     * 查询系统规模统计（仅聚合计数）
     *
     * @return 计数集合
     */
    public Map<String, Object> selectOverview();
}
package com.ruoyi.grading.mapper;

import java.util.Map;

/**
 * 首页公开统计Mapper接口
 * <p>
 * 仅提供聚合计数，用于官网/落地页展示系统规模，不返回任何明细与个人信息。
 *
 * @author swz
 * @date 2026-10-23
 */
public interface PublicStatsMapper
{
    /**
     * 查询智能阅卷系统各业务表的有效数据量（已排除逻辑删除）
     *
     * @return 计数集合
     */
    public Map<String, Object> selectOverview();
}
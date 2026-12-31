package com.ruoyi.grading.service.impl;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.PublicStatsMapper;
import com.ruoyi.grading.service.IPublicStatsService;

/**
 * 首页公开统计Service业务层处理
 *
 * @author swz
 * @date 2026-10-23
 */
@Service
public class PublicStatsServiceImpl implements IPublicStatsService
{
    @Autowired
    private PublicStatsMapper publicStatsMapper;

    /**
     * 查询系统规模统计（仅聚合计数）
     *
     * @return 计数集合
     */
    @Override
    public Map<String, Object> selectOverview()
    {
        return publicStatsMapper.selectOverview();
    }
}
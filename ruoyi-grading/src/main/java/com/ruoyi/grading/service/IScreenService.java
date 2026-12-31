package com.ruoyi.grading.service;

import java.util.Map;

/**
 * 数字大屏统计服务
 *
 * @author swz
 * @date 2026-11-04
 */
public interface IScreenService
{
    /**
     * 大屏总览：一次返回全部看板数据，减少前端请求次数
     */
    Map<String, Object> selectOverview();
}

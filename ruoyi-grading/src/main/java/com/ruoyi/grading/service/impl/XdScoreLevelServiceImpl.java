package com.ruoyi.grading.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdScoreLevelMapper;
import com.ruoyi.grading.domain.XdScoreLevel;
import com.ruoyi.grading.service.IXdScoreLevelService;

/**
 * 成绩等级配置Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdScoreLevelServiceImpl implements IXdScoreLevelService 
{
    @Autowired
    private XdScoreLevelMapper scoreLevelMapper;

    /**
     * 查询成绩等级配置
     * 
     * @param levelId 成绩等级配置主键
     * @return 成绩等级配置
     */
    @Override
    public XdScoreLevel selectXdScoreLevelByLevelId(Long levelId)
    {
        return scoreLevelMapper.selectXdScoreLevelByLevelId(levelId);
    }

    /**
     * 查询成绩等级配置列表
     * 
     * @param scoreLevel 成绩等级配置
     * @return 成绩等级配置
     */
    @Override
    public List<XdScoreLevel> selectXdScoreLevelList(XdScoreLevel scoreLevel)
    {
        return scoreLevelMapper.selectXdScoreLevelList(scoreLevel);
    }

    /**
     * 新增成绩等级配置
     * 
     * @param scoreLevel 成绩等级配置
     * @return 结果
     */
    @Override
    public int insertXdScoreLevel(XdScoreLevel scoreLevel)
    {
        scoreLevel.setCreateTime(DateUtils.getNowDate());
        return scoreLevelMapper.insertXdScoreLevel(scoreLevel);
    }

    /**
     * 修改成绩等级配置
     * 
     * @param scoreLevel 成绩等级配置
     * @return 结果
     */
    @Override
    public int updateXdScoreLevel(XdScoreLevel scoreLevel)
    {
        scoreLevel.setUpdateTime(DateUtils.getNowDate());
        return scoreLevelMapper.updateXdScoreLevel(scoreLevel);
    }

    /**
     * 批量删除成绩等级配置
     * 
     * @param levelIds 需要删除的成绩等级配置主键
     * @return 结果
     */
    @Override
    public int deleteXdScoreLevelByLevelIds(Long[] levelIds)
    {
        return scoreLevelMapper.deleteXdScoreLevelByLevelIds(levelIds);
    }

    /**
     * 删除成绩等级配置信息
     * 
     * @param levelId 成绩等级配置主键
     * @return 结果
     */
    @Override
    public int deleteXdScoreLevelByLevelId(Long levelId)
    {
        return scoreLevelMapper.deleteXdScoreLevelByLevelId(levelId);
    }

    /**
     * 成绩等级分布：基于 xd_exam_score 按等级分组统计人数与均分，并计算各等级占比。
     */
    @Override
    public Map<String, Object> distribution(Long examCourseId, Long classId)
    {
        List<Map<String, Object>> rows = scoreLevelMapper.selectLevelDistribution(examCourseId, classId);
        int total = 0;
        for (Map<String, Object> row : rows)
        {
            total += toInt(row.get("studentCount"));
        }
        for (Map<String, Object> row : rows)
        {
            int count = toInt(row.get("studentCount"));
            double rate = total > 0 ? Math.round(count * 1000.0 / total) / 10.0 : 0.0;
            row.put("rate", rate);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("distributions", rows);
        return data;
    }

    private int toInt(Object v)
    {
        if (v == null)
        {
            return 0;
        }
        if (v instanceof Number)
        {
            return ((Number) v).intValue();
        }
        try
        {
            return Integer.parseInt(String.valueOf(v));
        }
        catch (NumberFormatException e)
        {
            return 0;
        }
    }
}

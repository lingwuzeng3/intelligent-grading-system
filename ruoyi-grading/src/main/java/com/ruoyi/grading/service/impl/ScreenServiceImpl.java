package com.ruoyi.grading.service.impl;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ruoyi.grading.mapper.ScreenMapper;
import com.ruoyi.grading.service.IScreenService;

/**
 * 数字大屏统计服务实现
 *
 * @author swz
 * @date 2026-11-04
 */
@Service
public class ScreenServiceImpl implements IScreenService
{
    @Autowired
    private ScreenMapper screenMapper;

    @Override
    public Map<String, Object> selectOverview()
    {
        Map<String, Object> data = new HashMap<>(16);

        Map<String, Object> summary = screenMapper.selectSummary();
        data.put("summary", summary == null ? new HashMap<String, Object>() : summary);

        data.put("levelDistribution", screenMapper.selectLevelDistribution());
        data.put("classAvg", screenMapper.selectClassAvg());
        data.put("courseAvg", screenMapper.selectCourseAvg());
        data.put("reviewStatus", screenMapper.selectReviewStatus());
        data.put("examType", screenMapper.selectExamType());
        data.put("recentExams", screenMapper.selectRecentExams());
        data.put("scanStatus", screenMapper.selectScanStatus());
        data.put("recentSheets", screenMapper.selectRecentSheets());
        data.put("teacherWorkload", screenMapper.selectTeacherWorkload());
        data.put("examTrend", screenMapper.selectExamTrend());
        return data;
    }
}

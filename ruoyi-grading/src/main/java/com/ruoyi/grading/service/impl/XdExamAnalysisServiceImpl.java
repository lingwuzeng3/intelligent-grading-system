package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.mapper.XdExamAnalysisMapper;
import com.ruoyi.grading.mapper.XdExamCourseMapper;
import com.ruoyi.grading.domain.XdExamAnalysis;
import com.ruoyi.grading.service.IXdExamAnalysisService;

/**
 * 考试分析Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdExamAnalysisServiceImpl implements IXdExamAnalysisService 
{
    @Autowired
    private XdExamAnalysisMapper examAnalysisMapper;

    @Autowired
    private XdExamCourseMapper examCourseMapper;

    /**
     * 查询考试分析
     * 
     * @param analysisId 考试分析主键
     * @return 考试分析
     */
    @Override
    public XdExamAnalysis selectXdExamAnalysisByAnalysisId(Long analysisId)
    {
        return examAnalysisMapper.selectXdExamAnalysisByAnalysisId(analysisId);
    }

    /**
     * 查询考试分析列表
     * 
     * @param examAnalysis 考试分析
     * @return 考试分析
     */
    @Override
    public List<XdExamAnalysis> selectXdExamAnalysisList(XdExamAnalysis examAnalysis)
    {
        return examAnalysisMapper.selectXdExamAnalysisList(examAnalysis);
    }

    /**
     * 新增考试分析
     * 
     * @param examAnalysis 考试分析
     * @return 结果
     */
    @Override
    public int insertXdExamAnalysis(XdExamAnalysis examAnalysis)
    {
        examAnalysis.setCreateTime(DateUtils.getNowDate());
        return examAnalysisMapper.insertXdExamAnalysis(examAnalysis);
    }

    /**
     * 修改考试分析
     * 
     * @param examAnalysis 考试分析
     * @return 结果
     */
    @Override
    public int updateXdExamAnalysis(XdExamAnalysis examAnalysis)
    {
        examAnalysis.setUpdateTime(DateUtils.getNowDate());
        return examAnalysisMapper.updateXdExamAnalysis(examAnalysis);
    }

    /**
     * 批量删除考试分析
     * 
     * @param analysisIds 需要删除的考试分析主键
     * @return 结果
     */
    @Override
    public int deleteXdExamAnalysisByAnalysisIds(Long[] analysisIds)
    {
        return examAnalysisMapper.deleteXdExamAnalysisByAnalysisIds(analysisIds);
    }

    /**
     * 删除考试分析信息
     * 
     * @param analysisId 考试分析主键
     * @return 结果
     */
    @Override
    public int deleteXdExamAnalysisByAnalysisId(Long analysisId)
    {
        return examAnalysisMapper.deleteXdExamAnalysisByAnalysisId(analysisId);
    }

    /**
     * 按考试科目生成班级成绩分析：从 xd_exam_score 聚合平均分/最高分/最低分/及格率/优秀率。
     * 同一「考试科目 + 班级」已有记录时更新，否则新增。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateByExamCourse(Long examCourseId)
    {
        if (examCourseId == null)
        {
            throw new ServiceException("请先选择考试科目");
        }
        List<Map<String, Object>> stats = examAnalysisMapper.selectClassStats(examCourseId);
        if (stats == null || stats.isEmpty())
        {
            throw new ServiceException("该考试科目下还没有成绩数据，请先完成识别判分或录入成绩");
        }

        // 已存在的分析记录，按班级索引，避免重复插入
        XdExamAnalysis cond = new XdExamAnalysis();
        cond.setExamCourseId(examCourseId);
        Map<Long, XdExamAnalysis> exists = new HashMap<>();
        for (XdExamAnalysis a : examAnalysisMapper.selectXdExamAnalysisList(cond))
        {
            if (a.getClassId() != null)
            {
                exists.put(a.getClassId(), a);
            }
        }

        // 难度系数需要满分
        BigDecimal fullScore = null;
        XdExamCourse examCourse = examCourseMapper.selectXdExamCourseByExamCourseId(examCourseId);
        if (examCourse != null)
        {
            fullScore = examCourse.getFullScore();
        }

        String username = SecurityUtils.getUsername();
        ObjectMapper om = new ObjectMapper();
        int count = 0;
        for (Map<String, Object> row : stats)
        {
            Long classId = toLong(row.get("classId"));
            if (classId == null)
            {
                continue;
            }
            int studentCount = toInt(row.get("studentCount"));
            int passCount = toInt(row.get("passCount"));
            int excellentCount = toInt(row.get("excellentCount"));
            BigDecimal avgScore = toDecimal(row.get("avgScore"));

            XdExamAnalysis analysis = exists.get(classId);
            boolean isNew = analysis == null;
            if (isNew)
            {
                analysis = new XdExamAnalysis();
                analysis.setExamCourseId(examCourseId);
                analysis.setClassId(classId);
                analysis.setDelFlag("0");
                analysis.setCreateBy(username);
                analysis.setCreateTime(DateUtils.getNowDate());
            }

            analysis.setAvgScore(avgScore);
            analysis.setMaxScore(toDecimal(row.get("maxScore")));
            analysis.setMinScore(toDecimal(row.get("minScore")));
            analysis.setPassRate(rate(passCount, studentCount));
            analysis.setExcellentRate(rate(excellentCount, studentCount));
            analysis.setDifficulty(difficulty(avgScore, fullScore));

            Map<String, Object> detail = new HashMap<>();
            detail.put("studentCount", studentCount);
            detail.put("passCount", passCount);
            detail.put("excellentCount", excellentCount);
            detail.put("avgObjective", toDecimal(row.get("avgObjective")));
            detail.put("avgSubjective", toDecimal(row.get("avgSubjective")));
            try
            {
                analysis.setAnalysisData(om.writeValueAsString(detail));
            }
            catch (Exception e)
            {
                analysis.setAnalysisData("{}");
            }

            if (isNew)
            {
                examAnalysisMapper.insertXdExamAnalysis(analysis);
            }
            else
            {
                analysis.setUpdateBy(username);
                analysis.setUpdateTime(DateUtils.getNowDate());
                examAnalysisMapper.updateXdExamAnalysis(analysis);
            }
            count++;
        }
        return count;
    }

    /** 比例（0~1，保留两位） */
    private BigDecimal rate(int part, int total)
    {
        if (total <= 0)
        {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(part)
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    /** 难度系数 = 1 - 平均分/满分，满分缺失时返回 0 */
    private BigDecimal difficulty(BigDecimal avgScore, BigDecimal fullScore)
    {
        if (avgScore == null || fullScore == null || fullScore.compareTo(BigDecimal.ZERO) <= 0)
        {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal ratio = avgScore.divide(fullScore, 4, RoundingMode.HALF_UP);
        BigDecimal diff = BigDecimal.ONE.subtract(ratio);
        if (diff.compareTo(BigDecimal.ZERO) < 0)
        {
            diff = BigDecimal.ZERO;
        }
        return diff.setScale(2, RoundingMode.HALF_UP);
    }

    private Long toLong(Object v)
    {
        if (v == null)
        {
            return null;
        }
        if (v instanceof Number)
        {
            return ((Number) v).longValue();
        }
        try
        {
            return Long.valueOf(String.valueOf(v));
        }
        catch (NumberFormatException e)
        {
            return null;
        }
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

    private BigDecimal toDecimal(Object v)
    {
        if (v == null)
        {
            return BigDecimal.ZERO;
        }
        if (v instanceof BigDecimal)
        {
            return (BigDecimal) v;
        }
        if (v instanceof Number)
        {
            return BigDecimal.valueOf(((Number) v).doubleValue());
        }
        try
        {
            return new BigDecimal(String.valueOf(v));
        }
        catch (NumberFormatException e)
        {
            return BigDecimal.ZERO;
        }
    }
}

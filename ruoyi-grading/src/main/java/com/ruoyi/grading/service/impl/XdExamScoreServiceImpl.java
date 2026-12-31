package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdExamScoreMapper;
import com.ruoyi.grading.domain.XdExamScore;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdExamScoreService;

/**
 * 成绩汇总Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdExamScoreServiceImpl implements IXdExamScoreService 
{
    @Autowired
    private XdExamScoreMapper examScoreMapper;

    @Autowired
    private XdScoreCalcService scoreCalcService;

    /**
     * 查询成绩汇总
     * 
     * @param scoreId 成绩汇总主键
     * @return 成绩汇总
     */
    @Override
    public XdExamScore selectXdExamScoreByScoreId(Long scoreId)
    {
        return examScoreMapper.selectXdExamScoreByScoreId(scoreId);
    }

    /**
     * 查询成绩汇总列表
     * 
     * @param examScore 成绩汇总
     * @return 成绩汇总
     */
    @Override
    public List<XdExamScore> selectXdExamScoreList(XdExamScore examScore)
    {
        return examScoreMapper.selectXdExamScoreList(examScore);
    }

    /**
     * 成绩统计分析：指标卡、10 分一档分数段、班级对比、年级排名分布与前十名。
     */
    @Override
    public Map<String, Object> statistics(XdExamScore examScore, Long classId)
    {
        if (examScore == null || examScore.getExamCourseId() == null)
        {
            throw new ServiceException("请选择考试科目");
        }
        applyClassFilter(examScore, classId);

        List<XdExamScore> list = examScoreMapper.selectXdExamScoreList(examScore);
        BigDecimal fullScore = scoreCalcService.resolveFullScore(examScore.getExamCourseId());
        if (fullScore == null || fullScore.compareTo(BigDecimal.ZERO) <= 0)
        {
            fullScore = BigDecimal.valueOf(100);
        }

        int studentCount = list.size();
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal max = null;
        BigDecimal min = null;
        int passCount = 0;
        int excellentCount = 0;
        BigDecimal passLine = fullScore.multiply(new BigDecimal("0.6"));

        // 分数段：10 分一档
        int bucketCount = fullScore.divide(BigDecimal.TEN, 0, RoundingMode.CEILING).intValue();
        if (bucketCount < 1)
        {
            bucketCount = 1;
        }
        int[] buckets = new int[bucketCount];

        Map<String, ClassStat> classMap = new LinkedHashMap<>();
        // 年级排名区间：1-10、11-30、31-50、51-100、101-200、200 以后
        int[] rankRanges = new int[6];
        int unranked = 0;

        for (XdExamScore s : list)
        {
            BigDecimal total = s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore();
            sum = sum.add(total);
            if (max == null || total.compareTo(max) > 0)
            {
                max = total;
            }
            if (min == null || total.compareTo(min) < 0)
            {
                min = total;
            }

            String level = s.getLevel();
            if ("A".equals(level))
            {
                excellentCount++;
                passCount++;
            }
            else if ("B".equals(level) || "C".equals(level) || "D".equals(level))
            {
                passCount++;
            }
            else if (level == null && total.compareTo(passLine) >= 0)
            {
                passCount++;
            }

            int idx = total.divide(BigDecimal.TEN, 0, RoundingMode.FLOOR).intValue();
            if (idx < 0)
            {
                idx = 0;
            }
            if (idx >= bucketCount)
            {
                idx = bucketCount - 1;
            }
            buckets[idx]++;

            String className = s.getClassName() == null || s.getClassName().isEmpty() ? "未分班" : s.getClassName();
            ClassStat cs = classMap.computeIfAbsent(className, k -> new ClassStat(k));
            cs.add(total, "A".equals(level) || "B".equals(level) || "C".equals(level) || "D".equals(level)
                    || (level == null && total.compareTo(passLine) >= 0));

            int gradeRank = s.getGradeRank() == null ? 0 : s.getGradeRank();
            if (gradeRank >= 1)
            {
                rankRanges[rankRangeIndex(gradeRank)]++;
            }
            else
            {
                unranked++;
            }
        }

        BigDecimal avgScore = studentCount == 0 ? BigDecimal.ZERO
                : sum.divide(BigDecimal.valueOf(studentCount), 1, RoundingMode.HALF_UP);

        // 分数段分布
        List<Map<String, Object>> distribution = new ArrayList<>();
        for (int i = 0; i < bucketCount; i++)
        {
            int start = i * 10;
            int end = i == bucketCount - 1 ? fullScore.intValue() : start + 9;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("label", start + "-" + end);
            item.put("count", buckets[i]);
            item.put("ratio", rate(buckets[i], studentCount));
            distribution.add(item);
        }

        // 班级平均分对比
        List<ClassStat> classStats = new ArrayList<>(classMap.values());
        classStats.sort(Comparator.comparing((ClassStat c) -> c.avg()).reversed());
        List<Map<String, Object>> classCompare = new ArrayList<>();
        for (ClassStat c : classStats)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("className", c.className);
            item.put("studentCount", c.count);
            item.put("avgScore", c.avg());
            item.put("maxScore", c.max == null ? BigDecimal.ZERO : c.max);
            item.put("minScore", c.min == null ? BigDecimal.ZERO : c.min);
            item.put("passRate", rate(c.passCount, c.count));
            classCompare.add(item);
        }

        // 年级排名分布
        String[] rankLabels = { "1-10", "11-30", "31-50", "51-100", "101-200", "200 以后" };
        List<Map<String, Object>> rankDistribution = new ArrayList<>();
        for (int i = 0; i < rankLabels.length; i++)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("label", rankLabels[i]);
            item.put("count", rankRanges[i]);
            rankDistribution.add(item);
        }
        if (unranked > 0)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("label", "未排名");
            item.put("count", unranked);
            rankDistribution.add(item);
        }

        // 前十名
        List<XdExamScore> sorted = new ArrayList<>(list);
        sorted.sort(Comparator.comparing((XdExamScore s) -> s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore()).reversed());
        List<Map<String, Object>> topStudents = new ArrayList<>();
        for (int i = 0; i < sorted.size() && i < 10; i++)
        {
            XdExamScore s = sorted.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("studentName", s.getStudentName());
            item.put("studentNo", s.getStudentNo());
            item.put("className", s.getClassName());
            item.put("totalScore", s.getTotalScore());
            item.put("classRank", s.getClassRank());
            item.put("gradeRank", s.getGradeRank());
            item.put("level", s.getLevel());
            topStudents.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentCount", studentCount);
        result.put("classCount", classMap.size());
        result.put("avgScore", avgScore);
        result.put("maxScore", max == null ? BigDecimal.ZERO : max);
        result.put("minScore", min == null ? BigDecimal.ZERO : min);
        result.put("passRate", rate(passCount, studentCount));
        result.put("excellentRate", rate(excellentCount, studentCount));
        result.put("fullScore", fullScore);
        result.put("distribution", distribution);
        result.put("classStats", classCompare);
        result.put("rankDistribution", rankDistribution);
        result.put("topStudents", topStudents);
        return result;
    }

    /** 班级筛选与数据范围取交集：范围外直接置空 */
    @SuppressWarnings("unchecked")
    private void applyClassFilter(XdExamScore cond, Long classId)
    {
        if (classId == null)
        {
            return;
        }
        Object exist = cond.getParams().get(GradingScopeService.PARAM_CLASS_IDS);
        if (exist instanceof List)
        {
            List<Long> scope = (List<Long>) exist;
            if (!scope.contains(classId))
            {
                cond.getParams().put(GradingScopeService.PARAM_CLASS_IDS, List.of(-1L));
                return;
            }
        }
        cond.getParams().put(GradingScopeService.PARAM_CLASS_IDS, new ArrayList<>(List.of(classId)));
    }

    private int rankRangeIndex(int rank)
    {
        if (rank <= 10)
        {
            return 0;
        }
        if (rank <= 30)
        {
            return 1;
        }
        if (rank <= 50)
        {
            return 2;
        }
        if (rank <= 100)
        {
            return 3;
        }
        if (rank <= 200)
        {
            return 4;
        }
        return 5;
    }

    /** 比例（0~1，保留两位） */
    private BigDecimal rate(int part, int total)
    {
        if (total <= 0)
        {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(part).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    /** 班级维度累计器 */
    private static class ClassStat
    {
        private final String className;
        private int count;
        private int passCount;
        private BigDecimal sum = BigDecimal.ZERO;
        private BigDecimal max;
        private BigDecimal min;

        private ClassStat(String className)
        {
            this.className = className;
        }

        private void add(BigDecimal score, boolean pass)
        {
            count++;
            sum = sum.add(score);
            if (pass)
            {
                passCount++;
            }
            if (max == null || score.compareTo(max) > 0)
            {
                max = score;
            }
            if (min == null || score.compareTo(min) < 0)
            {
                min = score;
            }
        }

        private BigDecimal avg()
        {
            return count == 0 ? BigDecimal.ZERO : sum.divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);
        }
    }

    /**
     * 新增成绩汇总
     * 
     * @param examScore 成绩汇总
     * @return 结果
     */
    @Override
    public int insertXdExamScore(XdExamScore examScore)
    {
        examScore.setCreateTime(DateUtils.getNowDate());
        // 手工录入时按科目满分自动计算等级
        if (examScore.getLevel() == null && examScore.getExamCourseId() != null && examScore.getTotalScore() != null)
        {
            examScore.setLevel(scoreCalcService.calcLevel(examScore.getExamCourseId(), examScore.getTotalScore()));
        }
        int rows = examScoreMapper.insertXdExamScore(examScore);
        if (rows > 0)
        {
            scoreCalcService.refreshRank(examScore.getExamCourseId());
        }
        return rows;
    }

    /**
     * 修改成绩汇总
     * 
     * @param examScore 成绩汇总
     * @return 结果
     */
    @Override
    public int updateXdExamScore(XdExamScore examScore)
    {
        examScore.setUpdateTime(DateUtils.getNowDate());
        // 总分变化后重算等级，再刷新排名
        Long examCourseId = examScore.getExamCourseId();
        if (examCourseId == null && examScore.getScoreId() != null)
        {
            XdExamScore db = examScoreMapper.selectXdExamScoreByScoreId(examScore.getScoreId());
            examCourseId = db == null ? null : db.getExamCourseId();
        }
        if (examCourseId != null && examScore.getTotalScore() != null)
        {
            examScore.setLevel(scoreCalcService.calcLevel(examCourseId, examScore.getTotalScore()));
        }
        int rows = examScoreMapper.updateXdExamScore(examScore);
        if (rows > 0)
        {
            scoreCalcService.refreshRank(examCourseId);
        }
        return rows;
    }

    /**
     * 批量删除成绩汇总
     * 
     * @param scoreIds 需要删除的成绩汇总主键
     * @return 结果
     */
    @Override
    public int deleteXdExamScoreByScoreIds(Long[] scoreIds)
    {
        return examScoreMapper.deleteXdExamScoreByScoreIds(scoreIds);
    }

    /**
     * 删除成绩汇总信息
     * 
     * @param scoreId 成绩汇总主键
     * @return 结果
     */
    @Override
    public int deleteXdExamScoreByScoreId(Long scoreId)
    {
        return examScoreMapper.deleteXdExamScoreByScoreId(scoreId);
    }
}

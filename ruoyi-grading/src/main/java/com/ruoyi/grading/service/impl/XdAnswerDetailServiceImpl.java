package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdAnswerDetailMapper;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerRateStat;
import com.ruoyi.grading.domain.XdAnswerSummary;
import com.ruoyi.grading.service.IXdAnswerDetailService;

/**
 * 作答明细Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdAnswerDetailServiceImpl implements IXdAnswerDetailService 
{
    @Autowired
    private XdAnswerDetailMapper answerDetailMapper;

    @Autowired
    private XdScoreCalcService scoreCalcService;

    /**
     * 查询作答明细
     * 
     * @param detailId 作答明细主键
     * @return 作答明细
     */
    @Override
    public XdAnswerDetail selectXdAnswerDetailByDetailId(Long detailId)
    {
        return answerDetailMapper.selectXdAnswerDetailByDetailId(detailId);
    }

    /**
     * 查询作答明细列表
     * 
     * @param answerDetail 作答明细
     * @return 作答明细
     */
    @Override
    public List<XdAnswerDetail> selectXdAnswerDetailList(XdAnswerDetail answerDetail)
    {
        return answerDetailMapper.selectXdAnswerDetailList(answerDetail);
    }

    /**
     * 新增作答明细
     * 
     * @param answerDetail 作答明细
     * @return 结果
     */
    @Override
    public int insertXdAnswerDetail(XdAnswerDetail answerDetail)
    {
        answerDetail.setCreateTime(DateUtils.getNowDate());
        return answerDetailMapper.insertXdAnswerDetail(answerDetail);
    }

    /**
     * 修改作答明细
     * 
     * @param answerDetail 作答明细
     * @return 结果
     */
    @Override
    public int updateXdAnswerDetail(XdAnswerDetail answerDetail)
    {
        answerDetail.setUpdateTime(DateUtils.getNowDate());
        int rows = answerDetailMapper.updateXdAnswerDetail(answerDetail);
        // 明细分数变化后重算该学生该科成绩，避免总分与明细不一致
        if (rows > 0 && answerDetail.getDetailId() != null)
        {
            XdAnswerDetail db = answerDetailMapper.selectXdAnswerDetailByDetailId(answerDetail.getDetailId());
            if (db != null)
            {
                scoreCalcService.recalcBySheet(db.getSheetId());
            }
        }
        return rows;
    }

    /**
     * 批量删除作答明细
     * 
     * @param detailIds 需要删除的作答明细主键
     * @return 结果
     */
    @Override
    public int deleteXdAnswerDetailByDetailIds(Long[] detailIds)
    {
        // 先记录受影响的答题卡，删除后统一重算成绩
        Set<Long> sheetIds = new LinkedHashSet<>();
        if (detailIds != null)
        {
            for (Long detailId : detailIds)
            {
                XdAnswerDetail db = answerDetailMapper.selectXdAnswerDetailByDetailId(detailId);
                if (db != null && db.getSheetId() != null)
                {
                    sheetIds.add(db.getSheetId());
                }
            }
        }
        int rows = answerDetailMapper.deleteXdAnswerDetailByDetailIds(detailIds);
        recalcSheets(sheetIds);
        return rows;
    }

    /**
     * 删除作答明细信息
     * 
     * @param detailId 作答明细主键
     * @return 结果
     */
    @Override
    public int deleteXdAnswerDetailByDetailId(Long detailId)
    {
        XdAnswerDetail db = answerDetailMapper.selectXdAnswerDetailByDetailId(detailId);
        int rows = answerDetailMapper.deleteXdAnswerDetailByDetailId(detailId);
        if (db != null && db.getSheetId() != null)
        {
            scoreCalcService.recalcBySheet(db.getSheetId());
        }
        return rows;
    }

    /**
     * 正答率报表：按题号统计作答人数、答对人数、正答率与选项分布
     */
    @Override
    public Map<String, Object> questionRateReport(XdAnswerDetail answerDetail)
    {
        if (answerDetail == null || answerDetail.getParams().get("examCourseId") == null)
        {
            throw new ServiceException("请选择考试科目");
        }
        int studentCount = answerDetailMapper.countAnsweredStudents(answerDetail);
        List<XdAnswerRateStat> questions = fillQuestionRates(answerDetail);

        BigDecimal rateSum = BigDecimal.ZERO;
        for (XdAnswerRateStat q : questions)
        {
            rateSum = rateSum.add(q.getCorrectRate());
        }
        BigDecimal avgRate = questions.isEmpty() ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                : rateSum.divide(BigDecimal.valueOf(questions.size()), 1, RoundingMode.HALF_UP);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("examCourseId", answerDetail.getParams().get("examCourseId"));
        result.put("studentCount", studentCount);
        result.put("questionCount", questions.size());
        result.put("avgCorrectRate", avgRate);
        result.put("questions", questions);
        return result;
    }

    /**
     * 正答率报表导出数据：题目统计附带选项分布文案
     */
    @Override
    public List<XdAnswerRateStat> questionRateList(XdAnswerDetail answerDetail)
    {
        return fillQuestionRates(answerDetail);
    }

    /**
     * 学生作答汇总：一个学生一张答题卡一行
     */
    @Override
    public List<XdAnswerSummary> selectStudentAnswerSummary(XdAnswerDetail answerDetail)
    {
        return answerDetailMapper.selectStudentAnswerSummary(answerDetail);
    }

    /** 汇总各题正答率与选项分布 */
    private List<XdAnswerRateStat> fillQuestionRates(XdAnswerDetail answerDetail)
    {
        if (answerDetail == null || answerDetail.getParams().get("examCourseId") == null)
        {
            throw new ServiceException("请选择考试科目");
        }
        List<XdAnswerRateStat> questions = answerDetailMapper.selectQuestionRateList(answerDetail);
        List<Map<String, Object>> optionRows = answerDetailMapper.selectOptionDistribution(answerDetail);

        Map<Long, List<Map<String, Object>>> optionMap = new LinkedHashMap<>();
        for (Map<String, Object> row : optionRows)
        {
            Long questionId = toLong(row.get("questionId"));
            if (questionId != null)
            {
                optionMap.computeIfAbsent(questionId, k -> new ArrayList<>()).add(row);
            }
        }

        for (XdAnswerRateStat q : questions)
        {
            int total = q.getTotalCount() == null ? 0 : q.getTotalCount();
            int correct = q.getCorrectCount() == null ? 0 : q.getCorrectCount();
            q.setCorrectRate(total == 0 ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                    : BigDecimal.valueOf(correct * 100L).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP));

            List<Map<String, Object>> rows = optionMap.getOrDefault(q.getQuestionId(), new ArrayList<>());
            List<Map<String, Object>> options = new ArrayList<>();
            StringBuilder summary = new StringBuilder();
            for (Map<String, Object> row : rows)
            {
                String optionKey = row.get("answerValue") == null ? "" : String.valueOf(row.get("answerValue"));
                int count = toInt(row.get("answerCount"));
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("option", optionKey);
                item.put("count", count);
                item.put("ratio", total == 0 ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                        : BigDecimal.valueOf(count * 100L).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP));
                item.put("correct", isCorrectOption(q.getStandardAnswer(), optionKey));
                options.add(item);

                if (summary.length() > 0)
                {
                    summary.append("  ");
                }
                summary.append(optionKey).append(":").append(count);
                if (Boolean.TRUE.equals(item.get("correct")))
                {
                    summary.append("*");
                }
            }
            q.setOptions(options);
            q.setOptionSummary(summary.toString());
        }
        return questions;
    }

    /** 判断某作答组合是否与参考答案一致（忽略大小写与分隔符） */
    private boolean isCorrectOption(String standardAnswer, String optionKey)
    {
        if (standardAnswer == null || optionKey == null || optionKey.isEmpty())
        {
            return false;
        }
        String std = standardAnswer.toUpperCase().replaceAll("[^A-Z]", "");
        return std.equals(optionKey.toUpperCase().replaceAll("[^A-Z]", ""));
    }

    private Long toLong(Object value)
    {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    private int toInt(Object value)
    {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    /** 批量重算答题卡成绩 */
    private void recalcSheets(Set<Long> sheetIds)
    {
        for (Long sheetId : new ArrayList<>(sheetIds))
        {
            scoreCalcService.recalcBySheet(sheetId);
        }
    }
}

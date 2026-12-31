package com.ruoyi.grading.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.ai.AiScoringClient;
import com.ruoyi.grading.domain.XdQuestion;
import com.ruoyi.grading.mapper.XdQuestionMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.service.IGradingSwitchService;
import com.ruoyi.grading.service.IXdSubjectiveScoreService;

/**
 * 主观题评分Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdSubjectiveScoreServiceImpl implements IXdSubjectiveScoreService 
{
    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;

    @Autowired
    private XdQuestionMapper questionMapper;

    @Autowired
    private AiScoringClient aiScoringClient;

    @Autowired
    private XdScoreCalcService scoreCalcService;

    @Autowired
    private IGradingSwitchService gradingSwitchService;

    /** 作答文本在 ai_suggest 中的固定前缀 */
    private static final String ANSWER_PREFIX = "[学生作答]";

    /** 评语文本在 ai_suggest 中的固定前缀 */
    private static final String SUGGEST_PREFIX = "[AI评语]";

    /**
     * 查询主观题评分
     * 
     * @param subjectiveId 主观题评分主键
     * @return 主观题评分
     */
    @Override
    public XdSubjectiveScore selectXdSubjectiveScoreBySubjectiveId(Long subjectiveId)
    {
        return subjectiveScoreMapper.selectXdSubjectiveScoreBySubjectiveId(subjectiveId);
    }

    /**
     * 查询主观题评分列表
     * 
     * @param subjectiveScore 主观题评分
     * @return 主观题评分
     */
    @Override
    public List<XdSubjectiveScore> selectXdSubjectiveScoreList(XdSubjectiveScore subjectiveScore)
    {
        return subjectiveScoreMapper.selectXdSubjectiveScoreList(subjectiveScore);
    }

    /**
     * 新增主观题评分
     * 
     * @param subjectiveScore 主观题评分
     * @return 结果
     */
    @Override
    public int insertXdSubjectiveScore(XdSubjectiveScore subjectiveScore)
    {
        subjectiveScore.setCreateTime(DateUtils.getNowDate());
        return subjectiveScoreMapper.insertXdSubjectiveScore(subjectiveScore);
    }

    /**
     * 修改主观题评分
     * 
     * @param subjectiveScore 主观题评分
     * @return 结果
     */
    @Override
    public int updateXdSubjectiveScore(XdSubjectiveScore subjectiveScore)
    {
        subjectiveScore.setUpdateTime(DateUtils.getNowDate());
        int rows = subjectiveScoreMapper.updateXdSubjectiveScore(subjectiveScore);
        // 分数变化后同步重算该学生该科成绩与排名（PC 手工改分、移动端打分、复核改分共用此入口）
        if (rows > 0 && subjectiveScore.getSubjectiveId() != null)
        {
            XdSubjectiveScore db = subjectiveScoreMapper
                    .selectXdSubjectiveScoreBySubjectiveId(subjectiveScore.getSubjectiveId());
            if (db != null)
            {
                scoreCalcService.recalcBySheet(db.getSheetId());
            }
        }
        return rows;
    }

    /**
     * 批量删除主观题评分
     * 
     * @param subjectiveIds 需要删除的主观题评分主键
     * @return 结果
     */
    @Override
    public int deleteXdSubjectiveScoreBySubjectiveIds(Long[] subjectiveIds)
    {
        return subjectiveScoreMapper.deleteXdSubjectiveScoreBySubjectiveIds(subjectiveIds);
    }

    /**
     * 删除主观题评分信息
     * 
     * @param subjectiveId 主观题评分主键
     * @return 结果
     */
    @Override
    public int deleteXdSubjectiveScoreBySubjectiveId(Long subjectiveId)
    {
        return subjectiveScoreMapper.deleteXdSubjectiveScoreBySubjectiveId(subjectiveId);
    }

    /**
     * 对已保存评分的主观题重新执行 AI 评阅：
     * 从已保存的评语文本中还原学生作答，调用 AI 重新打分并回写。
     */
    @Override
    public Map<String, Object> aiScore(Long subjectiveId)
    {
        if (subjectiveId == null)
        {
            throw new ServiceException("请选择要评阅的主观题记录");
        }
        XdSubjectiveScore subjective = subjectiveScoreMapper.selectXdSubjectiveScoreBySubjectiveId(subjectiveId);
        if (subjective == null)
        {
            throw new ServiceException("主观题评分记录不存在");
        }
        if (!gradingSwitchService.isSmartEnabled())
        {
            throw new ServiceException("智能阅卷开关已关闭（参数 grading.smart.enabled=false），请使用人工评分");
        }
        if (!aiScoringClient.isAvailable())
        {
            throw new ServiceException("AI 评阅未配置：请在 application.yml 的 ai.scoring 下填写 api-key 后重启服务");
        }

        String studentAnswer = extractStudentAnswer(subjective.getAiSuggest());
        if (studentAnswer.isEmpty())
        {
            throw new ServiceException("该记录没有保存学生作答文本，无法 AI 评阅（请先完成答题卡识别）");
        }

        XdQuestion question = questionMapper.selectXdQuestionByQuestionId(subjective.getQuestionId());
        if (question == null)
        {
            throw new ServiceException("题目不存在，无法 AI 评阅");
        }

        AiScoringClient.AiScoreResult result = aiScoringClient.score(
                question.getContent(), question.getAnswer(), question.getScore(), studentAnswer);
        if (result == null)
        {
            throw new ServiceException("AI 评阅调用失败，请检查模型服务地址与密钥配置");
        }

        String truncated = studentAnswer.length() > 200 ? studentAnswer.substring(0, 200) : studentAnswer;
        String suggest = ANSWER_PREFIX + " " + truncated + "  " + SUGGEST_PREFIX + " "
                + (result.suggest == null ? "" : result.suggest);

        XdSubjectiveScore upd = new XdSubjectiveScore();
        upd.setSubjectiveId(subjectiveId);
        upd.setAiScore(result.score);
        upd.setAiSuggest(suggest);
        // AI 重新打分后需要教师重新复核
        upd.setReviewStatus("0");
        upd.setUpdateBy(SecurityUtils.getUsername());
        upd.setUpdateTime(DateUtils.getNowDate());
        subjectiveScoreMapper.updateXdSubjectiveScore(upd);

        // AI 分变化会影响未复核记录的总分，重算一次
        scoreCalcService.recalcBySheet(subjective.getSheetId());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("subjectiveId", subjectiveId);
        data.put("aiScore", result.score);
        data.put("aiSuggest", suggest);
        data.put("reviewStatus", "0");
        return data;
    }

    /** 从 [学生作答] ... [AI评语] 结构中还原学生作答文本 */
    private String extractStudentAnswer(String aiSuggest)
    {
        if (aiSuggest == null || aiSuggest.trim().isEmpty())
        {
            return "";
        }
        int start = aiSuggest.indexOf(ANSWER_PREFIX);
        if (start < 0)
        {
            return "";
        }
        start += ANSWER_PREFIX.length();
        int end = aiSuggest.indexOf(SUGGEST_PREFIX, start);
        String text = end < 0 ? aiSuggest.substring(start) : aiSuggest.substring(start, end);
        return text.trim();
    }
}

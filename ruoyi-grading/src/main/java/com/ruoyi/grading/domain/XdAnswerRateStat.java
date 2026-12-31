package com.ruoyi.grading.domain;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import com.ruoyi.common.annotation.Excel;

/**
 * 正答率统计对象（按题号聚合，非数据库表）
 *
 * @author swz
 * @date 2026-11-10
 */
public class XdAnswerRateStat implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 题目ID */
    private Long questionId;

    /** 题号 */
    @Excel(name = "题号", width = 12)
    private String questionNo;

    /** 题型 */
    @Excel(name = "题型", dictType = "question_type", comboReadDict = true, width = 14)
    private String questionType;

    /** 参考答案 */
    @Excel(name = "参考答案", width = 20)
    private String standardAnswer;

    /** 满分 */
    @Excel(name = "满分", scale = 1)
    private BigDecimal fullScore;

    /** 作答人数 */
    @Excel(name = "作答人数")
    private Integer totalCount;

    /** 答对人数 */
    @Excel(name = "答对人数")
    private Integer correctCount;

    /** 正答率（百分比，保留一位小数） */
    @Excel(name = "正答率", scale = 1, suffix = "%")
    private BigDecimal correctRate;

    /** 选项分布文案（导出展示用） */
    @Excel(name = "选项分布", width = 48)
    private String optionSummary;

    /** 选项作答明细（非导出字段） */
    private List<Map<String, Object>> options;

    public Long getQuestionId()
    {
        return questionId;
    }

    public void setQuestionId(Long questionId)
    {
        this.questionId = questionId;
    }

    public String getQuestionNo()
    {
        return questionNo;
    }

    public void setQuestionNo(String questionNo)
    {
        this.questionNo = questionNo;
    }

    public String getQuestionType()
    {
        return questionType;
    }

    public void setQuestionType(String questionType)
    {
        this.questionType = questionType;
    }

    public String getStandardAnswer()
    {
        return standardAnswer;
    }

    public void setStandardAnswer(String standardAnswer)
    {
        this.standardAnswer = standardAnswer;
    }

    public BigDecimal getFullScore()
    {
        return fullScore;
    }

    public void setFullScore(BigDecimal fullScore)
    {
        this.fullScore = fullScore;
    }

    public Integer getTotalCount()
    {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount)
    {
        this.totalCount = totalCount;
    }

    public Integer getCorrectCount()
    {
        return correctCount;
    }

    public void setCorrectCount(Integer correctCount)
    {
        this.correctCount = correctCount;
    }

    public BigDecimal getCorrectRate()
    {
        return correctRate;
    }

    public void setCorrectRate(BigDecimal correctRate)
    {
        this.correctRate = correctRate;
    }

    public String getOptionSummary()
    {
        return optionSummary;
    }

    public void setOptionSummary(String optionSummary)
    {
        this.optionSummary = optionSummary;
    }

    public List<Map<String, Object>> getOptions()
    {
        return options;
    }

    public void setOptions(List<Map<String, Object>> options)
    {
        this.options = options;
    }
}

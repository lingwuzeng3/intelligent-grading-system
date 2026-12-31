package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 试卷结构模板大题对象 xd_paper_template_item
 *
 * 一条记录代表卷面上的一个大题：名称、指导语、题型、题量、每小题分值与大题总分。
 *
 * @author swz
 * @date 2026-10-28
 */
public class XdPaperTemplateItem extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 模板大题ID */
    private Long itemId;

    /** 模板ID */
    private Long templateId;

    /** 大题名称（卷面展示名） */
    private String sectionName;

    /** 题库大题标签（抽题用，为空时取 sectionName） */
    private String questionTag;

    /** 卷面大题标题原文（真题，不含「一、」序号），预览时直接照抄 */
    private String paperTitle;

    /** 大题指导语 */
    private String sectionDesc;

    /** 题型：1单选 2多选 3填空 4简答 5写作 6其他 */
    private String questionType;

    /** 小题数量 */
    private Integer questionCount;

    /** 每小题标准分值 */
    private BigDecimal scorePer;

    /** 分值分布描述 */
    private String scoreDesc;

    /** 大题总分 */
    private BigDecimal sectionScore;

    /** 默认答题留白行数 */
    private Integer answerSpace;

    /** 卷面顺序 */
    private Integer orderNum;

    /**
     * 抽题/归类用的题库大题标签：question_tag 未配置，或被误填成大题指导语
     * （如「选择题：本题共14小题，每小题3分…」）时，回退到大题名称。
     */
    public String getEffectiveTag()
    {
        String tag = questionTag == null ? "" : questionTag.trim();
        if (tag.isEmpty() || tag.contains("：") || tag.contains(":") || tag.contains("本题共") || tag.contains("每小题"))
        {
            return sectionName == null ? "" : sectionName.trim();
        }
        return tag;
    }

    public void setItemId(Long itemId)
    {
        this.itemId = itemId;
    }

    public Long getItemId()
    {
        return itemId;
    }

    public void setTemplateId(Long templateId)
    {
        this.templateId = templateId;
    }

    public Long getTemplateId()
    {
        return templateId;
    }

    public void setSectionName(String sectionName)
    {
        this.sectionName = sectionName;
    }

    public String getSectionName()
    {
        return sectionName;
    }

    public void setQuestionTag(String questionTag)
    {
        this.questionTag = questionTag;
    }

    public String getQuestionTag()
    {
        return questionTag;
    }

    public void setPaperTitle(String paperTitle)
    {
        this.paperTitle = paperTitle;
    }

    public String getPaperTitle()
    {
        return paperTitle;
    }

    public void setSectionDesc(String sectionDesc)
    {
        this.sectionDesc = sectionDesc;
    }

    public String getSectionDesc()
    {
        return sectionDesc;
    }

    public void setQuestionType(String questionType)
    {
        this.questionType = questionType;
    }

    public String getQuestionType()
    {
        return questionType;
    }

    public void setQuestionCount(Integer questionCount)
    {
        this.questionCount = questionCount;
    }

    public Integer getQuestionCount()
    {
        return questionCount;
    }

    public void setScorePer(BigDecimal scorePer)
    {
        this.scorePer = scorePer;
    }

    public BigDecimal getScorePer()
    {
        return scorePer;
    }

    public void setScoreDesc(String scoreDesc)
    {
        this.scoreDesc = scoreDesc;
    }

    public String getScoreDesc()
    {
        return scoreDesc;
    }

    public void setSectionScore(BigDecimal sectionScore)
    {
        this.sectionScore = sectionScore;
    }

    public BigDecimal getSectionScore()
    {
        return sectionScore;
    }

    public void setAnswerSpace(Integer answerSpace)
    {
        this.answerSpace = answerSpace;
    }

    public Integer getAnswerSpace()
    {
        return answerSpace;
    }

    public void setOrderNum(Integer orderNum)
    {
        this.orderNum = orderNum;
    }

    public Integer getOrderNum()
    {
        return orderNum;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("itemId", getItemId())
            .append("templateId", getTemplateId())
            .append("sectionName", getSectionName())
            .append("questionTag", getQuestionTag())
            .append("paperTitle", getPaperTitle())
            .append("sectionDesc", getSectionDesc())
            .append("questionType", getQuestionType())
            .append("questionCount", getQuestionCount())
            .append("scorePer", getScorePer())
            .append("scoreDesc", getScoreDesc())
            .append("sectionScore", getSectionScore())
            .append("answerSpace", getAnswerSpace())
            .append("orderNum", getOrderNum())
            .toString();
    }
}

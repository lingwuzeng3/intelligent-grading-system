package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 主观题多评明细对象 xd_subjective_score_detail
 *
 * 记录每一轮（一评 / 二评 / 多评 / 仲裁）的打分过程，
 * 用于分差统计、评卷质量监控与事后复查。
 *
 * @author swz
 * @date 2026-10-30
 */
public class XdSubjectiveScoreDetail extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 明细ID */
    private Long detailId;

    /** 主观题评分ID */
    private Long subjectiveId;

    /** 答题卡ID */
    private Long sheetId;

    /** 题目ID */
    private Long questionId;

    /** 关联的阅卷任务ID */
    private Long taskId;

    /** 评阅轮次 */
    @Excel(name = "评阅轮次")
    private Integer reviewRound;

    /** 评卷教师ID */
    private Long teacherId;

    /** 本轮得分 */
    @Excel(name = "本轮得分")
    private BigDecimal score;

    /** 来源（0人工 1AI 2仲裁 3均值结算） */
    private String scoreSource;

    /** 是否仲裁（0否 1是） */
    private String isArbiter;

    /** 删除标志（0存在 2删除） */
    private String delFlag;

    /** 评卷教师姓名（展示用，非数据库字段） */
    private String teacherName;

    /** 题号（展示用，非数据库字段） */
    private String questionNo;

    public void setDetailId(Long detailId)
    {
        this.detailId = detailId;
    }

    public Long getDetailId()
    {
        return detailId;
    }

    public void setSubjectiveId(Long subjectiveId)
    {
        this.subjectiveId = subjectiveId;
    }

    public Long getSubjectiveId()
    {
        return subjectiveId;
    }

    public void setSheetId(Long sheetId)
    {
        this.sheetId = sheetId;
    }

    public Long getSheetId()
    {
        return sheetId;
    }

    public void setQuestionId(Long questionId)
    {
        this.questionId = questionId;
    }

    public Long getQuestionId()
    {
        return questionId;
    }

    public void setTaskId(Long taskId)
    {
        this.taskId = taskId;
    }

    public Long getTaskId()
    {
        return taskId;
    }

    public void setReviewRound(Integer reviewRound)
    {
        this.reviewRound = reviewRound;
    }

    public Integer getReviewRound()
    {
        return reviewRound;
    }

    public void setTeacherId(Long teacherId)
    {
        this.teacherId = teacherId;
    }

    public Long getTeacherId()
    {
        return teacherId;
    }

    public void setScore(BigDecimal score)
    {
        this.score = score;
    }

    public BigDecimal getScore()
    {
        return score;
    }

    public void setScoreSource(String scoreSource)
    {
        this.scoreSource = scoreSource;
    }

    public String getScoreSource()
    {
        return scoreSource;
    }

    public void setIsArbiter(String isArbiter)
    {
        this.isArbiter = isArbiter;
    }

    public String getIsArbiter()
    {
        return isArbiter;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setTeacherName(String teacherName)
    {
        this.teacherName = teacherName;
    }

    public String getTeacherName()
    {
        return teacherName;
    }

    public void setQuestionNo(String questionNo)
    {
        this.questionNo = questionNo;
    }

    public String getQuestionNo()
    {
        return questionNo;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("detailId", getDetailId())
            .append("subjectiveId", getSubjectiveId())
            .append("sheetId", getSheetId())
            .append("questionId", getQuestionId())
            .append("taskId", getTaskId())
            .append("reviewRound", getReviewRound())
            .append("teacherId", getTeacherId())
            .append("score", getScore())
            .append("scoreSource", getScoreSource())
            .append("isArbiter", getIsArbiter())
            .append("delFlag", getDelFlag())
            .append("teacherName", getTeacherName())
            .append("questionNo", getQuestionNo())
            .toString();
    }
}

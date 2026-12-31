package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 主观题评分对象 xd_subjective_score
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdSubjectiveScore extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 评分ID */
    private Long subjectiveId;

    /** 答题卡ID */
    private Long sheetId;

    /** 学号（导出展示用，非数据库字段） */
    @Excel(name = "学号")
    private String studentNo;

    public void setStudentNo(String studentNo) 
    {
        this.studentNo = studentNo;
    }

    public String getStudentNo() 
    {
        return studentNo;
    }

    /** 题目ID */
    private Long questionId;

    /** 题号（导出展示用，非数据库字段） */
    @Excel(name = "题号")
    private String questionNo;

    public void setQuestionNo(String questionNo) 
    {
        this.questionNo = questionNo;
    }

    public String getQuestionNo() 
    {
        return questionNo;
    }

    /** 最终得分 */
    @Excel(name = "最终得分")
    private BigDecimal finalScore;

    /** AI评分 */
    @Excel(name = "AI评分")
    private BigDecimal aiScore;

    /** 教师评分 */
    @Excel(name = "教师评分")
    private BigDecimal teacherScore;

    /** AI评语建议 */
    @Excel(name = "AI评语建议")
    private String aiSuggest;

    /** 复核状态 */
    @Excel(name = "复核状态", dictType = "review_status", comboReadDict = true)
    private String reviewStatus;

    /** 复核人ID */
    private Long reviewerId;

    /** 复核人姓名（导出展示用，非数据库字段） */
    @Excel(name = "复核人姓名")
    private String reviewerName;

    public void setReviewerName(String reviewerName) 
    {
        this.reviewerName = reviewerName;
    }

    public String getReviewerName() 
    {
        return reviewerName;
    }

    /** 删除标志 */
    private String delFlag;

    /** 创建者 */
    @Excel(name = "创建者")
    private String createBy;

    /** 创建时间 */
    @Excel(name = "创建时间")
    private Date createTime;

    /** 更新者 */
    @Excel(name = "更新者")
    private String updateBy;

    /** 更新时间 */
    @Excel(name = "更新时间")
    private Date updateTime;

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

    public void setFinalScore(BigDecimal finalScore) 
    {
        this.finalScore = finalScore;
    }

    public BigDecimal getFinalScore() 
    {
        return finalScore;
    }

    public void setAiScore(BigDecimal aiScore) 
    {
        this.aiScore = aiScore;
    }

    public BigDecimal getAiScore() 
    {
        return aiScore;
    }

    public void setTeacherScore(BigDecimal teacherScore) 
    {
        this.teacherScore = teacherScore;
    }

    public BigDecimal getTeacherScore() 
    {
        return teacherScore;
    }

    public void setAiSuggest(String aiSuggest) 
    {
        this.aiSuggest = aiSuggest;
    }

    public String getAiSuggest() 
    {
        return aiSuggest;
    }

    public void setReviewStatus(String reviewStatus) 
    {
        this.reviewStatus = reviewStatus;
    }

    public String getReviewStatus() 
    {
        return reviewStatus;
    }

    public void setReviewerId(Long reviewerId) 
    {
        this.reviewerId = reviewerId;
    }

    public Long getReviewerId() 
    {
        return reviewerId;
    }

    public void setDelFlag(String delFlag) 
    {
        this.delFlag = delFlag;
    }

    public String getDelFlag() 
    {
        return delFlag;
    }

    public void setCreateBy(String createBy) 
    {
        this.createBy = createBy;
    }

    public String getCreateBy() 
    {
        return createBy;
    }

    public void setCreateTime(Date createTime) 
    {
        this.createTime = createTime;
    }

    public Date getCreateTime() 
    {
        return createTime;
    }

    public void setUpdateBy(String updateBy) 
    {
        this.updateBy = updateBy;
    }

    public String getUpdateBy() 
    {
        return updateBy;
    }

    public void setUpdateTime(Date updateTime) 
    {
        this.updateTime = updateTime;
    }

    public Date getUpdateTime() 
    {
        return updateTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("subjectiveId", getSubjectiveId())
            .append("sheetId", getSheetId())
            .append("questionId", getQuestionId())
            .append("finalScore", getFinalScore())
            .append("aiScore", getAiScore())
            .append("teacherScore", getTeacherScore())
            .append("aiSuggest", getAiSuggest())
            .append("reviewStatus", getReviewStatus())
            .append("reviewerId", getReviewerId())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 评分复核记录对象 xd_score_review
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdScoreReview extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 复核ID */
    private Long reviewId;

    /** 主观题评分ID */
    private Long subjectiveId;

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

    /** 原评分 */
    @Excel(name = "原评分")
    private BigDecimal originScore;

    /** 修改后评分 */
    @Excel(name = "修改后评分")
    private BigDecimal modifyScore;

    /** 修改理由 */
    @Excel(name = "修改理由")
    private String reason;

    /** 复核时间 */
    @Excel(name = "复核时间")
    private Date reviewTime;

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

    public void setReviewId(Long reviewId) 
    {
        this.reviewId = reviewId;
    }

    public Long getReviewId() 
    {
        return reviewId;
    }

    public void setSubjectiveId(Long subjectiveId) 
    {
        this.subjectiveId = subjectiveId;
    }

    public Long getSubjectiveId() 
    {
        return subjectiveId;
    }

    public void setReviewerId(Long reviewerId) 
    {
        this.reviewerId = reviewerId;
    }

    public Long getReviewerId() 
    {
        return reviewerId;
    }

    public void setOriginScore(BigDecimal originScore) 
    {
        this.originScore = originScore;
    }

    public BigDecimal getOriginScore() 
    {
        return originScore;
    }

    public void setModifyScore(BigDecimal modifyScore) 
    {
        this.modifyScore = modifyScore;
    }

    public BigDecimal getModifyScore() 
    {
        return modifyScore;
    }

    public void setReason(String reason) 
    {
        this.reason = reason;
    }

    public String getReason() 
    {
        return reason;
    }

    public void setReviewTime(Date reviewTime) 
    {
        this.reviewTime = reviewTime;
    }

    public Date getReviewTime() 
    {
        return reviewTime;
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
            .append("reviewId", getReviewId())
            .append("subjectiveId", getSubjectiveId())
            .append("reviewerId", getReviewerId())
            .append("originScore", getOriginScore())
            .append("modifyScore", getModifyScore())
            .append("reason", getReason())
            .append("reviewTime", getReviewTime())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

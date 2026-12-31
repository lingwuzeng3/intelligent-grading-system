package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 阅卷题组对象 xd_review_group
 *
 * 一个题组是最小阅卷单元（例如第 21-23 题），决定评阅模式、误差值与阅卷教师。
 *
 * @author swz
 * @date 2026-10-28
 */
public class XdReviewGroup extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 题组ID */
    private Long groupId;

    /** 考试科目ID */
    private Long examCourseId;

    /** 考试科目名称（展示用） */
    private String examCourseName;

    /** 题组名称 */
    private String groupName;

    /** 包含的题目ID，逗号分隔 */
    private String questionIds;

    /** 起始题号 */
    private Integer startNo;

    /** 结束题号 */
    private Integer endNo;

    /** 题组满分 */
    private BigDecimal fullScore;

    /** 评阅模式（1单评 2双评 3多评） */
    private String reviewMode;

    /** 允许误差 */
    private BigDecimal errorValue;

    /** 阅卷教师ID，逗号分隔 */
    private String teacherIds;

    /** 仲裁教师ID */
    private Long arbiterId;

    /** 状态（0未开始 1进行中 2已完成） */
    private String status;

    /** 删除标志 */
    private String delFlag;

    public Long getGroupId()
    {
        return groupId;
    }

    public void setGroupId(Long groupId)
    {
        this.groupId = groupId;
    }

    public Long getExamCourseId()
    {
        return examCourseId;
    }

    public void setExamCourseId(Long examCourseId)
    {
        this.examCourseId = examCourseId;
    }

    public String getExamCourseName()
    {
        return examCourseName;
    }

    public void setExamCourseName(String examCourseName)
    {
        this.examCourseName = examCourseName;
    }

    public String getGroupName()
    {
        return groupName;
    }

    public void setGroupName(String groupName)
    {
        this.groupName = groupName;
    }

    public String getQuestionIds()
    {
        return questionIds;
    }

    public void setQuestionIds(String questionIds)
    {
        this.questionIds = questionIds;
    }

    public Integer getStartNo()
    {
        return startNo;
    }

    public void setStartNo(Integer startNo)
    {
        this.startNo = startNo;
    }

    public Integer getEndNo()
    {
        return endNo;
    }

    public void setEndNo(Integer endNo)
    {
        this.endNo = endNo;
    }

    public BigDecimal getFullScore()
    {
        return fullScore;
    }

    public void setFullScore(BigDecimal fullScore)
    {
        this.fullScore = fullScore;
    }

    public String getReviewMode()
    {
        return reviewMode;
    }

    public void setReviewMode(String reviewMode)
    {
        this.reviewMode = reviewMode;
    }

    public BigDecimal getErrorValue()
    {
        return errorValue;
    }

    public void setErrorValue(BigDecimal errorValue)
    {
        this.errorValue = errorValue;
    }

    public String getTeacherIds()
    {
        return teacherIds;
    }

    public void setTeacherIds(String teacherIds)
    {
        this.teacherIds = teacherIds;
    }

    public Long getArbiterId()
    {
        return arbiterId;
    }

    public void setArbiterId(Long arbiterId)
    {
        this.arbiterId = arbiterId;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }
}

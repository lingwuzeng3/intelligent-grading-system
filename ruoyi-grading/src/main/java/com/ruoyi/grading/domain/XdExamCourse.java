package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 考试科目对象 xd_exam_course
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdExamCourse extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 考试科目ID */
    private Long examCourseId;

    /** 考试ID */
    private Long examId;

    /** 考试名称（导出展示用，非数据库字段） */
    @Excel(name = "考试名称")
    private String examName;

    public void setExamName(String examName) 
    {
        this.examName = examName;
    }

    public String getExamName() 
    {
        return examName;
    }

    /** 年级ID */
    private Long gradeId;

    /** 年级名称（导出展示用，非数据库字段） */
    @Excel(name = "年级")
    private String gradeName;

    public void setGradeId(Long gradeId)
    {
        this.gradeId = gradeId;
    }

    public Long getGradeId()
    {
        return gradeId;
    }

    public void setGradeName(String gradeName)
    {
        this.gradeName = gradeName;
    }

    public String getGradeName()
    {
        return gradeName;
    }

    /** 科目ID */
    private Long courseId;

    /** 科目名称（导出展示用，非数据库字段） */
    @Excel(name = "科目名称")
    private String courseName;

    public void setCourseName(String courseName) 
    {
        this.courseName = courseName;
    }

    public String getCourseName() 
    {
        return courseName;
    }

    /** 满分 */
    @Excel(name = "满分")
    private BigDecimal fullScore;

    /** 及格分 */
    @Excel(name = "及格分")
    private BigDecimal passScore;

    /** 本场开始时间 */
    @Excel(name = "本场开始时间")
    private Date startTime;

    /** 考试时长 */
    @Excel(name = "考试时长")
    private Integer duration;

    /** 试卷类型 */
    @Excel(name = "试卷类型", dictType = "paper_type", comboReadDict = true)
    private String paperType;

    /** 状态 */
    @Excel(name = "状态", dictType = "status", comboReadDict = true)
    private String status;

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

    /** 备注 */
    @Excel(name = "备注")
    private String remark;

    public void setExamCourseId(Long examCourseId) 
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId() 
    {
        return examCourseId;
    }

    public void setExamId(Long examId) 
    {
        this.examId = examId;
    }

    public Long getExamId() 
    {
        return examId;
    }

    public void setCourseId(Long courseId) 
    {
        this.courseId = courseId;
    }

    public Long getCourseId() 
    {
        return courseId;
    }

    public void setFullScore(BigDecimal fullScore) 
    {
        this.fullScore = fullScore;
    }

    public BigDecimal getFullScore() 
    {
        return fullScore;
    }

    public void setPassScore(BigDecimal passScore) 
    {
        this.passScore = passScore;
    }

    public BigDecimal getPassScore() 
    {
        return passScore;
    }

    public void setStartTime(Date startTime) 
    {
        this.startTime = startTime;
    }

    public Date getStartTime() 
    {
        return startTime;
    }

    public void setDuration(Integer duration) 
    {
        this.duration = duration;
    }

    public Integer getDuration() 
    {
        return duration;
    }

    public void setPaperType(String paperType) 
    {
        this.paperType = paperType;
    }

    public String getPaperType() 
    {
        return paperType;
    }

    public void setStatus(String status) 
    {
        this.status = status;
    }

    public String getStatus() 
    {
        return status;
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

    public void setRemark(String remark) 
    {
        this.remark = remark;
    }

    public String getRemark() 
    {
        return remark;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("examCourseId", getExamCourseId())
            .append("examId", getExamId())
            .append("gradeId", getGradeId())
            .append("gradeName", getGradeName())
            .append("courseId", getCourseId())
            .append("fullScore", getFullScore())
            .append("passScore", getPassScore())
            .append("startTime", getStartTime())
            .append("duration", getDuration())
            .append("paperType", getPaperType())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}

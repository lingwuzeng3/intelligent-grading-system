package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 试卷模板对象 xd_paper
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdPaper extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 试卷ID */
    private Long paperId;

    /** 考试安排ID */
    private Long examId;

    /** 考试安排名称（非数据库字段） */
    @Excel(name = "考试安排")
    private String examName;

    public void setExamId(Long examId)
    {
        this.examId = examId;
    }

    public Long getExamId()
    {
        return examId;
    }

    public void setExamName(String examName)
    {
        this.examName = examName;
    }

    public String getExamName()
    {
        return examName;
    }

    /** 考试科目ID */
    private Long examCourseId;

    /** 考试科目（导出展示用，非数据库字段） */
    @Excel(name = "考试科目")
    private String examCourseName;

    public void setExamCourseName(String examCourseName) 
    {
        this.examCourseName = examCourseName;
    }

    public String getExamCourseName() 
    {
        return examCourseName;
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

    /** 试卷名称 */
    @Excel(name = "试卷名称")
    private String paperName;

    /** 总分 */
    @Excel(name = "总分")
    private BigDecimal totalScore;

    /** 题目数量 */
    @Excel(name = "题目数量")
    private Integer questionCount;

    /** 试卷类型 */
    @Excel(name = "试卷类型", dictType = "paper_type", comboReadDict = true)
    private String paperType;

    /** 纸张规格（A3/A4） */
    @Excel(name = "纸张规格")
    private String paperSize;

    /** 试卷文件 */
    @Excel(name = "试卷文件")
    private String paperFile;

    /** 卷面标题 */
    @Excel(name = "卷面标题")
    private String paperTitle;

    /** 学校名称 */
    @Excel(name = "学校名称")
    private String schoolName;

    /** 考试时长（分钟） */
    @Excel(name = "考试时长")
    private Integer examDuration;

    /** 考生须知 */
    private String instructions;

    /** 状态 */
    @Excel(name = "状态", dictType = "paper_status", comboReadDict = true)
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

    public void setPaperId(Long paperId) 
    {
        this.paperId = paperId;
    }

    public Long getPaperId() 
    {
        return paperId;
    }

    public void setExamCourseId(Long examCourseId) 
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId() 
    {
        return examCourseId;
    }

    public void setCourseId(Long courseId) 
    {
        this.courseId = courseId;
    }

    public Long getCourseId() 
    {
        return courseId;
    }

    public void setPaperName(String paperName) 
    {
        this.paperName = paperName;
    }

    public String getPaperName() 
    {
        return paperName;
    }

    public void setTotalScore(BigDecimal totalScore) 
    {
        this.totalScore = totalScore;
    }

    public BigDecimal getTotalScore() 
    {
        return totalScore;
    }

    public void setQuestionCount(Integer questionCount) 
    {
        this.questionCount = questionCount;
    }

    public Integer getQuestionCount() 
    {
        return questionCount;
    }

    public void setPaperType(String paperType) 
    {
        this.paperType = paperType;
    }

    public String getPaperType() 
    {
        return paperType;
    }

    public void setPaperSize(String paperSize) 
    {
        this.paperSize = paperSize;
    }

    public String getPaperSize() 
    {
        return paperSize;
    }

    public void setPaperFile(String paperFile) 
    {
        this.paperFile = paperFile;
    }

    public String getPaperFile() 
    {
        return paperFile;
    }

    public void setPaperTitle(String paperTitle)
    {
        this.paperTitle = paperTitle;
    }

    public String getPaperTitle()
    {
        return paperTitle;
    }

    public void setSchoolName(String schoolName)
    {
        this.schoolName = schoolName;
    }

    public String getSchoolName()
    {
        return schoolName;
    }

    public void setExamDuration(Integer examDuration)
    {
        this.examDuration = examDuration;
    }

    public Integer getExamDuration()
    {
        return examDuration;
    }

    public void setInstructions(String instructions)
    {
        this.instructions = instructions;
    }

    public String getInstructions()
    {
        return instructions;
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
            .append("paperId", getPaperId())
            .append("examCourseId", getExamCourseId())
            .append("courseId", getCourseId())
            .append("paperName", getPaperName())
            .append("totalScore", getTotalScore())
            .append("questionCount", getQuestionCount())
            .append("paperType", getPaperType())
            .append("paperFile", getPaperFile())
            .append("paperTitle", getPaperTitle())
            .append("schoolName", getSchoolName())
            .append("examDuration", getExamDuration())
            .append("instructions", getInstructions())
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

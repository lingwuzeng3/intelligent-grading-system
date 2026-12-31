package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 考试分析对象 xd_exam_analysis
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdExamAnalysis extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 分析ID */
    private Long analysisId;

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

    /** 考试ID（查询条件，非数据库字段） */
    private Long examId;

    public void setExamId(Long examId)
    {
        this.examId = examId;
    }

    public Long getExamId()
    {
        return examId;
    }

    /** 科目ID（查询条件，非数据库字段） */
    private Long courseId;

    public void setCourseId(Long courseId)
    {
        this.courseId = courseId;
    }

    public Long getCourseId()
    {
        return courseId;
    }

    /** 考试名称（展示用，非数据库字段） */
    @Excel(name = "考试")
    private String examName;

    public void setExamName(String examName)
    {
        this.examName = examName;
    }

    public String getExamName()
    {
        return examName;
    }

    /** 科目名称（展示用，非数据库字段） */
    @Excel(name = "科目")
    private String courseName;

    public void setCourseName(String courseName)
    {
        this.courseName = courseName;
    }

    public String getCourseName()
    {
        return courseName;
    }

    /** 班级ID */
    private Long classId;

    /** 班级名称（导出展示用，非数据库字段） */
    @Excel(name = "班级名称")
    private String className;

    public void setClassName(String className) 
    {
        this.className = className;
    }

    public String getClassName() 
    {
        return className;
    }

    /** 班主任姓名（导出展示用，非数据库字段） */
    @Excel(name = "班主任")
    private String headteacherName;

    public void setHeadteacherName(String headteacherName)
    {
        this.headteacherName = headteacherName;
    }

    public String getHeadteacherName()
    {
        return headteacherName;
    }

    /** 平均分 */
    @Excel(name = "平均分")
    private BigDecimal avgScore;

    /** 最高分 */
    @Excel(name = "最高分")
    private BigDecimal maxScore;

    /** 最低分 */
    @Excel(name = "最低分")
    private BigDecimal minScore;

    /** 及格率 */
    @Excel(name = "及格率")
    private BigDecimal passRate;

    /** 优秀率 */
    @Excel(name = "优秀率")
    private BigDecimal excellentRate;

    /** 难度系数 */
    @Excel(name = "难度系数")
    private BigDecimal difficulty;

    /** 分析数据 */
    @Excel(name = "分析数据")
    private String analysisData;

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

    public void setAnalysisId(Long analysisId) 
    {
        this.analysisId = analysisId;
    }

    public Long getAnalysisId() 
    {
        return analysisId;
    }

    public void setExamCourseId(Long examCourseId) 
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId() 
    {
        return examCourseId;
    }

    public void setClassId(Long classId) 
    {
        this.classId = classId;
    }

    public Long getClassId() 
    {
        return classId;
    }

    public void setAvgScore(BigDecimal avgScore) 
    {
        this.avgScore = avgScore;
    }

    public BigDecimal getAvgScore() 
    {
        return avgScore;
    }

    public void setMaxScore(BigDecimal maxScore) 
    {
        this.maxScore = maxScore;
    }

    public BigDecimal getMaxScore() 
    {
        return maxScore;
    }

    public void setMinScore(BigDecimal minScore) 
    {
        this.minScore = minScore;
    }

    public BigDecimal getMinScore() 
    {
        return minScore;
    }

    public void setPassRate(BigDecimal passRate) 
    {
        this.passRate = passRate;
    }

    public BigDecimal getPassRate() 
    {
        return passRate;
    }

    public void setExcellentRate(BigDecimal excellentRate) 
    {
        this.excellentRate = excellentRate;
    }

    public BigDecimal getExcellentRate() 
    {
        return excellentRate;
    }

    public void setDifficulty(BigDecimal difficulty) 
    {
        this.difficulty = difficulty;
    }

    public BigDecimal getDifficulty() 
    {
        return difficulty;
    }

    public void setAnalysisData(String analysisData) 
    {
        this.analysisData = analysisData;
    }

    public String getAnalysisData() 
    {
        return analysisData;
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
            .append("analysisId", getAnalysisId())
            .append("examCourseId", getExamCourseId())
            .append("classId", getClassId())
            .append("avgScore", getAvgScore())
            .append("maxScore", getMaxScore())
            .append("minScore", getMinScore())
            .append("passRate", getPassRate())
            .append("excellentRate", getExcellentRate())
            .append("difficulty", getDifficulty())
            .append("analysisData", getAnalysisData())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

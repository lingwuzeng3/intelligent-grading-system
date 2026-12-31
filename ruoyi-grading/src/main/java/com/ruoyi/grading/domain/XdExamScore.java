package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 成绩汇总对象 xd_exam_score
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdExamScore extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 成绩ID */
    private Long scoreId;

    /** 学生ID */
    private Long studentId;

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

    /** 学生姓名（导出展示用，非数据库字段） */
    @Excel(name = "学生姓名")
    private String studentName;

    public void setStudentName(String studentName)
    {
        this.studentName = studentName;
    }

    public String getStudentName()
    {
        return studentName;
    }

    /** 班级名称（导出展示用，非数据库字段） */
    @Excel(name = "班级")
    private String className;

    public void setClassName(String className)
    {
        this.className = className;
    }

    public String getClassName()
    {
        return className;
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

    /** 客观题得分 */
    @Excel(name = "客观题得分")
    private BigDecimal objectiveScore;

    /** 主观题得分 */
    @Excel(name = "主观题得分")
    private BigDecimal subjectiveScore;

    /** 总分 */
    @Excel(name = "总分")
    private BigDecimal totalScore;

    /** 班级排名 */
    @Excel(name = "班级排名")
    private Integer classRank;

    /** 年级排名 */
    @Excel(name = "年级排名")
    private Integer gradeRank;

    /** 等级 */
    @Excel(name = "等级", dictType = "score_level", comboReadDict = true)
    private String level;

    /** 状态 */
    @Excel(name = "状态", dictType = "exam_score_status", comboReadDict = true)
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

    public void setScoreId(Long scoreId) 
    {
        this.scoreId = scoreId;
    }

    public Long getScoreId() 
    {
        return scoreId;
    }

    public void setStudentId(Long studentId) 
    {
        this.studentId = studentId;
    }

    public Long getStudentId() 
    {
        return studentId;
    }

    public void setExamCourseId(Long examCourseId) 
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId() 
    {
        return examCourseId;
    }

    public void setObjectiveScore(BigDecimal objectiveScore) 
    {
        this.objectiveScore = objectiveScore;
    }

    public BigDecimal getObjectiveScore() 
    {
        return objectiveScore;
    }

    public void setSubjectiveScore(BigDecimal subjectiveScore) 
    {
        this.subjectiveScore = subjectiveScore;
    }

    public BigDecimal getSubjectiveScore() 
    {
        return subjectiveScore;
    }

    public void setTotalScore(BigDecimal totalScore) 
    {
        this.totalScore = totalScore;
    }

    public BigDecimal getTotalScore() 
    {
        return totalScore;
    }

    public void setClassRank(Integer classRank) 
    {
        this.classRank = classRank;
    }

    public Integer getClassRank() 
    {
        return classRank;
    }

    public void setGradeRank(Integer gradeRank) 
    {
        this.gradeRank = gradeRank;
    }

    public Integer getGradeRank() 
    {
        return gradeRank;
    }

    public void setLevel(String level) 
    {
        this.level = level;
    }

    public String getLevel() 
    {
        return level;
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

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("scoreId", getScoreId())
            .append("studentId", getStudentId())
            .append("examCourseId", getExamCourseId())
            .append("objectiveScore", getObjectiveScore())
            .append("subjectiveScore", getSubjectiveScore())
            .append("totalScore", getTotalScore())
            .append("classRank", getClassRank())
            .append("gradeRank", getGradeRank())
            .append("level", getLevel())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

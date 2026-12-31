package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 一键组卷聚合流程入参：一次提交考试、科目、考试科目、试卷四张表所需字段。
 * 简化传统「建考试 → 建科目 → 建考试科目 → 建试卷」的四步操作。
 * 
 * @author swz
 * @date 2026-10-28
 */
public class PaperComposeFlow
{
    /** 考试ID（为空则按 examName 新建考试） */
    private Long examId;

    /** 学校ID（新建考试时使用） */
    private Long schoolId;

    /** 考试名称 */
    private String examName;

    /** 学期 */
    private String semester;

    /** 考试类型 */
    private String examType;

    /** 科目ID（为空则按 courseName 查找/新建科目） */
    private Long courseId;

    /** 科目名称 */
    private String courseName;

    /** 批量科目列表（一次为多个科目出卷） */
    private List<String> courseNames;

    /** 考试开始时间（写入考试与各考试科目） */
    private Date startTime;

    /** 满分 */
    private BigDecimal fullScore;

    /** 及格分 */
    private BigDecimal passScore;

    /** 考试时长（分钟） */
    private Integer duration;

    /** 各科目独立分值（可选；按科目名匹配，优先于统一分值） */
    private List<SubjectItem> subjects;

    /** 绑定年级ID（组卷时据此区分初中/高中模板） */
    private List<Long> gradeIds;

    /** 试卷名称 */
    private String paperName;

    /** 总分 */
    private BigDecimal totalScore;

    /** 试卷类型 */
    private String paperType;

    public void setExamId(Long examId)
    {
        this.examId = examId;
    }

    public Long getExamId()
    {
        return examId;
    }

    public void setSchoolId(Long schoolId)
    {
        this.schoolId = schoolId;
    }

    public Long getSchoolId()
    {
        return schoolId;
    }

    public void setExamName(String examName)
    {
        this.examName = examName;
    }

    public String getExamName()
    {
        return examName;
    }

    public void setSemester(String semester)
    {
        this.semester = semester;
    }

    public String getSemester()
    {
        return semester;
    }

    public void setExamType(String examType)
    {
        this.examType = examType;
    }

    public String getExamType()
    {
        return examType;
    }

    public void setCourseId(Long courseId)
    {
        this.courseId = courseId;
    }

    public Long getCourseId()
    {
        return courseId;
    }

    public void setCourseName(String courseName)
    {
        this.courseName = courseName;
    }

    public String getCourseName()
    {
        return courseName;
    }

    public void setCourseNames(List<String> courseNames)
    {
        this.courseNames = courseNames;
    }

    public List<String> getCourseNames()
    {
        return courseNames;
    }

    public void setStartTime(Date startTime)
    {
        this.startTime = startTime;
    }

    public Date getStartTime()
    {
        return startTime;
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

    public void setDuration(Integer duration)
    {
        this.duration = duration;
    }

    public Integer getDuration()
    {
        return duration;
    }

    public void setSubjects(List<SubjectItem> subjects)
    {
        this.subjects = subjects;
    }

    public List<SubjectItem> getSubjects()
    {
        return subjects;
    }

    public void setGradeIds(List<Long> gradeIds)
    {
        this.gradeIds = gradeIds;
    }

    public List<Long> getGradeIds()
    {
        return gradeIds;
    }

    /**
     * 单个科目的独立分值/时长。
     */
    public static class SubjectItem
    {
        /** 科目名称 */
        private String courseName;

        /** 考试用时（分钟） */
        private Integer duration;

        /** 满分 */
        private BigDecimal fullScore;

        /** 及格分 */
        private BigDecimal passScore;

        public void setCourseName(String courseName)
        {
            this.courseName = courseName;
        }

        public String getCourseName()
        {
            return courseName;
        }

        public void setDuration(Integer duration)
        {
            this.duration = duration;
        }

        public Integer getDuration()
        {
            return duration;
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

    public void setPaperType(String paperType)
    {
        this.paperType = paperType;
    }

    public String getPaperType()
    {
        return paperType;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("examId", getExamId())
            .append("schoolId", getSchoolId())
            .append("examName", getExamName())
            .append("semester", getSemester())
            .append("examType", getExamType())
            .append("courseId", getCourseId())
            .append("courseName", getCourseName())
            .append("courseNames", getCourseNames())
            .append("startTime", getStartTime())
            .append("fullScore", getFullScore())
            .append("passScore", getPassScore())
            .append("duration", getDuration())
            .append("paperName", getPaperName())
            .append("totalScore", getTotalScore())
            .append("paperType", getPaperType())
            .toString();
    }
}

package com.ruoyi.grading.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 学生参考记录对象 xd_student_exam
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdStudentExam extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 学生考试ID */
    private Long stuExamId;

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

    /** 座位号 */
    @Excel(name = "座位号")
    private String seatNo;

    /** 参考状态 */
    @Excel(name = "参考状态", dictType = "stu_exam_status", comboReadDict = true)
    private String examStatus;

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

    public void setStuExamId(Long stuExamId) 
    {
        this.stuExamId = stuExamId;
    }

    public Long getStuExamId() 
    {
        return stuExamId;
    }

    public void setExamCourseId(Long examCourseId) 
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId() 
    {
        return examCourseId;
    }

    public void setStudentId(Long studentId) 
    {
        this.studentId = studentId;
    }

    public Long getStudentId() 
    {
        return studentId;
    }

    public void setSeatNo(String seatNo) 
    {
        this.seatNo = seatNo;
    }

    public String getSeatNo() 
    {
        return seatNo;
    }

    public void setExamStatus(String examStatus) 
    {
        this.examStatus = examStatus;
    }

    public String getExamStatus() 
    {
        return examStatus;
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
            .append("stuExamId", getStuExamId())
            .append("examCourseId", getExamCourseId())
            .append("studentId", getStudentId())
            .append("studentName", getStudentName())
            .append("seatNo", getSeatNo())
            .append("examStatus", getExamStatus())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

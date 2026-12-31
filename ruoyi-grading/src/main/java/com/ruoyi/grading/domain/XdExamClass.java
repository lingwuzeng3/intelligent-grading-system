package com.ruoyi.grading.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 参考班级对象 xd_exam_class
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdExamClass extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 考试班级ID */
    private Long examClassId;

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

    public void setExamClassId(Long examClassId) 
    {
        this.examClassId = examClassId;
    }

    public Long getExamClassId() 
    {
        return examClassId;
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
            .append("examClassId", getExamClassId())
            .append("examCourseId", getExamCourseId())
            .append("classId", getClassId())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

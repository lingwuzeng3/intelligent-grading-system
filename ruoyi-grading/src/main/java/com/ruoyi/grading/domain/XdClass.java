package com.ruoyi.grading.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 班级信息对象 xd_class
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdClass extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 班级ID */
    private Long classId;

    /** 年级ID */
    private Long gradeId;

    /** 年级名称（导出展示用，非数据库字段） */
    @Excel(name = "年级名称")
    private String gradeName;

    public void setGradeName(String gradeName) 
    {
        this.gradeName = gradeName;
    }

    public String getGradeName() 
    {
        return gradeName;
    }

    /** 学校ID */
    private Long schoolId;

    /** 学校名称（导出展示用，非数据库字段） */
    @Excel(name = "学校名称")
    private String schoolName;

    public void setSchoolName(String schoolName) 
    {
        this.schoolName = schoolName;
    }

    public String getSchoolName() 
    {
        return schoolName;
    }

    /** 班级名称 */
    @Excel(name = "班级名称")
    private String className;

    /** 班主任 */
    private Long headteacherId;

    /** 班主任姓名（导出展示用，非数据库字段） */
    @Excel(name = "班主任姓名")
    private String headteacherName;

    public void setHeadteacherName(String headteacherName) 
    {
        this.headteacherName = headteacherName;
    }

    public String getHeadteacherName() 
    {
        return headteacherName;
    }

    /** 班级人数 */
    @Excel(name = "班级人数")
    private Integer classSize;

    /** 教室位置 */
    @Excel(name = "教室位置")
    private String classroom;

    /** 显示顺序 */
    @Excel(name = "显示顺序")
    private Integer orderNum;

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

    public void setClassId(Long classId) 
    {
        this.classId = classId;
    }

    public Long getClassId() 
    {
        return classId;
    }

    public void setGradeId(Long gradeId) 
    {
        this.gradeId = gradeId;
    }

    public Long getGradeId() 
    {
        return gradeId;
    }

    public void setSchoolId(Long schoolId) 
    {
        this.schoolId = schoolId;
    }

    public Long getSchoolId() 
    {
        return schoolId;
    }

    public void setClassName(String className) 
    {
        this.className = className;
    }

    public String getClassName() 
    {
        return className;
    }

    public void setHeadteacherId(Long headteacherId) 
    {
        this.headteacherId = headteacherId;
    }

    public Long getHeadteacherId() 
    {
        return headteacherId;
    }

    public void setClassSize(Integer classSize) 
    {
        this.classSize = classSize;
    }

    public Integer getClassSize() 
    {
        return classSize;
    }

    public void setClassroom(String classroom) 
    {
        this.classroom = classroom;
    }

    public String getClassroom() 
    {
        return classroom;
    }

    public void setOrderNum(Integer orderNum) 
    {
        this.orderNum = orderNum;
    }

    public Integer getOrderNum() 
    {
        return orderNum;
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
            .append("classId", getClassId())
            .append("gradeId", getGradeId())
            .append("schoolId", getSchoolId())
            .append("className", getClassName())
            .append("headteacherId", getHeadteacherId())
            .append("classSize", getClassSize())
            .append("classroom", getClassroom())
            .append("orderNum", getOrderNum())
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

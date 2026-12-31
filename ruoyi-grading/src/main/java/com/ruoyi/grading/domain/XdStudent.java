package com.ruoyi.grading.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 学生信息对象 xd_student
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdStudent extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 学生ID */
    private Long studentId;

    /** 用户ID（不参与导入导出） */
    private Long userId;

    /** 学校ID（不参与导入导出） */
    private Long schoolId;

    /** 学校名称（导入/导出使用，非数据库字段） */
    @Excel(name = "学校名称", prompt = "请填写系统中已存在的学校名称")
    private String schoolName;

    /** 学号 */
    @Excel(name = "学号")
    private String studentNo;

    /** 真实姓名 */
    @Excel(name = "真实姓名")
    private String realName;

    /** 性别 */
    @Excel(name = "性别", readConverterExp = "1=男,2=女", combo = { "男", "女" }, prompt = "请填写：男 或 女")
    private String gender;

    /** 班级ID（不参与导入导出） */
    private Long classId;

    /** 班级名称（导入/导出使用，非数据库字段） */
    @Excel(name = "班级名称", prompt = "请填写系统中已存在的班级名称")
    private String className;

    /** 入学年份 */
    @Excel(name = "入学年份", dateFormat = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date enrollYear;

    /** 联系电话 */
    @Excel(name = "联系电话")
    private String phone;

    /** 监护人 */
    @Excel(name = "监护人")
    private String guardianName;

    /** 监护人电话 */
    @Excel(name = "监护人电话")
    private String guardianPhone;

    /** 状态 */
    @Excel(name = "状态", readConverterExp = "0=正常,1=辍学,2=毕业", combo = { "正常", "辍学", "毕业" }, prompt = "请填写：正常、辍学 或 毕业")
    private String status;

    /** 删除标志（不参与导入导出） */
    private String delFlag;

    /** 创建者 */
    @Excel(name = "创建者", type = Excel.Type.EXPORT)
    private String createBy;

    /** 创建时间 */
    @Excel(name = "创建时间", type = Excel.Type.EXPORT)
    private Date createTime;

    /** 更新者 */
    @Excel(name = "更新者", type = Excel.Type.EXPORT)
    private String updateBy;

    /** 更新时间 */
    @Excel(name = "更新时间", type = Excel.Type.EXPORT)
    private Date updateTime;

    /** 备注 */
    @Excel(name = "备注")
    private String remark;

    public void setStudentId(Long studentId) 
    {
        this.studentId = studentId;
    }

    public Long getStudentId() 
    {
        return studentId;
    }

    public void setUserId(Long userId) 
    {
        this.userId = userId;
    }

    public Long getUserId() 
    {
        return userId;
    }

    public void setSchoolId(Long schoolId) 
    {
        this.schoolId = schoolId;
    }

    public Long getSchoolId() 
    {
        return schoolId;
    }

    public void setSchoolName(String schoolName) 
    {
        this.schoolName = schoolName;
    }

    public String getSchoolName() 
    {
        return schoolName;
    }

    public void setStudentNo(String studentNo) 
    {
        this.studentNo = studentNo;
    }

    public String getStudentNo() 
    {
        return studentNo;
    }

    public void setRealName(String realName) 
    {
        this.realName = realName;
    }

    public String getRealName() 
    {
        return realName;
    }

    public void setGender(String gender) 
    {
        this.gender = gender;
    }

    public String getGender() 
    {
        return gender;
    }

    public void setClassId(Long classId) 
    {
        this.classId = classId;
    }

    public Long getClassId() 
    {
        return classId;
    }

    public void setClassName(String className) 
    {
        this.className = className;
    }

    public String getClassName() 
    {
        return className;
    }

    public void setEnrollYear(Date enrollYear) 
    {
        this.enrollYear = enrollYear;
    }

    public Date getEnrollYear() 
    {
        return enrollYear;
    }

    public void setPhone(String phone) 
    {
        this.phone = phone;
    }

    public String getPhone() 
    {
        return phone;
    }

    public void setGuardianName(String guardianName) 
    {
        this.guardianName = guardianName;
    }

    public String getGuardianName() 
    {
        return guardianName;
    }

    public void setGuardianPhone(String guardianPhone) 
    {
        this.guardianPhone = guardianPhone;
    }

    public String getGuardianPhone() 
    {
        return guardianPhone;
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
            .append("studentId", getStudentId())
            .append("userId", getUserId())
            .append("schoolId", getSchoolId())
            .append("studentNo", getStudentNo())
            .append("realName", getRealName())
            .append("gender", getGender())
            .append("classId", getClassId())
            .append("enrollYear", getEnrollYear())
            .append("phone", getPhone())
            .append("guardianName", getGuardianName())
            .append("guardianPhone", getGuardianPhone())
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

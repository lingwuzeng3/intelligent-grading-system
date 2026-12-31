package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 答题卡对象 xd_answer_sheet
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdAnswerSheet extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 答题卡ID */
    private Long sheetId;

    /** 学生考试ID */
    private Long stuExamId;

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

    /** 匿名密号（阅卷环节唯一标识，屏蔽考生身份） */
    @Excel(name = "匿名密号")
    private String anonNo;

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

    /** 学生姓名（列表展示用，非数据库字段） */
    private String studentName;

    /** 客观题得分（列表展示用，非数据库字段） */
    private BigDecimal objectiveScore;

    /** 该科总分（列表展示用，非数据库字段） */
    private BigDecimal totalScore;

    /** 考试科目ID（查询条件，非数据库字段） */
    private Long examCourseId;

    /** 试卷ID（查询条件，非数据库字段） */
    private Long paperId;

    /** 班级ID（查询条件，非数据库字段） */
    private Long classId;

    /** 试卷名称（列表展示用，非数据库字段） */
    private String paperName;

    /** 班级名称（列表展示用，非数据库字段） */
    private String className;

    public Long getExamCourseId()
    {
        return examCourseId;
    }

    public void setExamCourseId(Long examCourseId)
    {
        this.examCourseId = examCourseId;
    }

    public Long getPaperId()
    {
        return paperId;
    }

    public void setPaperId(Long paperId)
    {
        this.paperId = paperId;
    }

    public Long getClassId()
    {
        return classId;
    }

    public void setClassId(Long classId)
    {
        this.classId = classId;
    }

    public String getPaperName()
    {
        return paperName;
    }

    public void setPaperName(String paperName)
    {
        this.paperName = paperName;
    }

    public String getClassName()
    {
        return className;
    }

    public void setClassName(String className)
    {
        this.className = className;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public void setStudentName(String studentName)
    {
        this.studentName = studentName;
    }

    public BigDecimal getObjectiveScore()
    {
        return objectiveScore;
    }

    public void setObjectiveScore(BigDecimal objectiveScore)
    {
        this.objectiveScore = objectiveScore;
    }

    public BigDecimal getTotalScore()
    {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore)
    {
        this.totalScore = totalScore;
    }

    /** 扫描状态 */
    @Excel(name = "扫描状态", dictType = "scan_status", comboReadDict = true)
    private String scanStatus;

    /** 异常类型（0正常 1缺考 2空白 3多涂 4错页 5重复卷 6模糊） */
    @Excel(name = "异常类型", dictType = "abnormal_type", comboReadDict = true)
    private String abnormalType;

    /** 异常说明 */
    private String abnormalRemark;

    public String getAbnormalType()
    {
        return abnormalType;
    }

    public void setAbnormalType(String abnormalType)
    {
        this.abnormalType = abnormalType;
    }

    public String getAbnormalRemark()
    {
        return abnormalRemark;
    }

    public void setAbnormalRemark(String abnormalRemark)
    {
        this.abnormalRemark = abnormalRemark;
    }

    /** 扫描图片 */
    @Excel(name = "扫描图片")
    private String imageUrl;

    /** 图片数量 */
    @Excel(name = "图片数量")
    private Integer imageCount;

    /** 扫描时间 */
    @Excel(name = "扫描时间")
    private Date scanTime;

    /** 扫描人 */
    @Excel(name = "扫描人")
    private String scanUser;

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

    public void setSheetId(Long sheetId) 
    {
        this.sheetId = sheetId;
    }

    public Long getSheetId() 
    {
        return sheetId;
    }

    public void setStuExamId(Long stuExamId) 
    {
        this.stuExamId = stuExamId;
    }

    public Long getStuExamId() 
    {
        return stuExamId;
    }

    public void setStudentId(Long studentId) 
    {
        this.studentId = studentId;
    }

    public Long getStudentId() 
    {
        return studentId;
    }

    public void setAnonNo(String anonNo) 
    {
        this.anonNo = anonNo;
    }

    public String getAnonNo() 
    {
        return anonNo;
    }

    public void setScanStatus(String scanStatus) 
    {
        this.scanStatus = scanStatus;
    }

    public String getScanStatus() 
    {
        return scanStatus;
    }

    public void setImageUrl(String imageUrl) 
    {
        this.imageUrl = imageUrl;
    }

    public String getImageUrl() 
    {
        return imageUrl;
    }

    public void setImageCount(Integer imageCount) 
    {
        this.imageCount = imageCount;
    }

    public Integer getImageCount() 
    {
        return imageCount;
    }

    public void setScanTime(Date scanTime) 
    {
        this.scanTime = scanTime;
    }

    public Date getScanTime() 
    {
        return scanTime;
    }

    public void setScanUser(String scanUser) 
    {
        this.scanUser = scanUser;
    }

    public String getScanUser() 
    {
        return scanUser;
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
            .append("sheetId", getSheetId())
            .append("stuExamId", getStuExamId())
            .append("studentId", getStudentId())
            .append("scanStatus", getScanStatus())
            .append("imageUrl", getImageUrl())
            .append("imageCount", getImageCount())
            .append("scanTime", getScanTime())
            .append("scanUser", getScanUser())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

package com.ruoyi.grading.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 答题卡模板对象 xd_omr_template
 * 
 * @author swz
 * @date 2026-10-27
 */
public class XdOmrTemplate extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 模板ID */
    private Long templateId;

    /** 试卷ID */
    private Long paperId;

    /** 试卷名称（导出展示用，非数据库字段） */
    @Excel(name = "试卷名称")
    private String paperName;

    /** 考试科目ID：模板按科目复用，换试卷时无需重新标定（非必填） */
    private Long examCourseId;

    /** 考试科目名称（展示用，非数据库字段） */
    @Excel(name = "考试科目")
    private String examCourseName;

    /** 科目ID（科目管理）：模板按“科目”复用，换考试无需重新标定 */
    private Long courseId;

    /** 科目名称（展示用，非数据库字段） */
    @Excel(name = "科目")
    private String courseName;

    /** 模板名称 */
    @Excel(name = "模板名称")
    private String name;

    /** 纸张规格 */
    @Excel(name = "纸张规格")
    private String paperSize;

    /** 空白答题卡样图 */
    private String imageUrl;

    /** 定位点坐标JSON */
    private String markPoints;

    /** 题块坐标JSON */
    private String questionBlocks;

    /** 姓名区坐标JSON */
    private String nameArea;

    /** 考号区坐标JSON */
    private String studentNoArea;

    /** 条码区坐标JSON */
    private String barcodeArea;

    /** 缺考标记框坐标JSON（该框被涂黑即判定考生缺考） */
    private String absentArea;

    /** 状态（0启用 1停用） */
    @Excel(name = "状态", dictType = "sys_normal_disable")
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
    private String updateBy;

    /** 更新时间 */
    private Date updateTime;

    public void setTemplateId(Long templateId) 
    {
        this.templateId = templateId;
    }

    public Long getTemplateId() 
    {
        return templateId;
    }

    public void setPaperId(Long paperId) 
    {
        this.paperId = paperId;
    }

    public Long getPaperId() 
    {
        return paperId;
    }

    public void setPaperName(String paperName) 
    {
        this.paperName = paperName;
    }

    public String getPaperName() 
    {
        return paperName;
    }

    public void setExamCourseId(Long examCourseId)
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId()
    {
        return examCourseId;
    }

    public void setExamCourseName(String examCourseName)
    {
        this.examCourseName = examCourseName;
    }

    public String getExamCourseName()
    {
        return examCourseName;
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

    public void setName(String name) 
    {
        this.name = name;
    }

    public String getName() 
    {
        return name;
    }

    public void setPaperSize(String paperSize) 
    {
        this.paperSize = paperSize;
    }

    public String getPaperSize() 
    {
        return paperSize;
    }

    public void setImageUrl(String imageUrl) 
    {
        this.imageUrl = imageUrl;
    }

    public String getImageUrl() 
    {
        return imageUrl;
    }

    public void setMarkPoints(String markPoints) 
    {
        this.markPoints = markPoints;
    }

    public String getMarkPoints() 
    {
        return markPoints;
    }

    public void setQuestionBlocks(String questionBlocks) 
    {
        this.questionBlocks = questionBlocks;
    }

    public String getQuestionBlocks() 
    {
        return questionBlocks;
    }

    public void setNameArea(String nameArea) 
    {
        this.nameArea = nameArea;
    }

    public String getNameArea() 
    {
        return nameArea;
    }

    public void setStudentNoArea(String studentNoArea) 
    {
        this.studentNoArea = studentNoArea;
    }

    public String getStudentNoArea() 
    {
        return studentNoArea;
    }

    public void setBarcodeArea(String barcodeArea) 
    {
        this.barcodeArea = barcodeArea;
    }

    public String getBarcodeArea() 
    {
        return barcodeArea;
    }

    public void setAbsentArea(String absentArea)
    {
        this.absentArea = absentArea;
    }

    public String getAbsentArea()
    {
        return absentArea;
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
            .append("templateId", getTemplateId())
            .append("paperId", getPaperId())
            .append("paperName", getPaperName())
            .append("examCourseId", getExamCourseId())
            .append("examCourseName", getExamCourseName())
            .append("name", getName())
            .append("paperSize", getPaperSize())
            .append("imageUrl", getImageUrl())
            .append("markPoints", getMarkPoints())
            .append("questionBlocks", getQuestionBlocks())
            .append("nameArea", getNameArea())
            .append("studentNoArea", getStudentNoArea())
            .append("barcodeArea", getBarcodeArea())
            .append("absentArea", getAbsentArea())
            .append("status", getStatus())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

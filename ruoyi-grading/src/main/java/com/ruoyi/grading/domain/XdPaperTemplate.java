package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.List;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 试卷结构模板对象 xd_paper_template
 *
 * 一套模板对应「学段 + 科目」的固定卷面结构：大题顺序、题量、分值、总分、时长与版式。
 * 组卷时按模板预填抽题数量，题目更换而结构保持不变。
 *
 * @author swz
 * @date 2026-10-28
 */
public class XdPaperTemplate extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 模板ID */
    private Long templateId;

    /** 模板编码（GK-YW / ZK-SX） */
    private String templateCode;

    /** 模板名称 */
    private String templateName;

    /** 学段：高中/初中 */
    private String stage;

    /** 考试类型：高考/中考 */
    private String examType;

    /** 科目（对应 xd_course.course_name） */
    private String courseName;

    /** 全卷总分 */
    private BigDecimal totalScore;

    /** 考试时长（分钟） */
    private Integer examDuration;

    /** 全卷小题数 */
    private Integer questionCount;

    /** 纸张：A3/A4 */
    private String paperSize;

    /** 版式参数（JSON 字符串） */
    private String layoutJson;

    /** 模板来源（真题文件名） */
    private String sourceFile;

    /** 是否已按真题核对：1是 0待核对 */
    private String verified;

    /** 状态：0正常 1停用 */
    private String status;

    /** 删除标志：0存在 2删除 */
    private String delFlag;

    /** 模板大题列表（非数据库字段） */
    private List<XdPaperTemplateItem> items;

    public void setTemplateId(Long templateId)
    {
        this.templateId = templateId;
    }

    public Long getTemplateId()
    {
        return templateId;
    }

    public void setTemplateCode(String templateCode)
    {
        this.templateCode = templateCode;
    }

    public String getTemplateCode()
    {
        return templateCode;
    }

    public void setTemplateName(String templateName)
    {
        this.templateName = templateName;
    }

    public String getTemplateName()
    {
        return templateName;
    }

    public void setStage(String stage)
    {
        this.stage = stage;
    }

    public String getStage()
    {
        return stage;
    }

    public void setExamType(String examType)
    {
        this.examType = examType;
    }

    public String getExamType()
    {
        return examType;
    }

    public void setCourseName(String courseName)
    {
        this.courseName = courseName;
    }

    public String getCourseName()
    {
        return courseName;
    }

    public void setTotalScore(BigDecimal totalScore)
    {
        this.totalScore = totalScore;
    }

    public BigDecimal getTotalScore()
    {
        return totalScore;
    }

    public void setExamDuration(Integer examDuration)
    {
        this.examDuration = examDuration;
    }

    public Integer getExamDuration()
    {
        return examDuration;
    }

    public void setQuestionCount(Integer questionCount)
    {
        this.questionCount = questionCount;
    }

    public Integer getQuestionCount()
    {
        return questionCount;
    }

    public void setPaperSize(String paperSize)
    {
        this.paperSize = paperSize;
    }

    public String getPaperSize()
    {
        return paperSize;
    }

    public void setLayoutJson(String layoutJson)
    {
        this.layoutJson = layoutJson;
    }

    public String getLayoutJson()
    {
        return layoutJson;
    }

    public void setSourceFile(String sourceFile)
    {
        this.sourceFile = sourceFile;
    }

    public String getSourceFile()
    {
        return sourceFile;
    }

    public void setVerified(String verified)
    {
        this.verified = verified;
    }

    public String getVerified()
    {
        return verified;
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

    public void setItems(List<XdPaperTemplateItem> items)
    {
        this.items = items;
    }

    public List<XdPaperTemplateItem> getItems()
    {
        return items;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("templateId", getTemplateId())
            .append("templateCode", getTemplateCode())
            .append("templateName", getTemplateName())
            .append("stage", getStage())
            .append("examType", getExamType())
            .append("courseName", getCourseName())
            .append("totalScore", getTotalScore())
            .append("examDuration", getExamDuration())
            .append("questionCount", getQuestionCount())
            .append("paperSize", getPaperSize())
            .append("sourceFile", getSourceFile())
            .append("verified", getVerified())
            .append("status", getStatus())
            .toString();
    }
}

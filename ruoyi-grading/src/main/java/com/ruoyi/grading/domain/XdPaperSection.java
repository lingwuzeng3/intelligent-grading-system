package com.ruoyi.grading.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 试卷大题分组对象 xd_paper_section
 *
 * @author swz
 * @date 2026-10-26
 */
public class XdPaperSection extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 大题ID */
    private Long sectionId;

    /** 试卷ID */
    private Long paperId;

    /** 大题名称 */
    private String sectionName;

    /** 大题说明 */
    private String sectionDesc;

    /** 显示顺序 */
    private Integer orderNum;

    /** 卷面大题标题原文（取自模板，不落库，仅用于预览照抄真题标题） */
    private String paperTitle;

    /** 创建者 */
    private String createBy;

    /** 创建时间 */
    private Date createTime;

    /** 更新者 */
    private String updateBy;

    /** 更新时间 */
    private Date updateTime;

    public void setSectionId(Long sectionId)
    {
        this.sectionId = sectionId;
    }

    public Long getSectionId()
    {
        return sectionId;
    }

    public void setPaperId(Long paperId)
    {
        this.paperId = paperId;
    }

    public Long getPaperId()
    {
        return paperId;
    }

    public void setSectionName(String sectionName)
    {
        this.sectionName = sectionName;
    }

    public String getSectionName()
    {
        return sectionName;
    }

    public void setSectionDesc(String sectionDesc)
    {
        this.sectionDesc = sectionDesc;
    }

    public String getSectionDesc()
    {
        return sectionDesc;
    }

    public void setOrderNum(Integer orderNum)
    {
        this.orderNum = orderNum;
    }

    public Integer getOrderNum()
    {
        return orderNum;
    }

    public void setPaperTitle(String paperTitle)
    {
        this.paperTitle = paperTitle;
    }

    public String getPaperTitle()
    {
        return paperTitle;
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
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("sectionId", getSectionId())
            .append("paperId", getPaperId())
            .append("sectionName", getSectionName())
            .append("sectionDesc", getSectionDesc())
            .append("orderNum", getOrderNum())
            .append("paperTitle", getPaperTitle())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

package com.ruoyi.grading.domain;

import java.io.Serializable;
import java.util.Date;

/**
 * 试卷年级绑定对象 xd_paper_grade
 *
 * @author swz
 * @date 2026-10-24
 */
public class XdPaperGrade implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 试卷ID */
    private Long paperId;

    /** 年级ID */
    private Long gradeId;

    /** 创建时间 */
    private Date createTime;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }

    public void setPaperId(Long paperId)
    {
        this.paperId = paperId;
    }

    public Long getPaperId()
    {
        return paperId;
    }

    public void setGradeId(Long gradeId)
    {
        this.gradeId = gradeId;
    }

    public Long getGradeId()
    {
        return gradeId;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Date getCreateTime()
    {
        return createTime;
    }
}

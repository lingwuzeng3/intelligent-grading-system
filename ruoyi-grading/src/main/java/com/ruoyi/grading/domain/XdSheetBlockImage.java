package com.ruoyi.grading.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 答题卡题块切割图对象 xd_sheet_block_image
 *
 * 主观题扫描后按题块坐标裁剪落盘，阅卷教师按题评阅时只看切割图，
 * 不接触整卷，也就看不到姓名、考号等考生信息。
 *
 * @author swz
 * @date 2026-10-30
 */
public class XdSheetBlockImage extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 切割图ID */
    private Long blockId;

    /** 答题卡ID */
    private Long sheetId;

    /** 学生考试ID */
    private Long stuExamId;

    /** 考试科目ID */
    private Long examCourseId;

    /** 题目ID */
    private Long questionId;

    /** 题号 */
    @Excel(name = "题号")
    private Integer blockNo;

    /** 题型（1单选 2多选 3填空 4简答 5作文） */
    private String questionType;

    /** 切割图地址 */
    @Excel(name = "切割图")
    private String imageUrl;

    /** 页码（多页答题卡） */
    private Integer pageNo;

    /** 切割时间 */
    private Date cutTime;

    /** 删除标志（0存在 2删除） */
    private String delFlag;

    /** 题号（展示用，非数据库字段） */
    private String questionNo;

    /** 题目内容（展示用，非数据库字段） */
    private String questionContent;

    /** 题目满分（展示用，非数据库字段） */
    private java.math.BigDecimal fullScore;

    /** 匿名密号（展示用，非数据库字段） */
    private String anonNo;

    public void setBlockId(Long blockId)
    {
        this.blockId = blockId;
    }

    public Long getBlockId()
    {
        return blockId;
    }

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

    public void setExamCourseId(Long examCourseId)
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId()
    {
        return examCourseId;
    }

    public void setQuestionId(Long questionId)
    {
        this.questionId = questionId;
    }

    public Long getQuestionId()
    {
        return questionId;
    }

    public void setBlockNo(Integer blockNo)
    {
        this.blockNo = blockNo;
    }

    public Integer getBlockNo()
    {
        return blockNo;
    }

    public void setQuestionType(String questionType)
    {
        this.questionType = questionType;
    }

    public String getQuestionType()
    {
        return questionType;
    }

    public void setImageUrl(String imageUrl)
    {
        this.imageUrl = imageUrl;
    }

    public String getImageUrl()
    {
        return imageUrl;
    }

    public void setPageNo(Integer pageNo)
    {
        this.pageNo = pageNo;
    }

    public Integer getPageNo()
    {
        return pageNo;
    }

    public void setCutTime(Date cutTime)
    {
        this.cutTime = cutTime;
    }

    public Date getCutTime()
    {
        return cutTime;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setQuestionNo(String questionNo)
    {
        this.questionNo = questionNo;
    }

    public String getQuestionNo()
    {
        return questionNo;
    }

    public void setQuestionContent(String questionContent)
    {
        this.questionContent = questionContent;
    }

    public String getQuestionContent()
    {
        return questionContent;
    }

    public void setFullScore(java.math.BigDecimal fullScore)
    {
        this.fullScore = fullScore;
    }

    public java.math.BigDecimal getFullScore()
    {
        return fullScore;
    }

    public void setAnonNo(String anonNo)
    {
        this.anonNo = anonNo;
    }

    public String getAnonNo()
    {
        return anonNo;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("blockId", getBlockId())
            .append("sheetId", getSheetId())
            .append("stuExamId", getStuExamId())
            .append("examCourseId", getExamCourseId())
            .append("questionId", getQuestionId())
            .append("blockNo", getBlockNo())
            .append("questionType", getQuestionType())
            .append("imageUrl", getImageUrl())
            .append("pageNo", getPageNo())
            .append("cutTime", getCutTime())
            .append("delFlag", getDelFlag())
            .append("questionNo", getQuestionNo())
            .append("anonNo", getAnonNo())
            .toString();
    }
}

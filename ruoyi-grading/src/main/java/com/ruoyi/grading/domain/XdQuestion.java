package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 题目信息对象 xd_question
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdQuestion extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 题目ID */
    private Long questionId;

    /** 试卷ID */
    private Long paperId;

    /** 试卷名称（导出展示用，非数据库字段） */
    @Excel(name = "试卷名称")
    private String paperName;

    public void setPaperName(String paperName) 
    {
        this.paperName = paperName;
    }

    public String getPaperName() 
    {
        return paperName;
    }

    /** 父题ID */
    private Long parentId;

    /** 父题号（导出展示用，非数据库字段） */
    @Excel(name = "父题号")
    private String parentQuestionNo;

    public void setParentQuestionNo(String parentQuestionNo) 
    {
        this.parentQuestionNo = parentQuestionNo;
    }

    public String getParentQuestionNo() 
    {
        return parentQuestionNo;
    }

    /** 题号 */
    @Excel(name = "题号")
    private String questionNo;

    /** 题目类型 */
    @Excel(name = "题目类型", dictType = "question_type", comboReadDict = true)
    private String questionType;

    /** 题干 */
    @Excel(name = "题干")
    private String content;

    /** 参考答案 */
    @Excel(name = "参考答案")
    private String answer;

    /** 分值 */
    @Excel(name = "分值")
    private BigDecimal score;

    /** 解析 */
    @Excel(name = "解析")
    private String analysis;

    /** 难度（1易 2中 3难） */
    @Excel(name = "难度", dictType = "xd_difficulty")
    private String difficulty;

    /** 试题分类 */
    @Excel(name = "试题分类")
    private String category;

    /** 试题标签 */
    @Excel(name = "试题标签")
    private String tag;

    /** 学段（高中/初中），用于题库按试卷学段隔离 */
    private String stage;

    /** 所属大题ID */
    private Long sectionId;

    /** 所属大题名称（非数据库字段） */
    private String sectionName;

    /** 题干图片 */
    private String imageUrl;

    /** 答题留白行数 */
    private Integer answerSpace;

    /** 题库来源题目ID */
    private Long sourceQuestionId;

    /** 选项列表（非数据库字段） */
    private List<XdQuestionOption> options;

    /** 子题列表（复合题/阅读理解的小题，非数据库字段） */
    private List<XdQuestion> children;


    /** 显示顺序 */
    @Excel(name = "显示顺序")
    private Integer orderNum;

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

    public void setQuestionId(Long questionId) 
    {
        this.questionId = questionId;
    }

    public Long getQuestionId() 
    {
        return questionId;
    }

    public void setPaperId(Long paperId) 
    {
        this.paperId = paperId;
    }

    public Long getPaperId() 
    {
        return paperId;
    }

    public void setParentId(Long parentId) 
    {
        this.parentId = parentId;
    }

    public Long getParentId() 
    {
        return parentId;
    }

    public void setQuestionNo(String questionNo) 
    {
        this.questionNo = questionNo;
    }

    public String getQuestionNo() 
    {
        return questionNo;
    }

    public void setQuestionType(String questionType) 
    {
        this.questionType = questionType;
    }

    public String getQuestionType() 
    {
        return questionType;
    }

    public void setContent(String content) 
    {
        this.content = content;
    }

    public String getContent() 
    {
        return content;
    }

    public void setAnswer(String answer) 
    {
        this.answer = answer;
    }

    public String getAnswer() 
    {
        return answer;
    }

    public void setScore(BigDecimal score) 
    {
        this.score = score;
    }

    public BigDecimal getScore() 
    {
        return score;
    }

    public void setAnalysis(String analysis) 
    {
        this.analysis = analysis;
    }

    public String getAnalysis() 
    {
        return analysis;
    }

    public void setOrderNum(Integer orderNum)
    {
        this.orderNum = orderNum;
    }

    public Integer getOrderNum() 
    {
        return orderNum;
    }

    public void setDifficulty(String difficulty) 
    {
        this.difficulty = difficulty;
    }

    public String getDifficulty() 
    {
        return difficulty;
    }

    public void setCategory(String category) 
    {
        this.category = category;
    }

    public String getCategory() 
    {
        return category;
    }

    public void setTag(String tag) 
    {
        this.tag = tag;
    }

    public String getTag() 
    {
        return tag;
    }

    public void setStage(String stage)
    {
        this.stage = stage;
    }

    public String getStage()
    {
        return stage;
    }

    public void setSectionId(Long sectionId)
    {
        this.sectionId = sectionId;
    }

    public Long getSectionId()
    {
        return sectionId;
    }

    public void setSectionName(String sectionName)
    {
        this.sectionName = sectionName;
    }

    public String getSectionName()
    {
        return sectionName;
    }

    public void setImageUrl(String imageUrl)
    {
        this.imageUrl = imageUrl;
    }

    public String getImageUrl()
    {
        return imageUrl;
    }

    public void setAnswerSpace(Integer answerSpace)
    {
        this.answerSpace = answerSpace;
    }

    public Integer getAnswerSpace()
    {
        return answerSpace;
    }

    public void setSourceQuestionId(Long sourceQuestionId)
    {
        this.sourceQuestionId = sourceQuestionId;
    }

    public Long getSourceQuestionId()
    {
        return sourceQuestionId;
    }

    public void setOptions(List<XdQuestionOption> options)
    {
        this.options = options;
    }

    public List<XdQuestionOption> getOptions()
    {
        return options;
    }

    public void setChildren(List<XdQuestion> children)
    {
        this.children = children;
    }

    public List<XdQuestion> getChildren()
    {
        return children;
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
            .append("questionId", getQuestionId())
            .append("paperId", getPaperId())
            .append("parentId", getParentId())
            .append("questionNo", getQuestionNo())
            .append("questionType", getQuestionType())
            .append("content", getContent())
            .append("answer", getAnswer())
            .append("score", getScore())
            .append("analysis", getAnalysis())
            .append("difficulty", getDifficulty())
            .append("category", getCategory())
            .append("tag", getTag())
            .append("stage", getStage())
            .append("sectionId", getSectionId())
            .append("imageUrl", getImageUrl())
            .append("answerSpace", getAnswerSpace())
            .append("sourceQuestionId", getSourceQuestionId())
            .append("orderNum", getOrderNum())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}

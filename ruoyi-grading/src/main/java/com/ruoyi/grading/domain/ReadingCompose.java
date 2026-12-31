package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.List;

/**
 * 阅读理解录入入参：一篇文章（父题）+ 多道小题（子题）+ 各小题选项。
 * 用于一次录入完整的阅读理解题，自动建立「文章 -> 小题」父子关系。
 * 
 * @author swz
 * @date 2026-10-28
 */
public class ReadingCompose
{
    /** 科目名称，如「语文」「英语」 */
    private String category;

    /** 大题（tag，如「现代文阅读」「阅读理解」） */
    private String tag;

    /** 学段（初中/高中） */
    private String stage;

    /** 文章内容（富文本） */
    private String content;

    /** 文章图片 */
    private String imageUrl;

    /** 小题列表 */
    private List<ChildItem> children;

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

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getContent()
    {
        return content;
    }

    public void setImageUrl(String imageUrl)
    {
        this.imageUrl = imageUrl;
    }

    public String getImageUrl()
    {
        return imageUrl;
    }

    public void setChildren(List<ChildItem> children)
    {
        this.children = children;
    }

    public List<ChildItem> getChildren()
    {
        return children;
    }

    /** 单个小题 */
    public static class ChildItem
    {
        /** 题型（1单选/2多选/3填空/4简答/5作文） */
        private String questionType;

        /** 题干 */
        private String content;

        /** 参考答案 */
        private String answer;

        /** 分值 */
        private BigDecimal score;

        /** 解析 */
        private String analysis;

        /** 难度（1易 2中 3难） */
        private String difficulty;

        /** 题干图片 */
        private String imageUrl;

        /** 答题留白行数 */
        private Integer answerSpace;

        /** 选项（选择题用，简答/填空可空） */
        private List<OptionItem> options;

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

        public void setDifficulty(String difficulty)
        {
            this.difficulty = difficulty;
        }

        public String getDifficulty()
        {
            return difficulty;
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

        public void setOptions(List<OptionItem> options)
        {
            this.options = options;
        }

        public List<OptionItem> getOptions()
        {
            return options;
        }
    }

    /** 选项 */
    public static class OptionItem
    {
        /** 选项标识（A/B/C/D） */
        private String optionKey;

        /** 选项内容 */
        private String optionText;

        /** 是否正确答案（Y/N） */
        private String isCorrect;

        public void setOptionKey(String optionKey)
        {
            this.optionKey = optionKey;
        }

        public String getOptionKey()
        {
            return optionKey;
        }

        public void setOptionText(String optionText)
        {
            this.optionText = optionText;
        }

        public String getOptionText()
        {
            return optionText;
        }

        public void setIsCorrect(String isCorrect)
        {
            this.isCorrect = isCorrect;
        }

        public String getIsCorrect()
        {
            return isCorrect;
        }
    }
}

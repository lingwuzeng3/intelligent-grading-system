package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdScoreReview;

/**
 * 评分复核记录Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdScoreReviewMapper 
{
    /**
     * 查询评分复核记录
     * 
     * @param reviewId 评分复核记录主键
     * @return 评分复核记录
     */
    public XdScoreReview selectXdScoreReviewByReviewId(Long reviewId);

    /**
     * 查询评分复核记录列表
     * 
     * @param scoreReview 评分复核记录
     * @return 评分复核记录集合
     */
    public List<XdScoreReview> selectXdScoreReviewList(XdScoreReview scoreReview);

    /**
     * 新增评分复核记录
     * 
     * @param scoreReview 评分复核记录
     * @return 结果
     */
    public int insertXdScoreReview(XdScoreReview scoreReview);

    /**
     * 修改评分复核记录
     * 
     * @param scoreReview 评分复核记录
     * @return 结果
     */
    public int updateXdScoreReview(XdScoreReview scoreReview);

    /**
     * 删除评分复核记录
     * 
     * @param reviewId 评分复核记录主键
     * @return 结果
     */
    public int deleteXdScoreReviewByReviewId(Long reviewId);

    /**
     * 批量删除评分复核记录
     * 
     * @param reviewIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdScoreReviewByReviewIds(Long[] reviewIds);
}

package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.grading.mapper.XdScoreReviewMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;
import com.ruoyi.grading.domain.XdScoreReview;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.service.IXdScoreReviewService;

/**
 * 评分复核记录Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdScoreReviewServiceImpl implements IXdScoreReviewService 
{
    @Autowired
    private XdScoreReviewMapper scoreReviewMapper;

    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;

    @Autowired
    private XdScoreCalcService scoreCalcService;

    /**
     * 查询评分复核记录
     * 
     * @param reviewId 评分复核记录主键
     * @return 评分复核记录
     */
    @Override
    public XdScoreReview selectXdScoreReviewByReviewId(Long reviewId)
    {
        return scoreReviewMapper.selectXdScoreReviewByReviewId(reviewId);
    }

    /**
     * 查询评分复核记录列表
     * 
     * @param scoreReview 评分复核记录
     * @return 评分复核记录
     */
    @Override
    public List<XdScoreReview> selectXdScoreReviewList(XdScoreReview scoreReview)
    {
        return scoreReviewMapper.selectXdScoreReviewList(scoreReview);
    }

    /**
     * 新增评分复核记录
     * 
     * @param scoreReview 评分复核记录
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertXdScoreReview(XdScoreReview scoreReview)
    {
        if (scoreReview.getSubjectiveId() == null)
        {
            throw new ServiceException("请选择要复核的主观题评分");
        }
        XdSubjectiveScore subjective = subjectiveScoreMapper
                .selectXdSubjectiveScoreBySubjectiveId(scoreReview.getSubjectiveId());
        if (subjective == null)
        {
            throw new ServiceException("主观题评分记录不存在，无法复核");
        }

        // 原评分自动带出：已复核取最终分，否则取 AI 预评分
        if (scoreReview.getOriginScore() == null)
        {
            scoreReview.setOriginScore(resolveCurrentScore(subjective));
        }
        if (scoreReview.getModifyScore() == null)
        {
            scoreReview.setModifyScore(scoreReview.getOriginScore());
        }
        if (scoreReview.getReviewerId() == null)
        {
            scoreReview.setReviewerId(SecurityUtils.getUserId());
        }
        if (scoreReview.getReviewTime() == null)
        {
            scoreReview.setReviewTime(DateUtils.getNowDate());
        }
        scoreReview.setCreateTime(DateUtils.getNowDate());
        int rows = scoreReviewMapper.insertXdScoreReview(scoreReview);

        // 回写主观题评分：教师评分与最终分取复核后的分数，状态置为已复核
        applyReview(subjective.getSubjectiveId(), scoreReview.getModifyScore(), scoreReview.getReviewerId());

        // 分数变化后重算该学生该科成绩与排名
        scoreCalcService.recalcBySheet(subjective.getSheetId());
        return rows;
    }

    /**
     * 修改评分复核记录
     * 
     * @param scoreReview 评分复核记录
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateXdScoreReview(XdScoreReview scoreReview)
    {
        scoreReview.setUpdateTime(DateUtils.getNowDate());
        int rows = scoreReviewMapper.updateXdScoreReview(scoreReview);
        if (rows > 0 && scoreReview.getReviewId() != null)
        {
            XdScoreReview db = scoreReviewMapper.selectXdScoreReviewByReviewId(scoreReview.getReviewId());
            if (db != null && db.getSubjectiveId() != null)
            {
                applyReview(db.getSubjectiveId(), db.getModifyScore(), db.getReviewerId());
                XdSubjectiveScore subjective = subjectiveScoreMapper
                        .selectXdSubjectiveScoreBySubjectiveId(db.getSubjectiveId());
                if (subjective != null)
                {
                    scoreCalcService.recalcBySheet(subjective.getSheetId());
                }
            }
        }
        return rows;
    }

    /** 当前评分：已复核取最终分，否则取 AI 预评分 */
    private BigDecimal resolveCurrentScore(XdSubjectiveScore subjective)
    {
        if (subjective.getFinalScore() != null && subjective.getFinalScore().compareTo(BigDecimal.ZERO) > 0)
        {
            return subjective.getFinalScore();
        }
        return subjective.getAiScore() == null ? BigDecimal.ZERO : subjective.getAiScore();
    }

    /** 把复核结果回写到主观题评分（教师分、最终分、复核状态、复核人） */
    private void applyReview(Long subjectiveId, BigDecimal score, Long reviewerId)
    {
        XdSubjectiveScore upd = new XdSubjectiveScore();
        upd.setSubjectiveId(subjectiveId);
        upd.setTeacherScore(score);
        upd.setFinalScore(score);
        upd.setReviewStatus("1");
        upd.setReviewerId(reviewerId);
        upd.setUpdateBy(SecurityUtils.getUsername());
        upd.setUpdateTime(DateUtils.getNowDate());
        subjectiveScoreMapper.updateXdSubjectiveScore(upd);
    }

    /**
     * 批量删除评分复核记录
     * 
     * @param reviewIds 需要删除的评分复核记录主键
     * @return 结果
     */
    @Override
    public int deleteXdScoreReviewByReviewIds(Long[] reviewIds)
    {
        return scoreReviewMapper.deleteXdScoreReviewByReviewIds(reviewIds);
    }

    /**
     * 删除评分复核记录信息
     * 
     * @param reviewId 评分复核记录主键
     * @return 结果
     */
    @Override
    public int deleteXdScoreReviewByReviewId(Long reviewId)
    {
        return scoreReviewMapper.deleteXdScoreReviewByReviewId(reviewId);
    }
}

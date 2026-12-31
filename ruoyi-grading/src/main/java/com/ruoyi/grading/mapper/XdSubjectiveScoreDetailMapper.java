package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdSubjectiveScoreDetail;

/**
 * 主观题多评明细 数据层
 *
 * @author swz
 * @date 2026-10-30
 */
public interface XdSubjectiveScoreDetailMapper
{
    /**
     * 查询多评明细
     */
    public XdSubjectiveScoreDetail selectXdSubjectiveScoreDetailByDetailId(Long detailId);

    /**
     * 查询多评明细列表
     */
    public List<XdSubjectiveScoreDetail> selectXdSubjectiveScoreDetailList(XdSubjectiveScoreDetail xdSubjectiveScoreDetail);

    /**
     * 新增多评明细
     */
    public int insertXdSubjectiveScoreDetail(XdSubjectiveScoreDetail xdSubjectiveScoreDetail);

    /**
     * 修改多评明细
     */
    public int updateXdSubjectiveScoreDetail(XdSubjectiveScoreDetail xdSubjectiveScoreDetail);

    /**
     * 按答题卡与题目删除明细（重新结算前清理）
     */
    public int deleteXdSubjectiveScoreDetailBySheetAndQuestion(Long sheetId, Long questionId);
}

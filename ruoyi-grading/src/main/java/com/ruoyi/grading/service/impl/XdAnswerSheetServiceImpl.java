package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.domain.XdExamScore;
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.mapper.XdAnswerDetailMapper;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.mapper.XdExamScoreMapper;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;
import com.ruoyi.grading.service.IXdAnswerSheetService;

/**
 * 答题卡Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdAnswerSheetServiceImpl implements IXdAnswerSheetService 
{
    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;

    @Autowired
    private XdAnswerDetailMapper answerDetailMapper;

    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;

    @Autowired
    private XdExamScoreMapper examScoreMapper;

    @Autowired
    private XdStudentExamMapper studentExamMapper;

    @Autowired
    private XdScoreCalcService scoreCalcService;

    /**
     * 查询答题卡
     * 
     * @param sheetId 答题卡主键
     * @return 答题卡
     */
    @Override
    public XdAnswerSheet selectXdAnswerSheetBySheetId(Long sheetId)
    {
        return answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
    }

    /**
     * 查询答题卡列表
     * 
     * @param answerSheet 答题卡
     * @return 答题卡
     */
    @Override
    public List<XdAnswerSheet> selectXdAnswerSheetList(XdAnswerSheet answerSheet)
    {
        return answerSheetMapper.selectXdAnswerSheetList(answerSheet);
    }

    /**
     * 新增答题卡
     * 
     * @param answerSheet 答题卡
     * @return 结果
     */
    @Override
    public int insertXdAnswerSheet(XdAnswerSheet answerSheet)
    {
        answerSheet.setCreateTime(DateUtils.getNowDate());
        return answerSheetMapper.insertXdAnswerSheet(answerSheet);
    }

    /**
     * 修改答题卡
     * 
     * @param answerSheet 答题卡
     * @return 结果
     */
    @Override
    public int updateXdAnswerSheet(XdAnswerSheet answerSheet)
    {
        answerSheet.setUpdateTime(DateUtils.getNowDate());
        return answerSheetMapper.updateXdAnswerSheet(answerSheet);
    }

    /**
     * 批量删除答题卡
     * 
     * @param sheetIds 需要删除的答题卡主键
     * @return 结果
     */
    @Override
    public int deleteXdAnswerSheetBySheetIds(Long[] sheetIds)
    {
        return answerSheetMapper.deleteXdAnswerSheetBySheetIds(sheetIds);
    }

    /**
     * 删除答题卡信息
     * 
     * @param sheetId 答题卡主键
     * @return 结果
     */
    @Override
    public int deleteXdAnswerSheetBySheetId(Long sheetId)
    {
        return answerSheetMapper.deleteXdAnswerSheetBySheetId(sheetId);
    }

    /**
     * 批量标记异常卷。异常卷清除已有识别明细与主观题评分：
     * 缺考不计入成绩统计（删除成绩记录），空白/多涂等按 0 分计入。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateAbnormal(Long[] sheetIds, String abnormalType, String remark)
    {
        if (sheetIds == null || sheetIds.length == 0)
        {
            throw new ServiceException("请先选择答题卡");
        }
        String type = (abnormalType == null || abnormalType.trim().isEmpty()) ? "0" : abnormalType.trim();
        String username = SecurityUtils.getUsername();
        int rows = 0;
        for (Long sheetId : sheetIds)
        {
            if (sheetId == null)
            {
                continue;
            }
            XdAnswerSheet upd = new XdAnswerSheet();
            upd.setSheetId(sheetId);
            upd.setAbnormalType(type);
            upd.setAbnormalRemark(remark);
            upd.setUpdateBy(username);
            upd.setUpdateTime(DateUtils.getNowDate());
            rows += answerSheetMapper.updateXdAnswerSheet(upd);

            if (!"0".equals(type))
            {
                clearSheetScores(sheetId);
                if ("1".equals(type))
                {
                    removeExamScore(sheetId);
                    continue;
                }
            }
            scoreCalcService.recalcBySheet(sheetId);
        }
        return rows;
    }

    /** 清除该答题卡的识别明细与主观题评分 */
    private void clearSheetScores(Long sheetId)
    {
        XdAnswerDetail dCond = new XdAnswerDetail();
        dCond.setSheetId(sheetId);
        List<XdAnswerDetail> details = answerDetailMapper.selectXdAnswerDetailList(dCond);
        if (!details.isEmpty())
        {
            Long[] ids = new Long[details.size()];
            for (int i = 0; i < details.size(); i++)
            {
                ids[i] = details.get(i).getDetailId();
            }
            answerDetailMapper.deleteXdAnswerDetailByDetailIds(ids);
        }

        XdSubjectiveScore sCond = new XdSubjectiveScore();
        sCond.setSheetId(sheetId);
        List<XdSubjectiveScore> subs = subjectiveScoreMapper.selectXdSubjectiveScoreList(sCond);
        if (!subs.isEmpty())
        {
            Long[] ids = new Long[subs.size()];
            for (int i = 0; i < subs.size(); i++)
            {
                ids[i] = subs.get(i).getSubjectiveId();
            }
            subjectiveScoreMapper.deleteXdSubjectiveScoreBySubjectiveIds(ids);
        }
    }

    /** 缺考：把该生该科成绩记录逻辑删除，不计入均分与排名 */
    private void removeExamScore(Long sheetId)
    {
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null || sheet.getStuExamId() == null)
        {
            return;
        }
        XdStudentExam studentExam = studentExamMapper.selectXdStudentExamByStuExamId(sheet.getStuExamId());
        if (studentExam == null || studentExam.getStudentId() == null)
        {
            return;
        }
        XdExamScore cond = new XdExamScore();
        cond.setStudentId(studentExam.getStudentId());
        cond.setExamCourseId(studentExam.getExamCourseId());
        List<XdExamScore> scores = examScoreMapper.selectXdExamScoreList(cond);
        if (scores.isEmpty())
        {
            return;
        }
        XdExamScore upd = new XdExamScore();
        upd.setScoreId(scores.get(0).getScoreId());
        upd.setDelFlag("2");
        upd.setUpdateBy(SecurityUtils.getUsername());
        upd.setUpdateTime(DateUtils.getNowDate());
        examScoreMapper.updateXdExamScore(upd);
        scoreCalcService.refreshRank(studentExam.getExamCourseId());
    }
}

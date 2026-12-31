package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.domain.XdClass;
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.domain.XdExamScore;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.domain.XdScoreLevel;
import com.ruoyi.grading.domain.XdStudent;
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.mapper.XdAnswerDetailMapper;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.mapper.XdClassMapper;
import com.ruoyi.grading.mapper.XdExamCourseMapper;
import com.ruoyi.grading.mapper.XdExamScoreMapper;
import com.ruoyi.grading.mapper.XdPaperMapper;
import com.ruoyi.grading.mapper.XdScoreLevelMapper;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.mapper.XdStudentMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;

/**
 * 成绩汇总服务。
 *
 * 把一张答题卡的识别明细（客观题/填空题）与主观题评分汇总成学生单科成绩，
 * 写入 xd_exam_score，并刷新该考试科目下的班级排名与年级排名。
 * 识别完成、复核修改评分后都会调用，保证成绩始终与明细一致。
 *
 * @author swz
 * @date 2026-10-28
 */
@Service
public class XdScoreCalcService
{
    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;

    @Autowired
    private XdStudentExamMapper studentExamMapper;

    @Autowired
    private XdAnswerDetailMapper answerDetailMapper;

    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;

    @Autowired
    private XdExamScoreMapper examScoreMapper;

    @Autowired
    private XdStudentMapper studentMapper;

    @Autowired
    private XdClassMapper classMapper;

    @Autowired
    private XdExamCourseMapper examCourseMapper;

    @Autowired
    private XdPaperMapper paperMapper;

    @Autowired
    private XdScoreLevelMapper scoreLevelMapper;

    /**
     * 按答题卡重算学生成绩（成绩表无记录则新增，有则更新），并刷新排名。
     *
     * @param sheetId 答题卡ID
     * @return 汇总后的成绩；答题卡未关联学生或考试科目时返回 null
     */
    @Transactional
    public XdExamScore recalcBySheet(Long sheetId)
    {
        if (sheetId == null)
        {
            return null;
        }
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null || sheet.getStuExamId() == null)
        {
            return null;
        }
        XdStudentExam studentExam = studentExamMapper.selectXdStudentExamByStuExamId(sheet.getStuExamId());
        if (studentExam == null || studentExam.getStudentId() == null || studentExam.getExamCourseId() == null)
        {
            return null;
        }

        // 同一参考记录可能对应多张答题卡（正反面/分页上传），成绩按该生该科全部答题卡汇总
        List<Long> sheetIds = new ArrayList<>();
        XdAnswerSheet sCond = new XdAnswerSheet();
        sCond.setStuExamId(sheet.getStuExamId());
        for (XdAnswerSheet s : answerSheetMapper.selectXdAnswerSheetList(sCond))
        {
            if (s.getSheetId() != null)
            {
                sheetIds.add(s.getSheetId());
            }
        }
        if (sheetIds.isEmpty())
        {
            sheetIds.add(sheetId);
        }

        // 客观题（含填空）得分：取识别明细累计
        BigDecimal objective = BigDecimal.ZERO;
        for (Long sid : sheetIds)
        {
            XdAnswerDetail dCond = new XdAnswerDetail();
            dCond.setSheetId(sid);
            for (XdAnswerDetail d : answerDetailMapper.selectXdAnswerDetailList(dCond))
            {
                if (d.getScore() != null)
                {
                    objective = objective.add(d.getScore());
                }
            }
        }

        // 主观题得分：已复核用最终分，否则用 AI 预评分
        BigDecimal subjective = BigDecimal.ZERO;
        for (Long sid : sheetIds)
        {
            XdSubjectiveScore subCond = new XdSubjectiveScore();
            subCond.setSheetId(sid);
            for (XdSubjectiveScore s : subjectiveScoreMapper.selectXdSubjectiveScoreList(subCond))
            {
                BigDecimal v = effectScore(s);
                if (v != null)
                {
                    subjective = subjective.add(v);
                }
            }
        }

        objective = objective.setScale(1, RoundingMode.HALF_UP);
        subjective = subjective.setScale(1, RoundingMode.HALF_UP);
        BigDecimal total = objective.add(subjective);

        BigDecimal fullScore = resolveFullScore(studentExam.getExamCourseId());
        String level = resolveLevel(total, fullScore, studentExam.getExamCourseId());

        XdExamScore cond = new XdExamScore();
        cond.setStudentId(studentExam.getStudentId());
        cond.setExamCourseId(studentExam.getExamCourseId());
        List<XdExamScore> exists = examScoreMapper.selectXdExamScoreList(cond);

        XdExamScore score;
        if (exists.isEmpty())
        {
            score = new XdExamScore();
            score.setStudentId(studentExam.getStudentId());
            score.setExamCourseId(studentExam.getExamCourseId());
            score.setObjectiveScore(objective);
            score.setSubjectiveScore(subjective);
            score.setTotalScore(total);
            score.setLevel(level);
            score.setStatus("0");
            score.setDelFlag("0");
            score.setCreateTime(DateUtils.getNowDate());
            examScoreMapper.insertXdExamScore(score);
        }
        else
        {
            score = exists.get(0);
            score.setObjectiveScore(objective);
            score.setSubjectiveScore(subjective);
            score.setTotalScore(total);
            score.setLevel(level);
            score.setUpdateTime(DateUtils.getNowDate());
            examScoreMapper.updateXdExamScore(score);
        }

        refreshRank(studentExam.getExamCourseId());
        return score;
    }

    /**
     * 按考试科目与其满分计算等级编码，供手工改分时复用。
     *
     * @param examCourseId 考试科目ID
     * @param total        总分
     * @return 等级编码（A~E）
     */
    public String calcLevel(Long examCourseId, BigDecimal total)
    {
        return resolveLevel(total, resolveFullScore(examCourseId), examCourseId);
    }

    /**
     * 按考试科目批量重算全部学生成绩（用于历史数据或人工改分后刷新）。
     *
     * @param examCourseId 考试科目ID
     * @return 重算成绩的学生数
     */
    @Transactional
    public int recalcByExamCourse(Long examCourseId)
    {
        if (examCourseId == null)
        {
            return 0;
        }
        XdStudentExam cond = new XdStudentExam();
        cond.setExamCourseId(examCourseId);
        int count = 0;
        for (XdStudentExam se : studentExamMapper.selectXdStudentExamList(cond))
        {
            if (se.getStuExamId() == null)
            {
                continue;
            }
            XdAnswerSheet sCond = new XdAnswerSheet();
            sCond.setStuExamId(se.getStuExamId());
            List<XdAnswerSheet> sheets = answerSheetMapper.selectXdAnswerSheetList(sCond);
            if (sheets.isEmpty())
            {
                continue;
            }
            recalcBySheet(sheets.get(0).getSheetId());
            count++;
        }
        return count;
    }

    /**
     * 重算某考试科目下全部学生的班级排名与年级排名。
     *
     * @param examCourseId 考试科目ID
     */
    public void refreshRank(Long examCourseId)
    {
        if (examCourseId == null)
        {
            return;
        }
        XdExamScore cond = new XdExamScore();
        cond.setExamCourseId(examCourseId);
        List<XdExamScore> list = examScoreMapper.selectXdExamScoreList(cond);
        if (list.isEmpty())
        {
            return;
        }

        // 班级 -> 年级 映射（学生表无年级字段，经班级反查）
        Map<Long, Long> classGradeMap = new HashMap<>();
        for (XdClass c : classMapper.selectXdClassList(new XdClass()))
        {
            if (c.getClassId() != null && c.getGradeId() != null)
            {
                classGradeMap.put(c.getClassId(), c.getGradeId());
            }
        }

        Map<Long, List<XdExamScore>> byClass = new LinkedHashMap<>();
        Map<Long, List<XdExamScore>> byGrade = new LinkedHashMap<>();
        for (XdExamScore s : list)
        {
            if (s.getStudentId() == null)
            {
                continue;
            }
            XdStudent stu = studentMapper.selectXdStudentByStudentId(s.getStudentId());
            if (stu == null)
            {
                continue;
            }
            if (stu.getClassId() != null)
            {
                byClass.computeIfAbsent(stu.getClassId(), k -> new ArrayList<>()).add(s);
                Long gradeId = classGradeMap.get(stu.getClassId());
                if (gradeId != null)
                {
                    byGrade.computeIfAbsent(gradeId, k -> new ArrayList<>()).add(s);
                }
            }
        }

        Map<Long, Integer> classRank = new HashMap<>();
        Map<Long, Integer> gradeRank = new HashMap<>();
        assignRank(byClass, classRank);
        assignRank(byGrade, gradeRank);

        for (XdExamScore s : list)
        {
            Integer cr = classRank.get(s.getScoreId());
            Integer gr = gradeRank.get(s.getScoreId());
            if (cr == null && gr == null)
            {
                continue;
            }
            XdExamScore upd = new XdExamScore();
            upd.setScoreId(s.getScoreId());
            upd.setClassRank(cr == null ? 0 : cr);
            upd.setGradeRank(gr == null ? 0 : gr);
            upd.setUpdateTime(DateUtils.getNowDate());
            examScoreMapper.updateXdExamScore(upd);
        }
    }

    /** 组内按总分降序排名，同分同名次 */
    private void assignRank(Map<Long, List<XdExamScore>> grouped, Map<Long, Integer> target)
    {
        for (List<XdExamScore> group : grouped.values())
        {
            group.sort(Comparator.comparing(
                    (XdExamScore s) -> s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore()).reversed());
            int rank = 0;
            BigDecimal prev = null;
            for (int i = 0; i < group.size(); i++)
            {
                XdExamScore s = group.get(i);
                BigDecimal cur = s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore();
                if (prev == null || prev.compareTo(cur) != 0)
                {
                    rank = i + 1;
                    prev = cur;
                }
                target.put(s.getScoreId(), rank);
            }
        }
    }

    /**
     * 主观题有效得分：已确认（存在最终分，含 0 分）直接采用；未确认不计入总分，避免 AI 建议分造成虚高
     */
    private BigDecimal effectScore(XdSubjectiveScore s)
    {
        if (s.getFinalScore() != null)
        {
            // 0 分也是有效终分，不能回退到 AI 分
            return s.getFinalScore();
        }
        return BigDecimal.ZERO;
    }

    /** 试卷满分：优先取该考试科目下试卷总分，缺失时用考试科目满分 */
    public BigDecimal resolveFullScore(Long examCourseId)
    {
        XdPaper pCond = new XdPaper();
        pCond.setExamCourseId(examCourseId);
        for (XdPaper p : paperMapper.selectXdPaperList(pCond))
        {
            if (p.getTotalScore() != null && p.getTotalScore().compareTo(BigDecimal.ZERO) > 0)
            {
                return p.getTotalScore();
            }
        }
        XdExamCourse ec = examCourseMapper.selectXdExamCourseByExamCourseId(examCourseId);
        if (ec != null && ec.getFullScore() != null && ec.getFullScore().compareTo(BigDecimal.ZERO) > 0)
        {
            return ec.getFullScore();
        }
        return null;
    }

    /**
     * 等级编码（A~E，对应字典 score_level）。
     * 优先使用【成绩等级分布】中按科目配置的分数段（配置按 100 分制定义，按满分等比换算），
     * 未配置时回退到百分比分档：≥90% A、≥80% B、≥70% C、≥60% D、其余 E。
     */
    private String resolveLevel(BigDecimal total, BigDecimal fullScore, Long examCourseId)
    {
        if (total == null)
        {
            return null;
        }
        // 1. 科目维度配置的等级区间
        XdExamCourse examCourse = examCourseMapper.selectXdExamCourseByExamCourseId(examCourseId);
        if (examCourse != null && examCourse.getCourseId() != null)
        {
            XdScoreLevel cond = new XdScoreLevel();
            cond.setCourseId(examCourse.getCourseId());
            List<XdScoreLevel> levels = scoreLevelMapper.selectXdScoreLevelList(cond);
            if (!levels.isEmpty() && fullScore != null && fullScore.compareTo(BigDecimal.ZERO) > 0)
            {
                // 配置按 100 分制定义，换算到当前满分
                BigDecimal scaled = total.multiply(new BigDecimal("100"))
                        .divide(fullScore, 2, RoundingMode.HALF_UP);
                levels.sort(Comparator.comparing(
                        (XdScoreLevel l) -> l.getMinScore() == null ? BigDecimal.ZERO : l.getMinScore()).reversed());
                for (XdScoreLevel l : levels)
                {
                    if (l.getMinScore() != null && l.getMaxScore() != null
                            && scaled.compareTo(l.getMinScore()) >= 0
                            && scaled.compareTo(l.getMaxScore()) <= 0)
                    {
                        return l.getLevelCode();
                    }
                }
                // 未命中区间：高于最高档取最高档，低于最低档取最低档
                XdScoreLevel top = levels.get(0);
                if (top.getMaxScore() != null && scaled.compareTo(top.getMaxScore()) > 0)
                {
                    return top.getLevelCode();
                }
                XdScoreLevel last = levels.get(levels.size() - 1);
                if (last.getLevelCode() != null)
                {
                    return last.getLevelCode();
                }
            }
        }
        // 2. 默认百分比分档
        if (fullScore == null || fullScore.compareTo(BigDecimal.ZERO) <= 0)
        {
            return null;
        }
        double ratio = total.doubleValue() / fullScore.doubleValue();
        if (ratio >= 0.90)
        {
            return "A";
        }
        if (ratio >= 0.80)
        {
            return "B";
        }
        if (ratio >= 0.70)
        {
            return "C";
        }
        if (ratio >= 0.60)
        {
            return "D";
        }
        return "E";
    }
}

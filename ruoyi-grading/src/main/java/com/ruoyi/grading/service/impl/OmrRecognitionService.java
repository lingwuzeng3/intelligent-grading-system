package com.ruoyi.grading.service.impl;

import java.awt.image.BufferedImage;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.domain.XdOmrTemplate;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.domain.XdQuestion;
import com.ruoyi.grading.domain.XdQuestionOption;
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.mapper.XdAnswerDetailMapper;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.mapper.XdExamCourseMapper;
import com.ruoyi.grading.mapper.XdOmrTemplateMapper;
import com.ruoyi.grading.mapper.XdPaperMapper;
import com.ruoyi.grading.mapper.XdQuestionMapper;
import com.ruoyi.grading.mapper.XdQuestionOptionMapper;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;
import com.ruoyi.grading.service.IGradingSwitchService;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ruoyi.grading.omr.OmrBlockCropper;
import com.ruoyi.grading.omr.OmrGeometricCorrection;
import com.ruoyi.grading.omr.OmrImageUtils;
import com.ruoyi.grading.omr.OmrOptionLocator;
import com.ruoyi.grading.omr.OmrPage;
import com.ruoyi.grading.ocr.OcrClient;
import com.ruoyi.grading.ai.AiScoringClient;
import java.io.ByteArrayOutputStream;

/**
 * 客观题 OMR 识别服务
 *
 * 根据答题卡模板对上传的学生答题卡照片进行涂点判读，自动判定客观题答案并写入作答明细。
 * 链路：答题卡 -> 学生参考记录 -> 考试科目 -> 试卷 -> 题目/模板
 *
 * @author swz
 * @date 2026-10-27
 */
@Service
public class OmrRecognitionService
{
    private static final Logger log = LoggerFactory.getLogger(OmrRecognitionService.class);

    /** 客观题类型：1 单选、2 多选 */
    private static final Set<String> OBJECTIVE_TYPES = new HashSet<>(java.util.Arrays.asList("1", "2"));

    /** 填空题类型 */
    private static final String FILL_BLANK_TYPE = "3";

    /** 主观题类型：4 简答、5 作文 */
    private static final Set<String> SUBJECTIVE_TYPES = new HashSet<>(java.util.Arrays.asList("4", "5"));

    /** 缺考标记框判黑阈值：框内暗像素占比超过该值视为已涂黑 */
    private static final double ABSENT_FILLED_RATIO = 0.30;

    /** 置信度下限：分离度为 0 时给出的基础分，保证「判了但边界模糊」不会被当成完全不可信 */
    private static final double CONF_FLOOR = 0.35;

    /**
     * 判定「模板样图本身带涂痕」的阈值：同一题各选项在底版上的暗占比极差超过该值，
     * 说明样图不是空白卡。此时逐格差分会把那一项当成空白，必须降级为相对判据。
     */
    private static final double SAMPLE_FILL_SPREAD = 0.45;

    /** 识别结果置信度低于该值视为可疑，提示人工复核 */
    private static final BigDecimal LOW_CONFIDENCE = new BigDecimal("0.45");

    /** 模板样图缓存：一次扫描里同一张样图会被定位匹配、摆正、方向判定反复读取，缓存最近 4 张避免重复解码 */
    private static final Map<String, BufferedImage> TEMPLATE_IMAGE_CACHE = new LinkedHashMap<String, BufferedImage>(
            4, 0.75f, true)
    {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest)
        {
            return size() > 4;
        }
    };

    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;
    @Autowired
    private XdStudentExamMapper studentExamMapper;
    @Autowired
    private XdPaperMapper paperMapper;
    @Autowired
    private XdOmrTemplateMapper omrTemplateMapper;
    @Autowired
    private XdExamCourseMapper examCourseMapper;
    @Autowired
    private XdQuestionMapper questionMapper;
    @Autowired
    private XdQuestionOptionMapper optionMapper;
    @Autowired
    private XdAnswerDetailMapper answerDetailMapper;
    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;
    @Autowired
    private OcrClient ocrClient;
    @Autowired
    private AiScoringClient aiScoringClient;
    @Autowired
    private IGradingSwitchService gradingSwitchService;
    @Autowired
    private XdScoreCalcService scoreCalcService;

    /**
     * 识别某张答题卡的客观题
     *
     * @param sheetId 答题卡ID
     * @return 识别结果（含各题答案、对错、得分、置信度、客观题总分）
     */
    @Transactional
    public Map<String, Object> recognize(Long sheetId)
    {
        return recognize(sheetId, null);
    }

    /**
     * 识别某张答题卡的客观题；答题卡未关联参考记录时，先按考号/条码自动匹配学生
     *
     * @param sheetId      答题卡ID
     * @param examCourseId 自动匹配用的考试科目ID（答题卡已关联参考记录时可不传）
     * @return 识别结果（含各题答案、对错、得分、置信度、客观题总分）
     */
    @Transactional
    public Map<String, Object> recognize(Long sheetId, Long examCourseId)
    {
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            throw new RuntimeException("答题卡不存在");
        }
        if (blank(sheet.getImageUrl()))
        {
            throw new RuntimeException("该答题卡尚未上传照片，无法识别");
        }

        // 未关联参考记录：先按考号/条码匹配学生，匹配成功再继续判分
        if (sheet.getStuExamId() == null)
        {
            Map<String, Object> matched = matchStudent(sheetId, examCourseId);
            if (!Boolean.TRUE.equals(matched.get("matched")))
            {
                throw new RuntimeException(String.valueOf(matched.get("message")));
            }
            sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        }

        // 1. 答题卡 -> 参考记录 -> 考试科目
        XdStudentExam studentExam = studentExamMapper.selectXdStudentExamByStuExamId(sheet.getStuExamId());
        if (studentExam == null || studentExam.getExamCourseId() == null)
        {
            throw new RuntimeException("参考记录不存在或未关联考试科目");
        }

        // 2. 考试科目 -> 试卷（优先取已配置答题卡模板的试卷，避免一科多卷时取错）
        XdPaper paper = resolvePaper(studentExam.getExamCourseId());
        if (paper == null)
        {
            throw new RuntimeException("该考试科目下没有可用试卷（examCourseId=" + studentExam.getExamCourseId()
                    + "）。请确认该考试科目是否已被删除，或在【试卷】中为该科目建卷后再识别");
        }

        // 3. 试卷 -> 模板：优先本卷专属模板，没有则回退到该考试科目的通用模板（换试卷免重标）
        List<XdOmrTemplate> templates = loadTemplates(paper.getPaperId(), studentExam.getExamCourseId());
        if (templates == null || templates.isEmpty())
        {
            throw new RuntimeException("该试卷尚未配置答题卡模板，请先在【答题卡模板】中完成标定（可绑定考试科目，换试卷时直接复用）");
        }
        templates.sort(java.util.Comparator.comparing(XdOmrTemplate::getTemplateId));
        // 3.1 摊平成页：旧版一页一模板、新版一个模板可含多张样图（正反面）
        List<OmrPage> pages = OmrPage.split(templates);

        // 4. 试卷题目
        XdQuestion qCond = new XdQuestion();
        qCond.setPaperId(paper.getPaperId());
        List<XdQuestion> questions = questionMapper.selectXdQuestionList(qCond);

        // 4.1 批量加载所有题目的选项（按 questionId 分组），避免逐题查询的 N+1 开销
        List<Long> questionIds = new ArrayList<>();
        for (XdQuestion q : questions)
        {
            if (q.getQuestionId() != null)
            {
                questionIds.add(q.getQuestionId());
            }
        }
        Map<Long, List<XdQuestionOption>> optionsByQuestion = new HashMap<>();
        if (!questionIds.isEmpty())
        {
            List<XdQuestionOption> allOptions = optionMapper.selectOptionsByQuestionIds(questionIds);
            for (XdQuestionOption op : allOptions)
            {
                optionsByQuestion.computeIfAbsent(op.getQuestionId(), k -> new ArrayList<>()).add(op);
            }
            for (List<XdQuestionOption> list : optionsByQuestion.values())
            {
                list.sort(Comparator.comparing(o -> o.getOrderNum() == null ? 0 : o.getOrderNum()));
            }
        }

        // 4.2 题号 → 题目。同一题号可能存在多条记录（多次组卷/导入残留，其中几条是没有选项的空壳），
        // 原来无脑 put 后写入的那条，等于随机取一条：取到空壳就整题判空、标准答案也会串。
        // 这里统一按「选项最全 → 配了标准答案 → 后导入」挑一条，并汇总重复情况提示清理。
        Map<String, XdQuestion> questionByNo = new HashMap<>();
        Map<String, Integer> dupByNo = new java.util.LinkedHashMap<>();
        Map<String, List<Long>> idsByNo = new HashMap<>();
        for (XdQuestion q : questions)
        {
            if (q.getQuestionNo() == null)
            {
                continue;
            }
            String no = q.getQuestionNo().trim();
            idsByNo.computeIfAbsent(no, k -> new ArrayList<>()).add(q.getQuestionId());
            XdQuestion prev = questionByNo.get(no);
            if (prev == null)
            {
                questionByNo.put(no, q);
                dupByNo.put(no, 1);
                continue;
            }
            dupByNo.put(no, dupByNo.get(no) + 1);
            if (betterQuestion(q, prev, optionsByQuestion))
            {
                questionByNo.put(no, q);
            }
        }
        List<String> dupWarnings = new ArrayList<>();
        StringBuilder dupNos = new StringBuilder();
        int dupTotal = 0;
        for (Map.Entry<String, Integer> e : dupByNo.entrySet())
        {
            if (e.getValue() > 1)
            {
                dupTotal++;
                if (dupNos.length() > 0)
                {
                    dupNos.append('/');
                }
                dupNos.append(e.getKey());
            }
        }
        if (dupTotal > 0)
        {
            dupWarnings.add("试卷中有 " + dupTotal + " 个题号存在重复记录（" + dupNos
                    + "），已按「选项最全」的一条识别；建议在【试卷管理】中清理重复题目，否则可能出现整题判空");
        }

        // 4.3 同题号重复时，历史明细可能挂在另一条没被选中的记录上。
        // 不清掉的话，同一题号会出现「一行空白 + 一行有答案」两行结果。
        List<Long> staleQuestionIds = new ArrayList<>();
        for (Map.Entry<String, Integer> e : dupByNo.entrySet())
        {
            if (e.getValue() <= 1)
            {
                continue;
            }
            Long keepId = questionByNo.get(e.getKey()).getQuestionId();
            for (Long id : idsByNo.get(e.getKey()))
            {
                if (id != null && !id.equals(keepId))
                {
                    staleQuestionIds.add(id);
                }
            }
        }

        // 5. 照片列表（多张以逗号分隔，支持正反面多页）
        List<String> imageUrls = parseImageUrls(sheet.getImageUrl());
        if (imageUrls.isEmpty())
        {
            throw new RuntimeException("答题卡图片读取失败");
        }

        // 已有明细，用于 upsert
        XdAnswerDetail dCond = new XdAnswerDetail();
        dCond.setSheetId(sheetId);
        Map<Long, XdAnswerDetail> existing = new HashMap<>();
        for (XdAnswerDetail d : answerDetailMapper.selectXdAnswerDetailList(dCond))
        {
            if (d.getQuestionId() != null)
            {
                existing.put(d.getQuestionId(), d);
            }
        }

        // 5.1 缺考标记：答题卡上标定的「缺考」方框被涂黑 → 该考生缺考，不再判分
        // 同一页的读取与几何矫正结果缓存下来，供下面的判分循环复用，避免整页重复摆正
        Map<Integer, Rectified> rectifiedPages = new java.util.HashMap<>();
        boolean absent = false;
        for (int page = 0; page < imageUrls.size() && page < pages.size(); page++)
        {
            OmrPage pageSpec = pages.get(page);
            if (parseArea(pageSpec.getTemplate().getAbsentArea(), pageSpec.getPageNo()) == null)
            {
                continue;
            }
            BufferedImage pageImage = loadImage(imageUrls.get(page));
            if (pageImage == null)
            {
                continue;
            }
            Rectified rectified = rectifyFull(pageImage, pageSpec);
            rectifiedPages.put(page, rectified);
            if (isAbsentMarked(rectified.image, pageSpec))
            {
                absent = true;
                break;
            }
        }
        if (absent)
        {
            sheet.setScanStatus("1");
            sheet.setScanTime(DateUtils.getNowDate());
            sheet.setAbnormalType("1");
            sheet.setAbnormalRemark("答题卡「缺考」标记已涂黑，自动判定为缺考");
            answerSheetMapper.updateXdAnswerSheet(sheet);
            updateExamStatus(sheet.getStuExamId(), "2");
            List<String> absentWarnings = new ArrayList<>();
            absentWarnings.add("检测到缺考标记，参考状态已更新为「缺考」，本卷不计分");
            Map<String, Object> result = new HashMap<>();
            result.put("sheetId", sheetId);
            result.put("paperId", paper.getPaperId());
            result.put("templateId", templates.get(0).getTemplateId());
            result.put("absent", true);
            result.put("recognizedCount", 0);
            result.put("correctCount", 0);
            result.put("objectiveScore", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));
            result.put("warnings", absentWarnings);
            result.put("details", new ArrayList<>());
            return result;
        }

        // 6. 逐页识别：第 i 张照片对应模板摊平后的第 i 页（正反面可在同一模板内）
        List<Map<String, Object>> details = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        warnings.addAll(dupWarnings);
        // 页数不匹配先提示：少传一页时后面只会表现为「某页题全空」，教师很难联想到是漏扫
        if (imageUrls.size() < pages.size())
        {
            warnings.add("本卷只上传了 " + imageUrls.size() + " 张照片，模板共 " + pages.size()
                    + " 页，第 " + (imageUrls.size() + 1) + " 页起的题目未识别，请补传该页照片");
        }
        BigDecimal[] scoreSum = new BigDecimal[] { BigDecimal.ZERO };
        int[] counters = new int[2]; // [0]=recognized, [1]=correct
        int failedPages = 0;
        for (int page = 0; page < imageUrls.size(); page++)
        {
            if (page >= pages.size())
            {
                warnings.add("第 " + (page + 1) + " 页照片没有对应的答题卡模板，已跳过（请为该页补充样图）");
                continue;
            }
            // 缺考检测阶段已摆正过的页直接复用，未涉及的页再读取并摆正一次
            Rectified rectified = rectifiedPages.get(page);
            if (rectified == null)
            {
                OmrBlockCropper.LoadResult loaded = OmrBlockCropper.loadImageDetail(imageUrls.get(page));
                if (loaded.image == null)
                {
                    failedPages++;
                    warnings.add("第 " + (page + 1) + " 页照片读取失败（" + loaded.reason + "），该页已跳过，请修复后重新识别");
                    continue;
                }
                rectified = rectifyFull(loaded.image, pages.get(page));
                rectifiedPages.put(page, rectified);
            }
            recognizePage(rectified.image, rectified.sample, pages.get(page), questionByNo, optionsByQuestion,
                    existing, sheetId, details, scoreSum, counters, warnings);
        }

        // 6.1 有页读不到：结果不完整，最前面再压一条总结，避免教师只看表格以为整卷识别成功
        if (failedPages > 0)
        {
            warnings.add(0, "本次识别不完整：" + failedPages + " 页照片未能读取，这些页面的题目结果不可信，请修复后重新识别");
        }

        // 6.2 未识别到任何题目：题块题号与试卷不匹配或模板缺失，直接报识别失败，避免写入全 0 分
        if (details.isEmpty())
        {
            String message = warnings.isEmpty() ? "未识别到任何题目，请检查答题卡模板的题块配置是否与试卷题号一致"
                    : String.join("；", warnings);
            throw new RuntimeException(message);
        }

        // 6.3 清理挂在重复题号「未选中记录」上的历史明细，避免同题号出现两行结果
        if (!details.isEmpty() && !staleQuestionIds.isEmpty())
        {
            List<Long> staleDetailIds = new ArrayList<>();
            for (Long qid : staleQuestionIds)
            {
                XdAnswerDetail old = existing.get(qid);
                if (old != null && old.getDetailId() != null)
                {
                    staleDetailIds.add(old.getDetailId());
                }
            }
            if (!staleDetailIds.isEmpty())
            {
                answerDetailMapper.deleteXdAnswerDetailByDetailIds(staleDetailIds.toArray(new Long[0]));
            }
        }

        // 7. 更新答题卡扫描状态为已扫描，并清除历史识别失败标记
        sheet.setScanStatus("1");
        sheet.setScanTime(DateUtils.getNowDate());
        sheet.setAbnormalType("0");
        sheet.setAbnormalRemark("");

        // 7.1 空白卷自动判定：识别到题块但所有题目均无作答
        if (!details.isEmpty() && allAnswersEmpty(details))
        {
            sheet.setAbnormalType("2");
            sheet.setAbnormalRemark("未检测到作答痕迹，自动判定为空白卷");
            warnings.add("本卷未检测到任何作答痕迹，已标记为空白卷");
        }
        answerSheetMapper.updateXdAnswerSheet(sheet);

        // 7.2 正常识别完成（未涂缺考框）→ 参考状态置为已考
        updateExamStatus(sheet.getStuExamId(), "1");

        // 8. 汇总学生该科成绩（客观 + 主观），刷新排名
        scoreCalcService.recalcBySheet(sheetId);

        Map<String, Object> result = new HashMap<>();
        result.put("sheetId", sheetId);
        result.put("paperId", paper.getPaperId());
        result.put("templateId", templates.get(0).getTemplateId());
        boolean smartEnabled = gradingSwitchService.isSmartEnabled();
        if (!smartEnabled)
        {
            warnings.add("【人工阅卷模式】OCR 与 AI 预评已关闭：填空题与主观题需教师人工评阅，请通过评卷任务打分");
        }
        result.put("smartEnabled", smartEnabled);
        result.put("recognizedCount", counters[0]);
        result.put("correctCount", counters[1]);
        result.put("objectiveScore", scoreSum[0].setScale(1, RoundingMode.HALF_UP));
        result.put("warnings", warnings);
        result.put("details", details);
        return result;
    }

    /**
     * 标记答题卡为「识别中」，用于异步识别的进度展示与防重复提交
     */
    public void markRecognizing(Long sheetId)
    {
        XdAnswerSheet upd = new XdAnswerSheet();
        upd.setSheetId(sheetId);
        upd.setScanStatus("3");
        upd.setUpdateTime(DateUtils.getNowDate());
        answerSheetMapper.updateXdAnswerSheet(upd);
    }

    /**
     * 识别失败兜底：落库失败状态与原因，异常卷队列可查看并重新识别
     *
     * @param sheetId 答题卡ID
     * @param message 失败原因（空则使用默认文案）
     */
    public void markRecognizeFailed(Long sheetId, String message)
    {
        XdAnswerSheet upd = new XdAnswerSheet();
        upd.setSheetId(sheetId);
        upd.setScanStatus("2");
        String remark = message == null || message.trim().isEmpty() ? "识别失败，请人工核对答题卡" : message.trim();
        if (remark.length() > 500)
        {
            remark = remark.substring(0, 500);
        }
        upd.setAbnormalRemark(remark);
        upd.setUpdateTime(DateUtils.getNowDate());
        answerSheetMapper.updateXdAnswerSheet(upd);
    }

    /**
     * 识别结果汇总（只读）：供 PC / 移动端轮询结束后展示
     */
    public Map<String, Object> recognitionResult(Long sheetId)
    {
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        XdAnswerDetail cond = new XdAnswerDetail();
        cond.setSheetId(sheetId);
        List<XdAnswerDetail> details = answerDetailMapper.selectXdAnswerDetailList(cond);

        // 识别失败时库里还留着上一次的明细：照原样返回，界面会把旧结果当成「这次识别出来的」
        // （现场表现：两页照片都没读到，弹窗却显示「识别 55 题、答对 29」，教师无从判断真假）
        if (sheet != null && "2".equals(sheet.getScanStatus()))
        {
            Map<String, Object> failResult = new LinkedHashMap<>();
            failResult.put("sheetId", sheetId);
            failResult.put("scanStatus", sheet.getScanStatus());
            failResult.put("abnormalType", sheet.getAbnormalType());
            failResult.put("abnormalRemark", sheet.getAbnormalRemark());
            failResult.put("absent", false);
            failResult.put("failed", true);
            failResult.put("recognizedCount", 0);
            failResult.put("correctCount", 0);
            failResult.put("objectiveScore", BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));
            List<String> failWarnings = new ArrayList<>();
            if (sheet.getAbnormalRemark() != null && !sheet.getAbnormalRemark().trim().isEmpty())
            {
                failWarnings.add(sheet.getAbnormalRemark());
            }
            failWarnings.add("本次识别失败，历史识别结果不再展示，请按上面的原因修正后重新识别");
            failResult.put("warnings", failWarnings);
            failResult.put("details", new ArrayList<>());
            return failResult;
        }

        BigDecimal scoreSum = BigDecimal.ZERO;
        int correctCount = 0;
        // 批量加载所有题目与选项，避免循环内 N+1 查询
        Set<Long> questionIds = new HashSet<>();
        for (XdAnswerDetail d : details)
        {
            if (d.getQuestionId() != null)
            {
                questionIds.add(d.getQuestionId());
            }
        }
        Map<Long, XdQuestion> questionMap = new HashMap<>();
        Map<Long, List<XdQuestionOption>> optionMap = new HashMap<>();
        if (!questionIds.isEmpty())
        {
            for (XdQuestion q : questionMapper.selectXdQuestionByQuestionIds(new ArrayList<>(questionIds)))
            {
                questionMap.put(q.getQuestionId(), q);
            }
            for (XdQuestionOption opt : optionMapper.selectOptionsByQuestionIds(new ArrayList<>(questionIds)))
            {
                optionMap.computeIfAbsent(opt.getQuestionId(), k -> new ArrayList<>()).add(opt);
            }
        }
        List<Map<String, Object>> items = new ArrayList<>();
        for (XdAnswerDetail d : details)
        {
            if (d.getScore() != null)
            {
                scoreSum = scoreSum.add(d.getScore());
            }
            if ("1".equals(d.getIsCorrect()))
            {
                correctCount++;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("detailId", d.getDetailId());
            item.put("questionId", d.getQuestionId());
            item.put("questionNo", d.getQuestionNo());
            item.put("answer", d.getAnswer());
            item.put("standardAnswer", correctAnswerOf(d.getQuestionId(), questionMap, optionMap));
            item.put("isCorrect", d.getIsCorrect());
            item.put("score", d.getScore());
            item.put("confidence", d.getConfidence());
            items.add(item);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sheetId", sheetId);
        result.put("scanStatus", sheet == null ? null : sheet.getScanStatus());
        result.put("abnormalType", sheet == null ? null : sheet.getAbnormalType());
        result.put("abnormalRemark", sheet == null ? null : sheet.getAbnormalRemark());
        result.put("absent", sheet != null && "1".equals(sheet.getAbnormalType()));
        result.put("failed", false);
        result.put("recognizedCount", details.size());
        result.put("correctCount", correctCount);
        result.put("objectiveScore", scoreSum.setScale(1, RoundingMode.HALF_UP));
        List<String> warnings = new ArrayList<>();
        if (sheet != null && sheet.getAbnormalRemark() != null && !sheet.getAbnormalRemark().isEmpty())
        {
            warnings.add(sheet.getAbnormalRemark());
        }
        // 低置信度题目提示（供异步识别轮询结束后展示，建议教师人工复核）
        List<String> lowConf = new ArrayList<>();
        for (XdAnswerDetail d : details)
        {
            if (d.getConfidence() != null && d.getConfidence().compareTo(LOW_CONFIDENCE) < 0
                    && d.getQuestionNo() != null && !d.getQuestionNo().trim().isEmpty())
            {
                lowConf.add(d.getQuestionNo().trim());
            }
        }
        if (!lowConf.isEmpty())
        {
            String nos = String.join("、", lowConf.size() > 10 ? lowConf.subList(0, 10) : lowConf);
            warnings.add("第 " + nos + (lowConf.size() > 10 ? " 等 " + lowConf.size() + " 题" : " 题")
                    + "识别置信度较低，建议人工复核");
        }
        result.put("warnings", warnings);
        result.put("details", items);
        return result;
    }

    /**
     * 标准答案：客观题拼接正确选项，填空题/主观题取题目参考答案
     */
    private String correctAnswerOf(Long questionId, Map<Long, XdQuestion> questionMap, Map<Long, List<XdQuestionOption>> optionMap)
    {
        if (questionId == null)
        {
            return "";
        }
        XdQuestion question = questionMap.get(questionId);
        if (question == null)
        {
            return "";
        }
        if (!OBJECTIVE_TYPES.contains(question.getQuestionType()))
        {
            return question.getAnswer() == null ? "" : question.getAnswer();
        }
        List<XdQuestionOption> options = optionMap.get(questionId);
        if (options == null)
        {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (XdQuestionOption option : options)
        {
            if ("1".equals(option.getIsCorrect()))
            {
                sb.append(option.getOptionKey());
            }
        }
        return sb.toString();
    }

    /**
     * 按答题卡上的考号/条码自动匹配参考记录，并回写答题卡的学生与参考记录
     *
     * @param sheetId      答题卡ID
     * @param examCourseId 考试科目ID（为空时取答题卡已关联参考记录的科目）
     * @return matched=是否匹配成功，含识别文本、候选取号与命中的参考记录
     */
    @Transactional
    public Map<String, Object> matchStudent(Long sheetId, Long examCourseId)
    {
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            throw new RuntimeException("答题卡不存在");
        }
        if (blank(sheet.getImageUrl()))
        {
            throw new RuntimeException("该答题卡尚未上传照片，无法匹配学生");
        }

        // 考试科目：优先入参，其次取已关联参考记录的科目
        Long courseId = examCourseId;
        if (courseId == null && sheet.getStuExamId() != null)
        {
            XdStudentExam se = studentExamMapper.selectXdStudentExamByStuExamId(sheet.getStuExamId());
            courseId = se == null ? null : se.getExamCourseId();
        }

        Map<String, Object> result = identifyStudent(sheet.getImageUrl(), courseId);
        result.put("sheetId", sheetId);
        if (Boolean.TRUE.equals(result.get("matched")))
        {
            sheet.setStuExamId((Long) result.get("stuExamId"));
            sheet.setStudentId((Long) result.get("studentId"));
            answerSheetMapper.updateXdAnswerSheet(sheet);
            // 扫描匹配到学生即视为已参加考试
            updateExamStatus((Long) result.get("stuExamId"), "1");
        }
        return result;
    }

    /**
     * 扫描上传：先按照片识别考号并匹配学生，匹配成功后直接建答题卡
     * （避免先建一张未关联学生的空卡，兼容 stu_exam_id 非空约束）
     *
     * @param imageUrl     已上传的照片地址（多页以逗号分隔）
     * @param examCourseId 考试科目ID
     * @return matched/created/sheetId 及识别明细
     */
    @Transactional
    public Map<String, Object> createSheetByScan(String imageUrl, Long examCourseId)
    {
        if (blank(imageUrl))
        {
            throw new RuntimeException("请先上传答题卡照片");
        }
        Map<String, Object> result = identifyStudent(imageUrl.trim(), examCourseId);
        if (!Boolean.TRUE.equals(result.get("matched")))
        {
            result.put("created", false);
            return result;
        }

        String username = SecurityUtils.getUsername();
        XdAnswerSheet sheet = new XdAnswerSheet();
        sheet.setStuExamId((Long) result.get("stuExamId"));
        sheet.setStudentId((Long) result.get("studentId"));
        sheet.setImageUrl(imageUrl.trim());
        sheet.setImageCount(parseImageUrls(imageUrl).size());
        sheet.setScanStatus("1");
        sheet.setScanTime(DateUtils.getNowDate());
        sheet.setScanUser(username);
        sheet.setCreateBy(username);
        sheet.setCreateTime(DateUtils.getNowDate());
        answerSheetMapper.insertXdAnswerSheet(sheet);
        // 扫描建卡即视为已参加考试（后续识别若检出缺考标记会改为缺考）
        updateExamStatus(sheet.getStuExamId(), "1");

        result.put("created", true);
        result.put("sheetId", sheet.getSheetId());
        return result;
    }

    /**
     * 为考试科目挑选识别用的试卷：优先已配置答题卡模板的试卷；
     * 多份可用时取第一份并记录告警（一科多卷会导致模板错配）。
     */
    private XdPaper resolvePaper(Long examCourseId)
    {
        XdPaper cond = new XdPaper();
        cond.setExamCourseId(examCourseId);
        List<XdPaper> papers = paperMapper.selectXdPaperList(cond);
        if (papers.isEmpty())
        {
            return null;
        }
        List<XdPaper> withTemplate = new ArrayList<>();
        for (XdPaper p : papers)
        {
            if (!loadTemplates(p.getPaperId(), p.getExamCourseId()).isEmpty())
            {
                withTemplate.add(p);
            }
        }
        if (withTemplate.isEmpty())
        {
            log.warn("考试科目 {} 下有 {} 份试卷，均未配置答题卡模板，取第一份 paperId={}",
                    examCourseId, papers.size(), papers.get(0).getPaperId());
            return papers.get(0);
        }
        if (withTemplate.size() > 1)
        {
            log.warn("考试科目 {} 下有 {} 份试卷已配置答题卡模板，取第一份 paperId={}，请确认一科只保留一份试卷",
                    examCourseId, withTemplate.size(), withTemplate.get(0).getPaperId());
        }
        return withTemplate.get(0);
    }

    /**
     * 取识别用模板：先找本卷专属模板；没有则回退到绑定「考试科目」的通用模板。
     * 学校答题卡版式固定，模板只需按科目标定一次，之后换试卷可直接复用。
     *
     * @param paperId      试卷ID
     * @param examCourseId 考试科目ID（可为空）
     */
    private List<XdOmrTemplate> loadTemplates(Long paperId, Long examCourseId)
    {
        XdOmrTemplate cond = new XdOmrTemplate();
        cond.setPaperId(paperId);
        List<XdOmrTemplate> list = omrTemplateMapper.selectXdOmrTemplateList(cond);
        if (list != null && !list.isEmpty())
        {
            return list;
        }
        if (examCourseId != null)
        {
            XdOmrTemplate courseCond = new XdOmrTemplate();
            courseCond.setExamCourseId(examCourseId);
            List<XdOmrTemplate> courseList = omrTemplateMapper.selectXdOmrTemplateList(courseCond);
            if (courseList != null && !courseList.isEmpty())
            {
                log.info("试卷 {} 未配置专属模板，复用考试科目 {} 的通用模板 {} 套", paperId, examCourseId, courseList.size());
                return courseList;
            }
            // 模板按“科目”（科目管理）绑定时，用考试科目对应的科目再找一次
            try
            {
                XdExamCourse examCourse = examCourseMapper.selectXdExamCourseByExamCourseId(examCourseId);
                if (examCourse != null && examCourse.getCourseId() != null)
                {
                    XdOmrTemplate subjectCond = new XdOmrTemplate();
                    subjectCond.setCourseId(examCourse.getCourseId());
                    List<XdOmrTemplate> subjectList = omrTemplateMapper.selectXdOmrTemplateList(subjectCond);
                    if (subjectList != null && !subjectList.isEmpty())
                    {
                        log.info("试卷 {} 未配置专属模板，复用科目 {} 的通用模板 {} 套", paperId, examCourse.getCourseId(), subjectList.size());
                        return subjectList;
                    }
                }
            }
            catch (Exception e)
            {
                log.warn("按科目查找通用模板失败：{}", e.getMessage());
            }
        }
        return list == null ? new ArrayList<>() : list;
    }

    /**
     * 按照片识别考号/条码，并在该科目的参考记录中匹配学生
     */
    private Map<String, Object> identifyStudent(String imageUrl, Long examCourseId)
    {
        if (examCourseId == null)
        {
            throw new RuntimeException("请先选择考试科目，再按考号自动匹配学生");
        }

        // 科目 -> 试卷 -> 答题卡模板（取第一页模板，考号/条码通常在第一页）
        XdPaper paper = resolvePaper(examCourseId);
        if (paper == null)
        {
            throw new RuntimeException("该考试科目下没有可用试卷（examCourseId=" + examCourseId + "），无法定位答题卡模板");
        }
        List<XdOmrTemplate> templates = loadTemplates(paper.getPaperId(), examCourseId);
        if (templates == null || templates.isEmpty())
        {
            throw new RuntimeException("该试卷尚未配置答题卡模板，请先在【答题卡模板】中完成标定（可绑定考试科目，换试卷时直接复用）");
        }
        templates.sort(Comparator.comparing(XdOmrTemplate::getTemplateId));
        // 考号/条码通常在第一页：按摊平后的第 1 页取定位点与样图
        OmrPage firstPage = OmrPage.pick(OmrPage.split(templates), 0);

        List<String> imageUrls = parseImageUrls(imageUrl);
        BufferedImage image = imageUrls.isEmpty() ? null : loadImage(imageUrls.get(0));
        if (image == null)
        {
            throw new RuntimeException("答题卡照片读取失败，请确认照片已上传到服务器");
        }

        // 1) 优先解码条码/二维码（离线，不依赖 OCR 密钥）：
        //    先在摆正后的整页上按标定的条码区裁图解码（二维码更大、无旋转），识别不到再退回整张照片
        long t0 = System.currentTimeMillis();
        XdOmrTemplate firstTemplate = firstPage.getTemplate();
        int pageNo = firstPage.getPageNo();
        boolean ocrReady = gradingSwitchService.isSmartEnabled() && ocrClient.isAvailable();
        // 条码区解码与考号 OCR 共用同一张摆正图：原来各自 rectify 一次，整页检测+重采样要重复两遍
        Rectified work = null;
        boolean hasBarcodeArea = parseArea(firstTemplate.getBarcodeArea(), pageNo) != null;
        if (hasBarcodeArea
                || ocrReady && parseArea(firstTemplate.getStudentNoArea(), pageNo) != null)
        {
            work = rectifyFull(image, firstPage);
        }
        long tRectify = System.currentTimeMillis() - t0;
        String barcode = decodeBarcodeArea(work, firstPage);
        if (barcode == null && !hasBarcodeArea)
        {
            // 未标定条码区时才退回整张照片；标定过就不能整页扫，
            // 否则会把页眉的试卷/模板二维码（如 ry->00011256-1）当成考号
            barcode = decodeBarcode(image);
        }
        long tBarcode = System.currentTimeMillis() - t0;
        // 2) OCR 识别考号区/条码区的印刷文字（未配置密钥时为空）
        String ocrText = recognizeIdentityText(work == null ? null : work.image, firstPage);
        String text = ((barcode == null ? "" : barcode) + " " + ocrText).trim();
        List<String> candidates = new ArrayList<>();
        for (String no : extractNumbers(text))
        {
            if (!candidates.contains(no))
            {
                candidates.add(no);
            }
        }
        log.info("扫描匹配：examCourseId={}，条码={}，OCR文本={}，候选考号={}，耗时 摆正{}ms/条码{}ms/OCR{}ms",
                examCourseId, barcode, ocrText, candidates, tRectify,
                tBarcode - tRectify, System.currentTimeMillis() - t0 - tBarcode);

        Map<String, Object> result = new HashMap<>();
        result.put("examCourseId", examCourseId);
        result.put("recognizedText", text);
        result.put("candidates", candidates);

        XdStudentExam listCond = new XdStudentExam();
        listCond.setExamCourseId(examCourseId);
        List<XdStudentExam> records = studentExamMapper.selectXdStudentExamList(listCond);

        XdStudentExam hit = null;
        String hitField = null;
        boolean ambiguous = false;

        // 先按学号匹配，再按座位号匹配；考号前导零归一化后比对
        for (String no : candidates)
        {
            List<XdStudentExam> byNo = new ArrayList<>();
            for (XdStudentExam r : records)
            {
                if (no.equals(normalizeNo(r.getStudentNo())))
                {
                    byNo.add(r);
                }
            }
            if (byNo.size() == 1)
            {
                hit = byNo.get(0);
                hitField = "学号";
                break;
            }
            if (byNo.size() > 1)
            {
                ambiguous = true;
                break;
            }
        }
        if (hit == null && !ambiguous)
        {
            for (String no : candidates)
            {
                List<XdStudentExam> bySeat = new ArrayList<>();
                for (XdStudentExam r : records)
                {
                    if (no.equals(normalizeNo(r.getSeatNo())))
                    {
                        bySeat.add(r);
                    }
                }
                if (bySeat.size() == 1)
                {
                    hit = bySeat.get(0);
                    hitField = "座位号";
                    break;
                }
                if (bySeat.size() > 1)
                {
                    ambiguous = true;
                    break;
                }
            }
        }

        if (hit == null)
        {
            result.put("matched", false);
            if (ambiguous)
            {
                result.put("message", "考号匹配到多名学生，请人工确认");
            }
            else if (candidates.isEmpty())
            {
                result.put("message", gradingSwitchService.isSmartEnabled()
                        ? "未识别到考号：请确认模板已标注考号区/条码区，照片清晰，且已配置 OCR 密钥"
                        : "未识别到考号（人工阅卷模式已关闭 OCR）：请在答题卡列表中手动绑定学生");
            }
            else
            {
                result.put("message", "未找到考号为 " + String.join("/", candidates) + " 的参考记录");
            }
            return result;
        }

        String no = hit.getStudentNo() == null ? hit.getSeatNo() : hit.getStudentNo();
        result.put("matched", true);
        result.put("matchField", hitField);
        result.put("stuExamId", hit.getStuExamId());
        result.put("studentId", hit.getStudentId());
        result.put("studentNo", hit.getStudentNo());
        result.put("seatNo", hit.getSeatNo());
        result.put("message", "已匹配到学生（" + hitField + " " + no + "）");
        return result;
    }

    /** 识别考号区/条码区的印刷体文字（未配置 OCR 或已关闭智能阅卷时返回空串） */
    private String recognizeIdentityText(BufferedImage work, OmrPage pageSpec)
    {
        if (work == null || !gradingSwitchService.isSmartEnabled() || !ocrClient.isAvailable())
        {
            return "";
        }
        XdOmrTemplate template = pageSpec.getTemplate();
        int targetW = work.getWidth();
        int targetH = work.getHeight();

        StringBuilder sb = new StringBuilder();
        for (String areaJson : new String[] { template.getStudentNoArea(), template.getBarcodeArea() })
        {
            Block area = parseArea(areaJson, pageSpec.getPageNo());
            if (area == null)
            {
                continue;
            }
            int bx = (int) Math.round(area.x / 100 * targetW);
            int by = (int) Math.round(area.y / 100 * targetH);
            int bw = (int) Math.round(area.w / 100 * targetW);
            int bh = (int) Math.round(area.h / 100 * targetH);
            BufferedImage crop = OmrBlockCropper.cropRegion(work, null, bx, by, bw, bh);
            if (crop == null)
            {
                continue;
            }
            String text = ocrClient.recognizeGeneral(toJpegBytes(crop));
            if (text != null && !text.trim().isEmpty())
            {
                sb.append(text.trim()).append(' ');
            }
        }
        return sb.toString().trim();
    }

    /**
     * 按标定的条码区解码：先把照片摆正到模板空间，再裁出条码区、放大并补白边后解码。
     *
     * 手机拍的答题卡上二维码常常只有几十像素，直接在整张照片上解码容易失败或误读；
     * 摆正后只裁条码区（二维码大、无旋转），再放大 2 倍并补白边（二维码定位需要空白区），
     * 能明显提高识别率。条码区可能标得比较贴边，裁图时向外扩 1.5% 保证二维码不被切掉。
     */
    private String decodeBarcodeArea(Rectified work, OmrPage pageSpec)
    {
        if (work == null || work.image == null)
        {
            return null;
        }
        XdOmrTemplate template = pageSpec.getTemplate();
        Block area = parseArea(template.getBarcodeArea(), pageSpec.getPageNo());
        if (area == null)
        {
            return null;
        }
        int w = work.image.getWidth();
        int h = work.image.getHeight();
        int pad = Math.max(4, (int) Math.round(Math.min(w, h) * 0.015));
        int bx = (int) Math.round(area.x / 100 * w) - pad;
        int by = (int) Math.round(area.y / 100 * h) - pad;
        int bw = (int) Math.round(area.w / 100 * w) + pad * 2;
        int bh = (int) Math.round(area.h / 100 * h) + pad * 2;
        // 优先在模板空间裁条码区：摆正后的图尺寸固定（约 2000px 宽），
        // 放大 2 倍后二维码够大且不会被 tryDecode 的 1600px 上限缩回去，扫描件最稳
        BufferedImage inTemplate = OmrBlockCropper.cropRegion(work.image, null, bx, by, bw, bh);
        if (inTemplate != null)
        {
            String text = decodeBarcode(scaleWithMargin(inTemplate, 2, 0.0));
            if (text != null)
            {
                return text;
            }
        }
        // 其次回原图按原分辨率裁：手机拍摄时二维码在原图上更大，摆正图里可能只剩几十像素
        BufferedImage crop = null;
        if (work.inverse != null && work.source != null && work.source != work.image)
        {
            crop = OmrBlockCropper.cropRegion(work.source, work.inverse, bx, by, bw, bh);
        }
        if (crop == null)
        {
            crop = OmrBlockCropper.cropRegion(work.image, null, bx, by, bw, bh);
        }
        if (crop == null)
        {
            return null;
        }
        return decodeBarcode(scaleWithMargin(crop, 2, 0.12));
    }

    /** 放大并四周补白边：小尺寸二维码放大后更容易解码，白边充当定位所需的空白区 */
    private static BufferedImage scaleWithMargin(BufferedImage src, int factor, double marginRatio)
    {
        int p = (int) Math.round(Math.min(src.getWidth(), src.getHeight()) * marginRatio);
        int w = src.getWidth() * factor + 2 * p;
        int h = src.getHeight() * factor + 2 * p;
        BufferedImage dst = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = dst.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, p, p, src.getWidth() * factor, src.getHeight() * factor, null);
        g.dispose();
        return dst;
    }

    /**
     * 解码答题卡上的条码/二维码（离线，不需要 OCR 密钥）。
     * 大图先缩放，避免解码耗时；识别不到返回 null。
     */
    private String decodeBarcode(BufferedImage image)
    {
        String text = tryDecode(image);
        if (text == null)
        {
            // 扫描件的二维码常有灰底、复印噪点，ZXing 的全局/局部二值都容易把模块切碎；
            // 先做一次局部均值自适应二值化，再交给解码器，识别率明显提高
            text = tryDecode(adaptiveBinary(image));
        }
        return text;
    }

    private String tryDecode(BufferedImage image)
    {
        try
        {
            BufferedImage target = image;
            if (image.getWidth() > 1600)
            {
                int w = 1600;
                int h = Math.max(1, image.getHeight() * 1600 / image.getWidth());
                BufferedImage scaled = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g = scaled.createGraphics();
                g.drawImage(image, 0, 0, w, h, null);
                g.dispose();
                target = scaled;
            }
            int w = target.getWidth();
            int h = target.getHeight();
            int[] pixels = new int[w * h];
            target.getRGB(0, 0, w, h, pixels, 0, w);
            BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(w, h, pixels)));
            Map<com.google.zxing.DecodeHintType, Object> hints = new java.util.EnumMap<>(com.google.zxing.DecodeHintType.class);
            hints.put(com.google.zxing.DecodeHintType.TRY_HARDER, Boolean.TRUE);
            Result result = new MultiFormatReader().decode(bitmap, hints);
            return result == null ? null : result.getText();
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /** 局部均值自适应二值化：窗口随图片尺寸自适应，能压掉灰底与复印噪点，保留二维码模块边缘 */
    private static BufferedImage adaptiveBinary(BufferedImage src)
    {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] gray = new int[w * h];
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                int rgb = src.getRGB(x, y);
                gray[y * w + x] = (((rgb >> 16) & 0xff) * 299 + ((rgb >> 8) & 0xff) * 587 + (rgb & 0xff) * 114) / 1000;
            }
        }
        long[] sum = new long[(w + 1) * (h + 1)];
        for (int y = 0; y < h; y++)
        {
            long row = 0;
            for (int x = 0; x < w; x++)
            {
                row += gray[y * w + x];
                sum[(y + 1) * (w + 1) + x + 1] = sum[y * (w + 1) + x + 1] + row;
            }
        }
        int radius = Math.max(8, Math.min(80, Math.min(w, h) / 12));
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++)
        {
            for (int x = 0; x < w; x++)
            {
                int x0 = Math.max(0, x - radius);
                int y0 = Math.max(0, y - radius);
                int x1 = Math.min(w - 1, x + radius);
                int y1 = Math.min(h - 1, y + radius);
                long area = (long) (x1 - x0 + 1) * (y1 - y0 + 1);
                long s = sum[(y1 + 1) * (w + 1) + x1 + 1] - sum[y0 * (w + 1) + x1 + 1]
                        - sum[(y1 + 1) * (w + 1) + x0] + sum[y0 * (w + 1) + x0];
                int v = gray[y * w + x] < (int) (s / area) - 8 ? 0 : 255;
                out.setRGB(x, y, (v << 16) | (v << 8) | v);
            }
        }
        return out;
    }

    /** 解析单个区域的百分比坐标 JSON（{x,y,w,h}） */
    private Block parseArea(String json)
    {
        List<Block> list = parseAreas(json);
        return list.isEmpty() ? null : list.get(0);
    }

    /** 解析区域列表：兼容旧版单个对象与新版「按页各存一个」的数组 */
    private List<Block> parseAreas(String json)
    {
        List<Block> list = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
        {
            return list;
        }
        try
        {
            String t = json.trim();
            if (t.startsWith("["))
            {
                list.addAll(mapper().readValue(t, new TypeReference<List<Block>>() {}));
            }
            else
            {
                list.add(mapper().readValue(t, Block.class));
            }
        }
        catch (Exception e)
        {
            log.warn("解析区域坐标失败: {}", e.getMessage());
            return list;
        }
        list.removeIf(b -> b == null || b.w <= 0 || b.h <= 0);
        return list;
    }

    /** 解析区域坐标，取属于当前页的那一个（无 page 的旧标注视为各页通用） */
    private Block parseArea(String json, int pageNo)
    {
        for (Block b : parseAreas(json))
        {
            if (pageNo <= 0 || b.page == null || b.page <= 0 || b.page == pageNo)
            {
                return b;
            }
        }
        return null;
    }

    /** 从 OCR 文本中提取候选考号：连续数字（长度 >= 4），按长度降序去重 */
    private List<String> extractNumbers(String text)
    {
        List<String> list = new ArrayList<>();
        if (text == null || text.trim().isEmpty())
        {
            return list;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\d{4,}").matcher(text);
        while (m.find())
        {
            String no = normalizeNo(m.group());
            if (!no.isEmpty() && !list.contains(no))
            {
                list.add(no);
            }
        }
        list.sort((a, b) -> b.length() - a.length());
        return list;
    }

    /** 考号归一化：仅保留字母数字并去掉前导 0 */
    private String normalizeNo(String no)
    {
        if (no == null)
        {
            return "";
        }
        String s = no.replaceAll("[^0-9A-Za-z]", "");
        s = s.replaceFirst("^0+", "");
        return s.isEmpty() ? "0" : s;
    }

    private boolean blank(String s)
    {
        return s == null || s.trim().isEmpty();
    }

    /** 题型中文名（1单选 2多选 3填空 4简答 5作文） */
    private static String typeText(String type)
    {
        if (type == null)
        {
            return "未知题型";
        }
        switch (type.trim())
        {
            case "1": return "单选题";
            case "2": return "多选题";
            case "3": return "填空题";
            case "4": return "简答题";
            case "5": return "作文题";
            default: return "题型" + type;
        }
    }

    /** 识别明细中所有题目是否都没有作答（用于空白卷判定） */
    private boolean allAnswersEmpty(List<Map<String, Object>> details)
    {
        for (Map<String, Object> d : details)
        {
            Object answer = d.get("answer");
            if (answer != null && !String.valueOf(answer).trim().isEmpty())
            {
                return false;
            }
        }
        return true;
    }

    /**
     * 同题号多条记录时，判断候选是否比现有这条更值得用来判分。
     * 优先级：选项更全 > 配了标准答案 > 后导入（questionId 更大）。
     */
    private boolean betterQuestion(XdQuestion cand, XdQuestion cur,
            Map<Long, List<XdQuestionOption>> optionsByQuestion)
    {
        int cOpt = optionCount(optionsByQuestion, cand);
        int kOpt = optionCount(optionsByQuestion, cur);
        if (cOpt != kOpt)
        {
            return cOpt > kOpt;
        }
        boolean cAns = cand.getAnswer() != null && !cand.getAnswer().trim().isEmpty();
        boolean kAns = cur.getAnswer() != null && !cur.getAnswer().trim().isEmpty();
        if (cAns != kAns)
        {
            return cAns;
        }
        return cand.getQuestionId() != null && cur.getQuestionId() != null
                && cand.getQuestionId() > cur.getQuestionId();
    }

    private int optionCount(Map<Long, List<XdQuestionOption>> optionsByQuestion, XdQuestion q)
    {
        List<XdQuestionOption> list = q.getQuestionId() == null ? null : optionsByQuestion.get(q.getQuestionId());
        return list == null ? 0 : list.size();
    }

    /**
     * 识别单页照片：以模板样图为基准做几何矫正后逐题块判读。
     * 结果追加到 details，累计得分（scoreSum[0]）与计数（counters[0]=recognized, counters[1]=correct）。
     *
     * @param sample 该页空白样图，与学生图处于同一像素坐标系；为 null 时退回旧的相对基线判据
     */
    private void recognizePage(BufferedImage work, BufferedImage sample, OmrPage pageSpec,
            Map<String, XdQuestion> questionByNo, Map<Long, List<XdQuestionOption>> optionsByQuestion,
            Map<Long, XdAnswerDetail> existing, Long sheetId, List<Map<String, Object>> details,
            BigDecimal[] scoreSum, int[] counters, List<String> warnings)
    {
        XdOmrTemplate template = pageSpec.getTemplate();
        List<Block> blocks = parseBlocks(template.getQuestionBlocks(), pageSpec.getPageNo());
        if (blocks.isEmpty())
        {
            warnings.add("模板（templateId=" + template.getTemplateId() + "）第 " + pageSpec.getPageNo()
                    + " 页未配置题块，该页未识别");
            return;
        }

        // 几何矫正：把照片按该页样图摆正（方向/旋转/透视都对上），再按百分比判读
        if (blank(template.getMarkPoints()))
        {
            warnings.add("模板（templateId=" + template.getTemplateId()
                    + "）未标定定位点，已按百分比映射；若识别偏移，请在【答题卡模板】中标定至少 3 个定位点");
        }
        int imgW = work.getWidth();
        int imgH = work.getHeight();
        // 「样图已涂过」的告警每页只报一次，否则 55 道题会刷 55 条同样的提示
        boolean sampleFillWarned = false;

        for (Block block : blocks)
        {
            XdQuestion question = questionByNo.get(String.valueOf(block.no));
            if (question == null)
            {
                warnings.add("题块第 " + block.no + " 题在试卷中未找到对应题目（题号不匹配），已跳过");
                continue;
            }
            String qType = question.getQuestionType();

            // 题块标注的题型与试卷题型打架时不再硬判：题块画在选择题网格上、试卷却是主观题（或反之），
            // 硬判会把涂点当手写文本识别、把大块手写区当四个选项判读。这里跳过并提示核对题号。
            String bType = block.type == null ? "" : block.type.trim();
            if (!bType.isEmpty() && OBJECTIVE_TYPES.contains(bType) != OBJECTIVE_TYPES.contains(qType))
            {
                warnings.add("第 " + block.no + " 题：题块标注为" + typeText(bType) + "，试卷为" + typeText(qType)
                        + "，两者不一致，已跳过；请核对答题卡模板的题号与试卷题目");
                continue;
            }

            int bx = (int) Math.round(block.x / 100 * imgW);
            int by = (int) Math.round(block.y / 100 * imgH);
            int bw = (int) Math.round(block.w / 100 * imgW);
            int bh = (int) Math.round(block.h / 100 * imgH);

            // 填空题：OCR 手写识别 + 参考答案比对
            if (FILL_BLANK_TYPE.equals(qType))
            {
                if (!gradingSwitchService.isSmartEnabled() || !ocrClient.isAvailable())
                {
                    // 人工阅卷模式：填空题不自动判分，转教师按切割图人工评阅
                    continue;
                }
                BufferedImage crop = OmrBlockCropper.cropRegion(work, null, bx, by, bw, bh);
                if (crop == null)
                {
                    continue;
                }
                String studentText = ocrClient.recognizeHandwriting(toJpegBytes(crop));
                if (studentText == null || studentText.trim().isEmpty())
                {
                    continue; // 识别失败，不误判
                }
                boolean isRight = matchAnswer(studentText, question.getAnswer());
                BigDecimal score = isRight ? nvlScore(question) : BigDecimal.ZERO;
                BigDecimal confidence = BigDecimal.valueOf(0.50).setScale(2, RoundingMode.HALF_UP);

                upsertDetail(existing, sheetId, question.getQuestionId(), studentText, isRight, score, confidence);

                scoreSum[0] = scoreSum[0].add(score);
                counters[0]++;
                if (isRight)
                {
                    counters[1]++;
                }

                Map<String, Object> d = new HashMap<>();
                d.put("questionNo", question.getQuestionNo());
                d.put("answer", studentText);
                d.put("correctAnswer", question.getAnswer());
                d.put("isCorrect", isRight);
                d.put("score", score);
                d.put("confidence", confidence);
                details.add(d);
                continue;
            }

            // 简答/作文等主观题：OCR 文本 + AI 预评
            if (SUBJECTIVE_TYPES.contains(qType))
            {
                scoreSubjective(work, null, bx, by, bw, bh, question, sheetId);
                continue;
            }
            // 其它题型跳过
            if (!OBJECTIVE_TYPES.contains(qType))
            {
                continue;
            }

            // 客观题涂点判读
            List<XdQuestionOption> options = optionsByQuestion.get(question.getQuestionId());
            if (options == null || options.isEmpty())
            {
                warnings.add("第 " + question.getQuestionNo() + " 题未配置选项（题库里这条题目是空壳），已跳过；"
                        + "请在【题目管理】中为该题补全选项");
                continue;
            }

            boolean vertical = bh > bw;

            // 选项框定位：在空白样图上按墨迹投影找出每个选项框的真实位置。
            // 题块是教师手绘的、题号宽度不固定（1 与 11 差一格），按题块宽度等分必然偏；
            // 偏半格就会把涂点算到相邻选项上（涂 A 判成 B、单选判成 AB），
            // 也会让采样窗压在格缝上读到一片空白（整列判成未作答）。
            int optCount = options.size();
            int[] measured = new int[2];
            int[][] boxes = sample == null ? null
                    : OmrOptionLocator.detectBoxes(sample, bx, by, bw, bh, optCount, vertical,
                            block.hasQuestionNo(), measured);
            boolean boxesAnchored = boxes != null;
            if (boxesAnchored && measured.length > 1 && measured[1] == 1)
            {
                warnings.add("第 " + question.getQuestionNo() + " 题：题块标定的「含题号／纯选项」与框内实际内容不一致"
                        + "（已按框线几何自动判断）；若该题出现整排错位，请到【答题卡模板】重新标定该题块——"
                        + "只框选项就选「纯选项」，框进了题号就选「含题号」");
            }
            if (boxes == null)
            {
                // 兜底：样图不可用或定位失败时，沿用「切题号 + 等分」
                int ox = bx;
                int ow = bw;
                if (!vertical && block.hasQuestionNo())
                {
                    int[] area = optionArea(work, bx, by, bw, bh, optCount);
                    ox = area[0];
                    ow = area[1];
                }
                boxes = OmrOptionLocator.equalCells(ox, by, ow, bh, optCount, vertical);
            }
            // 以卡面为准：题块画到几个选项框就按几个采样，键位按 A/B/C… 顺序对应。
            // 题库少配选项（七选五只录了 A~D 之类）时，超出部分用字母补位，
            // 至少能读出学生涂的是哪个字母，不会整题判成未作答。
            int n = boxes.length;
            String[] optionKeys = new String[n];
            for (int i = 0; i < n; i++)
            {
                optionKeys[i] = i < options.size() ? options.get(i).getOptionKey()
                        : String.valueOf((char) ('A' + i));
            }
            if (n > options.size())
            {
                warnings.add("第 " + question.getQuestionNo() + " 题：答题卡上量到 " + n + " 个选项框，"
                        + "但题库只配置了 " + options.size() + " 个选项，已按卡面顺序识别；"
                        + "请在【题目管理】中补全选项，否则超出部分的答案无法判分");
            }

            double[] ratios = new double[n];
            double[] grays = new double[n];
            double[] refRatios = new double[n];
            Arrays.fill(refRatios, -1);
            // 涂点得分 0~1：1 表示与「整格涂黑」一致，0 表示与空白底版完全一致
            double[] scores = new double[n];
            for (int i = 0; i < n; i++)
            {
                double[] stu = OmrOptionLocator.cellStats(work, boxes[i]);
                ratios[i] = stu[0];
                grays[i] = stu[1];
                if (sample != null)
                {
                    // 与同位置的空白底版逐格差分：印刷字母、边框、纸纹、光照都被抵消，
                    // 剩下的就是学生自己涂上去的墨，比任何全局阈值都稳
                    double[] ref = OmrOptionLocator.cellStats(sample, boxes[i]);
                    refRatios[i] = ref[0];
                    scores[i] = OmrOptionLocator.scoreOf(stu[0] - ref[0], ref[1] - stu[1]);
                }
            }

            // 样图本身若是「已填涂的示例卡」，差分会把那个选项当成空白，必须识别出来并降级：
            // 同一题里底版各格深浅相差悬殊，基本就是样图上带涂痕
            boolean sampleHasFill = false;
            if (sample != null)
            {
                double refMin = 1;
                double refMax = 0;
                for (double r : refRatios)
                {
                    if (r >= 0)
                    {
                        refMin = Math.min(refMin, r);
                        refMax = Math.max(refMax, r);
                    }
                }
                sampleHasFill = refMax - refMin > SAMPLE_FILL_SPREAD;
                if (sampleHasFill && !sampleFillWarned)
                {
                    sampleFillWarned = true;
                    warnings.add("答题卡模板样图看起来已经涂过（同一题各选项深浅差异明显），"
                            + "已自动改用相对判据识别；建议在【答题卡模板】中换成空白答题卡样图");
                }
            }

            // 没有可用底版（模板未标定位点、摆正失败）或样图带涂痕时，退回相对判据：
            // 以本题最亮的两格作为「未涂」基线，涂点必须明显高于该基线才算数
            if (sample == null || sampleHasFill)
            {
                double[] sortedRatios = ratios.clone();
                Arrays.sort(sortedRatios);
                double blankBaseline = sortedRatios.length >= 2
                        ? (sortedRatios[0] + sortedRatios[1]) / 2.0 : sortedRatios[0];
                double[] sortedGrays = grays.clone();
                Arrays.sort(sortedGrays);
                double blankGray = sortedGrays.length >= 2
                        ? (sortedGrays[sortedGrays.length - 1] + sortedGrays[sortedGrays.length - 2]) / 2.0
                        : sortedGrays[sortedGrays.length - 1];
                for (int i = 0; i < n; i++)
                {
                    scores[i] = OmrOptionLocator.clamp01(Math.max((ratios[i] - blankBaseline) / 0.35,
                            (blankGray - grays[i]) / OmrOptionLocator.DELTA_GRAY_FULL));
                }
            }

            boolean isMulti = "2".equals(qType);
            StringBuilder answer = new StringBuilder();
            boolean suspicious = false;

            if (!isMulti)
            {
                // 单选：取得分最高的一项作为唯一答案。
                // 单选题在结构上只允许一个选项，从根上杜绝「涂 A 却识别成 AB」。
                int best = -1;
                for (int i = 0; i < n; i++)
                {
                    if (best < 0 || scores[i] > scores[best])
                    {
                        best = i;
                    }
                }
                // 单选允许比多选略低的门槛：只输出一个选项，误判代价小得多
                if (best >= 0 && scores[best] >= OmrOptionLocator.FILL_SCORE_SINGLE)
                {
                    answer.append(optionKeys[best]);
                }
            }
            else
            {
                // 多选：逐项独立判定，涂多黑就认几个
                for (int i = 0; i < n; i++)
                {
                    if (scores[i] >= OmrOptionLocator.FILL_SCORE)
                    {
                        answer.append(optionKeys[i]);
                    }
                }
            }

            String studentAnswer = answer.toString();

            // 可疑区：未选中的选项得分落在边界模糊带，说明涂点可能压在两格之间
            for (int i = 0; i < n; i++)
            {
                if (studentAnswer.indexOf(optionKeys[i]) >= 0)
                {
                    continue;
                }
                if (scores[i] >= OmrOptionLocator.FILL_SCORE * 0.55
                        && scores[i] <= OmrOptionLocator.FILL_SCORE * 1.25)
                {
                    suspicious = true;
                }
            }

            // 单选题异常复核：单选题识别到 0 个或 2 个以上选项时，标记为异常卷
            if (!isMulti && studentAnswer.length() != 1)
            {
                warnings.add("第 " + question.getQuestionNo() + " 题为单选题，但识别到 "
                        + studentAnswer.length() + " 个选项（"
                        + (studentAnswer.isEmpty() ? "未识别到作答" : studentAnswer) + "），建议人工复核");
            }
            // 可疑区复核：某选项得分落在边界模糊带
            if (suspicious)
            {
                warnings.add("第 " + question.getQuestionNo() + " 题存在边界模糊的选项（涂点得分接近阈值），建议人工复核");
            }

            if (log.isDebugEnabled())
            {
                StringBuilder detail = new StringBuilder();
                for (int i = 0; i < n; i++)
                {
                    detail.append(optionKeys[i]).append('=')
                            .append(String.format("%.2f", scores[i]))
                            .append("(R").append(String.format("%.2f", ratios[i]))
                            .append(" G").append(String.format("%.0f", grays[i])).append(") ");
                }
                log.debug("OMR 第{}题({}) 得分/占比/灰度[{}] 定位={} -> 答案={}",
                        question.getQuestionNo(), isMulti ? "多选" : "单选", detail,
                        boxesAnchored ? "选项框" : "等分兜底", studentAnswer);
            }

            // 正确答案
            StringBuilder correctAnswer = new StringBuilder();
            for (XdQuestionOption op : options)
            {
                if ("1".equals(op.getIsCorrect()))
                {
                    correctAnswer.append(op.getOptionKey());
                }
            }
            // 没配答案时不能把「学生也没涂」判成正确，否则空白作答会白得满分
            boolean answerConfigured = correctAnswer.length() > 0;
            boolean isRight = answerConfigured && studentAnswer.equals(correctAnswer.toString());
            BigDecimal score = isRight ? nvlScore(question) : BigDecimal.ZERO;
            if (!answerConfigured)
            {
                warnings.add("第 " + question.getQuestionNo() + " 题未配置正确答案，本题按 0 分计，请在【题目管理】中配答案");
            }

            // 置信度 = 选中项与未选中项的「分离度」。
            // 得分已归一到 0~1（1=整格涂黑），所以分离度可以直接当概率用：
            // 涂得实、邻居干净 → 接近 1；涂一半、或两格都有一点墨 → 掉到 0.4~0.6。
            // 空白题看最高分离涂黑有多远，真有半涂痕迹时置信度会自动变低。
            double conf;
            if (!studentAnswer.isEmpty())
            {
                double selectedMin = Double.MAX_VALUE;
                double otherMax = 0.0;
                for (int i = 0; i < n; i++)
                {
                    if (studentAnswer.indexOf(optionKeys[i]) >= 0)
                    {
                        selectedMin = Math.min(selectedMin, scores[i]);
                    }
                    else
                    {
                        otherMax = Math.max(otherMax, scores[i]);
                    }
                }
                // 分离度 0.65 以上视为完全清晰；0 时仍给 0.35，避免正常卷被误标成可疑
                conf = CONF_FLOOR + Math.min(Math.max(selectedMin - otherMax, 0), 1 - CONF_FLOOR);
            }
            else
            {
                double maxScore = 0.0;
                for (double s : scores)
                {
                    maxScore = Math.max(maxScore, s);
                }
                conf = 1.0 - Math.min(maxScore / OmrOptionLocator.FILL_SCORE, 1.0);
            }
            conf = Math.max(0.0, Math.min(1.0, conf));
            BigDecimal confidence = BigDecimal.valueOf(conf).setScale(2, RoundingMode.HALF_UP);
            if (conf < LOW_CONFIDENCE.doubleValue())
            {
                warnings.add("第 " + question.getQuestionNo() + " 题识别置信度较低（" + confidence + "），建议人工复核");
            }

            upsertDetail(existing, sheetId, question.getQuestionId(), studentAnswer, isRight, score, confidence);

            scoreSum[0] = scoreSum[0].add(score);
            counters[0]++;
            if (isRight)
            {
                counters[1]++;
            }

            Map<String, Object> d = new HashMap<>();
            d.put("questionNo", question.getQuestionNo());
            d.put("answer", studentAnswer);
            d.put("correctAnswer", correctAnswer.toString());
            d.put("isCorrect", isRight);
            d.put("score", score);
            d.put("confidence", confidence);
            details.add(d);
        }
    }

    /** 不区分页的几何矫正（使用模板全部定位点） */
    private OmrGeometricCorrection.Transform computeInverse(BufferedImage image, XdOmrTemplate template, int targetW, int targetH)
    {
        return computeInverse(image, template, targetW, targetH, 0);
    }

    /**
     * 计算目标空间 -> 源空间的逆变换，具体检测/匹配逻辑见 {@link OmrBlockCropper#computeInverse}。
     * 模板已标定定位点时，检测/匹配失败会直接抛错，由上层标记为「识别失败」，
     * 避免静默退回百分比映射导致答案错位却仍按「已扫描」入库。
     *
     * @param pageNo 模板内页号（1 基）；0 表示不区分页、使用全部定位点
     */
    private OmrGeometricCorrection.Transform computeInverse(BufferedImage image, XdOmrTemplate template, int targetW, int targetH, int pageNo)
    {
        return computeInverse(image, null, template, targetW, targetH, pageNo);
    }

    /** 同上，额外传入该页空白样图，用于在方向歧义的多个候选变换中挑出正确方向 */
    private OmrGeometricCorrection.Transform computeInverse(BufferedImage image, BufferedImage sample, XdOmrTemplate template,
            int targetW, int targetH, int pageNo)
    {
        List<OmrGeometricCorrection.Pt> templatePts = parsePoints(template.getMarkPoints(), targetW, targetH, pageNo);
        if (templatePts.isEmpty())
        {
            // 模板本身未标定定位点：保留旧行为，按百分比直接映射
            log.info("模板未配置定位点（templateId={}），按百分比直接映射", template.getTemplateId());
            return null;
        }
        if (templatePts.size() < 3)
        {
            throw new RuntimeException("答题卡模板定位点不足 3 个（templateId=" + template.getTemplateId()
                    + "），无法进行几何矫正，请在【答题卡模板】中重新标定");
        }
        OmrGeometricCorrection.Transform inv;
        try
        {
            inv = OmrBlockCropper.computeInverse(image, sample, template, targetW, targetH, pageNo);
        }
        catch (Exception e)
        {
            throw new RuntimeException("答题卡几何矫正求解失败：" + e.getMessage(), e);
        }
        if (inv == null)
        {
            throw new RuntimeException("未检测到答题卡定位块（照片 " + image.getWidth() + "x" + image.getHeight()
                    + "）。请确认照片包含完整答题卡、四角未被裁切、定位块清晰后重新上传");
        }
        return inv;
    }

    /**
     * 把照片按模板摆正：有定位点时整页重采样到模板空间。
     * 摆正后所有题块/选项/区域都能按百分比轴对齐裁剪与采样，
     * 不再受照片横竖方向、旋转、透视、裁边影响。
     */
    /**
     * 摆正后的整页 + 原图与逆变换。
     * 二维码在 2000px 的模板空间里只有几十像素，直接在该图上解码容易失败；
     * 保留原图和逆变换，就能回原图（扫描件通常 6000px 以上）按原分辨率裁条码区。
     */
    private static class Rectified
    {
        BufferedImage image;
        BufferedImage source;
        OmrGeometricCorrection.Transform inverse;

        /**
         * 该页的空白样图。摆正后学生图与样图处在同一像素坐标系（同一个模板画布），
         * 因此可以逐格对比「学生图 vs 空白底版」，把印刷字母、边框、纸纹全部差分掉，
         * 这是判定涂点是否被涂黑最稳的依据。
         */
        BufferedImage sample;

        Rectified(BufferedImage image, BufferedImage source, OmrGeometricCorrection.Transform inverse)
        {
            this(image, source, inverse, null);
        }

        Rectified(BufferedImage image, BufferedImage source, OmrGeometricCorrection.Transform inverse,
                BufferedImage sample)
        {
            this.image = image;
            this.source = source;
            this.inverse = inverse;
            this.sample = sample;
        }
    }

    private Rectified rectifyFull(BufferedImage image, OmrPage pageSpec)
    {
        XdOmrTemplate template = pageSpec.getTemplate();
        String sampleUrl = pageSpec.getImageUrl() != null ? pageSpec.getImageUrl() : template.getImageUrl();
        BufferedImage templateImg = loadTemplateImage(sampleUrl);
        // 模板样图决定摆正后的画布尺寸与方向判定基准：读不到时必须直接报错。
        // 之前静默回退成照片尺寸，竖版照片配上横版模板坐标会把整页拧转 90°，
        // 表现为切割图横躺、条码区裁错、考号识别失败。
        if (templateImg == null)
        {
            throw new RuntimeException("答题卡模板样图读取失败（" + sampleUrl
                    + "），无法确定答题卡方向与坐标。请确认该模板样图文件存在于服务器上传目录，或在答题卡模板中重新上传样图");
        }
        int targetW = templateImg.getWidth();
        int targetH = templateImg.getHeight();
        OmrGeometricCorrection.Transform inverse = computeInverse(image, templateImg, template, targetW, targetH,
                pageSpec.getPageNo());
        if (inverse == null)
        {
            // 没标定位点：按百分比直接映射，学生图仍是原始照片，与样图不同尺寸，不能当底版使用
            return new Rectified(image, image, null, null);
        }
        BufferedImage rectified = OmrBlockCropper.warpToTarget(image, inverse, targetW, targetH);
        // 摆正失败时退回原图，此时尺寸与样图不一致，底版同样不可用
        boolean sameSpace = rectified != null && rectified.getWidth() == targetW && rectified.getHeight() == targetH;
        return new Rectified(sameSpace ? rectified : image, image, inverse, sameSpace ? templateImg : null);
    }

    private BufferedImage rectify(BufferedImage image, OmrPage pageSpec)
    {
        return rectifyFull(image, pageSpec).image;
    }

    /** 解析答题卡照片地址（多张以逗号分隔） */
    private List<String> parseImageUrls(String imageUrl)
    {
        List<String> list = new ArrayList<>();
        if (imageUrl == null || imageUrl.trim().isEmpty())
        {
            return list;
        }
        for (String s : imageUrl.split(","))
        {
            String t = s.trim();
            if (!t.isEmpty())
            {
                list.add(t);
            }
        }
        return list;
    }

    /** 解析用的 ObjectMapper：必须忽略未知字段，否则多一个前端附带属性就整批题块解析失败 */
    private ObjectMapper mapper()
    {
        ObjectMapper m = new ObjectMapper();
        m.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return m;
    }

    private List<Block> parseBlocks(String json)
    {
        try
        {
            return mapper().readValue(json, new TypeReference<List<Block>>() {});
        }
        catch (Exception e)
        {
            log.warn("解析题块坐标失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /** 解析题块并只保留该页的题块（无 page 的旧标注视为各页通用） */
    private List<Block> parseBlocks(String json, int pageNo)
    {
        List<Block> all = parseBlocks(json);
        if (pageNo <= 0)
        {
            return all;
        }
        List<Block> list = new ArrayList<>();
        for (Block b : all)
        {
            if (b == null)
            {
                continue;
            }
            if (b.page == null || b.page <= 0 || b.page == pageNo)
            {
                list.add(b);
            }
        }
        return list;
    }

    /**
     * 区域暗像素占比：矫正模式下把目标空间区域逐像素逆映射回源图采样；
     * 未矫正时直接在源图对应区域判读。
     */
    private double regionDarkRatio(BufferedImage src, OmrGeometricCorrection.Transform inverse, int tx, int ty, int tw, int th)
    {
        if (inverse == null)
        {
            return OmrImageUtils.darkRatio(src, tx, ty, tw, th);
        }
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        long total = 0;
        long dark = 0;
        for (int py = 0; py < th; py++)
        {
            for (int px = 0; px < tw; px++)
            {
                double[] s = inverse.apply(tx + px + 0.5, ty + py + 0.5);
                int sx = (int) Math.round(s[0]);
                int sy = (int) Math.round(s[1]);
                if (sx < 0 || sy < 0 || sx >= srcW || sy >= srcH)
                {
                    continue;
                }
                int rgb = src.getRGB(sx, sy);
                int gray = (int) (((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114);
                total++;
                if (gray < OmrImageUtils.DARK_THRESHOLD)
                {
                    dark++;
                }
            }
        }
        return total == 0 ? 0 : (double) dark / total;
    }

    /**
     * 量出题块内真正的「选项区」横向范围，判读前把左侧印刷题号剔掉。
     *
     * 答题卡把题号与 A/B/C 排在同一行，标注题块时很容易连成一块；单数字（1）和
     * 两位数（11/12）的宽度不同，整块按选项数等分会把所有格子整体挤偏一格，
     * 实心涂点就被算到相邻选项上（例如涂 A 判成 B）。
     *
     * 做法：
     * 1. 按列统计暗像素，把相邻墨迹列切成「格」并记录格间距；
     * 2. 题号与 A 之间的间距通常大于选项之间的间距，据此判断首格是不是题号；
     * 3. 无法判断时按固定比例从左侧剥离；
     * 4. 选项区始终延伸到题块右端，保证未涂选项也分到等宽格子。
     *
     * @param count 选项数
     * @return {选项区起点 x, 选项区宽度}
     */
    private int[] optionArea(BufferedImage image, int bx, int by, int bw, int bh, int count)
    {
        if (bw < 8 || bh < 4 || count < 1)
        {
            return new int[] { bx, bw };
        }
        // 只采样题块中间的几行：墨迹（题号/字母/涂点）在垂直方向连续，
        // 中间几行足以判断列分布，遍历量从 bw*bh 降到 bw*sampleRows。
        int sampleRows = Math.max(3, Math.min(bh, bh / 3));
        int sampleY = by + (bh - sampleRows) / 2;
        int x0 = Math.max(0, bx);
        int x1 = Math.min(image.getWidth(), bx + bw);
        int y0 = Math.max(0, sampleY);
        int y1 = Math.min(image.getHeight(), sampleY + sampleRows);
        int rw = x1 - x0;
        int rh = y1 - y0;
        int inkMin = Math.max(1, rh / 3);
        int gapMax = Math.max(3, bh / 3);
        int[] col = new int[bw];
        if (rw > 0 && rh > 0)
        {
            int[] pixels = image.getRGB(x0, y0, rw, rh, null, 0, rw);
            for (int px = 0; px < rw; px++)
            {
                int dark = 0;
                for (int py = 0; py < rh; py++)
                {
                    int rgb = pixels[py * rw + px];
                    int gray = (int) (((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114);
                    if (gray < OmrImageUtils.DARK_THRESHOLD)
                    {
                        dark++;
                    }
                }
                col[x0 + px - bx] = dark;
            }
        }
        // 切分墨迹格：相邻墨迹列相距不超过 gapMax 的并入同一格
        List<int[]> slotList = new ArrayList<>();
        int slotStart = -1;
        int slotEnd = -1;
        for (int px = 0; px < bw; px++)
        {
            if (col[px] <= inkMin)
            {
                continue;
            }
            if (slotStart >= 0 && px - slotEnd <= gapMax)
            {
                slotEnd = px;
                continue;
            }
            if (slotStart >= 0)
            {
                slotList.add(new int[] { slotStart, slotEnd });
            }
            slotStart = px;
            slotEnd = px;
        }
        if (slotStart >= 0)
        {
            slotList.add(new int[] { slotStart, slotEnd });
        }

        int optStart = 0;
        if (slotList.size() >= 2)
        {
            // 题号与 A 的间距通常大于选项之间的间距
            int qGap = slotList.get(1)[0] - slotList.get(0)[1] - 1;
            int optGapSum = 0;
            int optGapCnt = 0;
            for (int i = 1; i < slotList.size() - 1; i++)
            {
                optGapSum += slotList.get(i + 1)[0] - slotList.get(i)[1] - 1;
                optGapCnt++;
            }
            double avgOptGap = optGapCnt > 0 ? (double) optGapSum / optGapCnt : 0;

            int firstW = slotList.get(0)[1] - slotList.get(0)[0] + 1;
            int restTotal = 0;
            for (int i = 1; i < slotList.size(); i++)
            {
                restTotal += slotList.get(i)[1] - slotList.get(i)[0] + 1;
            }
            double avgRest = (double) restTotal / (slotList.size() - 1);

            boolean firstIsQuestion = false;
            if (qGap > avgOptGap * 1.5 && avgOptGap > 0)
            {
                // 首格与次格间距明显大于选项间距 → 首格是题号
                firstIsQuestion = true;
            }
            else if (firstW < avgRest * 0.7)
            {
                // 首格明显偏窄（单数字题号）→ 首格是题号
                firstIsQuestion = true;
            }

            if (firstIsQuestion)
            {
                optStart = slotList.get(1)[0];
            }
            else if (firstW > avgRest * 1.3)
            {
                // 首格明显偏宽：题号与 A 粘连，按其余选项平均宽度估算题号宽度切掉
                int qEstimate = Math.max(1, firstW - (int) Math.round(avgRest));
                optStart = Math.min(bw - 1, slotList.get(0)[0] + qEstimate);
            }
            else
            {
                // 首格与其余等宽且间距正常：题号不在题块内，不剥离
                optStart = 0;
            }
        }
        else if (slotList.size() == 1)
        {
            // 只有一个墨迹格：可能是题号+A粘连，或只涂了一个选项，按固定比例剥离
            int w = slotList.get(0)[1] - slotList.get(0)[0] + 1;
            if (w > bw * 0.6)
            {
                // 墨迹占大块，多半是题号与 A 粘连，按固定比例切
                optStart = (int) Math.round(bw * 0.12);
            }
            else
            {
                optStart = 0;
            }
        }
        // 合理性校验：剥离量应在 0~35% 之间
        if (optStart > bw * 0.35)
        {
            optStart = (int) Math.round(bw * 0.12);
        }
        if (log.isDebugEnabled())
        {
            StringBuilder slotInfo = new StringBuilder();
            for (int[] s : slotList)
            {
                slotInfo.append('[').append(s[0]).append('-').append(s[1]).append(']');
            }
            log.debug("OMR optionArea: bw={} count={} slots={} optStart={}({}%)",
                    bw, count, slotInfo, optStart, String.format("%.1f", bw > 0 ? optStart * 100.0 / bw : 0));
        }
        if (bw - optStart >= count * 4)
        {
            return new int[] { bx + optStart, bw - optStart };
        }
        return new int[] { bx, bw };
    }

    /**
     * 判断答题卡上的「缺考」标记框是否被涂黑。
     * 坐标同样按模板百分比映射，并走与题块一致的几何矫正。
     */
    private boolean isAbsentMarked(BufferedImage work, OmrPage pageSpec)
    {
        XdOmrTemplate template = pageSpec.getTemplate();
        Block area = parseArea(template.getAbsentArea(), pageSpec.getPageNo());
        if (area == null)
        {
            return false;
        }
        // 调用方已按定位点摆正，这里直接按模板百分比取缺考框
        int targetW = work.getWidth();
        int targetH = work.getHeight();

        int bx = (int) Math.round(area.x / 100 * targetW);
        int by = (int) Math.round(area.y / 100 * targetH);
        int bw = (int) Math.round(area.w / 100 * targetW);
        int bh = (int) Math.round(area.h / 100 * targetH);
        if (bw <= 0 || bh <= 0)
        {
            return false;
        }
        double ratio = regionDarkRatio(work, null, bx, by, bw, bh);
        boolean marked = ratio >= ABSENT_FILLED_RATIO;
        log.info("缺考标记框暗色占比 {}（阈值 {}），判定：{}", String.format("%.3f", ratio), ABSENT_FILLED_RATIO,
                marked ? "缺考" : "正常");
        return marked;
    }

    /**
     * 更新学生参考状态：0 未参考、1 已考、2 缺考
     */
    private void updateExamStatus(Long stuExamId, String status)
    {
        if (stuExamId == null)
        {
            return;
        }
        try
        {
            XdStudentExam upd = new XdStudentExam();
            upd.setStuExamId(stuExamId);
            upd.setExamStatus(status);
            upd.setUpdateTime(DateUtils.getNowDate());
            studentExamMapper.updateXdStudentExam(upd);
        }
        catch (Exception e)
        {
            log.warn("更新学生参考状态失败（stuExamId={}，status={}）：{}", stuExamId, status, e.getMessage());
        }
    }

    /** 解析模板定位点 JSON（百分比坐标 -> 模板空间像素坐标） */
    private List<OmrGeometricCorrection.Pt> parsePoints(String json, int targetW, int targetH)
    {
        return parsePoints(json, targetW, targetH, 0);
    }

    /**
     * 解析定位点：优先取该页专用的定位点，不足 3 个时回退为全部定位点
     * （兼容旧模板：一套定位点供所有页共用）
     */
    private List<OmrGeometricCorrection.Pt> parsePoints(String json, int targetW, int targetH, int pageNo)
    {
        List<OmrGeometricCorrection.Pt> pagePts = new ArrayList<>();
        List<OmrGeometricCorrection.Pt> allPts = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
        {
            return pagePts;
        }
        try
        {
            List<Map<String, Object>> list = new ObjectMapper().readValue(json,
                    new TypeReference<List<Map<String, Object>>>() {});
            for (Map<String, Object> m : list)
            {
                OmrGeometricCorrection.Pt pt = new OmrGeometricCorrection.Pt(
                        toDouble(m.get("x")) / 100 * targetW, toDouble(m.get("y")) / 100 * targetH);
                allPts.add(pt);
                double page = toDouble(m.get("page"));
                if (pageNo > 0 && (page <= 0 || (int) page == pageNo))
                {
                    pagePts.add(pt);
                }
            }
        }
        catch (Exception e)
        {
            log.warn("解析定位点JSON失败: {}", e.getMessage());
        }
        if (pageNo <= 0)
        {
            return allPts;
        }
        return pagePts.size() >= 3 ? pagePts : allPts;
    }

    private double toDouble(Object o)
    {
        if (o instanceof Number)
        {
            return ((Number) o).doubleValue();
        }
        try
        {
            return Double.parseDouble(String.valueOf(o));
        }
        catch (Exception e)
        {
            return 0;
        }
    }

    private BufferedImage loadImage(String url)
    {
        // 统一走 OmrBlockCropper 的加载逻辑：兼容 /profile/... 与 http://host/profile/... 两种存法
        return OmrBlockCropper.loadImage(url);
    }

    /**
     * 模板样图会被反复读取（定位点匹配、摆正、方向判定都要用），
     * 每次 ImageIO.read 一张 2500x1700 的样图要上百毫秒，这里做最近 4 张的缓存。
     */
    private BufferedImage loadTemplateImage(String url)
    {
        if (blank(url))
        {
            return null;
        }
        synchronized (TEMPLATE_IMAGE_CACHE)
        {
            BufferedImage cached = TEMPLATE_IMAGE_CACHE.get(url);
            if (cached != null)
            {
                return cached;
            }
            BufferedImage img = loadImage(url);
            if (img != null)
            {
                TEMPLATE_IMAGE_CACHE.put(url, img);
            }
            return img;
        }
    }

    /** 写作答明细（insert 或 update） */
    private void upsertDetail(Map<Long, XdAnswerDetail> existing, Long sheetId, Long questionId,
            String answer, boolean isRight, BigDecimal score, BigDecimal confidence)
    {
        XdAnswerDetail detail = existing.get(questionId);
        if (detail == null)
        {
            detail = new XdAnswerDetail();
            detail.setSheetId(sheetId);
            detail.setQuestionId(questionId);
            detail.setAnswer(answer);
            detail.setIsCorrect(isRight ? "1" : "0");
            detail.setScore(score);
            detail.setConfidence(confidence);
            detail.setCreateTime(DateUtils.getNowDate());
            answerDetailMapper.insertXdAnswerDetail(detail);
        }
        else
        {
            detail.setAnswer(answer);
            detail.setIsCorrect(isRight ? "1" : "0");
            detail.setScore(score);
            detail.setConfidence(confidence);
            detail.setUpdateTime(DateUtils.getNowDate());
            answerDetailMapper.updateXdAnswerDetail(detail);
        }
    }

    private BigDecimal nvlScore(XdQuestion q)
    {
        return q.getScore() == null ? BigDecimal.ZERO : q.getScore();
    }

    /** BufferedImage -> JPEG 字节数组 */
    private byte[] toJpegBytes(BufferedImage img)
    {
        try
        {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(img, "jpg", out);
            return out.toByteArray();
        }
        catch (Exception e)
        {
            log.warn("图片转 JPEG 失败: {}", e.getMessage());
            return new byte[0];
        }
    }

    /**
     * 填空题答案比对：归一化后做包含/相等匹配，支持参考答案用 | ; ；分隔多个。
     */
    private boolean matchAnswer(String student, String reference)
    {
        String s = normalizeAnswer(student);
        if (s.isEmpty() || reference == null || reference.trim().isEmpty())
        {
            return false;
        }
        for (String part : reference.split("[|;；]"))
        {
            String r = normalizeAnswer(part);
            if (!r.isEmpty() && (s.equals(r) || s.contains(r) || r.contains(s)))
            {
                return true;
            }
        }
        return false;
    }

    private String normalizeAnswer(String s)
    {
        if (s == null)
        {
            return "";
        }
        return s.replaceAll("\\s+", "").replaceAll("[，。,.、：:；;（）()\\[\\]【】《》]", "").toLowerCase();
    }

    /** 主观题 AI 预评：裁剪作答区域 -> OCR 手写文本 -> AI 评分，写入 xd_subjective_score */
    private void scoreSubjective(BufferedImage image, OmrGeometricCorrection.Transform inverse,
            int bx, int by, int bw, int bh, XdQuestion question, Long sheetId)
    {
        if (!gradingSwitchService.isSmartEnabled() || !ocrClient.isAvailable())
        {
            return; // 人工阅卷模式或未配置 OCR：主观题不做 AI 预评，由教师评阅
        }
        BufferedImage crop = OmrBlockCropper.cropRegion(image, inverse, bx, by, bw, bh);
        if (crop == null)
        {
            return;
        }
        String studentText = ocrClient.recognizeHandwriting(toJpegBytes(crop));
        if (studentText == null || studentText.trim().isEmpty())
        {
            return;
        }
        AiScoringClient.AiScoreResult r = aiScoringClient.score(
                question.getContent(), question.getAnswer(), question.getScore(), studentText);
        if (r == null)
        {
            return;
        }
        upsertSubjective(sheetId, question.getQuestionId(), studentText, r);
    }

    /** 写入主观题预评结果（存在则更新 aiScore/aiSuggest） */
    private void upsertSubjective(Long sheetId, Long questionId, String studentText, AiScoringClient.AiScoreResult r)
    {
        XdSubjectiveScore cond = new XdSubjectiveScore();
        cond.setSheetId(sheetId);
        cond.setQuestionId(questionId);
        List<XdSubjectiveScore> list = subjectiveScoreMapper.selectXdSubjectiveScoreList(cond);
        XdSubjectiveScore s = list.isEmpty() ? null : list.get(0);

        String truncated = studentText.length() > 200 ? studentText.substring(0, 200) : studentText;
        String suggest = "[学生作答] " + truncated + "  [AI评语] " + (r.suggest == null ? "" : r.suggest);

        if (s == null)
        {
            s = new XdSubjectiveScore();
            s.setSheetId(sheetId);
            s.setQuestionId(questionId);
            s.setAiScore(r.score);
            s.setAiSuggest(suggest);
            s.setReviewStatus("0"); // 待教师复核
            s.setCreateTime(DateUtils.getNowDate());
            subjectiveScoreMapper.insertXdSubjectiveScore(s);
        }
        else
        {
            s.setAiScore(r.score);
            s.setAiSuggest(suggest);
            if (s.getReviewStatus() == null)
            {
                s.setReviewStatus("0");
            }
            s.setUpdateTime(DateUtils.getNowDate());
            subjectiveScoreMapper.updateXdSubjectiveScore(s);
        }
    }

    /** 题块坐标（百分比）；page 为该题块所属的模板内页号（1 基，0/空表示各页通用） */
    public static class Block
    {
        public int no;
        public String type;
        public Integer page;
        public double x;
        public double y;
        public double w;
        public double h;
        /**
         * 题块首列是否是题号（如 "1."、"2." 等前缀）。
         * 默认 true 兼容历史模板；标定端可以在批量/单个模式下显式关闭。
         * <p>
         * 如果为 false，说明框选的 block 本身就是纯选项区，不再包含题号前缀，
         * 识别时直接按等宽切分即可，避免猜测题号区带来的坐标错位。
         */
        public Boolean hasQuestionNo;

        public boolean hasQuestionNo()
        {
            return hasQuestionNo == null || hasQuestionNo;
        }
    }
}

package com.ruoyi.grading.service.impl;

import java.awt.image.BufferedImage;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.domain.XdOmrTemplate;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.domain.XdQuestion;
import com.ruoyi.grading.domain.XdSheetBlockImage;
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.mapper.XdOmrTemplateMapper;
import com.ruoyi.grading.mapper.XdPaperMapper;
import com.ruoyi.grading.mapper.XdQuestionMapper;
import com.ruoyi.grading.mapper.XdSheetBlockImageMapper;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.omr.OmrBlockCropper;
import com.ruoyi.grading.omr.OmrGeometricCorrection;
import com.ruoyi.grading.omr.OmrPage;
import com.ruoyi.grading.service.IXdSheetBlockService;

/**
 * 答题卡题块切割Service业务层处理
 *
 * 流程：
 * 1. 由答题卡反查考试科目（sheet -> stu_exam -> exam_course）；
 * 2. 由考试科目找到试卷，再由试卷找到答题卡模板（含题块坐标与定位点）；
 * 3. 对每张扫描页做定位点几何矫正，按题块坐标裁剪主观题区域；
 * 4. 切割图落盘并登记，阅卷端只按题取图，看不到整卷与考生信息。
 *
 * @author swz
 * @date 2026-10-30
 */
@Service
public class XdSheetBlockServiceImpl implements IXdSheetBlockService
{
    /** 需要切割的题型：3填空 4简答 5作文（客观题由 OMR 自动判分，无需人工评阅） */
    private static final Set<String> CUT_TYPES = new HashSet<>(Arrays.asList("3", "4", "5"));

    /** 遇到数据库死锁时的最大尝试次数（含首次执行） */
    private static final int CUT_RETRY_TIMES = 3;

    private static final Logger log = LoggerFactory.getLogger(XdSheetBlockServiceImpl.class);

    @Autowired
    private XdSheetBlockImageMapper blockImageMapper;

    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;

    @Autowired
    private XdStudentExamMapper studentExamMapper;

    @Autowired
    private XdPaperMapper paperMapper;

    @Autowired
    private XdOmrTemplateMapper omrTemplateMapper;

    @Autowired
    private XdQuestionMapper questionMapper;

    @Autowired
    private PlatformTransactionManager transactionManager;

    /** 按考试科目串行化切割，避免同科目多张卡并发执行时在题块表上死锁 */
    private final ConcurrentHashMap<Object, ReentrantLock> cutLocks = new ConcurrentHashMap<>();

    private TransactionTemplate transactionTemplate;

    @Override
    public List<XdSheetBlockImage> selectBlockImageList(XdSheetBlockImage query)
    {
        return blockImageMapper.selectXdSheetBlockImageList(query);
    }

    @Override
    public Map<String, Object> cutSheet(Long sheetId)
    {
        if (sheetId == null)
        {
            throw new ServiceException("请选择答题卡");
        }
        XdAnswerSheet lockSheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        Long lockCourseId = lockSheet == null ? null : resolveExamCourseId(lockSheet);
        Object lockKey = lockCourseId == null ? ("sheet-" + sheetId) : lockCourseId;
        ReentrantLock lock = cutLocks.computeIfAbsent(lockKey, k -> new ReentrantLock());
        lock.lock();
        try
        {
            // 死锁只会回滚当前事务，整卡重切是幂等的（先删旧图再插入），可直接重试
            for (int attempt = 1; ; attempt++)
            {
                try
                {
                    return txTemplate().execute(status -> doCutSheet(sheetId));
                }
                catch (ConcurrencyFailureException e)
                {
                    if (attempt >= CUT_RETRY_TIMES)
                    {
                        throw e;
                    }
                    log.warn("题块切割遇到数据库并发冲突，第 {} 次重试：sheetId={}", attempt, sheetId);
                    sleepQuietly(200L * attempt);
                }
            }
        }
        finally
        {
            lock.unlock();
        }
    }

    private TransactionTemplate txTemplate()
    {
        if (transactionTemplate == null)
        {
            transactionTemplate = new TransactionTemplate(transactionManager);
        }
        return transactionTemplate;
    }

    private void sleepQuietly(long millis)
    {
        try
        {
            Thread.sleep(millis);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 单张答题卡的实际切割逻辑，事务由 cutSheet 统一控制。
     */
    private Map<String, Object> doCutSheet(Long sheetId)
    {
        if (sheetId == null)
        {
            throw new ServiceException("请选择答题卡");
        }
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            throw new ServiceException("答题卡不存在");
        }
        if (StringUtils.isEmpty(sheet.getImageUrl()))
        {
            throw new ServiceException("该答题卡尚未上传扫描图片，无法切割");
        }

        Long examCourseId = resolveExamCourseId(sheet);
        if (examCourseId == null)
        {
            throw new ServiceException("该答题卡尚未匹配考试科目，无法定位答题卡模板");
        }

        XdPaper param = new XdPaper();
        param.setExamCourseId(examCourseId);
        List<XdPaper> papers = paperMapper.selectXdPaperList(param);
        if (papers == null || papers.isEmpty())
        {
            throw new ServiceException("该考试科目尚未生成试卷，无法切割");
        }
        Long paperId = papers.get(0).getPaperId();

        XdOmrTemplate templateParam = new XdOmrTemplate();
        templateParam.setPaperId(paperId);
        List<XdOmrTemplate> templates = omrTemplateMapper.selectXdOmrTemplateList(templateParam);
        // 本卷没有专属模板时，回退到绑定该考试科目的通用模板（换试卷免重标）
        if (templates == null || templates.isEmpty())
        {
            XdOmrTemplate courseParam = new XdOmrTemplate();
            courseParam.setExamCourseId(examCourseId);
            templates = omrTemplateMapper.selectXdOmrTemplateList(courseParam);
        }
        XdOmrTemplate template = pickUsableTemplate(templates);
        if (template == null)
        {
            throw new ServiceException("该试卷尚未配置答题卡模板，请先完成题块标注（可绑定考试科目，换试卷时直接复用）");
        }

        List<OmrBlockCropper.Block> blocks = OmrBlockCropper.parseBlocks(template.getQuestionBlocks());
        if (blocks.isEmpty())
        {
            throw new ServiceException("答题卡模板尚未标注题块，请先标注主观题区域");
        }

        // 一个模板可能装了正反两页样图：摊平成按页的规格，各页用自己的样图与定位点
        List<OmrPage> templatePages = OmrPage.split(sortedTemplates(templates));

        XdQuestion questionParam = new XdQuestion();
        questionParam.setPaperId(paperId);
        List<XdQuestion> questions = questionMapper.selectXdQuestionList(questionParam);
        Map<String, XdQuestion> questionByNo = new LinkedHashMap<>();
        if (questions != null)
        {
            for (XdQuestion q : questions)
            {
                if (q.getQuestionNo() != null)
                {
                    questionByNo.put(q.getQuestionNo().trim(), q);
                }
            }
        }

        // 保证有匿名密号：切割图与阅卷任务都只以密号对外
        String anonNo = StringUtils.isNotEmpty(sheet.getAnonNo()) ? sheet.getAnonNo() : generateAnonNo(sheetId);

        List<String> pageUrls = parseImageUrls(sheet.getImageUrl());

        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();

        // 重新切割前清理旧图，避免同题多张残留
        blockImageMapper.deleteXdSheetBlockImageBySheetId(sheetId);

        int total = 0;
        List<String> warnings = new ArrayList<>();
        int pageNo = 1;
        for (String pageUrl : pageUrls)
        {
            BufferedImage image = OmrBlockCropper.loadImage(pageUrl);
            if (image == null)
            {
                warnings.add("第 " + pageNo + " 页图片读取失败，已跳过");
                pageNo++;
                continue;
            }
            // 该页对应的模板与页号：一模板多样图时按页取，旧数据（一页一模板）行为不变
            OmrPage pageSpec = OmrPage.pick(templatePages, pageNo - 1);
            XdOmrTemplate pageTemplate = pageSpec == null ? template : pageSpec.getTemplate();
            int templatePageNo = pageSpec == null ? 0 : pageSpec.getPageNo();
            String templateImageUrl = pageSpec == null ? pageTemplate.getImageUrl() : pageSpec.getImageUrl();
            BufferedImage templateImg = OmrBlockCropper.loadImage(templateImageUrl);
            // 模板样图既用来定目标画布尺寸，也用来判方向：缺失时只能盲选一个方向，
            // 切出来的图会整体旋转/错位，所以直接报错，不要产出错误的切图
            if (templateImg == null)
            {
                throw new ServiceException("答题卡模板样图文件缺失（" + templateImageUrl
                        + "），请在当前服务器重新上传该模板的样图后再切割");
            }
            int targetW = templateImg.getWidth();
            int targetH = templateImg.getHeight();
            OmrGeometricCorrection.Transform inverse = OmrBlockCropper.computeInverse(image, templateImg, pageTemplate,
                    targetW, targetH, templatePageNo);
            if (inverse == null)
            {
                warnings.add("第 " + pageNo + " 页未检测到定位块，已按百分比直接裁剪，切图可能错位");
            }
            // 有定位点时先整页摆正到模板空间，再按百分比裁剪；
            // 直接取旋转后题块的包围盒会把图切歪、切出斜向内容
            BufferedImage work = inverse == null ? image : OmrBlockCropper.warpToTarget(image, inverse, targetW, targetH);
            int imgW = inverse == null ? image.getWidth() : targetW;
            int imgH = inverse == null ? image.getHeight() : targetH;
            // 摆正后与样图再做一次「缩放 + 平移」对齐。
            // 只按纸面轮廓摆正是不够的：纸边与设计稿画布并不重合（实测语文卡横向差 3.3%），
            // 换算到 2000px 宽的模板空间，左栏内容偏左 30px、右栏偏右 17px ——
            // 于是标定页面（直接画在样图上）看着正常，切割图却把题号裁掉、右边还带进边框线。
            // 剖面拟合能把这点系统性偏差量出来，裁剪坐标按它映射即可。
            OmrGeometricCorrection.Transform pageAlign = null;
            if (inverse != null && templateImg != null)
            {
                pageAlign = OmrBlockCropper.alignToSample(work, templateImg);
            }

            // 只切属于当前页的题块（未标页码的题块各页通用）
            int seq = 0;
            for (OmrBlockCropper.Block block : OmrBlockCropper.parseBlocks(pageTemplate.getQuestionBlocks(),
                    templatePageNo))
            {
                XdQuestion question = questionByNo.get(String.valueOf(block.no));
                if (question == null)
                {
                    warnings.add("第 " + block.no + " 题在试卷中未找到对应题目，已跳过");
                    continue;
                }
                // 切不切以「题块标注的题型」为准：题块画在选择题区域就不该被切成主观题图。
                // 只有旧数据没填题型时才回退到试卷题型。
                String type = block.type == null || block.type.trim().isEmpty()
                        ? question.getQuestionType()
                        : block.type.trim();
                if (type == null || !CUT_TYPES.contains(type))
                {
                    continue;
                }
                if (typeLabel(question.getQuestionType()) != null && !type.equals(question.getQuestionType())
                        && CUT_TYPES.contains(question.getQuestionType()) != CUT_TYPES.contains(type))
                {
                    warnings.add("第 " + block.no + " 题：题块标注为" + typeLabel(type) + "，试卷为"
                            + typeLabel(question.getQuestionType()) + "，已按题块标注切割；请核对模板题号与试卷题型");
                }
                int bx;
                int by;
                int bw;
                int bh;
                if (pageAlign == null)
                {
                    bx = (int) Math.round(block.x / 100 * imgW);
                    by = (int) Math.round(block.y / 100 * imgH);
                    bw = (int) Math.round(block.w / 100 * imgW);
                    bh = (int) Math.round(block.h / 100 * imgH);
                }
                else
                {
                    // 四角映射：整页有 2%~3% 的缩放差，只加平移量补不平（右栏会差出 15~20px）
                    double[] p1 = pageAlign.apply(block.x / 100 * imgW, block.y / 100 * imgH);
                    double[] p2 = pageAlign.apply((block.x + block.w) / 100 * imgW,
                            (block.y + block.h) / 100 * imgH);
                    bx = (int) Math.floor(Math.min(p1[0], p2[0]));
                    by = (int) Math.floor(Math.min(p1[1], p2[1]));
                    bw = Math.max(1, (int) Math.ceil(Math.max(p1[0], p2[0]) - bx));
                    bh = Math.max(1, (int) Math.ceil(Math.max(p1[1], p2[1]) - by));
                }
                BufferedImage crop = OmrBlockCropper.cropRegion(work, null, bx, by, bw, bh);
                if (crop == null)
                {
                    warnings.add("第 " + block.no + " 题裁剪失败（区域无效），已跳过");
                    continue;
                }
                byte[] bytes = OmrBlockCropper.toJpegBytes(crop);
                if (bytes.length == 0)
                {
                    warnings.add("第 " + block.no + " 题图片编码失败，已跳过");
                    continue;
                }
                // 同一题可能标了多个答题区（如作文三栏），文件名必须带序号，
                // 否则三块共用一个文件名，后切的会覆盖前面的，三张图变成同一张
                seq++;
                String fileName = "sheet" + sheetId + "_p" + pageNo + "_q" + block.no + "_" + seq + ".jpg";
                String url = OmrBlockCropper.saveToProfile(bytes, "grading/block/" + examCourseId, fileName);
                if (url == null)
                {
                    warnings.add("第 " + block.no + " 题切割图保存失败，已跳过");
                    continue;
                }

                XdSheetBlockImage entity = new XdSheetBlockImage();
                entity.setSheetId(sheetId);
                entity.setStuExamId(sheet.getStuExamId());
                entity.setExamCourseId(examCourseId);
                entity.setQuestionId(question.getQuestionId());
                entity.setBlockNo(block.no);
                entity.setQuestionType(type);
                entity.setImageUrl(url);
                entity.setPageNo(pageNo);
                entity.setCutTime(now);
                entity.setDelFlag("0");
                entity.setCreateBy(username);
                entity.setCreateTime(now);
                blockImageMapper.insertXdSheetBlockImage(entity);
                total++;
            }
            pageNo++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sheetId", sheetId);
        result.put("anonNo", anonNo);
        result.put("examCourseId", examCourseId);
        result.put("pageCount", pageUrls.size());
        result.put("blockCount", total);
        result.put("warnings", warnings);
        return result;
    }

    @Override
    public Map<String, Object> cutExamCourse(Long examCourseId)
    {
        if (examCourseId == null)
        {
            throw new ServiceException("请选择考试科目");
        }
        List<XdAnswerSheet> sheets = answerSheetMapper.selectReviewableSheetsByExamCourseId(examCourseId);
        int sheetCount = 0;
        int blockCount = 0;
        int failed = 0;
        List<String> errors = new ArrayList<>();
        if (sheets != null)
        {
            for (XdAnswerSheet sheet : sheets)
            {
                try
                {
                    // 每张卡单独事务提交，避免整批一个长事务长期占锁
                    Map<String, Object> r = cutSheet(sheet.getSheetId());
                    sheetCount++;
                    Object c = r.get("blockCount");
                    if (c instanceof Number)
                    {
                        blockCount += ((Number) c).intValue();
                    }
                }
                catch (Exception e)
                {
                    failed++;
                    if (errors.size() < 10)
                    {
                        errors.add("答题卡 " + sheet.getSheetId() + "：" + e.getMessage());
                    }
                }
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("examCourseId", examCourseId);
        result.put("sheetCount", sheetCount);
        result.put("blockCount", blockCount);
        result.put("failedCount", failed);
        result.put("errors", errors);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String generateAnonNo(Long sheetId)
    {
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            throw new ServiceException("答题卡不存在");
        }
        if (StringUtils.isNotEmpty(sheet.getAnonNo()))
        {
            return sheet.getAnonNo();
        }
        Long examCourseId = resolveExamCourseId(sheet);
        String anonNo = "AC" + (examCourseId == null ? "0" : examCourseId) + "-" + randomCode(6);
        XdAnswerSheet upd = new XdAnswerSheet();
        upd.setSheetId(sheetId);
        upd.setAnonNo(anonNo);
        answerSheetMapper.updateXdAnswerSheet(upd);
        return anonNo;
    }

    /** 题型中文名（1单选 2多选 3填空 4简答 5作文） */
    private static String typeLabel(String type)
    {
        if (type == null)
        {
            return null;
        }
        switch (type.trim())
        {
            case "1":
                return "单选题";
            case "2":
                return "多选题";
            case "3":
                return "填空题";
            case "4":
                return "简答题";
            case "5":
                return "作文题";
            default:
                return "题型" + type;
        }
    }

    /** 反查考试科目：sheet -> stu_exam -> exam_course */
    private Long resolveExamCourseId(XdAnswerSheet sheet)
    {
        if (sheet.getStuExamId() == null)
        {
            return null;
        }
        XdStudentExam studentExam = studentExamMapper.selectXdStudentExamByStuExamId(sheet.getStuExamId());
        return studentExam == null ? null : studentExam.getExamCourseId();
    }

    /** 优先取启用状态的模板，否则取第一条 */
    private XdOmrTemplate pickUsableTemplate(List<XdOmrTemplate> templates)
    {
        if (templates == null || templates.isEmpty())
        {
            return null;
        }
        for (XdOmrTemplate t : templates)
        {
            if ("0".equals(t.getStatus()))
            {
                return t;
            }
        }
        return templates.get(0);
    }

    /** 按 templateId 升序：OmrPage.split 依赖模板有序，才能得到稳定的页顺序 */
    private List<XdOmrTemplate> sortedTemplates(List<XdOmrTemplate> templates)
    {
        List<XdOmrTemplate> list = new ArrayList<>(templates);
        list.sort(Comparator.comparingLong(t -> t.getTemplateId() == null ? 0L : t.getTemplateId()));
        return list;
    }

    /** 扫描图片地址（多张以逗号分隔） */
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

    private String randomCode(int len)
    {
        String src = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        return src.length() <= len ? src : src.substring(0, len);
    }
}

package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.grading.mapper.XdQuestionMapper;
import com.ruoyi.grading.mapper.XdQuestionOptionMapper;
import com.ruoyi.grading.doc.PaperDocumentParser;
import com.ruoyi.grading.domain.PaperImportRequest;
import com.ruoyi.grading.domain.ReadingCompose;
import com.ruoyi.grading.domain.XdPaperTemplate;
import com.ruoyi.grading.domain.XdPaperTemplateItem;
import com.ruoyi.grading.domain.XdQuestion;
import com.ruoyi.grading.domain.XdQuestionOption;
import com.ruoyi.grading.service.IXdPaperTemplateService;
import com.ruoyi.grading.service.IXdQuestionService;

/**
 * 题目信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdQuestionServiceImpl implements IXdQuestionService 
{
    /** 客观题类型：1 单选、2 多选（与 OMR 判分保持一致） */
    private static final Set<String> OBJECTIVE_TYPES = new HashSet<>(Arrays.asList("1", "2"));

    /** 无法判断卷面大题时的兜底标签（历史遗留标签，组卷统计中不单独展示） */
    private static final String FALLBACK_TAG = "试卷导入";

    /**
     * 各科目卷面大题的常见说法 → 模板大题名候选。
     * 第一个元素是关键词，后面依次是可能的模板大题名（按优先级），适用于所有科目。
     */
    private static final String[][] SECTION_ALIASES = {
            { "选择填充", "选择填充题" },
            { "单项选择", "单项选择题", "单项填空", "单项选择" },
            { "单项填空", "单项填空", "单项选择题" },
            { "多项选择", "多项选择题", "多选题", "多项选择" },
            { "多选", "多项选择题", "多选题" },
            { "单选", "单选题", "单项选择题", "单项选择" },
            { "选择题", "选择题", "单项选择题", "多项选择题", "单选题", "多选题" },
            { "填空与说明", "填空与说明题" },
            { "语法填空", "语法填空" },
            { "填空", "填空题", "填空与说明题", "语法填空", "单项填空" },
            { "实验与探究", "实验与探究题" },
            { "实验", "实验题", "实验与探究题" },
            { "综合计算", "综合计算题" },
            { "计算", "计算题", "综合计算题" },
            { "解答", "解答题", "解答题一", "解答题二", "解答题三", "解答题四" },
            { "综合", "综合题", "综合计算题" },
            { "材料分析", "材料分析题" },
            { "材料", "材料分析题" },
            { "简要回答", "简要回答" },
            { "评析", "概括与评析" },
            { "探究与实践", "探究与实践" },
            { "探究", "实验与探究题", "探究与实践" },
            { "补全对话", "补全对话" },
            { "对话", "补全对话" },
            { "听力", "听力", "听力理解" },
            { "名著", "名著阅读" },
            { "翻译", "翻译题" },
            { "论述", "论述题" },
            { "作图", "作图题" },
            { "文言文", "阅读Ⅲ", "古代诗文阅读" },
            { "古代诗文", "阅读Ⅲ", "阅读Ⅳ", "古代诗文阅读" },
            { "诗歌", "阅读Ⅳ", "古代诗文阅读" },
            { "名句", "阅读Ⅳ", "古代诗文阅读" },
            { "默写", "阅读Ⅳ", "古代诗文阅读" },
            { "应用文", "书面表达" },
            { "续写", "读后续写" },
    };

    @Autowired
    private XdQuestionMapper questionMapper;

    @Autowired
    private XdQuestionOptionMapper questionOptionMapper;

    @Autowired
    private IXdPaperTemplateService paperTemplateService;

    /**
     * 查询题目信息
     * 
     * @param questionId 题目信息主键
     * @return 题目信息
     */
    @Override
    public XdQuestion selectXdQuestionByQuestionId(Long questionId)
    {
        XdQuestion question = questionMapper.selectXdQuestionByQuestionId(questionId);
        if (question != null)
        {
            // 详情页需要在题干下方展示选项，这里一次性带出，避免前端再查一次
            XdQuestionOption cond = new XdQuestionOption();
            cond.setQuestionId(questionId);
            question.setOptions(questionOptionMapper.selectXdQuestionOptionList(cond));
        }
        return question;
    }

    /**
     * 查询题目信息列表
     * 
     * @param question 题目信息
     * @return 题目信息
     */
    @Override
    public List<XdQuestion> selectXdQuestionList(XdQuestion question)
    {
        return questionMapper.selectXdQuestionList(question);
    }

    /**
     * 录入阅读理解：一次保存文章父题 + 多道小题（含选项），自动建立父子关系。
     * 父题为题库顶层题（parent_id = 0），题型固定为「6 阅读理解」；小题 parent_id 指向文章。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int composeReading(ReadingCompose dto)
    {
        if (dto == null || dto.getChildren() == null || dto.getChildren().isEmpty())
        {
            throw new ServiceException("请至少添加一道小题");
        }
        String username = SecurityUtils.getUsername();
        java.util.Date now = DateUtils.getNowDate();

        // 1. 文章父题
        XdQuestion parent = new XdQuestion();
        parent.setPaperId(0L);
        parent.setParentId(0L);
        parent.setQuestionNo("");
        parent.setQuestionType("6");
        parent.setContent(dto.getContent());
        parent.setScore(BigDecimal.ZERO);
        parent.setCategory(dto.getCategory());
        parent.setTag(dto.getTag());
        parent.setStage(dto.getStage());
        parent.setImageUrl(dto.getImageUrl());
        parent.setOrderNum(0);
        parent.setDelFlag("0");
        parent.setCreateBy(username);
        parent.setCreateTime(now);
        questionMapper.insertXdQuestion(parent);

        // 2. 小题
        int order = 0;
        for (ReadingCompose.ChildItem c : dto.getChildren())
        {
            order++;
            XdQuestion child = new XdQuestion();
            child.setPaperId(0L);
            child.setParentId(parent.getQuestionId());
            child.setQuestionNo(String.valueOf(order));
            child.setQuestionType(c.getQuestionType());
            child.setContent(c.getContent());
            child.setAnswer(c.getAnswer());
            child.setScore(c.getScore());
            child.setAnalysis(c.getAnalysis());
            child.setDifficulty(c.getDifficulty());
            child.setImageUrl(c.getImageUrl());
            child.setAnswerSpace(c.getAnswerSpace());
            child.setCategory(dto.getCategory());
            child.setTag(dto.getTag());
            child.setStage(dto.getStage());
            child.setOrderNum(order);
            child.setDelFlag("0");
            child.setCreateBy(username);
            child.setCreateTime(now);
            questionMapper.insertXdQuestion(child);

            // 3. 选项
            if (c.getOptions() != null)
            {
                int oi = 0;
                for (ReadingCompose.OptionItem o : c.getOptions())
                {
                    oi++;
                    XdQuestionOption opt = new XdQuestionOption();
                    opt.setQuestionId(child.getQuestionId());
                    opt.setOptionKey(o.getOptionKey());
                    // option_text 在库中为 NOT NULL，空文本用空串兜底
                    opt.setOptionText(o.getOptionText() == null ? "" : o.getOptionText());
                    opt.setIsCorrect(o.getIsCorrect());
                    opt.setOrderNum(oi);
                    opt.setDelFlag("0");
                    opt.setCreateBy(username);
                    opt.setCreateTime(now);
                    questionOptionMapper.insertXdQuestionOption(opt);
                }
            }
        }
        return order;
    }

    /**
     * 试卷文件导入：题目、选项与答案写入当前试卷，同时保存paper_id=0的公共题库副本。
     * 两份数据互不影响：试卷副本用于扫描判分，题库副本用于以后组卷与题目管理。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importFromDocument(PaperImportRequest request)
    {
        if (request == null || request.getPaperId() == null)
        {
            throw new ServiceException("请先选择要导入的试卷");
        }
        if (request.getQuestions() == null || request.getQuestions().isEmpty())
        {
            throw new ServiceException("没有可导入的题目");
        }
        String username = SecurityUtils.getUsername();
        java.util.Date now = DateUtils.getNowDate();
        String stage = request.getStage() == null || request.getStage().trim().isEmpty()
                ? "高中" : request.getStage().trim();
        // 直接导入公共题库时只写一次；导入具体试卷时再额外写一份题库副本
        Long[] targetPaperIds = request.getPaperId() == 0L
                ? new Long[] { 0L } : new Long[] { request.getPaperId(), 0L };
        // 按卷面模板的大题给导入题目归类，避免题库里多出一个「试卷导入」大类
        List<XdPaperTemplateItem> templateItems = loadTemplateSections(stage, request.getCategory());
        // 本次导入中已写入题库的题干：同一批里重复的题目也只入题库一次
        java.util.Set<String> bankContents = new java.util.HashSet<>();
        // 题库已有题干一次性载入，避免每道题都查一次库（远程数据库下往返开销很大）
        List<String> existingBankContents = questionMapper.selectBankContents(request.getCategory(), stage);
        if (existingBankContents != null)
        {
            bankContents.addAll(existingBankContents);
        }
        int order = 0;
        int processed = 0;
        int insertedCount = 0;
        // 当前材料组的材料正文，以及每份目标试卷下已建好的材料父题与题目草稿
        String currentMaterial = null;
        java.util.Map<Long, java.util.Map<String, XdQuestion>> materialIndex = new java.util.HashMap<>();
        java.util.Map<Long, List<XdQuestion>> materialByPaper = new java.util.HashMap<>();
        java.util.Map<Long, List<QuestionDraft>> draftByPaper = new java.util.HashMap<>();
        for (Long targetPaperId : targetPaperIds)
        {
            materialIndex.put(targetPaperId, new java.util.HashMap<>());
            materialByPaper.put(targetPaperId, new ArrayList<>());
            draftByPaper.put(targetPaperId, new ArrayList<>());
        }
        for (PaperDocumentParser.ParsedQuestion q : request.getQuestions())
        {
            if (q == null || q.getContent() == null || q.getContent().trim().isEmpty())
            {
                continue;
            }
            processed++;
            String content = q.getContent().trim();
            String sectionTag = resolveSectionTag(q, templateItems);
            // 英语卷的上级大题标题只有「第二部分 阅读」这类粗分类，这里按小题内容细分到题型，
            // 避免题库里同时出现粗分类和细分题型两套统计
            if (request.getCategory() != null && request.getCategory().contains("英语"))
            {
                sectionTag = refineEnglishTag(sectionTag, q);
            }
            // 同一篇材料下的题目成组导入：材料本身落成 type=6 的父题，题目作为子题
            String material = q.getMaterial() == null ? null : q.getMaterial().trim();
            boolean hasMaterial = material != null && !material.isEmpty();
            if (!hasMaterial)
            {
                currentMaterial = null;
                for (java.util.Map<String, XdQuestion> index : materialIndex.values())
                {
                    index.clear();
                }
            }
            else if (!material.equals(currentMaterial))
            {
                currentMaterial = material;
                for (java.util.Map<String, XdQuestion> index : materialIndex.values())
                {
                    index.clear();
                }
            }
            // 题库已有相同科目、学段、题干的题目时，不再重复写入题库。
            // 材料题（听力/阅读/完形等）的题干是小问，重复判定必须用材料正文，
            // 否则同一篇材料再次导入时会把材料与小题整套重复写入题库。
            String dedupKey = hasMaterial ? currentMaterial : content;
            boolean bankExists = bankContents.contains(dedupKey);
            boolean counted = false;
            for (Long targetPaperId : targetPaperIds)
            {
                if (targetPaperId == 0L && bankExists)
                {
                    continue;
                }
                if (!counted)
                {
                    // 跳过的重复题不计数，但不影响顺序号的连续性
                    insertedCount++;
                    counted = true;
                }
                if (hasMaterial)
                {
                    java.util.Map<String, XdQuestion> index = materialIndex.get(targetPaperId);
                    if (!index.containsKey(currentMaterial))
                    {
                        // 材料父题占一个排序位置但不占题号，后续小题按原顺序排在它下面
                        order++;
                        XdQuestion materialEntity = new XdQuestion();
                        materialEntity.setPaperId(targetPaperId);
                        materialEntity.setParentId(0L);
                        materialEntity.setQuestionNo("");
                        materialEntity.setQuestionType(PaperDocumentParser.TYPE_MATERIAL);
                        materialEntity.setContent(currentMaterial);
                        materialEntity.setScore(BigDecimal.ZERO);
                        materialEntity.setCategory(request.getCategory());
                        materialEntity.setTag(sectionTag);
                        materialEntity.setStage(stage);
                        materialEntity.setDifficulty("2");
                        materialEntity.setOrderNum(order);
                        materialEntity.setDelFlag("0");
                        materialEntity.setCreateBy(username);
                        materialEntity.setCreateTime(now);
                        index.put(currentMaterial, materialEntity);
                        materialByPaper.get(targetPaperId).add(materialEntity);
                    }
                }
                order++;
                XdQuestion entity = new XdQuestion();
                entity.setPaperId(targetPaperId);
                entity.setParentId(0L);
                entity.setQuestionNo(q.getQuestionNo());
                entity.setQuestionType(q.getQuestionType() == null ? PaperDocumentParser.TYPE_ESSAY : q.getQuestionType());
                entity.setContent(content);
                entity.setScore(q.getScore() == null ? new BigDecimal("5") : q.getScore());
                // 两份答案都保存，客观题选项也分别打正确标记
                entity.setAnswer(q.getAnswer());
                entity.setCategory(request.getCategory());
                entity.setTag(sectionTag);
                entity.setStage(stage);
                entity.setDifficulty("2");
                entity.setOrderNum(order);
                entity.setDelFlag("0");
                entity.setCreateBy(username);
                entity.setCreateTime(now);

                QuestionDraft draft = new QuestionDraft();
                draft.question = entity;
                draft.material = hasMaterial ? currentMaterial : null;
                draft.parent = hasMaterial ? materialIndex.get(targetPaperId).get(currentMaterial) : null;
                List<XdQuestionOption> optionEntities = new ArrayList<>();
                if (q.getOptions() != null)
                {
                    int oi = 0;
                    for (PaperDocumentParser.ParsedOption o : q.getOptions())
                    {
                        oi++;
                        XdQuestionOption opt = new XdQuestionOption();
                        opt.setOptionKey(o.getKey());
                        // option_text 在库中为 NOT NULL，空文本用空串兜底
                        opt.setOptionText(o.getText() == null ? "" : o.getText());
                        opt.setIsCorrect(q.isCorrectOption(o.getKey()) ? "1" : "0");
                        opt.setOrderNum(oi);
                        opt.setDelFlag("0");
                        opt.setCreateBy(username);
                        opt.setCreateTime(now);
                        optionEntities.add(opt);
                    }
                }
                draft.options = optionEntities;
                draftByPaper.get(targetPaperId).add(draft);
                if (targetPaperId == 0L)
                {
                    bankContents.add(dedupKey);
                }
            }
        }
        if (processed == 0)
        {
            throw new ServiceException("没有可导入的题目");
        }
        // 材料父题只是短文，本身不计分；分值只保留在小题上，避免总分重复计算
        // 批量入库：先写材料父题拿到自增ID，再回填 parent_id 批量写题目，最后批量写选项
        for (Long targetPaperId : targetPaperIds)
        {
            List<XdQuestion> materials = materialByPaper.get(targetPaperId);
            if (!materials.isEmpty())
            {
                questionMapper.insertXdQuestionBatch(materials);
            }
            List<QuestionDraft> drafts = draftByPaper.get(targetPaperId);
            List<XdQuestion> entities = new ArrayList<>(drafts.size());
            for (QuestionDraft draft : drafts)
            {
                if (draft.parent != null && draft.parent.getQuestionId() != null)
                {
                    draft.question.setParentId(draft.parent.getQuestionId());
                }
                entities.add(draft.question);
            }
            if (!entities.isEmpty())
            {
                questionMapper.insertXdQuestionBatch(entities);
            }
            List<XdQuestionOption> options = new ArrayList<>();
            for (QuestionDraft draft : drafts)
            {
                if (draft.question.getQuestionId() == null || draft.options.isEmpty())
                {
                    continue;
                }
                for (XdQuestionOption option : draft.options)
                {
                    option.setQuestionId(draft.question.getQuestionId());
                    options.add(option);
                }
            }
            if (!options.isEmpty())
            {
                questionOptionMapper.insertXdQuestionOptionBatch(options);
            }
        }
        return insertedCount;
    }

    /** 导入过程中的题目草稿：题目实体 + 所属材料 + 待回填题目ID的选项 */
    private static class QuestionDraft
    {
        private XdQuestion question;
        private String material;
        private XdQuestion parent;
        private List<XdQuestionOption> options = new ArrayList<>();
    }

    /**
     * 直接配置题目答案。
     *
     * 客观题（单选 1 / 多选 2）的判分只认 xd_question_option.is_correct，
     * 所以这里把答案字母同步到选项标记上；填空题与主观题只保存参考答案文本。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int saveAnswer(Long questionId, String answer)
    {
        if (questionId == null)
        {
            throw new ServiceException("请先选择题目");
        }
        XdQuestion question = questionMapper.selectXdQuestionByQuestionId(questionId);
        if (question == null)
        {
            throw new ServiceException("题目不存在或已被删除");
        }
        String text = answer == null ? "" : answer.trim();
        if (!OBJECTIVE_TYPES.contains(question.getQuestionType()))
        {
            XdQuestion upd = new XdQuestion();
            upd.setQuestionId(questionId);
            upd.setAnswer(text);
            upd.setUpdateTime(DateUtils.getNowDate());
            questionMapper.updateXdQuestion(upd);
            return 0;
        }

        String keys = normalizeOptionKeys(text);
        XdQuestionOption cond = new XdQuestionOption();
        cond.setQuestionId(questionId);
        List<XdQuestionOption> options = questionOptionMapper.selectXdQuestionOptionList(cond);
        if (options.isEmpty())
        {
            throw new ServiceException("该题还没有选项：请先到「题目选项」里录入 A/B/C/D 选项，再来配正确答案");
        }
        java.util.Set<String> optionKeys = new java.util.LinkedHashSet<>();
        for (XdQuestionOption option : options)
        {
            if (option.getOptionKey() != null && !option.getOptionKey().trim().isEmpty())
            {
                optionKeys.add(option.getOptionKey().trim().toUpperCase());
            }
        }
        for (int i = 0; i < keys.length(); i++)
        {
            String key = String.valueOf(keys.charAt(i));
            if (!optionKeys.contains(key))
            {
                throw new ServiceException("答案「" + key + "」不在该题的选项范围内（可选：" + String.join("/", optionKeys) + "）");
            }
        }
        if ("1".equals(question.getQuestionType()) && keys.length() > 1)
        {
            throw new ServiceException("单选题只能有一个正确答案");
        }

        XdQuestion upd = new XdQuestion();
        upd.setQuestionId(questionId);
        upd.setAnswer(keys);
        upd.setUpdateTime(DateUtils.getNowDate());
        questionMapper.updateXdQuestion(upd);

        int marked = 0;
        java.util.Date now = DateUtils.getNowDate();
        for (XdQuestionOption option : options)
        {
            String key = option.getOptionKey() == null ? "" : option.getOptionKey().trim().toUpperCase();
            boolean correct = !key.isEmpty() && keys.indexOf(key) >= 0;
            if (correct)
            {
                marked++;
            }
            XdQuestionOption optionUpd = new XdQuestionOption();
            optionUpd.setOptionId(option.getOptionId());
            optionUpd.setIsCorrect(correct ? "1" : "0");
            optionUpd.setUpdateTime(now);
            questionOptionMapper.updateXdQuestionOption(optionUpd);
        }
        return marked;
    }

    /** 答案文本归一化：只保留字母/数字，转大写并去重，如 "a,c" -> "AC" */
    private static String normalizeOptionKeys(String answer)
    {
        if (answer == null)
        {
            return "";
        }
        String upper = answer.toUpperCase().replaceAll("[^A-Z0-9]", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < upper.length(); i++)
        {
            String key = String.valueOf(upper.charAt(i));
            if (sb.indexOf(key) < 0)
            {
                sb.append(key);
            }
        }
        return sb.toString();
    }

    /**
     * 新增题目信息
     * 
     * @param question 题目信息
     * @return 结果
     */
    @Override
    public int insertXdQuestion(XdQuestion question)
    {
        question.setCreateTime(DateUtils.getNowDate());
        return questionMapper.insertXdQuestion(question);
    }

    /**
     * 修改题目信息
     * 
     * @param question 题目信息
     * @return 结果
     */
    @Override
    public int updateXdQuestion(XdQuestion question)
    {
        question.setUpdateTime(DateUtils.getNowDate());
        return questionMapper.updateXdQuestion(question);
    }

    /**
     * 批量删除题目信息
     * 
     * @param questionIds 需要删除的题目信息主键
     * @return 结果
     */
    @Override
    public int deleteXdQuestionByQuestionIds(Long[] questionIds)
    {
        return questionMapper.deleteXdQuestionByQuestionIds(questionIds);
    }

    /**
     * 删除题目信息信息
     * 
     * @param questionId 题目信息主键
     * @return 结果
     */
    @Override
    public int deleteXdQuestionByQuestionId(Long questionId)
    {
        return questionMapper.deleteXdQuestionByQuestionId(questionId);
    }

    /** 读取当前学段与科目的卷面模板大题；未配置模板时返回空列表 */
    private List<XdPaperTemplateItem> loadTemplateSections(String stage, String courseName)
    {
        if (courseName == null || courseName.trim().isEmpty())
        {
            return new ArrayList<>();
        }
        XdPaperTemplate template = paperTemplateService.selectTemplateBySubject(stage, courseName.trim());
        if (template == null || template.getItems() == null)
        {
            return new ArrayList<>();
        }
        return template.getItems();
    }

    /**
     * 按卷面大题标题把导入题目归到模板大题（所有科目通用）：
     * 如「一、现代文阅读Ⅰ」归到「阅读Ⅰ」，「（二）文言文阅读」归到「阅读Ⅲ」，
     * 「二、实验与探究题」归到「实验与探究题」，「三、解答题（一）」归到「解答题一」。
     * 实在无法判断时才用清洗后的大题标题兜底。
     */
    private String resolveSectionTag(PaperDocumentParser.ParsedQuestion q, List<XdPaperTemplateItem> items)
    {
        String raw = q.getSection() == null ? "" : q.getSection().trim();
        String heading = normalizeSectionName(raw);
        if (heading.isEmpty())
        {
            // 试卷没有可识别的大题标题时，同样按题序推断，避免各科题目都堆进「试卷导入」
            XdPaperTemplateItem byNo = findSectionByQuestionNo(q.getQuestionNo(), items);
            return byNo == null ? FALLBACK_TAG : tagOf(byNo);
        }
        // 1) 标题里直接包含模板大题名（取最长匹配，避免「单项选择题」被「选择题」抢走）
        XdPaperTemplateItem best = null;
        int bestLen = 0;
        for (XdPaperTemplateItem item : items)
        {
            String core = normalizeSectionName(item.getSectionName());
            if (!core.isEmpty() && heading.contains(core) && core.length() > bestLen)
            {
                best = item;
                bestLen = core.length();
            }
        }
        if (best != null)
        {
            return tagOf(best);
        }
        // 2) 语文卷的副标题常写成「现代文阅读Ⅰ/Ⅱ」这类不带模板全名的写法
        if (heading.contains("现代文阅读"))
        {
            boolean second = heading.contains("二") || heading.contains("2");
            XdPaperTemplateItem item = findSectionItem(items, second ? "阅读Ⅱ" : "阅读Ⅰ");
            if (item == null)
            {
                item = findSectionItem(items, "现代文阅读");
            }
            if (item != null)
            {
                return tagOf(item);
            }
        }
        // 3) 各科目常见大题说法 → 模板大题名
        for (String[] rule : SECTION_ALIASES)
        {
            if (!heading.contains(rule[0]))
            {
                continue;
            }
            for (int i = 1; i < rule.length; i++)
            {
                XdPaperTemplateItem item = findSectionItem(items, rule[i]);
                if (item != null)
                {
                    return tagOf(item);
                }
            }
        }
        // 4) 通用兜底：按卷面题序推断。大题标题只有上级名（如英语「第三部分 语言运用」
        //    下的完形填空/语法填空）时，用模板各小题量累计位置定位到细分大题，对所有科目同样适用
        XdPaperTemplateItem byNo = findSectionByQuestionNo(q.getQuestionNo(), items);
        if (byNo != null)
        {
            return tagOf(byNo);
        }
        // 5) 通用兜底：挑与卷面标题最长公共子串最长的模板大题（覆盖未预置说法的科目）
        best = null;
        int bestScore = 1;
        for (XdPaperTemplateItem item : items)
        {
            String core = normalizeSectionName(item.getSectionName());
            if (core.isEmpty())
            {
                continue;
            }
            int score = longestCommonSubstring(heading, core);
            if (score > bestScore)
            {
                bestScore = score;
                best = item;
            }
        }
        if (best != null)
        {
            return tagOf(best);
        }
        // 6) 实在匹配不到，用清洗后的大题标题，避免所有科目都堆进「试卷导入」
        String cleaned = cleanSectionName(raw);
        return cleaned.isEmpty() ? FALLBACK_TAG : cleaned;
    }

    /**
     * 按题号在模板大题中的位置推断所属大题：模板按卷面顺序排列，
     * 用各小题量累计得到每个题号落在哪个大题里。
     * 只在大题标题匹配不到细分大题时兜底，规则对所有科目一致。
     */
    private XdPaperTemplateItem findSectionByQuestionNo(String questionNo, List<XdPaperTemplateItem> items)
    {
        if (items == null || items.isEmpty() || questionNo == null)
        {
            return null;
        }
        int no;
        try
        {
            no = Integer.parseInt(questionNo.trim());
        }
        catch (Exception ignored)
        {
            return null;
        }
        List<XdPaperTemplateItem> ordered = new ArrayList<>(items);
        ordered.sort(Comparator.comparingInt(item -> item.getOrderNum() == null ? Integer.MAX_VALUE : item.getOrderNum()));
        int from = 1;
        for (XdPaperTemplateItem item : ordered)
        {
            Integer count = item.getQuestionCount();
            if (count == null || count <= 0)
            {
                continue;
            }
            int to = from + count - 1;
            if (no >= from && no <= to)
            {
                return item;
            }
            from = to + 1;
        }
        return null;
    }

    /** 按（归一化后的）名称在模板大题中查找，找不到返回 null */
    private XdPaperTemplateItem findSectionItem(List<XdPaperTemplateItem> items, String sectionName)
    {
        String target = normalizeSectionName(sectionName);
        if (target.isEmpty())
        {
            return null;
        }
        for (XdPaperTemplateItem item : items)
        {
            if (target.equals(normalizeSectionName(item.getSectionName())))
            {
                return item;
            }
        }
        return null;
    }

    /** 模板大题对应的题库 tag：优先用配置的 question_tag，未配置或误填指导语时用大题名 */
    private String tagOf(XdPaperTemplateItem item)
    {
        return item.getEffectiveTag();
    }

    /** 英语试卷的细分题型，已经是这类标签时不再调整 */
    private static final Set<String> ENGLISH_FINE_TAGS = new HashSet<>(
            Arrays.asList("听力", "阅读理解", "七选五", "完形填空", "语法填空", "书面表达", "读后续写"));

    /**
     * 英语卷的题型细分：导入文档常只给到「第一部分听力 / 第二部分 阅读 / 第三部分 语言运用 /
     * 第四部分 写作」这类上级大题，这里按小题内容判断具体题型，与组卷页的内置七类模板对齐。
     */
    private String refineEnglishTag(String tag, PaperDocumentParser.ParsedQuestion q)
    {
        if (tag == null || tag.trim().isEmpty() || ENGLISH_FINE_TAGS.contains(tag.trim()))
        {
            return tag;
        }
        String key = normalizeSectionName(tag);
        String text = (q.getMaterial() == null ? "" : q.getMaterial()) + " "
                + (q.getContent() == null ? "" : q.getContent());
        if (key.contains("听力"))
        {
            return "听力";
        }
        if (key.contains("阅读"))
        {
            boolean seven = text.contains("七选五") || text.contains("从短文后的选项中")
                    || text.contains("选项中选出能填入空白处")
                    || (q.getOptions() != null && q.getOptions().size() == 7);
            return seven ? "七选五" : "阅读理解";
        }
        if (key.contains("语言运用") || key.contains("语言知识"))
        {
            boolean grammar = text.contains("语法填空") || text.contains("括号内")
                    || text.contains("填入1个适当的单词");
            return grammar ? "语法填空" : "完形填空";
        }
        if (key.contains("写作") || key.contains("书面表达"))
        {
            boolean continuation = text.contains("读后续写") || text.contains("续写");
            return continuation ? "读后续写" : "书面表达";
        }
        return tag;
    }

    /**
     * 归一化大题标题：去掉「一、」「第X部分」「（一）」等序号、去掉分值说明括号、
     * 把全角罗马数字转成中文数字，并去掉空白和标点，便于各科目模板名比对。
     */
    private static String normalizeSectionName(String name)
    {
        if (name == null)
        {
            return "";
        }
        String s = name.trim();
        s = s.replaceAll("^第[一二三四五六七八九十]+[部分节卷][\\s\\u3000]*", "");
        s = s.replaceAll("^[一二三四五六七八九十]+[、.．][\\s\\u3000]*", "");
        s = s.replaceAll("^[（(][一二三四五六七八九十]+[）)][\\s\\u3000]*", "");
        // 带分值/小题说明的括号整段去掉，如「（共10分）」「（本题共5小题）」
        s = s.replaceAll("[（(][^）)]*(?:分|小题|本题)[^）)]*[）)]", "");
        // 末尾的「（一）」转成后缀，便于和「解答题一」这类模板大题名对齐
        s = s.replaceAll("[（(]([一二三四五六七八九十]+)[）)]$", "$1");
        // 全角罗马数字转中文数字（语文的阅读Ⅰ/Ⅱ/Ⅲ/Ⅳ）
        s = s.replace('Ⅰ', '一').replace('Ⅱ', '二').replace('Ⅲ', '三').replace('Ⅳ', '四')
                .replace('Ⅴ', '五').replace('Ⅵ', '六').replace('Ⅶ', '七').replace('Ⅷ', '八')
                .replace('Ⅸ', '九').replace('Ⅹ', '十');
        s = s.replaceAll("[\\s\\u3000、，,。.；;：:（）()【】\\[\\]]", "");
        return s;
    }

    /** 两个字符串的最长公共子串长度 */
    private static int longestCommonSubstring(String a, String b)
    {
        if (a == null || b == null || a.isEmpty() || b.isEmpty())
        {
            return 0;
        }
        int[] prev = new int[b.length() + 1];
        int best = 0;
        for (int i = 1; i <= a.length(); i++)
        {
            int[] cur = new int[b.length() + 1];
            for (int j = 1; j <= b.length(); j++)
            {
                if (a.charAt(i - 1) == b.charAt(j - 1))
                {
                    cur[j] = prev[j - 1] + 1;
                    if (cur[j] > best)
                    {
                        best = cur[j];
                    }
                }
            }
            prev = cur;
        }
        return best;
    }

    /** 去掉大题标题前的序号与括号说明 */
    private String cleanSectionName(String heading)
    {
        String cleaned = heading
                .replaceAll("^[一二三四五六七八九十]+、", "")
                .replaceAll("^（[^）]*）", "")
                .replaceAll("\\([^)]*\\)", "")
                .replaceAll("（[^）]*）", "")
                .replaceAll("[（(][^）)]*[分）)]", "")
                .trim();
        return cleaned;
    }
}

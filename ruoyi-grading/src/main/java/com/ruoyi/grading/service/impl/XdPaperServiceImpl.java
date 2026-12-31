package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Date;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.grading.mapper.XdPaperMapper;
import com.ruoyi.grading.mapper.XdPaperSectionMapper;
import com.ruoyi.grading.mapper.XdQuestionMapper;
import com.ruoyi.grading.mapper.XdQuestionOptionMapper;
import com.ruoyi.grading.mapper.XdExamMapper;
import com.ruoyi.grading.mapper.XdExamCourseMapper;
import com.ruoyi.grading.mapper.XdCourseMapper;
import com.ruoyi.grading.mapper.XdClassMapper;
import com.ruoyi.grading.mapper.XdStudentMapper;
import com.ruoyi.grading.mapper.XdExamClassMapper;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.domain.PaperComposeFlow;
import com.ruoyi.grading.domain.XdClass;
import com.ruoyi.grading.domain.XdStudent;
import com.ruoyi.grading.domain.XdExamClass;
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.domain.XdCourse;
import com.ruoyi.grading.domain.XdExam;
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.domain.XdPaperGrade;
import com.ruoyi.grading.domain.XdPaperSection;
import com.ruoyi.grading.domain.XdPaperTemplate;
import com.ruoyi.grading.domain.XdPaperTemplateItem;
import com.ruoyi.grading.doc.PaperDocumentParser;
import com.ruoyi.grading.domain.XdQuestion;
import com.ruoyi.grading.domain.XdQuestionOption;
import com.ruoyi.grading.service.IXdPaperService;
import com.ruoyi.grading.service.IXdPaperTemplateService;

/**
 * 试卷模板Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdPaperServiceImpl implements IXdPaperService 
{
    @Autowired
    private XdPaperMapper paperMapper;

    @Autowired
    private XdQuestionMapper questionMapper;

    @Autowired
    private XdQuestionOptionMapper questionOptionMapper;

    @Autowired
    private XdPaperSectionMapper paperSectionMapper;

    @Autowired
    private XdExamMapper examMapper;

    @Autowired
    private XdExamCourseMapper examCourseMapper;

    @Autowired
    private XdCourseMapper courseMapper;

    @Autowired
    private XdClassMapper classMapper;

    @Autowired
    private XdStudentMapper studentMapper;

    @Autowired
    private XdExamClassMapper examClassMapper;

    @Autowired
    private XdStudentExamMapper studentExamMapper;

    @Autowired
    private IXdPaperTemplateService templateService;

    /**
     * 非题目数据：真题导入时把「卷首说明 / 注意事项」等文字误存成了题目，
     * 统一落在 tag=试题 下，组卷时必须排除，否则会把说明文字当题目抽进试卷。
     */
    private static final Set<String> NON_QUESTION_TAGS = new LinkedHashSet<>(
            Arrays.asList("试题", "卷首说明", "注意事项", "试卷说明"));

    /**
     * 历史导入遗留的「大题」标签：旧版本导入时统一打成了「试卷导入」，
     * 这类题目没有卷面大题信息，不再作为独立大题展示，避免智能组卷里多出该统计卡片。
     */
    private static final Set<String> LEGACY_SECTION_TAGS = new LinkedHashSet<>(
            Arrays.asList("试卷导入"));

    /** 组卷支持的题型顺序：单选/多选/填空/简答 */
    private static final String[] COMPOSE_TYPES = {"1", "2", "3", "4"};

    /** 难度：易/中/难 */
    private static final String[] DIFFICULTIES = {"1", "2", "3"};

    /**
     * 高考模板：各科目卷面大题及其题量，智能抽题时按此预填各大题抽题数量。
     * 与各科高考模拟卷的卷面结构保持一致（语文 24 题、数学 19 题、英语 67 题等）。
     */
    private static final Map<String, Map<String, Integer>> GAOKAO_TEMPLATE = new LinkedHashMap<>();
    static
    {
        GAOKAO_TEMPLATE.put("语文", template("阅读Ⅰ", 5, "阅读Ⅱ", 4, "阅读Ⅲ", 5, "阅读Ⅳ", 2, "语言文字运用", 5, "写作", 1));
        GAOKAO_TEMPLATE.put("数学", template("单选题", 8, "多选题", 3, "填空题", 3, "解答题", 5));
        GAOKAO_TEMPLATE.put("英语", template("听力", 20, "阅读理解", 15, "七选五", 5, "完形填空", 15, "语法填空", 10, "书面表达", 1, "读后续写", 1));
        GAOKAO_TEMPLATE.put("物理", template("选择题", 7, "多选题", 3, "实验题", 2, "计算题", 3));
        GAOKAO_TEMPLATE.put("化学", template("选择题", 14, "非选择题", 4));
        GAOKAO_TEMPLATE.put("生物", template("单项选择题", 12, "多项选择题", 4, "非选择题", 5));
        GAOKAO_TEMPLATE.put("道德与法治", template("选择题", 16, "主观题", 4));
        GAOKAO_TEMPLATE.put("历史", template("选择题", 16, "材料分析题", 3));
        GAOKAO_TEMPLATE.put("地理", template("选择题", 16, "综合题", 3));
    }

    /** 按「大题名, 题量」成对参数构建模板 */
    private static Map<String, Integer> template(Object... pairs)
    {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2)
        {
            map.put((String) pairs[i], (Integer) pairs[i + 1]);
        }
        return map;
    }

    /**
     * 初中（中考）模板：按试卷绑定年级判定为初中学段时使用。
     * 结构与题量以 2026 年江西省中考真卷为准（语文 26、数学 23、英语 83、物理 21、
     * 化学 20、生物 25、地理 28、道德与法治 23、历史 24）。
     * 数学解答题按卷面「解答题一/二/三/四」命名。
     */
    private static final Map<String, Map<String, Integer>> ZHONGKAO_TEMPLATE = new LinkedHashMap<>();
    static
    {
        ZHONGKAO_TEMPLATE.put("语文", template("语言文字运用", 6, "古代诗文阅读", 7, "现代文阅读", 9, "名著阅读", 3, "写作", 1));
        ZHONGKAO_TEMPLATE.put("数学", template("单项选择题", 6, "填空题", 6, "解答题一", 5, "解答题二", 3, "解答题三", 2, "解答题四", 1));
        ZHONGKAO_TEMPLATE.put("英语", template("听力理解", 20, "单项填空", 8, "完形填空", 26, "阅读理解", 23, "补全对话", 5, "书面表达", 1));
        ZHONGKAO_TEMPLATE.put("物理", template("填空题", 8, "选择题", 6, "计算题", 3, "实验与探究题", 4));
        ZHONGKAO_TEMPLATE.put("化学", template("单项选择题", 10, "选择填充题", 3, "填空与说明题", 4, "实验与探究题", 2, "综合计算题", 1));
        ZHONGKAO_TEMPLATE.put("生物", template("单项选择题", 20, "综合题", 5));
        ZHONGKAO_TEMPLATE.put("道德与法治", template("单项选择题", 18, "简要回答", 2, "概括与评析", 1, "探究与实践", 2));
        ZHONGKAO_TEMPLATE.put("历史", template("单项选择题", 20, "综合题", 4));
        ZHONGKAO_TEMPLATE.put("地理", template("单项选择题", 24, "综合题", 4));
    }

    /** 学段模板：学段 → 科目 → （大题名 → 题量），高中用高考模板，初中用中考模板 */
    private static final Map<String, Map<String, Map<String, Integer>>> STAGE_TEMPLATES = new LinkedHashMap<>();
    static
    {
        STAGE_TEMPLATES.put("高中", GAOKAO_TEMPLATE);
        STAGE_TEMPLATES.put("初中", ZHONGKAO_TEMPLATE);
    }

    /** 未绑定年级时的默认学段 */
    private static final String DEFAULT_STAGE = "高中";

    /**
     * 题库统计
     */
    @Override
    public Map<String, Object> getBankStats(Long paperId, String category, String tag)
    {
        // 科目限定：试卷已绑定科目时，题库统计与抽题只能用该科目
        String subject = resolveSubject(paperId);
        String fixedCategory = subject != null ? subject : category;
        // 学段限定：按试卷绑定年级判定（初中/高中），题库按学段隔离
        String stage = resolveStage(paperId);

        // 分类、标签选项（限定科目与学段）
        XdQuestion allCond = new XdQuestion();
        allCond.setCategory(fixedCategory);
        allCond.setStage(stage);
        List<XdQuestion> allBank = questionMapper.selectQuestionBankList(allCond);
        List<String> categories = new ArrayList<>();
        List<String> tags = new ArrayList<>();
        for (XdQuestion q : allBank)
        {
            if (q.getCategory() != null && !categories.contains(q.getCategory()))
            {
                categories.add(q.getCategory());
            }
            if (q.getTag() != null && !q.getTag().trim().isEmpty()
                    && !isNonQuestionTag(q.getTag()) && !isLegacySectionTag(q.getTag()) && !tags.contains(q.getTag()))
            {
                tags.add(q.getTag());
            }
        }
        // 大题选项按各科卷面顺序排列：按模板中题库 tag 的先后，未命中时回退到内置顺序
        final List<String> tagOrder = templateTagOrder(stage, subject);
        tags.sort(Comparator.comparingInt(n -> {
            int idx = tagOrder.indexOf(n);
            return idx >= 0 ? idx : sectionRank(n, stage);
        }));

        // 按筛选条件统计各题型、各难度可用数量
        XdQuestion cond = new XdQuestion();
        cond.setCategory(fixedCategory);
        cond.setStage(stage);
        cond.setTag(tag);
        List<XdQuestion> bank = questionMapper.selectQuestionBankList(cond);
        Map<String, Integer> typeCounts = new LinkedHashMap<>();
        for (String t : COMPOSE_TYPES)
        {
            typeCounts.put(t, 0);
        }
        Map<String, Integer> diffCounts = new LinkedHashMap<>();
        for (String d : DIFFICULTIES)
        {
            diffCounts.put(d, 0);
        }
        for (XdQuestion q : bank)
        {
            if (isNonQuestionTag(q.getTag()))
            {
                continue;
            }
            typeCounts.computeIfPresent(q.getQuestionType(), (k, v) -> v + 1);
            diffCounts.computeIfPresent(q.getDifficulty(), (k, v) -> v + 1);
        }

        Map<String, Object> result = new HashMap<>();
        // 题库按 tag 统计可用小题数（复合题按子题数计）：模板大题可映射到同一 tag
        Map<String, Integer> tagCounts = new HashMap<>();
        List<Map<String, Object>> unitRows = questionMapper.selectBankSectionUnits(fixedCategory, stage);
        for (Map<String, Object> row : unitRows)
        {
            Object rowTag = row.get("tag");
            if (rowTag == null || String.valueOf(rowTag).trim().isEmpty())
            {
                continue;
            }
            tagCounts.put(String.valueOf(rowTag).trim(), toInt(row.get("units")));
        }
        if (tagCounts.isEmpty())
        {
            for (XdQuestion q : allBank)
            {
                if (q.getTag() != null && !q.getTag().trim().isEmpty())
                {
                    tagCounts.merge(q.getTag().trim(), 1, Integer::sum);
                }
            }
        }
        // 固定模板：按「学段 + 科目」取数据库中的卷面结构（xd_paper_template）
        XdPaperTemplate template = loadTemplate(stage, subject);
        // 卷面大题 → 可用题数；模板大题即使题库暂无题目也要展示，保证卷面结构完整
        Map<String, Integer> sectionCounts = new LinkedHashMap<>();
        Map<String, String> sectionTagMap = new LinkedHashMap<>();
        // 模板大题已覆盖的题库 tag：这些 tag 不再单独作为可选题出现，避免同一大题显示两遍
        Set<String> coveredTags = new LinkedHashSet<>();
        if (template != null && template.getItems() != null)
        {
            for (XdPaperTemplateItem item : template.getItems())
            {
                String name = item.getSectionName();
                if (name == null || name.trim().isEmpty() || sectionCounts.containsKey(name))
                {
                    continue;
                }
                String sectionTag = effectiveTag(item);
                sectionCounts.put(name, tagCounts.getOrDefault(sectionTag, 0));
                coveredTags.add(sectionTag);
                if (!sectionTag.equals(name))
                {
                    sectionTagMap.put(name, sectionTag);
                }
            }
        }
        // 题库中不属于模板的大题也保留，便于老师临时加题
        for (String t : tags)
        {
            if (!sectionCounts.containsKey(t) && !coveredTags.contains(t) && !isNonQuestionTag(t)
                    && !isLegacySectionTag(t))
            {
                sectionCounts.put(t, tagCounts.getOrDefault(t, 0));
            }
        }
        result.put("sectionCounts", sectionCounts);
        result.put("sectionTagMap", sectionTagMap);
        // 模板默认题量：按模板大题题量预填，题库不足时按实际可用数收窄（保持可调整）
        Map<String, Integer> sectionDefaults = new LinkedHashMap<>();
        if (template != null && template.getItems() != null)
        {
            for (XdPaperTemplateItem item : template.getItems())
            {
                if (item.getSectionName() == null || item.getQuestionCount() == null || item.getQuestionCount() <= 0)
                {
                    continue;
                }
                Integer available = sectionCounts.get(item.getSectionName());
                int target = available == null ? 0 : Math.min(item.getQuestionCount(), available);
                if (target > 0)
                {
                    sectionDefaults.put(item.getSectionName(), target);
                }
            }
        }
        result.put("sectionDefaults", sectionDefaults);
        result.put("template", template);
        result.put("stage", stage);
        result.put("categories", categories);
        result.put("tags", tags);
        result.put("typeCounts", typeCounts);
        result.put("diffCounts", diffCounts);
        result.put("subject", subject);
        return result;
    }

    /**
     * 读取「学段 + 科目」的固定模板：优先数据库模板，未配置时回退到内置常量，
     * 保证模板表尚未初始化时组卷仍可用。
     */
    private XdPaperTemplate loadTemplate(String stage, String subject)
    {
        if (subject == null || subject.trim().isEmpty())
        {
            return null;
        }
        XdPaperTemplate template = templateService.selectTemplateBySubject(stage, subject);
        if (template != null && template.getItems() != null && !template.getItems().isEmpty())
        {
            return template;
        }
        return syntheticTemplate(stage, subject);
    }

    /**
     * 用内置常量合成模板（数据库模板缺失时的兜底），仅含大题名与题量
     */
    private XdPaperTemplate syntheticTemplate(String stage, String subject)
    {
        Map<String, Map<String, Integer>> stageTemplate = STAGE_TEMPLATES.get(stage);
        Map<String, Integer> counts = stageTemplate == null ? null : stageTemplate.get(subject);
        if (counts == null || counts.isEmpty())
        {
            return null;
        }
        XdPaperTemplate template = new XdPaperTemplate();
        template.setTemplateName("内置" + stage + subject + "模板");
        template.setStage(stage);
        template.setCourseName(subject);
        template.setVerified("0");
        template.setPaperSize("A3");
        List<XdPaperTemplateItem> items = new ArrayList<>();
        int order = 0;
        for (Map.Entry<String, Integer> entry : counts.entrySet())
        {
            order++;
            XdPaperTemplateItem item = new XdPaperTemplateItem();
            item.setSectionName(entry.getKey());
            item.setQuestionCount(entry.getValue());
            item.setOrderNum(order);
            item.setQuestionType("6");
            items.add(item);
        }
        template.setItems(items);
        return template;
    }

    /**
     * 模板大题在卷面上的顺序；无模板时返回内置顺序
     */
    private List<String> templateSectionOrder(String stage, String subject)
    {
        XdPaperTemplate template = loadTemplate(stage, subject);
        List<String> names = new ArrayList<>();
        if (template != null && template.getItems() != null)
        {
            for (XdPaperTemplateItem item : template.getItems())
            {
                if (item.getSectionName() != null && !names.contains(item.getSectionName()))
                {
                    names.add(item.getSectionName());
                }
            }
        }
        if (names.isEmpty())
        {
            names.addAll(Arrays.asList(sectionOrder(stage)));
        }
        return names;
    }

    /**
     * 模板大题按卷面顺序对应的题库 tag 列表
     */
    private List<String> templateTagOrder(String stage, String subject)
    {
        XdPaperTemplate template = loadTemplate(stage, subject);
        List<String> tags = new ArrayList<>();
        if (template != null && template.getItems() != null)
        {
            for (XdPaperTemplateItem item : template.getItems())
            {
                String tag = effectiveTag(item);
                if (!tag.isEmpty() && !tags.contains(tag))
                {
                    tags.add(tag);
                }
            }
        }
        return tags;
    }

    /** 一次查出题库各顶层题的小题数（组卷用，替代逐题统计） */
    private Map<Long, Integer> loadBankChildCounts(String category, String stage)
    {
        Map<Long, Integer> counts = new HashMap<>();
        List<Map<String, Object>> rows = questionMapper.selectChildCounts(category, stage);
        if (rows == null)
        {
            return counts;
        }
        for (Map<String, Object> row : rows)
        {
            Object parentId = row.get("parentId");
            Object childCount = row.get("childCount");
            if (parentId != null && childCount != null)
            {
                counts.put(Long.valueOf(String.valueOf(parentId)), Integer.valueOf(String.valueOf(childCount)));
            }
        }
        return counts;
    }

    /**
     * 组卷抽题单元：一篇材料及其小题为一组；没有材料正文的大题（如七选五、语法填空）
     * 按同一次导入的题目归为一组，保证一篇材料下的题目整组入卷、顺序不变。
     */
    private static class ComposeUnit
    {
        private List<XdQuestion> questions = new ArrayList<>();
        private int weight;
        private String difficulty;
    }

    /**
     * 把题库顶层题整理成抽题单元：
     * 有大题材料时只按「材料+小题」成组；否则同一次导入、同一大题的零散小题成一组。
     */
    private List<ComposeUnit> buildComposeUnits(List<XdQuestion> pool, boolean hasMaterialGroup,
            Map<Long, Integer> childCounts)
    {
        List<ComposeUnit> units = new ArrayList<>();
        if (hasMaterialGroup)
        {
            for (XdQuestion q : pool)
            {
                int childCount = childCounts.getOrDefault(q.getQuestionId(), 0);
                if (PaperDocumentParser.TYPE_MATERIAL.equals(q.getQuestionType()) && childCount > 0)
                {
                    ComposeUnit unit = new ComposeUnit();
                    unit.questions.add(q);
                    // 材料父题本身不占小题数，只按其下小题计
                    unit.weight = childCount;
                    unit.difficulty = q.getDifficulty();
                    units.add(unit);
                }
            }
            return units;
        }
        // 无材料的大题：一篇短文挖多个空（七选五、语法填空）时，同一次导入的空格题属于同一篇短文，
        // 按导入批次成组；其余题目各自成组，保持原来的逐题抽取方式
        Map<String, ComposeUnit> batchUnits = new LinkedHashMap<>();
        for (XdQuestion q : pool)
        {
            if (q.getContent() == null || !BLANK_STEM.matcher(q.getContent().trim()).find())
            {
                ComposeUnit single = new ComposeUnit();
                single.questions.add(q);
                single.weight = 1;
                single.difficulty = q.getDifficulty();
                units.add(single);
                continue;
            }
            // 同一次导入的题目创建时间相同；缺少创建时间的老数据各自成组，避免把不同短文混在一起
            String batch = q.getCreateTime() == null ? "q" + q.getQuestionId() : String.valueOf(q.getCreateTime());
            String key = batch + '|' + q.getCategory() + '|'
                    + q.getStage() + '|' + q.getTag() + '|' + q.getQuestionType();
            ComposeUnit unit = batchUnits.get(key);
            if (unit == null)
            {
                unit = new ComposeUnit();
                unit.difficulty = q.getDifficulty();
                batchUnits.put(key, unit);
            }
            unit.questions.add(q);
            unit.weight++;
        }
        for (ComposeUnit unit : batchUnits.values())
        {
            // 组内按题库原顺序排，抽中后整组照原顺序入卷
            unit.questions.sort(Comparator
                    .comparingInt((XdQuestion q) -> q.getOrderNum() == null ? Integer.MAX_VALUE : q.getOrderNum())
                    .thenComparingLong(XdQuestion::getQuestionId));
            units.add(unit);
        }
        return units;
    }

    /** 短文挖空题：七选五「从短文后的选项中选出可以填入第 X 空」、语法填空「第 X 空：…」 */
    private static final Pattern BLANK_STEM = Pattern.compile(
            "^(第\\s*\\d+\\s*空|从短文后的选项中选出可以填入第\\s*\\d+\\s*空)");

    /**
     * 是否为「非题目」数据（真题卷首说明等），组卷时应排除
     */
    private boolean isNonQuestionTag(String tag)
    {
        return tag != null && NON_QUESTION_TAGS.contains(tag.trim());
    }

    /**
     * 是否为历史导入遗留的大题标签（如「试卷导入」），组卷统计时不再单独展示
     */
    private boolean isLegacySectionTag(String tag)
    {
        return tag != null && LEGACY_SECTION_TAGS.contains(tag.trim());
    }

    /**
     * 模板大题对应的题库 tag：未单独配置时直接用卷面大题名
     */
    private String effectiveTag(XdPaperTemplateItem item)
    {
        if (item == null)
        {
            return "";
        }
        return item.getEffectiveTag();
    }

    /**
     * 按模板取某个大题的配置
     */
    private XdPaperTemplateItem templateItem(XdPaperTemplate template, String sectionName)
    {
        if (template == null || template.getItems() == null || sectionName == null)
        {
            return null;
        }
        for (XdPaperTemplateItem item : template.getItems())
        {
            if (sectionName.equals(item.getSectionName()))
            {
                return item;
            }
        }
        return null;
    }

    /**
     * 智能组卷
     */
    @Override
    @Transactional
    public Map<String, Object> autoCompose(Long paperId, Map<String, Object> params)
    {
        XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
        if (paper == null)
        {
            throw new ServiceException("试卷不存在");
        }
        String category = (String) params.get("category");
        String tag = (String) params.get("tag");
        // 科目限定：试卷已绑定科目时，只从该科目的题库抽题
        String subject = resolveSubject(paperId);
        if (subject != null)
        {
            category = subject;
        }
        Map<String, Object> typeCountsRaw = (Map<String, Object>) params.get("typeCounts");
        Map<String, Object> sectionCountsRaw = (Map<String, Object>) params.get("sectionCounts");
        Map<String, Object> diffCountsRaw = (Map<String, Object>) params.get("diffCounts");
        // 卷面大题名 → 题库 tag（模板中配置的映射，未传时按同名匹配）
        Map<String, Object> sectionTagMapRaw = (Map<String, Object>) params.get("sectionTagMap");
        Map<String, String> sectionTagMap = new HashMap<>();
        if (sectionTagMapRaw != null)
        {
            for (Map.Entry<String, Object> entry : sectionTagMapRaw.entrySet())
            {
                if (entry.getKey() != null && entry.getValue() != null && !String.valueOf(entry.getValue()).trim().isEmpty())
                {
                    sectionTagMap.put(entry.getKey(), String.valueOf(entry.getValue()).trim());
                }
            }
        }

        // 按「大题」（题库 tag）抽题：每个大题填写的数量即该大题的抽题数
        Map<String, Integer> sectionCounts = new LinkedHashMap<>();
        int total = 0;
        if (sectionCountsRaw != null)
        {
            for (Map.Entry<String, Object> entry : sectionCountsRaw.entrySet())
            {
                String name = entry.getKey();
                int n = toInt(entry.getValue());
                if (name != null && !name.trim().isEmpty() && n > 0)
                {
                    sectionCounts.put(name, n);
                    total += n;
                }
            }
        }
        boolean bySection = total > 0;

        // 未按大题抽题时，兼容按题型抽题
        Map<String, Integer> typeCounts = new LinkedHashMap<>();
        if (!bySection)
        {
            for (String t : COMPOSE_TYPES)
            {
                int n = toInt(typeCountsRaw == null ? null : typeCountsRaw.get(t));
                typeCounts.put(t, n);
                total += n;
            }
        }
        if (total == 0)
        {
            throw new ServiceException("请至少为一个大题填写抽题数量");
        }
        Map<String, Integer> diffCounts = new LinkedHashMap<>();
        int diffTotal = 0;
        for (String d : DIFFICULTIES)
        {
            int n = toInt(diffCountsRaw == null ? null : diffCountsRaw.get(d));
            diffCounts.put(d, n);
            diffTotal += n;
        }
        if (diffTotal > total)
        {
            throw new ServiceException("难度分布总数不能超过总题数");
        }

        // 按大题（或题型）抽题，并尽量满足难度分布
        Random random = new Random();
        List<XdQuestion> picked = new ArrayList<>();
        // 多个卷面大题可能映射到同一题库 tag，按题目ID去重，避免同题重复入卷
        Set<Long> pickedIds = new LinkedHashSet<>();
        List<String> groups = bySection ? new ArrayList<>(sectionCounts.keySet()) : Arrays.asList(COMPOSE_TYPES);
        // 题库各顶层题的小题数一次性查出，避免远程库下逐题统计
        Map<Long, Integer> childCounts = loadBankChildCounts(category, resolveStage(paperId));
        for (String g : groups)
        {
            int n = bySection ? sectionCounts.get(g) : typeCounts.get(g);
            if (n <= 0)
            {
                continue;
            }
            XdQuestion cond = new XdQuestion();
            if (bySection)
            {
                // 卷面大题名按模板映射到题库 tag
                String sectionTag = sectionTagMap.containsKey(g) ? sectionTagMap.get(g) : g;
                cond.setTag(sectionTag);
            }
            else
            {
                cond.setQuestionType(g);
                cond.setTag(tag);
            }
            cond.setCategory(category);
            cond.setStage(resolveStage(paperId));
            List<XdQuestion> pool = questionMapper.selectQuestionBankList(cond);
            // 抽题只针对顶层题，复合题的子题随父题一并复制；已抽中的题不再重复抽取
            List<XdQuestion> topPool = new ArrayList<>();
            for (XdQuestion q : pool)
            {
                if (isTopLevel(q) && !pickedIds.contains(q.getQuestionId()))
                {
                    topPool.add(q);
                }
            }
            pool = topPool;
            // 该大题下已有「材料+小题」的成组题目时，只按材料组抽题：
            // 避免把没有材料正文的孤立阅读题单独抽进卷面
            boolean hasMaterialGroup = false;
            for (XdQuestion q : pool)
            {
                if (PaperDocumentParser.TYPE_MATERIAL.equals(q.getQuestionType())
                        && childCounts.getOrDefault(q.getQuestionId(), 0) > 0)
                {
                    hasMaterialGroup = true;
                    break;
                }
            }
            // 抽题单元：一篇材料连同其小题为一组；没有材料正文的大题（如七选五、语法填空）
            // 按同一次导入的题目成组。整组入卷，保证一篇材料下的题目不被拆开、也不与其他材料混排
            List<ComposeUnit> units = buildComposeUnits(pool, hasMaterialGroup, childCounts);
            int availableUnits = 0;
            for (ComposeUnit unit : units)
            {
                availableUnits += unit.weight;
            }
            if (availableUnits < n)
            {
                throw new ServiceException((bySection ? g : typeName(g)) + "题库数量不足：需要 " + n + " 小题，题库可用 " + availableUnits + " 小题");
            }
            Collections.shuffle(units, random);

            // 先按剩余难度配额挑选（小题累计到 n 为止）
            List<ComposeUnit> chosen = new ArrayList<>();
            int unitsUsed = 0;
            for (String d : DIFFICULTIES)
            {
                if (unitsUsed >= n)
                {
                    break;
                }
                int quota = diffCounts.get(d);
                if (quota <= 0)
                {
                    continue;
                }
                int take = 0;
                for (ComposeUnit unit : units)
                {
                    if (take >= quota || unitsUsed >= n)
                    {
                        break;
                    }
                    if (chosen.contains(unit) || !d.equals(unit.difficulty))
                    {
                        continue;
                    }
                    chosen.add(unit);
                    unitsUsed += unit.weight;
                    take++;
                }
                diffCounts.put(d, quota - take);
            }
            // 剩余数量不限难度补齐
            for (ComposeUnit unit : units)
            {
                if (unitsUsed >= n)
                {
                    break;
                }
                if (!chosen.contains(unit))
                {
                    chosen.add(unit);
                    unitsUsed += unit.weight;
                }
            }
            for (ComposeUnit unit : chosen)
            {
                for (XdQuestion q : unit.questions)
                {
                    picked.add(q);
                    pickedIds.add(q.getQuestionId());
                }
            }
        }

        // 复制题目到试卷（题库题目保留，复制为试卷题目）
        String username = SecurityUtils.getUsername();

        // 先剔除本试卷已有的题库题，保证下面的大题按实际抽中题型创建（一次查出，避免逐题往返）
        Set<Long> existingSources = new HashSet<>();
        List<Long> existingSourceIds = questionMapper.selectSourceIdsByPaperId(paperId);
        if (existingSourceIds != null)
        {
            existingSources.addAll(existingSourceIds);
        }
        List<XdQuestion> toCopy = new ArrayList<>();
        for (XdQuestion src : picked)
        {
            if (!existingSources.contains(src.getQuestionId()))
            {
                toCopy.add(src);
            }
        }
        // 按题库标注的大题（tag）自动划分大题；未标注大题的题目按题型归入题干大题
        Map<Long, Long> sectionIdByQuestion = ensureSections(paperId, toCopy, username, sectionCounts);

        // 题库分值为空（全为 1 分）时，按模板大题总分重算每题分值，保证卷面总分与模板一致
        Map<Long, BigDecimal> scoreOverride = buildSectionScoreOverride(paperId, toCopy, sectionIdByQuestion, childCounts);

        int seq = getMaxOrderNum(paperId);
        // 顶层题先批量入库并拿回自增ID，再写材料下的小题，避免逐题往返（远程库下差距很大）
        List<XdQuestion> topCopies = new ArrayList<>();
        for (XdQuestion src : toCopy)
        {
            Long sectionId = sectionIdByQuestion.get(src.getQuestionId());
            seq++;
            XdQuestion copy = copyQuestion(src, paperId, null, sectionId, seq, username);
            // 材料父题不计分，分值只落到它下面的小题上
            if (!PaperDocumentParser.TYPE_MATERIAL.equals(copy.getQuestionType())
                    && sectionId != null && scoreOverride.containsKey(sectionId))
            {
                copy.setScore(scoreOverride.get(sectionId));
            }
            topCopies.add(copy);
        }
        if (!topCopies.isEmpty())
        {
            questionMapper.insertXdQuestionBatch(topCopies);
        }
        // 复印材料下的小题：源题的子题一次查出并按父题归组，批量入库
        Map<Long, List<XdQuestion>> childrenByParent = new HashMap<>();
        if (!toCopy.isEmpty())
        {
            List<Long> sourceIds = new ArrayList<>(toCopy.size());
            for (XdQuestion src : toCopy)
            {
                sourceIds.add(src.getQuestionId());
            }
            for (XdQuestion child : questionMapper.selectChildrenByParentIds(0L, sourceIds))
            {
                childrenByParent.computeIfAbsent(child.getParentId(), k -> new ArrayList<>()).add(child);
            }
        }
        List<XdQuestion> childCopies = new ArrayList<>();
        List<XdQuestion> childSources = new ArrayList<>();
        for (int i = 0; i < toCopy.size(); i++)
        {
            XdQuestion copy = topCopies.get(i);
            Long sectionId = copy.getSectionId();
            List<XdQuestion> children = childrenByParent.get(toCopy.get(i).getQuestionId());
            if (children == null)
            {
                continue;
            }
            int childOrder = 0;
            for (XdQuestion child : children)
            {
                childOrder++;
                XdQuestion childCopy = copyQuestion(child, paperId, copy.getQuestionId(), sectionId, childOrder, username);
                if (sectionId != null && scoreOverride.containsKey(sectionId))
                {
                    childCopy.setScore(scoreOverride.get(sectionId));
                }
                childCopies.add(childCopy);
                childSources.add(child);
            }
        }
        if (!childCopies.isEmpty())
        {
            questionMapper.insertXdQuestionBatch(childCopies);
        }
        // 选项一次性查出、一次性写入
        copyOptionsBatch(topCopies, toCopy, childCopies, childSources, username);
        int copied = toCopy.size();

        // 统一重排题号并重算统计
        renumberPaperQuestions(paperId);
        refreshPaperTotals(paperId);

        Map<String, Object> result = new HashMap<>();
        result.put("copied", copied);
        return result;
    }

    /**
     * 按题库标注的大题建立/复用大题：题目 tag 即大题名称（如「现代文阅读Ⅰ」「写作」），
     * 未标注 tag 的题目按题型归入「选择题 / 多选题 / 填空题 / 简答题」。
     * 大题顺序按各学段各科卷面顺序排列（见 STAGE_SECTION_ORDER），不属于该表的名称排在末尾。
     *
     * @return 题目ID -> 大题ID
     */
    private Map<Long, Long> ensureSections(Long paperId, List<XdQuestion> questions, String username,
                                           Map<String, Integer> plannedCounts)
    {
        Map<Long, Long> result = new HashMap<>();
        if (questions.isEmpty())
        {
            return result;
        }

        // 固定模板：题库 tag → 卷面大题（一个 tag 可能对应多个卷面大题）
        final String stage = resolveStage(paperId);
        final String subject = resolveSubject(paperId);
        final XdPaperTemplate template = loadTemplate(stage, subject);
        Map<String, List<XdPaperTemplateItem>> itemsByTag = new HashMap<>();
        if (template != null && template.getItems() != null)
        {
            for (XdPaperTemplateItem item : template.getItems())
            {
                String tag = effectiveTag(item);
                if (tag.isEmpty())
                {
                    continue;
                }
                List<XdPaperTemplateItem> list = itemsByTag.get(tag);
                if (list == null)
                {
                    list = new ArrayList<>();
                    itemsByTag.put(tag, list);
                }
                list.add(item);
            }
        }

        // 先按题库 tag 分组（同一 tag 可能对应多个卷面大题：解答题一~四、书面表达/读后续写）
        Map<String, List<XdQuestion>> byTag = new LinkedHashMap<>();
        for (XdQuestion q : questions)
        {
            String tag = q.getTag() == null ? "" : q.getTag().trim();
            if (tag.isEmpty())
            {
                tag = typeName(q.getQuestionType());
            }
            List<XdQuestion> list = byTag.get(tag);
            if (list == null)
            {
                list = new ArrayList<>();
                byTag.put(tag, list);
            }
            list.add(q);
        }

        // 再按模板题量切分到各卷面大题，保证「解答题一~四」等结构与真卷一致
        Map<String, List<XdQuestion>> bySectionName = new LinkedHashMap<>();
        for (Map.Entry<String, List<XdQuestion>> entry : byTag.entrySet())
        {
            splitByTemplate(entry.getKey(), entry.getValue(), itemsByTag.get(entry.getKey()), plannedCounts, bySectionName);
        }

        // 按固定模板的大题顺序排列；模板未覆盖的大题回退到内置顺序
        final List<String> tplOrder = templateSectionOrder(stage, subject);
        List<String> names = new ArrayList<>(bySectionName.keySet());
        names.sort(new Comparator<String>()
        {
            @Override
            public int compare(String a, String b)
            {
                int ia = tplOrder.indexOf(a);
                int ib = tplOrder.indexOf(b);
                if (ia >= 0 && ib >= 0)
                {
                    return ia - ib;
                }
                if (ia >= 0)
                {
                    return -1;
                }
                if (ib >= 0)
                {
                    return 1;
                }
                return sectionRank(a, stage) - sectionRank(b, stage);
            }
        });

        List<XdPaperSection> existing = paperSectionMapper.selectXdPaperSectionByPaperId(paperId);
        Map<String, Long> byName = new HashMap<>();
        int maxOrder = 0;
        for (XdPaperSection s : existing)
        {
            byName.put(s.getSectionName(), s.getSectionId());
            if (s.getOrderNum() != null && s.getOrderNum() > maxOrder)
            {
                maxOrder = s.getOrderNum();
            }
        }

        for (String name : names)
        {
            Long sectionId = byName.get(name);
            if (sectionId == null)
            {
                XdPaperSection section = new XdPaperSection();
                section.setPaperId(paperId);
                section.setSectionName(name);
                // 大题指导语取模板配置，用于卷面渲染与答题卡说明
                XdPaperTemplateItem tplItem = templateItem(template, name);
                if (tplItem != null && tplItem.getSectionDesc() != null)
                {
                    section.setSectionDesc(tplItem.getSectionDesc());
                }
                section.setOrderNum(++maxOrder);
                section.setCreateBy(username);
                section.setCreateTime(DateUtils.getNowDate());
                paperSectionMapper.insertXdPaperSection(section);
                sectionId = section.getSectionId();
                byName.put(name, sectionId);
            }
            for (XdQuestion q : bySectionName.get(name))
            {
                result.put(q.getQuestionId(), sectionId);
            }
        }
        return result;
    }

    /**
     * 题库 tag 归属到哪个卷面大题：一个 tag 对应多个卷面大题时（英语写作/读后续写、
     * 中考数学解答题一至四），按题目分值与模板标称分值就近匹配。
     *
     * @return 卷面大题名，未命中模板时返回 null
     */
    /**
     * 题库缺少分值时（导入数据普遍为 1 分），按模板大题的标称总分均摊到该大题的每个小题，
     * 保证卷面总分与固定模板一致；题库已有真实分值时不做覆盖。
     *
     * @return 大题ID -> 每题分值
     */
    private Map<Long, BigDecimal> buildSectionScoreOverride(Long paperId, List<XdQuestion> toCopy,
                                                            Map<Long, Long> sectionIdByQuestion,
                                                            Map<Long, Integer> childCounts)
    {
        Map<Long, BigDecimal> result = new HashMap<>();
        boolean scoreMissing = true;
        for (XdQuestion q : toCopy)
        {
            if (q.getScore() != null && q.getScore().compareTo(BigDecimal.ONE) > 0)
            {
                scoreMissing = false;
                break;
            }
        }
        if (!scoreMissing)
        {
            return result;
        }
        XdPaperTemplate template = loadTemplate(resolveStage(paperId), resolveSubject(paperId));
        if (template == null)
        {
            return result;
        }
        Map<Long, Integer> countBySection = new HashMap<>();
        for (XdQuestion q : toCopy)
        {
            Long sectionId = sectionIdByQuestion.get(q.getQuestionId());
            if (sectionId == null)
            {
                continue;
            }
            // 材料父题只算短文，不计入题数，只累计其下小题
            int childCount = childCounts.getOrDefault(q.getQuestionId(), 0);
            int count = PaperDocumentParser.TYPE_MATERIAL.equals(q.getQuestionType())
                    ? childCount : 1 + childCount;
            countBySection.put(sectionId, countBySection.getOrDefault(sectionId, 0) + count);
        }
        for (XdPaperSection section : paperSectionMapper.selectXdPaperSectionByPaperId(paperId))
        {
            Integer count = countBySection.get(section.getSectionId());
            XdPaperTemplateItem item = templateItem(template, section.getSectionName());
            if (count == null || count <= 0 || item == null || item.getSectionScore() == null)
            {
                continue;
            }
            result.put(section.getSectionId(),
                    item.getSectionScore().divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP));
        }
        return result;
    }

    private void splitByTemplate(String tag, List<XdQuestion> questions, List<XdPaperTemplateItem> items,
                                 Map<String, Integer> plannedCounts, Map<String, List<XdQuestion>> bySectionName)
    {
        if (questions.isEmpty())
        {
            return;
        }
        if (items == null || items.isEmpty())
        {
            addToSection(bySectionName, tag, questions);
            return;
        }
        if (items.size() == 1)
        {
            addToSection(bySectionName, items.get(0).getSectionName(), questions);
            return;
        }
        // 按题库原题序排序，使切分结果与真卷题序一致（题库导入时保留原卷顺序）
        questions.sort(new Comparator<XdQuestion>()
        {
            @Override
            public int compare(XdQuestion a, XdQuestion b)
            {
                Long ia = a.getQuestionId();
                Long ib = b.getQuestionId();
                if (ia == null || ib == null)
                {
                    return 0;
                }
                return ia.compareTo(ib);
            }
        });
        int index = 0;
        for (int i = 0; i < items.size() && index < questions.size(); i++)
        {
            XdPaperTemplateItem item = items.get(i);
            boolean last = i == items.size() - 1;
            // 优先按用户本次填写的题量切分，未填写时按模板题量
            Integer planned = plannedCounts == null ? null : plannedCounts.get(item.getSectionName());
            int take;
            if (last)
            {
                take = questions.size() - index;
            }
            else if (planned != null && planned > 0)
            {
                take = planned;
            }
            else
            {
                take = item.getQuestionCount() == null ? 0 : item.getQuestionCount();
            }
            take = Math.min(take, questions.size() - index);
            if (take <= 0)
            {
                continue;
            }
            addToSection(bySectionName, item.getSectionName(), questions.subList(index, index + take));
            index += take;
        }
    }

    private void addToSection(Map<String, List<XdQuestion>> bySectionName, String name, List<XdQuestion> questions)
    {
        if (questions == null || questions.isEmpty())
        {
            return;
        }
        List<XdQuestion> list = bySectionName.get(name);
        if (list == null)
        {
            list = new ArrayList<>();
            bySectionName.put(name, list);
        }
        list.addAll(questions);
    }

    /** 各学段各科大题在卷面上的先后顺序（学段 → 大题名有序数组） */
    private static final Map<String, String[]> STAGE_SECTION_ORDER = new LinkedHashMap<>();
    static
    {
        // 高中学段：与各高考模拟卷卷面顺序保持一致（沿用原有口径）
        STAGE_SECTION_ORDER.put("高中", new String[] {
            "听力", "阅读理解", "阅读Ⅰ", "阅读Ⅱ", "阅读Ⅲ", "阅读Ⅳ", "七选五", "完形填空", "语法填空", "短文改错",
            "现代文阅读Ⅰ", "现代文阅读Ⅱ", "现代文阅读", "文言文阅读", "古代诗歌阅读",
            "名篇名句默写", "语言文字运用",
            "单项选择题", "单选题", "选择题", "多选题", "多项选择题", "填空题", "判断题",
            "实验题", "计算题", "综合题", "材料分析题", "主观题", "非选择题", "解答题",
            "写作", "书面表达", "读后续写"
        });
        // 初中学段：与江西中考试卷卷面顺序保持一致（语文/数学/英语/物理/化学/生物/地理/道法/历史）
        STAGE_SECTION_ORDER.put("初中", new String[] {
            "听力理解", "单项填空",
            "语言文字运用", "古代诗文阅读", "现代文阅读", "名著阅读",
            "完形填空", "阅读理解", "补全对话",
            "单项选择题", "填空题", "选择填充题", "选择题", "填空与说明题", "计算题",
            "解答题一", "解答题二", "解答题三", "解答题四",
            "实验与探究题", "综合计算题", "综合题",
            "简要回答", "概括与评析", "探究与实践",
            "写作", "书面表达"
        });
    }

    private String[] sectionOrder(String stage)
    {
        String[] order = STAGE_SECTION_ORDER.get(stage);
        return order != null ? order : STAGE_SECTION_ORDER.get(DEFAULT_STAGE);
    }

    private int sectionRank(String name, String stage)
    {
        String[] order = sectionOrder(stage);
        for (int i = 0; i < order.length; i++)
        {
            if (order[i].equals(name))
            {
                return i;
            }
        }
        return order.length + 100;
    }

    private int sectionRank(String name)
    {
        return sectionRank(name, DEFAULT_STAGE);
    }

    /**
     * 预览试卷：返回卷头、大题、题目（含选项）与绑定年级，供 A4 渲染直接使用
     */
    @Override
    public Map<String, Object> previewPaper(Long paperId)
    {
        return getPaperStructure(paperId);
    }

    /**
     * 查询组卷题库题目（paper_id = 0），按试卷所属科目限定
     */
    @Override
    public List<XdQuestion> selectBankQuestionList(Long paperId, XdQuestion question)
    {
        String subject = resolveSubject(paperId);
        if (subject != null)
        {
            question.setCategory(subject);
        }
        question.setStage(resolveStage(paperId));
        List<XdQuestion> list = questionMapper.selectQuestionBankList(question);
        if (list == null || list.isEmpty())
        {
            return list;
        }
        // 子题与选项都一次性查出，避免逐题、逐子题往返数据库
        List<Long> topIds = new ArrayList<>(list.size());
        for (XdQuestion q : list)
        {
            topIds.add(q.getQuestionId());
        }
        Map<Long, List<XdQuestion>> childMap = new HashMap<>();
        for (XdQuestion child : questionMapper.selectChildrenByParentIds(0L, topIds))
        {
            childMap.computeIfAbsent(child.getParentId(), k -> new ArrayList<>()).add(child);
        }
        List<XdQuestion> all = new ArrayList<>(list);
        for (XdQuestion q : list)
        {
            // 阅读理解等复合题：组装子题（小题），供前端分组展示
            List<XdQuestion> children = childMap.get(q.getQuestionId());
            q.setChildren(children == null ? new ArrayList<>() : children);
            if (children != null)
            {
                all.addAll(children);
            }
        }
        fillOptions(all);
        return list;
    }

    /**
     * 解析试卷所属科目名称，未绑定科目时返回 null
     */
    private String resolveSubject(Long paperId)
    {
        if (paperId == null)
        {
            return null;
        }
        XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
        if (paper == null || paper.getCourseName() == null)
        {
            return null;
        }
        String name = paper.getCourseName().trim();
        return name.isEmpty() ? null : name;
    }

    /**
     * 查询试卷所属学段：按绑定的年级名称判定（初一/初二/初三 为初中，高一/高二/高三 为高中）。
     * 未绑定年级时按默认学段处理，保证老试卷仍走高中模板。
     */
    private String resolveStage(Long paperId)
    {
        if (paperId == null)
        {
            return DEFAULT_STAGE;
        }
        List<String> gradeNames = paperMapper.selectGradeNamesByPaperId(paperId);
        for (String gradeName : gradeNames)
        {
            if (gradeName == null || gradeName.trim().isEmpty())
            {
                continue;
            }
            String name = gradeName.trim();
            if (name.startsWith("初"))
            {
                return "初中";
            }
            if (name.startsWith("高"))
            {
                return "高中";
            }
        }
        return DEFAULT_STAGE;
    }

    /**
     * 查询可选考试安排：仅保留在该科目下已添加过考试科目的考试安排，
     * 并带回对应的考试科目ID，方便卷头绑定后直接形成「考试-科目-试卷」闭环。
     */
    @Override
    public List<Map<String, Object>> getExamOptions(Long paperId)
    {
        XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
        if (paper == null)
        {
            throw new ServiceException("试卷不存在");
        }
        Long courseId = paper.getCourseId();
        if (courseId == null && paper.getExamCourseId() != null)
        {
            XdExamCourse ec = examCourseMapper.selectXdExamCourseByExamCourseId(paper.getExamCourseId());
            if (ec != null)
            {
                courseId = ec.getCourseId();
            }
        }

        // 该科目在各考试安排下的考试科目
        XdExamCourse cond = new XdExamCourse();
        cond.setCourseId(courseId);
        List<XdExamCourse> examCourses = examCourseMapper.selectXdExamCourseList(cond);
        Map<Long, Long> examCourseByExam = new LinkedHashMap<>();
        for (XdExamCourse ec : examCourses)
        {
            if (ec.getExamId() != null && !examCourseByExam.containsKey(ec.getExamId()))
            {
                examCourseByExam.put(ec.getExamId(), ec.getExamCourseId());
            }
        }

        List<XdExam> exams = examMapper.selectXdExamList(new XdExam());
        List<Map<String, Object>> options = new ArrayList<>();
        for (XdExam e : exams)
        {
            Long examCourseId = examCourseByExam.get(e.getExamId());
            if (courseId != null && examCourseId == null)
            {
                // 该考试未添加当前科目，不能用于本科目出卷
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("examId", e.getExamId());
            item.put("examName", e.getExamName());
            item.put("semester", e.getSemester());
            item.put("examType", e.getExamType());
            item.put("examCourseId", examCourseId);
            options.add(item);
        }
        return options;
    }

    /**
     * 查询组卷结构（卷头、大题、题目、选项）
     */
    @Override
    public Map<String, Object> getPaperStructure(Long paperId)
    {
        XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
        if (paper == null)
        {
            throw new ServiceException("试卷不存在");
        }
        List<XdPaperSection> sections = paperSectionMapper.selectXdPaperSectionByPaperId(paperId);
        List<XdQuestion> questions = loadPaperQuestions(paperId);
        fillOptions(questions);
        // 固定模板：卷面结构 + 版式参数，供预览/打印按科目套用
        String stage = resolveStage(paperId);
        String subject = resolveSubject(paperId);
        XdPaperTemplate template = loadTemplate(stage, subject);
        // 卷面大题标题原文：模板已收录真题标题时下发给预览照抄，避免前端按题型拼接
        if (template != null && template.getItems() != null)
        {
            for (XdPaperSection section : sections)
            {
                XdPaperTemplateItem item = templateItem(template, section.getSectionName());
                if (item != null && item.getPaperTitle() != null && !item.getPaperTitle().trim().isEmpty())
                {
                    section.setPaperTitle(item.getPaperTitle().trim());
                }
            }
        }
        Map<String, Object> result = new HashMap<>();
        result.put("paper", paper);
        result.put("sections", sections);
        result.put("questions", questions);
        result.put("gradeIds", paperMapper.selectGradeIdsByPaperId(paperId));
        result.put("template", template);
        result.put("layout", template == null ? null : template.getLayoutJson());
        result.put("stage", stage);
        return result;
    }

    /**
     * 从题库手动添加题目到试卷（支持批量、去重、子题复制）
     */
    @Override
    @Transactional
    public Map<String, Object> addBankQuestions(Long paperId, Map<String, Object> body)
    {
        XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
        if (paper == null)
        {
            throw new ServiceException("试卷不存在");
        }
        Object rawIds = body == null ? null : body.get("questionIds");
        if (!(rawIds instanceof List) || ((List<?>) rawIds).isEmpty())
        {
            throw new ServiceException("请选择要添加的题目");
        }
        Long sectionId = toLong(body.get("sectionId"));
        if (sectionId != null && sectionId > 0)
        {
            boolean exists = false;
            for (XdPaperSection s : paperSectionMapper.selectXdPaperSectionByPaperId(paperId))
            {
                if (sectionId.equals(s.getSectionId()))
                {
                    exists = true;
                    break;
                }
            }
            if (!exists)
            {
                sectionId = null;
            }
        }
        else
        {
            sectionId = null;
        }

        int nextOrder = getMaxOrderNum(paperId);
        String username = SecurityUtils.getUsername();
        int added = 0;
        int skipped = 0;

        // 先归一化为「顶层题」集合：勾选子题（如阅读理解的小题）时自动提升为其父题（文章），
        // 保证阅读理解的文章随题目一并进入试卷，避免只复制小题而丢失材料。
        Set<Long> topIds = new LinkedHashSet<>();
        for (Object raw : (List<?>) rawIds)
        {
            Long bankId = toLong(raw);
            if (bankId == null)
            {
                continue;
            }
            XdQuestion src = questionMapper.selectXdQuestionByQuestionId(bankId);
            // 只允许组卷题库（paper_id = 0）中未删除的题目
            if (src == null || !"0".equals(src.getDelFlag()) || src.getPaperId() == null || src.getPaperId().longValue() != 0L)
            {
                skipped++;
                continue;
            }
            Long topId = bankId;
            if (!isTopLevel(src))
            {
                XdQuestion parent = questionMapper.selectXdQuestionByQuestionId(src.getParentId());
                if (parent != null && "0".equals(parent.getDelFlag())
                        && parent.getPaperId() != null && parent.getPaperId().longValue() == 0L)
                {
                    topId = parent.getQuestionId();
                }
            }
            topIds.add(topId);
        }

        for (Long topId : topIds)
        {
            XdQuestion src = questionMapper.selectXdQuestionByQuestionId(topId);
            if (src == null)
            {
                continue;
            }
            // 同一份试卷不允许重复添加同一道题库题
            if (questionMapper.selectByPaperIdAndSourceId(paperId, topId) != null)
            {
                skipped++;
                continue;
            }
            nextOrder++;
            XdQuestion copy = copyQuestion(src, paperId, null, sectionId, nextOrder, username);
            questionMapper.insertXdQuestion(copy);
            copyOptions(src.getQuestionId(), copy.getQuestionId(), username);

            // 题库中的复合题，其子题一并复制
            List<XdQuestion> children = questionMapper.selectChildrenByParentId(0L, topId);
            int childOrder = 0;
            for (XdQuestion child : children)
            {
                childOrder++;
                XdQuestion childCopy = copyQuestion(child, paperId, copy.getQuestionId(), sectionId, childOrder, username);
                questionMapper.insertXdQuestion(childCopy);
                copyOptions(child.getQuestionId(), childCopy.getQuestionId(), username);
            }
            added++;
        }

        renumberPaperQuestions(paperId);
        refreshPaperTotals(paperId);

        Map<String, Object> result = new HashMap<>();
        result.put("added", added);
        result.put("skipped", skipped);
        return result;
    }

    /**
     * 保存组卷结构（卷头、大题、题目顺序）
     */
    @Override
    @Transactional
    public Map<String, Object> savePaperStructure(Long paperId, Map<String, Object> body)
    {
        XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
        if (paper == null)
        {
            throw new ServiceException("试卷不存在");
        }
        String username = SecurityUtils.getUsername();

        // 1. 卷头
        Object paperRaw = body == null ? null : body.get("paper");
        if (paperRaw instanceof Map)
        {
            Map<?, ?> p = (Map<?, ?>) paperRaw;
            XdPaper update = new XdPaper();
            update.setPaperId(paperId);
            boolean touched = false;
            if (p.containsKey("paperTitle"))
            {
                update.setPaperTitle(toStr(p.get("paperTitle")));
                touched = true;
            }
            if (p.containsKey("schoolName"))
            {
                update.setSchoolName(toStr(p.get("schoolName")));
                touched = true;
            }
            if (p.containsKey("examDuration"))
            {
                update.setExamDuration(toInteger(p.get("examDuration")));
                touched = true;
            }
            if (p.containsKey("instructions"))
            {
                update.setInstructions(toStr(p.get("instructions")));
                touched = true;
            }
            // 纸张规格：默认 A3，可切换 A4
            if (p.containsKey("paperSize"))
            {
                String size = toStr(p.get("paperSize"));
                update.setPaperSize("A4".equalsIgnoreCase(size) ? "A4" : "A3");
                touched = true;
            }
            // 卷头绑定考试安排：同步写入考试ID，并把试卷指向该考试下的本科目考试科目
            if (p.containsKey("examId"))
            {
                Long examId = toLong(p.get("examId"));
                update.setExamId(examId);
                touched = true;
                Long courseId = paper.getCourseId();
                if (examId != null && courseId != null)
                {
                    XdExamCourse cond = new XdExamCourse();
                    cond.setExamId(examId);
                    cond.setCourseId(courseId);
                    List<XdExamCourse> matches = examCourseMapper.selectXdExamCourseList(cond);
                    if (!matches.isEmpty())
                    {
                        update.setExamCourseId(matches.get(0).getExamCourseId());
                    }
                }
            }
            if (touched)
            {
                update.setUpdateBy(username);
                update.setUpdateTime(DateUtils.getNowDate());
                paperMapper.updateXdPaper(update);
            }
        }

        // 2. 大题：更新/新增，残留的删除
        Map<String, Long> tempSectionMap = new HashMap<>();
        List<Long> keptSectionIds = new ArrayList<>();
        Object sectionsRaw = body == null ? null : body.get("sections");
        if (sectionsRaw instanceof List)
        {
            int i = 0;
            for (Object o : (List<?>) sectionsRaw)
            {
                i++;
                if (!(o instanceof Map))
                {
                    continue;
                }
                Map<?, ?> s = (Map<?, ?>) o;
                Long sid = toLong(s.get("sectionId"));
                String name = toStr(s.get("sectionName"));
                String desc = toStr(s.get("sectionDesc"));
                Integer order = toInteger(s.get("orderNum"));
                if (order == null)
                {
                    order = i;
                }
                if (sid != null && sid > 0)
                {
                    XdPaperSection upd = new XdPaperSection();
                    upd.setSectionId(sid);
                    upd.setSectionName(name);
                    upd.setSectionDesc(desc);
                    upd.setOrderNum(order);
                    upd.setUpdateBy(username);
                    upd.setUpdateTime(DateUtils.getNowDate());
                    paperSectionMapper.updateXdPaperSection(upd);
                    keptSectionIds.add(sid);
                }
                else
                {
                    XdPaperSection ins = new XdPaperSection();
                    ins.setPaperId(paperId);
                    ins.setSectionName(name);
                    ins.setSectionDesc(desc);
                    ins.setOrderNum(order);
                    ins.setCreateBy(username);
                    ins.setCreateTime(DateUtils.getNowDate());
                    paperSectionMapper.insertXdPaperSection(ins);
                    keptSectionIds.add(ins.getSectionId());
                    if (sid != null)
                    {
                        tempSectionMap.put(String.valueOf(sid), ins.getSectionId());
                    }
                }
            }
            // 删除本次未提交的大题
            Map<String, Object> delParams = new HashMap<>();
            delParams.put("paperId", paperId);
            delParams.put("sectionIds", keptSectionIds);
            paperSectionMapper.deleteXdPaperSectionByPaperId(delParams);
            // 清理指向已删除大题的题目归属
            for (XdQuestion q : loadPaperQuestions(paperId))
            {
                if (q.getSectionId() != null && !keptSectionIds.contains(q.getSectionId()))
                {
                    questionMapper.updateQuestionLayout(q.getQuestionId(), null, q.getOrderNum(), q.getQuestionNo());
                }
            }
        }

        // 3. 题目顺序与归属
        Object questionsRaw = body == null ? null : body.get("questions");
        if (questionsRaw instanceof List)
        {
            Set<Long> existing = new HashSet<>();
            for (XdQuestion q : loadPaperQuestions(paperId))
            {
                existing.add(q.getQuestionId());
            }
            int order = 0;
            List<XdQuestion> layouts = new ArrayList<>();
            List<XdQuestion> scoreUpdates = new ArrayList<>();
            for (Object o : (List<?>) questionsRaw)
            {
                if (!(o instanceof Map))
                {
                    continue;
                }
                Map<?, ?> qm = (Map<?, ?>) o;
                Long qid = toLong(qm.get("questionId"));
                if (qid == null || !existing.contains(qid))
                {
                    continue;
                }
                Long sid = toLong(qm.get("sectionId"));
                if (sid != null && sid < 0)
                {
                    sid = tempSectionMap.get(String.valueOf(sid));
                }
                if (sid != null && !keptSectionIds.contains(sid))
                {
                    sid = null;
                }
                order++;
                layouts.add(layoutOf(qid, sid, order, "0"));
                // 同步单题分值
                if (qm.get("score") != null)
                {
                    XdQuestion scoreUpd = new XdQuestion();
                    scoreUpd.setQuestionId(qid);
                    scoreUpd.setScore(new BigDecimal(String.valueOf(qm.get("score"))));
                    scoreUpdates.add(scoreUpd);
                }
            }
            // 批量写回顺序与分值，避免逐题更新（题量大时明显更快）
            if (!layouts.isEmpty())
            {
                questionMapper.updateQuestionLayoutBatch(layouts);
            }
            if (!scoreUpdates.isEmpty())
            {
                questionMapper.updateQuestionScoreBatch(scoreUpdates, username, DateUtils.getNowDate());
            }
        }

        // 4. 重排题号、重算统计
        renumberPaperQuestions(paperId);
        refreshPaperTotals(paperId);
        return getPaperStructure(paperId);
    }

    @Override
    public String selectCustomLayout(Long paperId)
    {
        return paperMapper.selectCustomLayout(paperId);
    }

    @Override
    public int saveCustomLayout(Long paperId, String layoutJson)
    {
        return paperMapper.updateCustomLayout(paperId, layoutJson);
    }

    /**
     * 从试卷移除单题（顶层题连同其子题一起移除）
     */
    @Override
    @Transactional
    public int removePaperQuestion(Long paperId, Long questionId)
    {
        XdQuestion q = questionMapper.selectXdQuestionByQuestionId(questionId);
        if (q == null || !"0".equals(q.getDelFlag()) || !paperId.equals(q.getPaperId()))
        {
            throw new ServiceException("题目不属于当前试卷");
        }
        List<Long> ids = new ArrayList<>();
        ids.add(questionId);
        if (isTopLevel(q))
        {
            for (XdQuestion child : questionMapper.selectChildrenByParentId(paperId, questionId))
            {
                ids.add(child.getQuestionId());
            }
        }
        Long[] arr = ids.toArray(new Long[0]);
        questionOptionMapper.deleteOptionsByQuestionIds(arr);
        questionMapper.deleteXdQuestionByQuestionIds(arr);
        renumberPaperQuestions(paperId);
        refreshPaperTotals(paperId);
        return ids.size();
    }

    /**
     * 修改试卷中单题分值
     */
    @Override
    @Transactional
    public int updatePaperQuestionScore(Long paperId, Long questionId, BigDecimal score)
    {
        if (score == null || score.compareTo(BigDecimal.ZERO) < 0)
        {
            throw new ServiceException("分值不能为空且不能小于 0");
        }
        XdQuestion q = questionMapper.selectXdQuestionByQuestionId(questionId);
        if (q == null || !"0".equals(q.getDelFlag()) || !paperId.equals(q.getPaperId()))
        {
            throw new ServiceException("题目不属于当前试卷");
        }
        XdQuestion upd = new XdQuestion();
        upd.setQuestionId(questionId);
        upd.setScore(score);
        upd.setUpdateBy(SecurityUtils.getUsername());
        upd.setUpdateTime(DateUtils.getNowDate());
        int rows = questionMapper.updateXdQuestion(upd);
        refreshPaperTotals(paperId);
        return rows;
    }

    /**
     * 清空试卷全部题目与大题
     */
    @Override
    @Transactional
    public int clearPaperQuestions(Long paperId)
    {
        questionOptionMapper.deleteOptionsByPaperId(paperId);
        int rows = questionMapper.deleteXdQuestionByPaperId(paperId);
        Map<String, Object> params = new HashMap<>();
        params.put("paperId", paperId);
        params.put("sectionIds", null);
        paperSectionMapper.deleteXdPaperSectionByPaperId(params);
        refreshPaperTotals(paperId);
        return rows;
    }

    /**
     * 查询试卷绑定的年级ID
     */
    @Override
    public List<Long> selectBoundGradeIds(Long paperId)
    {
        return paperMapper.selectGradeIdsByPaperId(paperId);
    }

    /**
     * 保存试卷绑定的年级
     */
    @Override
    @Transactional
    public int bindGrades(Long paperId, Long[] gradeIds)
    {
        paperMapper.deletePaperGradeByPaperId(paperId);
        int rows = 0;
        if (gradeIds != null)
        {
            Set<Long> distinctIds = new LinkedHashSet<>();
            for (Long gradeId : gradeIds)
            {
                if (gradeId != null)
                {
                    distinctIds.add(gradeId);
                }
            }
            for (Long gradeId : distinctIds)
            {
                XdPaperGrade pg = new XdPaperGrade();
                pg.setPaperId(paperId);
                pg.setGradeId(gradeId);
                pg.setCreateTime(DateUtils.getNowDate());
                rows += paperMapper.insertPaperGrade(pg);
            }
            // 重新绑定后同步参考班级与学生参考登记（只增不删，保留人工维护的数据）
            XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
            if (paper != null && paper.getExamCourseId() != null && !distinctIds.isEmpty())
            {
                Long schoolId = null;
                if (paper.getExamId() != null)
                {
                    XdExam exam = examMapper.selectXdExamByExamId(paper.getExamId());
                    if (exam != null)
                    {
                        schoolId = exam.getSchoolId();
                    }
                }
                syncExamParticipants(paper.getExamCourseId(), new ArrayList<>(distinctIds), schoolId,
                        SecurityUtils.getUsername(), DateUtils.getNowDate());
            }
        }
        return rows;
    }

    /**
     * 重算试卷题目数量与总分（仅统计顶层题，子题不重复计入）
     */
    private void refreshPaperTotals(Long paperId)
    {
        // 材料父题只是短文，不计题数也不计分；分值只算在实际题目（普通题与材料下的小题）上，
        // 否则材料分数与小题分数会被重复累加，总分虚高
        int count = 0;
        BigDecimal totalScore = BigDecimal.ZERO;
        for (XdQuestion q : loadPaperQuestions(paperId))
        {
            if (PaperDocumentParser.TYPE_MATERIAL.equals(q.getQuestionType()))
            {
                continue;
            }
            count++;
            if (q.getScore() != null)
            {
                totalScore = totalScore.add(q.getScore());
            }
        }
        XdPaper paper = paperMapper.selectXdPaperByPaperId(paperId);
        if (paper == null)
        {
            return;
        }
        paper.setQuestionCount(count);
        paper.setTotalScore(totalScore);
        paper.setUpdateTime(DateUtils.getNowDate());
        paperMapper.updateXdPaper(paper);
    }

    /**
     * 查询试卷题目（按 order_num 升序）
     */
    private List<XdQuestion> loadPaperQuestions(Long paperId)
    {
        XdQuestion cond = new XdQuestion();
        cond.setPaperId(paperId);
        List<XdQuestion> list = questionMapper.selectXdQuestionList(cond);
        list.sort(new Comparator<XdQuestion>()
        {
            @Override
            public int compare(XdQuestion a, XdQuestion b)
            {
                int ai = a.getOrderNum() == null ? Integer.MAX_VALUE : a.getOrderNum();
                int bi = b.getOrderNum() == null ? Integer.MAX_VALUE : b.getOrderNum();
                if (ai != bi)
                {
                    return Integer.compare(ai, bi);
                }
                return Long.compare(a.getQuestionId(), b.getQuestionId());
            }
        });
        return list;
    }

    /**
     * 查询题目选项
     */
    private List<XdQuestionOption> selectOptions(Long questionId)
    {
        XdQuestionOption cond = new XdQuestionOption();
        cond.setQuestionId(questionId);
        return questionOptionMapper.selectXdQuestionOptionList(cond);
    }

    /** 批量填充题目选项（一次查出所有题目的选项，避免逐题往返） */
    private void fillOptions(List<XdQuestion> questions)
    {
        if (questions == null || questions.isEmpty())
        {
            return;
        }
        List<Long> ids = new ArrayList<>(questions.size());
        for (XdQuestion q : questions)
        {
            if (q.getQuestionId() != null)
            {
                ids.add(q.getQuestionId());
            }
        }
        Map<Long, List<XdQuestionOption>> optionMap = new HashMap<>();
        if (!ids.isEmpty())
        {
            List<XdQuestionOption> options = questionOptionMapper.selectOptionsByQuestionIds(ids);
            if (options != null)
            {
                for (XdQuestionOption opt : options)
                {
                    optionMap.computeIfAbsent(opt.getQuestionId(), k -> new ArrayList<>()).add(opt);
                }
            }
        }
        for (XdQuestion q : questions)
        {
            List<XdQuestionOption> list = optionMap.get(q.getQuestionId());
            q.setOptions(list == null ? new ArrayList<>() : list);
        }
    }

    /**
     * 复制题目（题库 -> 试卷）
     */
    private XdQuestion copyQuestion(XdQuestion src, Long paperId, Long parentId, Long sectionId, int orderNum, String username)
    {
        XdQuestion copy = new XdQuestion();
        copy.setPaperId(paperId);
        copy.setParentId(parentId);
        copy.setQuestionNo(String.valueOf(orderNum));
        copy.setQuestionType(src.getQuestionType());
        copy.setContent(src.getContent());
        copy.setAnswer(src.getAnswer());
        // 材料父题只是短文，分值保持 0，避免与小题分值在总分里重复累加
        copy.setScore(PaperDocumentParser.TYPE_MATERIAL.equals(src.getQuestionType())
                ? BigDecimal.ZERO : src.getScore());
        copy.setAnalysis(src.getAnalysis());
        copy.setDifficulty(src.getDifficulty());
        copy.setCategory(src.getCategory());
        copy.setTag(src.getTag());
        copy.setStage(src.getStage());
        copy.setImageUrl(src.getImageUrl());
        copy.setAnswerSpace(src.getAnswerSpace());
        copy.setSectionId(sectionId);
        copy.setSourceQuestionId(src.getQuestionId());
        copy.setOrderNum(orderNum);
        copy.setDelFlag("0");
        copy.setCreateBy(username);
        copy.setCreateTime(DateUtils.getNowDate());
        return copy;
    }

    /** 题干中的选项标记：A．/ A. / A、 */
    private static final Pattern OPTION_MARK = Pattern.compile("([A-H])\\s*[．.、]");

    /**
     * 复制题目选项
     */
    private void copyOptions(Long fromQuestionId, Long toQuestionId, String username)
    {
        List<XdQuestionOption> source = selectOptions(fromQuestionId);
        if (source.isEmpty())
        {
            // 题库导入时选项常内嵌在题干里，选项表为空；
            // 这里按题干解析生成，否则 OMR 判读拿不到选项数会整题跳过
            source = parseOptionsFromContent(questionMapper.selectXdQuestionByQuestionId(fromQuestionId));
        }
        for (XdQuestionOption opt : source)
        {
            XdQuestionOption newOpt = new XdQuestionOption();
            newOpt.setQuestionId(toQuestionId);
            newOpt.setOptionKey(opt.getOptionKey());
            // option_text 在库中为 NOT NULL，源选项文本为空时用空串兜底
            newOpt.setOptionText(opt.getOptionText() == null ? "" : opt.getOptionText());
            newOpt.setOptionImage(opt.getOptionImage());
            newOpt.setIsCorrect(opt.getIsCorrect());
            newOpt.setOrderNum(opt.getOrderNum());
            newOpt.setDelFlag("0");
            newOpt.setCreateBy(username);
            newOpt.setCreateTime(DateUtils.getNowDate());
            questionOptionMapper.insertXdQuestionOption(newOpt);
        }
    }

    /**
     * 批量复制选项：源选项一次查出、新选项一次写入，避免逐题逐选项往返数据库
     */
    private void copyOptionsBatch(List<XdQuestion> copies, List<XdQuestion> sources,
                                  List<XdQuestion> childCopies, List<XdQuestion> childSources, String username)
    {
        List<XdQuestion> allSources = new ArrayList<>(sources.size() + childSources.size());
        allSources.addAll(sources);
        allSources.addAll(childSources);
        List<XdQuestion> allCopies = new ArrayList<>(copies.size() + childCopies.size());
        allCopies.addAll(copies);
        allCopies.addAll(childCopies);
        if (allSources.isEmpty())
        {
            return;
        }
        List<Long> ids = new ArrayList<>(allSources.size());
        for (XdQuestion q : allSources)
        {
            ids.add(q.getQuestionId());
        }
        Map<Long, List<XdQuestionOption>> optionMap = new HashMap<>();
        List<XdQuestionOption> sourceOptions = questionOptionMapper.selectOptionsByQuestionIds(ids);
        if (sourceOptions != null)
        {
            for (XdQuestionOption opt : sourceOptions)
            {
                optionMap.computeIfAbsent(opt.getQuestionId(), k -> new ArrayList<>()).add(opt);
            }
        }
        java.util.Date now = DateUtils.getNowDate();
        List<XdQuestionOption> options = new ArrayList<>();
        for (int i = 0; i < allSources.size(); i++)
        {
            XdQuestion copy = allCopies.get(i);
            if (copy.getQuestionId() == null)
            {
                continue;
            }
            List<XdQuestionOption> list = optionMap.get(allSources.get(i).getQuestionId());
            if (list == null || list.isEmpty())
            {
                // 题库导入时选项常内嵌在题干里，选项表为空时按题干解析生成
                list = parseOptionsFromContent(allSources.get(i));
            }
            for (XdQuestionOption opt : list)
            {
                XdQuestionOption newOpt = new XdQuestionOption();
                newOpt.setQuestionId(copy.getQuestionId());
                newOpt.setOptionKey(opt.getOptionKey());
                // option_text 在库中为 NOT NULL，源选项文本为空时用空串兜底
                newOpt.setOptionText(opt.getOptionText() == null ? "" : opt.getOptionText());
                newOpt.setOptionImage(opt.getOptionImage());
                newOpt.setIsCorrect(opt.getIsCorrect());
                newOpt.setOrderNum(opt.getOrderNum());
                newOpt.setDelFlag("0");
                newOpt.setCreateBy(username);
                newOpt.setCreateTime(now);
                options.add(newOpt);
            }
        }
        if (!options.isEmpty())
        {
            questionOptionMapper.insertXdQuestionOptionBatch(options);
        }
    }

    /**
     * 从题干解析选项（题库导入时选项常内嵌在 content 里，如 “A．xxx B．xxx”）。
     * 解析不出时按答案字符兜底生成 A~D 占位选项，保证 OMR 判读有格子可切分。
     *
     * @param question 题库原题
     * @return 选项列表（含选项键、文本、是否正确、顺序号）
     */
    private List<XdQuestionOption> parseOptionsFromContent(XdQuestion question)
    {
        List<XdQuestionOption> list = new ArrayList<>();
        if (question == null || !isChoiceQuestion(question.getQuestionType()))
        {
            return list;
        }

        List<String> texts = splitOptionTexts(question.getContent());
        if (texts.size() < 2)
        {
            texts = new ArrayList<>();
            for (String key : new String[] { "A", "B", "C", "D" })
            {
                texts.add("");
            }
        }

        String answer = question.getAnswer() == null ? "" : question.getAnswer().trim().toUpperCase();
        for (int i = 0; i < texts.size(); i++)
        {
            String key = String.valueOf((char) ('A' + i));
            XdQuestionOption opt = new XdQuestionOption();
            opt.setQuestionId(question.getQuestionId());
            opt.setOptionKey(key);
            opt.setOptionText(texts.get(i));
            opt.setIsCorrect(answer.indexOf(key) > -1 ? "1" : "0");
            opt.setOrderNum(i + 1);
            list.add(opt);
        }
        return list;
    }

    /** 只有单选、多选需要选项 */
    private boolean isChoiceQuestion(String questionType)
    {
        return "1".equals(questionType) || "2".equals(questionType);
    }

    /**
     * 按 A．B．C．D． 标记切分题干，取最长的一段连续序列作为选项
     */
    private List<String> splitOptionTexts(String content)
    {
        List<String> best = new ArrayList<>();
        if (content == null || content.trim().isEmpty())
        {
            return best;
        }

        Matcher m = OPTION_MARK.matcher(content);
        List<String> keys = new ArrayList<>();
        List<Integer> starts = new ArrayList<>();
        List<Integer> ends = new ArrayList<>();
        while (m.find())
        {
            keys.add(m.group(1));
            starts.add(m.start());
            ends.add(m.end());
        }

        for (int i = 0; i < keys.size(); i++)
        {
            if (!"A".equals(keys.get(i)))
            {
                continue;
            }
            List<String> seq = new ArrayList<>();
            char expect = 'A';
            for (int j = i; j < keys.size(); j++)
            {
                if (!keys.get(j).equals(String.valueOf(expect)))
                {
                    break;
                }
                int from = ends.get(j);
                int to = (j + 1 < keys.size()) ? starts.get(j + 1) : content.length();
                String text = content.substring(from, to)
                        .replace("<br/>", " ")
                        .replace("<br>", " ")
                        .replace("&nbsp;", " ")
                        .trim();
                seq.add(text);
                expect++;
            }
            if (seq.size() > best.size())
            {
                best = seq;
            }
        }

        // 选项文本通常很短，超长的视为误匹配
        for (String text : best)
        {
            if (text.length() > 300)
            {
                return new ArrayList<>();
            }
        }
        return best;
    }

    /**
     * 当前试卷最大顺序号
     */
    private int getMaxOrderNum(Long paperId)
    {
        int max = 0;
        for (XdQuestion q : loadPaperQuestions(paperId))
        {
            if (q.getOrderNum() != null && q.getOrderNum() > max)
            {
                max = q.getOrderNum();
            }
        }
        return max;
    }

    /**
     * 按大题顺序重排题号：顶层题 1..n，子题随父题编号为 父题号-序号
     */
    private void renumberPaperQuestions(Long paperId)
    {
        List<XdPaperSection> sections = paperSectionMapper.selectXdPaperSectionByPaperId(paperId);
        List<XdQuestion> all = loadPaperQuestions(paperId);
        List<XdQuestion> tops = new ArrayList<>();
        Map<Long, List<XdQuestion>> childrenMap = new HashMap<>();
        for (XdQuestion q : all)
        {
            if (isTopLevel(q))
            {
                tops.add(q);
            }
            else
            {
                childrenMap.computeIfAbsent(q.getParentId(), k -> new ArrayList<>()).add(q);
            }
        }

        // 大题顺序在前，未归入大题的题目排在最后
        List<XdQuestion> ordered = new ArrayList<>();
        for (XdPaperSection s : sections)
        {
            for (XdQuestion q : tops)
            {
                if (s.getSectionId().equals(q.getSectionId()))
                {
                    ordered.add(q);
                }
            }
        }
        for (XdQuestion q : tops)
        {
            if (!ordered.contains(q))
            {
                ordered.add(q);
            }
        }

        // 排序号 order 与题号 noSeq 分开：文章父题不占题号，所有实际题目（普通题 + 子题）全局连续编号 1..n
        int order = 0;
        int noSeq = 0;
        List<XdQuestion> layouts = new ArrayList<>();
        for (XdQuestion top : ordered)
        {
            order++;
            List<XdQuestion> children = childrenMap.get(top.getQuestionId());
            if (children == null || children.isEmpty())
            {
                // 普通题：占一个题号
                noSeq++;
                layouts.add(layoutOf(top.getQuestionId(), top.getSectionId(), order, String.valueOf(noSeq)));
            }
            else
            {
                // 复合题父题（阅读材料）：不占题号，仅占排序位置
                layouts.add(layoutOf(top.getQuestionId(), top.getSectionId(), order, ""));
                for (XdQuestion child : children)
                {
                    order++;
                    noSeq++;
                    layouts.add(layoutOf(child.getQuestionId(), top.getSectionId(), order, String.valueOf(noSeq)));
                }
            }
        }
        // 一次批量更新，避免逐题写库（远程库下题量大时很慢）
        if (!layouts.isEmpty())
        {
            questionMapper.updateQuestionLayoutBatch(layouts);
        }
    }

    /** 构造一条只带卷面位置信息的题目对象，用于批量重排 */
    private static XdQuestion layoutOf(Long questionId, Long sectionId, int orderNum, String questionNo)
    {
        XdQuestion q = new XdQuestion();
        q.setQuestionId(questionId);
        q.setSectionId(sectionId);
        q.setOrderNum(orderNum);
        q.setQuestionNo(questionNo);
        return q;
    }

    /**
     * 判断是否为顶层题（数据库 parent_id 默认 0）
     */
    private boolean isTopLevel(XdQuestion q)
    {
        return q.getParentId() == null || q.getParentId().longValue() == 0L;
    }

    private Long toLong(Object v)
    {
        if (v == null)
        {
            return null;
        }
        if (v instanceof Number)
        {
            return ((Number) v).longValue();
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty())
        {
            return null;
        }
        try
        {
            return Long.parseLong(s);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private Integer toInteger(Object v)
    {
        if (v == null)
        {
            return null;
        }
        if (v instanceof Number)
        {
            return ((Number) v).intValue();
        }
        String s = String.valueOf(v).trim();
        if (s.isEmpty())
        {
            return null;
        }
        try
        {
            return Integer.parseInt(s);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private String toStr(Object v)
    {
        return v == null ? null : String.valueOf(v);
    }

    private String typeName(String type)
    {
        switch (type)
        {
            case "1": return "单选题";
            case "2": return "多选题";
            case "3": return "填空题";
            case "4": return "简答题";
            default: return "该题型";
        }
    }

    private int toInt(Object v)
    {
        if (v == null)
        {
            return 0;
        }
        if (v instanceof Number)
        {
            return ((Number) v).intValue();
        }
        try
        {
            return Integer.parseInt(String.valueOf(v));
        }
        catch (NumberFormatException e)
        {
            return 0;
        }
    }

    /**
     * 查询试卷模板
     * 
     * @param paperId 试卷模板主键
     * @return 试卷模板
     */
    @Override
    public XdPaper selectXdPaperByPaperId(Long paperId)
    {
        return paperMapper.selectXdPaperByPaperId(paperId);
    }

    /**
     * 查询试卷模板列表
     * 
     * @param paper 试卷模板
     * @return 试卷模板
     */
    @Override
    public List<XdPaper> selectXdPaperList(XdPaper paper)
    {
        return paperMapper.selectXdPaperList(paper);
    }

    /**
     * 一键组卷聚合流程：一次提交考试、多个科目，批量补建科目/考试科目/试卷。
     * 科目或考试科目缺失时自动补建（按名称精确查重，避免重复）。
     * 每个科目生成一张试卷，统一使用填写的满分/及格分/时长/考试时间。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> composeFlow(PaperComposeFlow flow)
    {
        if (flow == null)
        {
            throw new ServiceException("参数不能为空");
        }
        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();

        // 0. 绑定年级必填：用于区分初中/高中模板，并按年级生成参考班级与学生
        if (flow.getGradeIds() == null || flow.getGradeIds().isEmpty())
        {
            throw new ServiceException("请选择绑定年级");
        }

        // 1. 收集待出卷的科目名（支持多选，也兼容单选 courseName）
        List<String> courseNames = new ArrayList<>();
        if (flow.getCourseNames() != null)
        {
            for (String n : flow.getCourseNames())
            {
                if (n != null && !n.trim().isEmpty())
                {
                    courseNames.add(n.trim());
                }
            }
        }
        if (courseNames.isEmpty() && flow.getCourseName() != null && !flow.getCourseName().trim().isEmpty())
        {
            courseNames.add(flow.getCourseName().trim());
        }
        if (courseNames.isEmpty())
        {
            throw new ServiceException("请至少选择一个科目");
        }

        // 2. 考试：优先用已有 examId，否则按名称查重/新建（只处理一次）
        Long examId = flow.getExamId();
        String examName = "";
        if (examId == null)
        {
            examName = flow.getExamName() == null ? "" : flow.getExamName().trim();
            if (examName.isEmpty())
            {
                throw new ServiceException("考试名称不能为空");
            }
            XdExam cond = new XdExam();
            cond.setExamName(examName);
            List<XdExam> exams = examMapper.selectXdExamList(cond);
            XdExam exam = null;
            for (XdExam e : exams)
            {
                if (examName.equals(e.getExamName()))
                {
                    exam = e;
                    break;
                }
            }
            if (exam == null)
            {
                exam = new XdExam();
                exam.setSchoolId(flow.getSchoolId());
                exam.setExamName(examName);
                exam.setSemester(flow.getSemester());
                exam.setExamType(flow.getExamType());
                exam.setStartTime(flow.getStartTime());
                exam.setStatus("0");
                exam.setDelFlag("0");
                exam.setCreateBy(username);
                exam.setCreateTime(now);
                examMapper.insertXdExam(exam);
            }
            examId = exam.getExamId();
            examName = exam.getExamName();
        }
        else
        {
            XdExam exist = examMapper.selectXdExamByExamId(examId);
            examName = (exist != null && exist.getExamName() != null) ? exist.getExamName() : "";
        }

        // 3. 逐个科目：补建科目、考试科目与试卷（每科一张）
        String paperPrefix = flow.getPaperName() == null ? "" : flow.getPaperName().trim();
        // 各科目独立分值（可选），按科目名索引；未提供时回退到统一分值
        Map<String, PaperComposeFlow.SubjectItem> subjectMap = new HashMap<>();
        if (flow.getSubjects() != null)
        {
            for (PaperComposeFlow.SubjectItem s : flow.getSubjects())
            {
                if (s != null && s.getCourseName() != null && !s.getCourseName().trim().isEmpty())
                {
                    subjectMap.put(s.getCourseName().trim(), s);
                }
            }
        }
        List<Long> paperIds = new ArrayList<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        // 只绑定一个年级时，同步写到考试科目上（考试科目按年级维护默认分值）
        Long composeGradeId = (flow.getGradeIds() != null && flow.getGradeIds().size() == 1)
                ? flow.getGradeIds().get(0) : null;
        for (String courseName : courseNames)
        {
            PaperComposeFlow.SubjectItem sub = subjectMap.get(courseName);
            Integer subDuration = (sub != null && sub.getDuration() != null) ? sub.getDuration() : flow.getDuration();
            BigDecimal subFullScore = (sub != null && sub.getFullScore() != null) ? sub.getFullScore() : flow.getFullScore();
            BigDecimal subPassScore = (sub != null && sub.getPassScore() != null) ? sub.getPassScore() : flow.getPassScore();
            // 3.1 科目：按名称精确查重，缺失则新建
            XdCourse cond = new XdCourse();
            cond.setCourseName(courseName);
            List<XdCourse> courses = courseMapper.selectXdCourseList(cond);
            XdCourse course = null;
            for (XdCourse c : courses)
            {
                if (courseName.equals(c.getCourseName()))
                {
                    course = c;
                    break;
                }
            }
            if (course == null)
            {
                course = new XdCourse();
                course.setCourseName(courseName);
                course.setStatus("0");
                course.setDelFlag("0");
                course.setCreateBy(username);
                course.setCreateTime(now);
                courseMapper.insertXdCourse(course);
            }
            Long courseId = course.getCourseId();

            // 3.2 考试科目：按「考试 + 科目」查重，缺失则新建，存在则用本次值覆盖分值/时长/时间
            XdExamCourse ecCond = new XdExamCourse();
            ecCond.setExamId(examId);
            ecCond.setCourseId(courseId);
            List<XdExamCourse> ecs = examCourseMapper.selectXdExamCourseList(ecCond);
            Long examCourseId;
            if (!ecs.isEmpty())
            {
                examCourseId = ecs.get(0).getExamCourseId();
                XdExamCourse upd = new XdExamCourse();
                upd.setExamCourseId(examCourseId);
                upd.setFullScore(subFullScore);
                upd.setPassScore(subPassScore);
                upd.setDuration(subDuration);
                upd.setStartTime(flow.getStartTime());
                if (composeGradeId != null)
                {
                    upd.setGradeId(composeGradeId);
                }
                upd.setUpdateBy(username);
                upd.setUpdateTime(now);
                examCourseMapper.updateXdExamCourse(upd);
            }
            else
            {
                XdExamCourse ec = new XdExamCourse();
                ec.setExamId(examId);
                ec.setCourseId(courseId);
                ec.setGradeId(composeGradeId);
                ec.setFullScore(subFullScore);
                ec.setPassScore(subPassScore);
                ec.setDuration(subDuration);
                ec.setStartTime(flow.getStartTime());
                ec.setStatus("0");
                ec.setDelFlag("0");
                ec.setCreateBy(username);
                ec.setCreateTime(now);
                examCourseMapper.insertXdExamCourse(ec);
                examCourseId = ec.getExamCourseId();
            }

            // 3.3 试卷：每科一张，名称自动生成；总分优先用该科满分
            String paperName = paperPrefix;
            if (paperName.isEmpty())
            {
                paperName = (examName.isEmpty() ? "" : examName + "-") + courseName;
            }
            else if (courseNames.size() > 1)
            {
                paperName = paperPrefix + "-" + courseName;
            }
            BigDecimal totalScore = subFullScore != null ? subFullScore
                    : (flow.getTotalScore() != null ? flow.getTotalScore() : null);

            XdPaper paper = new XdPaper();
            paper.setExamId(examId);
            paper.setExamCourseId(examCourseId);
            paper.setCourseId(courseId);
            paper.setPaperName(paperName);
            paper.setTotalScore(totalScore);
            paper.setPaperType(flow.getPaperType());
            paper.setStatus("0");
            paper.setDelFlag("0");
            paper.setCreateBy(username);
            paper.setCreateTime(now);
            paperMapper.insertXdPaper(paper);
            paperIds.add(paper.getPaperId());

            // 3.4 绑定年级（用于组卷时区分初中/高中模板）
            if (flow.getGradeIds() != null)
            {
                for (Long gradeId : flow.getGradeIds())
                {
                    if (gradeId == null)
                    {
                        continue;
                    }
                    XdPaperGrade pg = new XdPaperGrade();
                    pg.setPaperId(paper.getPaperId());
                    pg.setGradeId(gradeId);
                    pg.setCreateTime(now);
                    paperMapper.insertPaperGrade(pg);
                }
            }

            // 3.5 按绑定年级自动生成「参考班级与考场」与「学生参考登记」
            int[] participants = syncExamParticipants(examCourseId, flow.getGradeIds(), flow.getSchoolId(), username, now);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("paperId", paper.getPaperId());
            row.put("courseId", courseId);
            row.put("courseName", courseName);
            row.put("examCourseId", examCourseId);
            row.put("paperName", paperName);
            row.put("classCount", participants[0]);
            row.put("studentCount", participants[1]);
            rows.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paperIds", paperIds);
        result.put("paperId", paperIds.isEmpty() ? null : paperIds.get(0));
        result.put("examId", examId);
        result.put("rows", rows);
        result.put("count", paperIds.size());
        return result;
    }

    /**
     * 组卷时按绑定年级同步参考班级与学生参考登记。
     * 规则：年级下全部有效班级写入「参考班级与考场」，班级下全部有效学生写入「学生参考登记」。
     * 已存在的绑定不重复插入（曾被逻辑删除的恢复为有效），座位号按「班级序号+班内序号」生成。
     *
     * @param examCourseId 考试科目ID
     * @param gradeIds 绑定的年级ID集合
     * @param schoolId 学校ID（为空则不限制学校）
     * @param username 操作人
     * @param now 操作时间
     * @return [写入的班级数, 写入的学生数]
     */
    private int[] syncExamParticipants(Long examCourseId, List<Long> gradeIds, Long schoolId, String username, Date now)
    {
        int[] counts = new int[] {0, 0};
        if (examCourseId == null || gradeIds == null || gradeIds.isEmpty())
        {
            return counts;
        }

        // 1. 收集年级下的全部有效班级（按年级顺序去重）
        Map<Long, XdClass> classMap = new LinkedHashMap<>();
        for (Long gradeId : gradeIds)
        {
            if (gradeId == null)
            {
                continue;
            }
            XdClass cond = new XdClass();
            cond.setGradeId(gradeId);
            if (schoolId != null)
            {
                cond.setSchoolId(schoolId);
            }
            for (XdClass c : classMapper.selectXdClassList(cond))
            {
                if (c.getClassId() != null)
                {
                    classMap.putIfAbsent(c.getClassId(), c);
                }
            }
        }
        if (classMap.isEmpty())
        {
            return counts;
        }
        List<Long> classIds = new ArrayList<>(classMap.keySet());

        // 2. 参考班级：已存在则跳过，被逻辑删除的恢复为有效（每组只恢复一条，避免重复）
        Set<Long> existingClassIds = new HashSet<>();
        List<XdExamClass> deletedClasses = new ArrayList<>();
        for (XdExamClass ec : examClassMapper.selectAllByExamCourseId(examCourseId))
        {
            if (ec.getClassId() == null)
            {
                continue;
            }
            if ("0".equals(ec.getDelFlag()))
            {
                existingClassIds.add(ec.getClassId());
            }
            else
            {
                deletedClasses.add(ec);
            }
        }
        for (XdExamClass ec : deletedClasses)
        {
            if (existingClassIds.contains(ec.getClassId()))
            {
                continue;
            }
            XdExamClass upd = new XdExamClass();
            upd.setExamClassId(ec.getExamClassId());
            upd.setDelFlag("0");
            upd.setUpdateBy(username);
            upd.setUpdateTime(now);
            examClassMapper.updateXdExamClass(upd);
            existingClassIds.add(ec.getClassId());
        }
        for (Long classId : classIds)
        {
            if (existingClassIds.contains(classId))
            {
                continue;
            }
            XdExamClass rec = new XdExamClass();
            rec.setExamCourseId(examCourseId);
            rec.setClassId(classId);
            rec.setDelFlag("0");
            rec.setCreateBy(username);
            rec.setCreateTime(now);
            examClassMapper.insertXdExamClass(rec);
        }
        counts[0] = classIds.size();

        // 3. 学生参考登记：班级内学生按学号排序，座位号 = 班级序号 + 班内序号
        Set<Long> existingStudentIds = new HashSet<>();
        List<XdStudentExam> deletedStudents = new ArrayList<>();
        for (XdStudentExam se : studentExamMapper.selectAllByExamCourseId(examCourseId))
        {
            if (se.getStudentId() == null)
            {
                continue;
            }
            if ("0".equals(se.getDelFlag()))
            {
                existingStudentIds.add(se.getStudentId());
            }
            else
            {
                deletedStudents.add(se);
            }
        }
        for (XdStudentExam se : deletedStudents)
        {
            if (existingStudentIds.contains(se.getStudentId()))
            {
                continue;
            }
            XdStudentExam upd = new XdStudentExam();
            upd.setStuExamId(se.getStuExamId());
            upd.setDelFlag("0");
            upd.setUpdateBy(username);
            upd.setUpdateTime(now);
            studentExamMapper.updateXdStudentExam(upd);
            existingStudentIds.add(se.getStudentId());
        }
        int classIndex = 0;
        for (Long classId : classIds)
        {
            classIndex++;
            XdStudent cond = new XdStudent();
            cond.setClassId(classId);
            List<XdStudent> students = new ArrayList<>(studentMapper.selectXdStudentList(cond));
            students.sort(Comparator.comparing(s -> s.getStudentNo() == null ? "" : s.getStudentNo()));
            int seatIndex = 0;
            for (XdStudent stu : students)
            {
                if (stu.getStudentId() == null)
                {
                    continue;
                }
                seatIndex++;
                counts[1]++;
                if (existingStudentIds.contains(stu.getStudentId()))
                {
                    continue;
                }
                XdStudentExam rec = new XdStudentExam();
                rec.setExamCourseId(examCourseId);
                rec.setStudentId(stu.getStudentId());
                rec.setSeatNo(String.format("%02d%02d", classIndex, seatIndex));
                rec.setExamStatus("0");
                rec.setDelFlag("0");
                rec.setCreateBy(username);
                rec.setCreateTime(now);
                studentExamMapper.insertXdStudentExam(rec);
            }
        }
        return counts;
    }

    /**
     * 新增试卷模板
     * 
     * @param paper 试卷模板
     * @return 结果
     */
    @Override
    public int insertXdPaper(XdPaper paper)
    {
        paper.setCreateTime(DateUtils.getNowDate());
        // examCourseId 冗余字段：若未显式传入，但 examId + courseId 齐全，则自动反推，避免用户重复选择
        if (paper.getExamCourseId() == null && paper.getExamId() != null && paper.getCourseId() != null)
        {
            XdExamCourse cond = new XdExamCourse();
            cond.setExamId(paper.getExamId());
            cond.setCourseId(paper.getCourseId());
            List<XdExamCourse> matches = examCourseMapper.selectXdExamCourseList(cond);
            if (!matches.isEmpty())
            {
                paper.setExamCourseId(matches.get(0).getExamCourseId());
            }
        }
        return paperMapper.insertXdPaper(paper);
    }

    /**
     * 修改试卷模板
     * 
     * @param paper 试卷模板
     * @return 结果
     */
    @Override
    public int updateXdPaper(XdPaper paper)
    {
        paper.setUpdateTime(DateUtils.getNowDate());
        // 保持 examCourseId 与「考试 + 科目」一致，避免冗余字段因前端不再单独选择而过期
        if (paper.getExamId() != null && paper.getCourseId() != null)
        {
            XdExamCourse cond = new XdExamCourse();
            cond.setExamId(paper.getExamId());
            cond.setCourseId(paper.getCourseId());
            List<XdExamCourse> matches = examCourseMapper.selectXdExamCourseList(cond);
            if (!matches.isEmpty())
            {
                paper.setExamCourseId(matches.get(0).getExamCourseId());
            }
        }
        return paperMapper.updateXdPaper(paper);
    }

    /**
     * 批量删除试卷模板
     * 
     * @param paperIds 需要删除的试卷模板主键
     * @return 结果
     */
    @Override
    public int deleteXdPaperByPaperIds(Long[] paperIds)
    {
        return paperMapper.deleteXdPaperByPaperIds(paperIds);
    }

    /**
     * 删除试卷模板信息
     * 
     * @param paperId 试卷模板主键
     * @return 结果
     */
    @Override
    public int deleteXdPaperByPaperId(Long paperId)
    {
        return paperMapper.deleteXdPaperByPaperId(paperId);
    }
}

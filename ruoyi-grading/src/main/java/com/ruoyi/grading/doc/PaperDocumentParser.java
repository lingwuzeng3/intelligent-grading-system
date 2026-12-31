package com.ruoyi.grading.doc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 试卷文档解析：把 Word(.docx) / PDF 试卷拆成「题目 + 选项 + 分值」。
 *
 * 识别规则（按行处理）：
 * 1. 题号行：以阿拉伯数字开头，后接 . 、 ． ) ） 之一，例如 "1. 下列说法正确的是（5分）"
 * 2. 选项行：以 A-H 开头，后接 . 、 ． ) ） 之一，例如 "A. 甲的动能大"
 * 3. 其余行并入上一题的题干；新题号出现时结算上一题
 * 4. 分值：题干中形如（5分）/(5分)/[5分]；未标注时默认 5 分
 * 5. 题型：有选项且题干含"多选"→ 多选，有选项→ 单选，含"作文"→ 作文，
 *    含"填空"或下划线→ 填空，其余 → 简答
 *
 * 解析结果只是初稿，识别不出的地方由教师在【题目管理】里修正。
 *
 * @author swz
 * @date 2026-11-02
 */
public class PaperDocumentParser
{
    private static final Logger log = LoggerFactory.getLogger(PaperDocumentParser.class);

    /** 题号行：1. / 1、/ 1．/ 1) */
    private static final Pattern Q_NO = Pattern.compile("^\\s*(\\d{1,3})\\s*[.、．)）]\\s*(.*)$");

    /** 选项行：A. / A、/ A．/ A) */
    private static final Pattern OPT = Pattern.compile("^\\s*([A-Ha-h])\\s*[.、．)）]\\s*(.*)$");

    /** 分值：（5分）/(5 分)/[5分] */
    private static final Pattern SCORE = Pattern.compile("[（(\\[]\\s*(\\d+(?:\\.\\d+)?)\\s*分\\s*[)）\\]]");

    /** 大题标题：一、选择题 / 第二部分 阅读 / 第一节（共5小题） */
    private static final Pattern SECTION = Pattern.compile(
            "^(?:[一二三四五六七八九十]+[、.．]|第[一二三四五六七八九十]+[部分节卷]|（[一二三四五六七八九十]+）)");

    /** 写作节标题只有“满分15分”，没有“每小题X分” */
    private static final Pattern FULL_SCORE = Pattern.compile("满分\\s*(\\d+(?:\\.\\d+)?)\\s*分");

    /** 行首罗马数字 I 常被 OCR 用来代替第 1 题 */
    private static final Pattern FIRST_QUESTION_ROMAN = Pattern.compile("^\\s*I[.、．]\\s*(.*)$");

    /** 英文题干后紧跟着下一题：experiment20.What ... */
    private static final Pattern EMBEDDED_QUESTION = Pattern.compile(
            "(?<=[A-Za-z])(?=\\d{1,3}\\.\\s*[A-Z][a-z])");

    /** 同一行可排列多个选项：A.xxx B.xxx；也兼容 glasses.B.xxx 这种漏空格排版 */
    private static final Pattern OPTION_ANCHOR = Pattern.compile(
            "(?:^|[\\s\\t]|(?<=[a-z]\\.))([A-Ha-h])\\s*[.、．)）]\\s*");

    /** 题干末尾直接接着一个选项：switch roles?A.To speed up ... */
    private static final Pattern INLINE_QUESTION_OPTION = Pattern.compile("[?？]([A-H][.、．)）].*)$");

    /** 七选五、语法填空在原文中的编号空格：__36__ */
    private static final Pattern BLANK_NO = Pattern.compile("_{2,}\\s*(\\d{1,3})\\s*_{2,}");

    /** 同一行的多个文字答案：56. to be held 57. frequency */
    private static final Pattern TEXT_ANSWER_TOKEN = Pattern.compile(
            "(?:^|\\s)(\\d{1,3})\\s*[.、．:：)）]\\s*");

    /** 大题里统一下发的分值：每题 3 分 / 每小题 2 分 */
    private static final Pattern SECTION_SCORE = Pattern.compile("每(?:小)?题\\s*(\\d+(?:\\.\\d+)?)\\s*分");

    /**
     * 参考答案区标题：整行只有答案区标题，也兼容带科目/试卷前缀的写法，
     * 例如「语文试题评分参考」「数学试题答案」「参考答案（含评分标准）」。
     * 各科叫法不同：语文常用「评分参考」，理化常用「参考答案与评分标准」，
     * 题库类文档常用「答案与解析」「答案详解」。只认原来的「参考答案」会把整段答案当成题目解析。
     */
    private static final Pattern ANSWER_SECTION = Pattern.compile(
            "^(?:(?:[^，。！？；：【】\\n]{0,40}?)(?:参考答案与试题解析|参考答案及试题解析|参考答案与评分标准|参考答案及评分标准"
                    + "|参考答案与评分细则|参考答案及评分细则|参考答案与评分意见|参考答案及评分意见|参考答案与解析|参考答案及解析"
                    + "|答案与评分标准|答案及评分标准|答案与解析|答案及解析|参考答案|评分参考|评分标准|评分细则|标准答案"
                    + "|试题答案|答案详解|答案解析|答案速查)|答案)\\s*[:：]?$");

    /** 卷头标题行：2026年普通高等学校招生全国统一考试（全国Ⅰ卷）；不能并入上一题题干 */
    private static final Pattern PAPER_TITLE = Pattern.compile(
            "^(?:\\d{4}\\s*年|20\\d\\d届).*(?:普通高等学校招生|统一考试|模拟考试|学业水平考试|联考).*$");

    /** 连续题号的答案：1-5 BACBD、1～5：BACBD、6—10 BCADA */
    private static final Pattern ANSWER_RANGE = Pattern.compile(
            "^(\\d{1,3})\\s*[-~～—至]\\s*(\\d{1,3})\\s*[:：.、]?\\s*([A-Ha-h]+)");

    /** 单题答案：1.B、1、B、1：B；字母后不能紧跟英文，避免把主观题英文答案误判为选项 */
    private static final Pattern ANSWER_TOKEN = Pattern.compile(
            "(^|[\\s，,；;])(\\d{1,3})\\s*[.、．:：)）]?\\s*([A-Ha-h]{1,8})(?![A-Za-z])");

    /** 逐题文字答案：16. 答案内容 / 16、答案内容 / 16：答案内容 */
    private static final Pattern ANSWER_ITEM = Pattern.compile("^(\\d{1,3})\\s*[.、．:：)）]\\s*(.*)$");

    /** 答案内容前重复书写的标签：答案： / 【答案】 / 参考答案： */
    private static final Pattern ANSWER_LABEL = Pattern.compile(
            "^(?:【(?:参考答案|标准答案|答案)】|(?:参考答案|标准答案|答案))\\s*[:：]?\\s*(.*)$");

    /**
     * 答案区内的大题分隔标题，既不是上一题答案的续行，也不能当作新题号。
     * 兼容「(一)阅读I (19分)」「二、语言文字运用(18分)」「三、写作(60分)」等全角/半角写法。
     */
    private static final Pattern ANSWER_SUBSECTION = Pattern.compile(
            "^(?:[一二三四五六七八九十]+[、.．]|（[一二三四五六七八九十]+）|\\([一二三四五六七八九十]+\\))?\\s*"
                    + "(?:阅读(?:[ⅠⅡⅢⅣⅤIVX]+)?|语言文字运用|写作|选择题|非选择题|客观题|主观题|填空题|简答题|解答题|作文)"
                    + "(?:参考答案|答案)?\\s*(?:（\\d+(?:\\.\\d+)?\\s*分）|\\(\\d+(?:\\.\\d+)?\\s*分\\))?\\s*$");

    /** 题干里直接写的客观题答案：答案：B */
    private static final Pattern INLINE_ANSWER = Pattern.compile("[（(]?答案\\s*[:：]\\s*([A-Ha-h]{1,8})");

    /** 非选择题题干后直接写的单行文字答案 */
    private static final Pattern INLINE_TEXT_ANSWER = Pattern.compile(
            "[（(]?【?答案】?\\s*[:：]\\s*([^\\n]+?)[)）]?(?=\\n|$)");

    /** 题型常量：与字典 question_type 对应 */
    public static final String TYPE_SINGLE = "1";
    public static final String TYPE_MULTI = "2";
    public static final String TYPE_BLANK = "3";
    public static final String TYPE_ESSAY = "4";
    public static final String TYPE_COMPOSITION = "5";
    /** 阅读/听力材料父题（一材料带多小题，父题不占题号） */
    public static final String TYPE_MATERIAL = "6";

    /** 解析出的选项 */
    public static class ParsedOption
    {
        public String key;
        public String text;

        public ParsedOption()
        {
        }

        public ParsedOption(String key, String text)
        {
            this.key = key;
            this.text = text;
        }

        public String getKey()
        {
            return key;
        }

        public void setKey(String key)
        {
            this.key = key;
        }

        public String getText()
        {
            return text;
        }

        public void setText(String text)
        {
            this.text = text;
        }
    }

    /** 解析出的题目 */
    public static class ParsedQuestion
    {
        public String questionNo;
        public String content;
        public String questionType = TYPE_ESSAY;
        public BigDecimal score = new BigDecimal("5");
        public List<ParsedOption> options = new ArrayList<>();

        /** 所属大题标题（如「一、现代文阅读Ⅰ」），导入时用于自动归类 */
        public String section;

        /** 参考答案（客观题为选项字母，如 "B"、"AC"；其它题型为文字答案） */
        public String answer;

        /** 该题所属阅读材料正文（同一材料下的题目共享；导入时生成材料父题，保证材料与题目成组） */
        public String material;

        public String getMaterial()
        {
            return material;
        }

        public void setMaterial(String material)
        {
            this.material = material;
        }

        public String getSection()
        {
            return section;
        }

        public void setSection(String section)
        {
            this.section = section;
        }

        public String getAnswer()
        {
            return answer;
        }

        public void setAnswer(String answer)
        {
            this.answer = answer;
        }

        /** 该选项是否为正确答案（解析到答案时用于入库打标） */
        public boolean isCorrectOption(String key)
        {
            return answer != null && key != null && answer.toUpperCase().contains(key.toUpperCase());
        }

        public String getQuestionNo()
        {
            return questionNo;
        }

        public void setQuestionNo(String questionNo)
        {
            this.questionNo = questionNo;
        }

        public String getContent()
        {
            return content;
        }

        public void setContent(String content)
        {
            this.content = content;
        }

        public String getQuestionType()
        {
            return questionType;
        }

        public void setQuestionType(String questionType)
        {
            this.questionType = questionType;
        }

        public BigDecimal getScore()
        {
            return score;
        }

        public void setScore(BigDecimal score)
        {
            this.score = score;
        }

        public List<ParsedOption> getOptions()
        {
            return options;
        }

        public void setOptions(List<ParsedOption> options)
        {
            this.options = options;
        }
    }

    /**
     * 按扩展名选择解析方式
     *
     * @param fileName 文件名（用于判断格式）
     * @param bytes    文件内容
     */
    public static List<ParsedQuestion> parse(String fileName, byte[] bytes) throws Exception
    {
        return parseLines(extractLines(fileName, bytes));
    }

    /**
     * 只提取纯文本行，不解析题目。用于解析失败时给出「有无文字层」的诊断信息。
     *
     * @param fileName 文件名（用于判断格式）
     * @param bytes    文件内容
     */
    public static List<String> extractLines(String fileName, byte[] bytes) throws Exception
    {
        String name = fileName == null ? "" : fileName.toLowerCase();
        if (name.endsWith(".docx"))
        {
            return readDocx(bytes);
        }
        if (name.endsWith(".pdf"))
        {
            return readPdf(bytes);
        }
        if (name.endsWith(".doc"))
        {
            throw new IllegalArgumentException("暂不支持 .doc 老格式，请在 Word 中另存为 .docx 后再导入");
        }
        throw new IllegalArgumentException("只支持 .docx 或 .pdf 格式的试卷文件");
    }

    /** 读取 Word(.docx) 段落文本 */
    private static List<String> readDocx(byte[] bytes) throws Exception
    {
        List<String> lines = new ArrayList<>();
        try (XWPFDocument doc = new XWPFDocument(new java.io.ByteArrayInputStream(bytes)))
        {
            for (XWPFParagraph p : doc.getParagraphs())
            {
                String text = p.getText();
                if (text != null)
                {
                    // Word 段落内也可能用手动换行隔开下一题或选项
                    for (String line : text.split("\\r?\\n"))
                    {
                        if (!line.trim().isEmpty())
                        {
                            lines.add(line.trim());
                        }
                    }
                }
            }
        }
        return lines;
    }

    /** 读取 PDF 文本（按行） */
    private static List<String> readPdf(byte[] bytes) throws Exception
    {
        List<String> lines = new ArrayList<>();
        try (PDDocument doc = PDDocument.load(bytes))
        {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(doc);
            for (String line : text.split("\\r?\\n"))
            {
                if (line != null && !line.trim().isEmpty())
                {
                    lines.add(line.trim());
                }
            }
        }
        return lines;
    }

    /** 文本行 -> 题目列表 */
    public static List<ParsedQuestion> parseLines(List<String> lines)
    {
        List<ParsedQuestion> result = new ArrayList<>();
        List<ParsedOption> duplicateOptions = new ArrayList<>();
        List<String> preparedLines = prepareLines(lines);
        ParsedQuestion current = null;
        StringBuilder body = new StringBuilder();
        boolean inAnswer = false;
        List<String> answerLines = new ArrayList<>();
        BigDecimal sectionScore = null;
        String sectionName = null;
        // 当前正在收集的材料正文，以及本材料组已确认的材料（同组题目共享）
        StringBuilder materialBuf = new StringBuilder();
        String currentMaterial = null;
        for (String raw : preparedLines)
        {
            String line = raw.replace('\u00a0', ' ').trim();
            if (line.isEmpty())
            {
                continue;
            }
            if (result.isEmpty() && current == null)
            {
                Matcher roman = FIRST_QUESTION_ROMAN.matcher(line);
                if (roman.matches())
                {
                    line = "1. " + roman.group(1);
                }
            }
            if (!inAnswer && isAnswerHeading(line))
            {
                if (current != null)
                {
                    finish(current, body);
                    result.add(current);
                    current = null;
                    body = new StringBuilder();
                }
                inAnswer = true;
                continue;
            }
            if (inAnswer)
            {
                answerLines.add(line);
                continue;
            }
            // 卷头标题（尤其是答案区上方重复印的卷名）不能并进上一题题干，直接丢弃
            if (PAPER_TITLE.matcher(line).matches())
            {
                if (current != null)
                {
                    finish(current, body);
                    result.add(current);
                    current = null;
                    body = new StringBuilder();
                }
                continue;
            }
            if (isSectionHeader(line))
            {
                if (current != null)
                {
                    finish(current, body);
                    result.add(current);
                    current = null;
                    body = new StringBuilder();
                }
                sectionScore = null;
                materialBuf.setLength(0);
                currentMaterial = null;
                // 「第一节（共5小题，满分7.5分）」这类只有分值的小节标题不覆盖上级大题
                if (hasSectionTopic(line))
                {
                    sectionName = line;
                }
                Matcher sm = SECTION_SCORE.matcher(line);
                Matcher full = FULL_SCORE.matcher(line);
                try
                {
                    if (sm.find())
                    {
                        sectionScore = new BigDecimal(sm.group(1));
                    }
                    else if (line.startsWith("第") && line.contains("节") && full.find())
                    {
                        sectionScore = new BigDecimal(full.group(1));
                    }
                }
                catch (Exception ignored)
                {
                    sectionScore = null;
                }
                continue;
            }
            // 听力材料提示和 A/B/C/D 阅读篇目标记不属于上一题题干
            if (current != null && (line.matches("^听第\\d+段.*")
                    || (line.matches("[A-D]") && !current.options.isEmpty())))
            {
                finish(current, body);
                result.add(current);
                current = null;
                body = new StringBuilder();
                // 新的听力/阅读篇目开始，后面的正文重新收集为该组题目的材料
                materialBuf.setLength(0);
                currentMaterial = null;
                continue;
            }

            Matcher qm = Q_NO.matcher(line);
            if (qm.matches())
            {
                String previousNo = current != null ? current.questionNo
                        : result.isEmpty() ? null : result.get(result.size() - 1).questionNo;
                if (current != null)
                {
                    finish(current, body);
                    result.add(current);
                }

                // 题干前收集到的正文即该组题目的材料，同组后续题目共享
                if (materialBuf.length() > 0)
                {
                    currentMaterial = materialBuf.toString().trim();
                    materialBuf.setLength(0);
                }

                String no = qm.group(1);
                if (no.equals(previousNo))
                {
                    // 原文件出现连续两个相同题号时，按顺序修复明显的下一题重号
                    no = String.valueOf(Integer.parseInt(no) + 1);
                }
                current = new ParsedQuestion();
                current.questionNo = no;
                current.section = sectionName;
                current.material = currentMaterial;
                if (sectionScore != null)
                {
                    current.score = sectionScore;
                }
                String rest = qm.group(2).trim();
                if (!splitOptionLine(rest).isEmpty())
                {
                    // 完形填空常写成“41. A.xxx B.xxx C.xxx D.xxx”，正文在上方阅读材料中
                    body = new StringBuilder("第 " + no + " 空");
                    addOptionsFromLine(current, rest, duplicateOptions);
                }
                else
                {
                    body = new StringBuilder(rest);
                }
                continue;
            }

            if (current != null && canBeOption(body) && !splitOptionLine(line).isEmpty())
            {
                addOptionsFromLine(current, line, duplicateOptions);
            }
            else if (current != null && isMaterialStart(line))
            {
                // 上一题之后出现的「阅读下面的文字/材料一/Passage B」是下一组题目的材料开头
                finish(current, body);
                result.add(current);
                current = null;
                body = new StringBuilder();
                materialBuf.setLength(0);
                currentMaterial = null;
                materialBuf.append(line);
            }
            else if (current != null)
            {
                if (body.length() > 0)
                {
                    body.append('\n');
                }
                body.append(line);
            }
            else if (sectionName != null && !isPaperHeaderLine(line))
            {
                // 题干之前的正文统一收集为该组题目的材料
                if (materialBuf.length() > 0)
                {
                    materialBuf.append('\n');
                }
                materialBuf.append(line);
            }
        }
        if (current != null)
        {
            finish(current, body);
            result.add(current);
        }

        fillMissingOptions(result, duplicateOptions);
        repairInterleavedOptions(result, duplicateOptions);
        addSharedBlankQuestions(result, preparedLines, answerLines);
        addTextAnswerQuestions(result, preparedLines, answerLines);
        addWritingQuestions(result, preparedLines, answerLines);
        result.sort((a, b) -> Integer.compare(parseQuestionNo(a.questionNo), parseQuestionNo(b.questionNo)));
        applyAnswers(result, answerLines);
        applyTextAnswers(result, parseTextAnswers(answerLines));
        return result;
    }

    /** 卷头说明（注意事项、考试时间等）不能当成材料正文 */
    private static boolean isPaperHeaderLine(String line)
    {
        return line.matches("^(注意事项|本试卷|答题前|考试时间|满分\\d|姓名|班级|考号|准考证号).*");
    }

    /** 判断一行是否为阅读/听力材料的开头（材料组的分界标志） */
    private static boolean isMaterialStart(String line)
    {
        if (line == null || line.length() < 4)
        {
            return false;
        }
        return line.matches("^(阅读下面的|阅读下列|阅读下面|阅读材料|阅读短文|阅读文本|阅读对话|读下面的|听下面一段|听第\\d+段|Passage\\s*[A-Z]|Text\\s*\\d)"
                + ".*")
                || line.matches("^材料[一二三四五六七八九十]+\\s*[：:（(].*");
    }

    /** 规范Word手动换行和英文题干后没有分隔符的下一题 */
    private static List<String> prepareLines(List<String> lines)
    {
        List<String> prepared = new ArrayList<>();
        if (lines == null)
        {
            return prepared;
        }
        for (String raw : lines)
        {
            if (raw == null)
            {
                continue;
            }
            for (String part : raw.split("\\r?\\n"))
            {
                // 中文试卷常用全角空格分隔同一行的多个选项，统一成半角空格才好拆选项
                String line = part.replace('\u3000', ' ').replace('\u00a0', ' ').trim();
                if (line.isEmpty())
                {
                    continue;
                }
                int start = 0;
                Matcher embedded = EMBEDDED_QUESTION.matcher(line);
                while (embedded.find())
                {
                    int cut = embedded.start();
                    if (cut > start)
                    {
                        prepared.add(line.substring(start, cut).trim());
                        start = cut;
                    }
                }
                if (start < line.length())
                {
                    prepared.add(line.substring(start).trim());
                }
            }
        }
        return prepared;
    }

    /** 把一行里的多个选项拆开；不是选项行时返回空列表 */
    private static List<String> splitOptionLine(String line)
    {
        List<String> pieces = new ArrayList<>();
        if (line == null)
        {
            return pieces;
        }
        Matcher anchors = OPTION_ANCHOR.matcher(line);
        List<Integer> starts = new ArrayList<>();
        while (anchors.find())
        {
            int keyStart = anchors.start(1);
            if (starts.isEmpty() && keyStart != 0)
            {
                return pieces;
            }
            starts.add(keyStart);
        }
        for (int i = 0; i < starts.size(); i++)
        {
            int from = starts.get(i);
            int to = i + 1 < starts.size() ? starts.get(i + 1) : line.length();
            String piece = line.substring(from, to).trim();
            if (!piece.isEmpty())
            {
                pieces.add(piece);
            }
        }
        return pieces;
    }

    private static void addOptionsFromLine(ParsedQuestion question, String line, List<ParsedOption> duplicateOptions)
    {
        for (String piece : splitOptionLine(line))
        {
            Matcher om = OPT.matcher(piece);
            if (!om.matches())
            {
                continue;
            }
            String key = om.group(1).toUpperCase();
            String text = om.group(2).trim();
            if (!hasOption(question.options, key))
            {
                question.options.add(new ParsedOption(key, text));
            }
            else
            {
                // 阅读题常有重复排列选项；听力个别错位选项则留给后续缺选项的题补齐
                duplicateOptions.add(new ParsedOption(key, text));
            }
        }
    }

    private static boolean hasOption(List<ParsedOption> options, String key)
    {
        for (ParsedOption option : options)
        {
            if (option.key.equalsIgnoreCase(key))
            {
                return true;
            }
        }
        return false;
    }

    private static void fillMissingOptions(List<ParsedQuestion> questions, List<ParsedOption> duplicateOptions)
    {
        for (ParsedQuestion question : questions)
        {
            if (question.options.isEmpty() || question.options.size() >= 3)
            {
                continue;
            }
            java.util.Iterator<ParsedOption> iterator = duplicateOptions.iterator();
            while (iterator.hasNext() && question.options.size() < 3)
            {
                ParsedOption option = iterator.next();
                if (!hasOption(question.options, option.key))
                {
                    question.options.add(option);
                    iterator.remove();
                }
            }
            question.options.sort((a, b) -> a.key.compareTo(b.key));
        }
    }

    /** 还原油墨排版造成的相邻题选项交错：上一题A在题干后，B/C排在下一题题号后 */
    private static void repairInterleavedOptions(List<ParsedQuestion> questions, List<ParsedOption> duplicateOptions)
    {
        for (int i = 1; i < questions.size(); i++)
        {
            ParsedQuestion previous = questions.get(i - 1);
            ParsedQuestion current = questions.get(i);
            if (parseQuestionNo(previous.questionNo) + 1 != parseQuestionNo(current.questionNo)
                    || previous.content == null || current.options.size() < 3)
            {
                continue;
            }
            Matcher inline = INLINE_QUESTION_OPTION.matcher(previous.content);
            if (!inline.find())
            {
                continue;
            }
            String optionText = inline.group(1);
            previous.content = previous.content.substring(0, inline.start(1)).trim();
            addOptionsFromLine(previous, optionText, duplicateOptions);

            java.util.Iterator<ParsedOption> currentOptions = current.options.iterator();
            while (currentOptions.hasNext() && previous.options.size() < 3)
            {
                ParsedOption option = currentOptions.next();
                if (!hasOption(previous.options, option.key))
                {
                    previous.options.add(option);
                    currentOptions.remove();
                }
            }
            java.util.Iterator<ParsedOption> duplicates = duplicateOptions.iterator();
            while (duplicates.hasNext() && current.options.size() < 3)
            {
                ParsedOption option = duplicates.next();
                if (!hasOption(current.options, option.key))
                {
                    current.options.add(option);
                    duplicates.remove();
                }
            }
            previous.options.sort((a, b) -> a.key.compareTo(b.key));
            current.options.sort((a, b) -> a.key.compareTo(b.key));
            if (previous.options.size() >= 3)
            {
                previous.questionType = TYPE_SINGLE;
            }
        }
    }

    private static java.util.Map<String, String> parseObjectiveAnswers(List<String> answerLines)
    {
        java.util.Map<String, String> answers = new java.util.LinkedHashMap<>();
        for (String line : answerLines)
        {
            if (line.startsWith("第二节") || line.startsWith("第四部分"))
            {
                break;
            }
            Matcher token = ANSWER_TOKEN.matcher(line);
            while (token.find())
            {
                answers.put(token.group(2), token.group(3).toUpperCase());
            }
        }
        return answers;
    }

    /** 七选五等题目只在阅读材料里标注空格，按编号空格和共享选项补成独立题目 */
    private static void addSharedBlankQuestions(List<ParsedQuestion> result, List<String> lines, List<String> answerLines)
    {
        java.util.Map<String, String> answers = parseObjectiveAnswers(answerLines);
        List<ParsedOption> sharedOptions = extractSharedOptions(lines, answers);
        if (sharedOptions.isEmpty())
        {
            return;
        }
        java.util.Set<String> added = new java.util.HashSet<>();
        for (int i = 0; i < lines.size(); i++)
        {
            String line = lines.get(i);
            if (isAnswerHeading(line))
            {
                break;
            }
            String section = sectionForLine(lines, i);
            Matcher blank = BLANK_NO.matcher(line);
            while (blank.find())
            {
                String no = blank.group(1);
                if (!answers.containsKey(no) || !added.add(no) || findQuestion(result, no) != null)
                {
                    continue;
                }
                ParsedQuestion question = new ParsedQuestion();
                question.questionNo = no;
                question.section = section;
                // 短文随小题一起保存，组卷时才能按「一篇材料 + 其下小题」整组入卷
                question.material = passageForLine(lines, i);
                question.content = "从短文后的选项中选出可以填入第 " + no + " 空的最佳选项。";
                question.questionType = TYPE_SINGLE;
                question.score = findSectionScore(lines, no);
                for (ParsedOption option : sharedOptions)
                {
                    question.options.add(new ParsedOption(option.key, option.text));
                }
                result.add(question);
            }
        }
    }

    private static List<ParsedOption> extractSharedOptions(List<String> lines, java.util.Map<String, String> answers)
    {
        List<ParsedOption> options = new ArrayList<>();
        boolean collect = false;
        for (String line : lines)
        {
            if (isAnswerHeading(line) || (collect && isSectionHeader(line)))
            {
                break;
            }
            Matcher blank = BLANK_NO.matcher(line);
            while (blank.find())
            {
                if (answers.containsKey(blank.group(1)))
                {
                    collect = true;
                }
            }
            if (!collect)
            {
                continue;
            }
            for (String piece : splitOptionLine(line))
            {
                Matcher om = OPT.matcher(piece);
                if (om.matches() && !hasOption(options, om.group(1)))
                {
                    options.add(new ParsedOption(om.group(1).toUpperCase(), om.group(2).trim()));
                }
            }
        }
        options.sort((a, b) -> a.key.compareTo(b.key));
        return options;
    }

    private static BigDecimal findSectionScore(List<String> lines, String blankNo)
    {
        BigDecimal score = new BigDecimal("5");
        for (String line : lines)
        {
            if (isSectionHeader(line))
            {
                Matcher sm = SECTION_SCORE.matcher(line);
                if (sm.find())
                {
                    score = new BigDecimal(sm.group(1));
                }
            }
            Matcher blank = BLANK_NO.matcher(line);
            while (blank.find())
            {
                if (blank.group(1).equals(blankNo))
                {
                    return score;
                }
            }
        }
        return score;
    }

    /** 语法填空答案常一行排列多题，逐题切分并补齐原文未单独占行的题目 */
    private static java.util.Map<String, String> parseTextAnswers(List<String> answerLines)
    {
        java.util.Map<String, String> answers = new java.util.LinkedHashMap<>();
        boolean active = false;
        for (String line : answerLines)
        {
            if (line.startsWith("第四部分") && line.contains("写作"))
            {
                break;
            }
            if (line.matches("^第二节.*共\\s*10\\s*小题.*"))
            {
                active = true;
                continue;
            }
            if (!active)
            {
                continue;
            }
            Matcher token = TEXT_ANSWER_TOKEN.matcher(line);
            String previousNo = null;
            int previousBodyStart = -1;
            while (token.find())
            {
                if (previousNo != null)
                {
                    answers.put(previousNo, line.substring(previousBodyStart, token.start()).trim());
                }
                previousNo = token.group(1);
                previousBodyStart = token.end();
            }
            if (previousNo != null)
            {
                answers.put(previousNo, line.substring(previousBodyStart).trim());
            }
        }
        return answers;
    }

    private static void addTextAnswerQuestions(List<ParsedQuestion> result, List<String> lines, List<String> answerLines)
    {
        for (java.util.Map.Entry<String, String> entry : parseTextAnswers(answerLines).entrySet())
        {
            String no = entry.getKey();
            if (findQuestion(result, no) != null)
            {
                continue;
            }
            ParsedQuestion question = new ParsedQuestion();
            question.questionNo = no;
            question.section = sectionForQuestionNo(lines, no);
            if (question.section == null)
            {
                question.section = nearestSection(result, no);
            }
            question.content = "第 " + no + " 空：在空白处填入1个适当的单词或括号内单词的正确形式。";
            question.questionType = TYPE_BLANK;
            question.score = new BigDecimal("1.5");
            question.answer = entry.getValue();
            // 短文随小题一起保存，组卷时才能按「一篇材料 + 其下小题」整组入卷
            question.material = passageForSection(lines, question.section);
            result.add(question);
        }
    }

    private static void applyTextAnswers(List<ParsedQuestion> result, java.util.Map<String, String> answers)
    {
        for (java.util.Map.Entry<String, String> entry : answers.entrySet())
        {
            ParsedQuestion question = findQuestion(result, entry.getKey());
            if (question != null)
            {
                question.answer = entry.getValue();
            }
        }
    }

    /** 标准英语写作两节通常不印66/67题号，按前后两个写作节补齐题目与范文 */
    private static void addWritingQuestions(List<ParsedQuestion> result, List<String> lines, List<String> answerLines)
    {
        int answerStart = findAnswerStart(lines);
        int writing = findLine(lines, 0, answerStart, "第四部分", "写作");
        if (writing < 0)
        {
            return;
        }
        int first = findLine(lines, writing + 1, answerStart, "第一节", null);
        int second = findLine(lines, writing + 1, answerStart, "第二节", null);
        if (first < 0 || second < 0 || first >= second)
        {
            return;
        }
        int answerWriting = findLine(answerLines, 0, answerLines.size(), "第四部分", "写作");
        int answerFirst = findLine(answerLines, answerWriting + 1, answerLines.size(), "第一节", null);
        int answerSecond = findLine(answerLines, answerWriting + 1, answerLines.size(), "第二节", null);
        int nextNo = 1;
        for (ParsedQuestion question : result)
        {
            nextNo = Math.max(nextNo, parseQuestionNo(question.questionNo) + 1);
        }
        addWritingQuestion(result, String.valueOf(nextNo), sectionForLine(lines, writing + 1),
                joinLines(lines, first + 1, second, false),
                sectionFullScore(lines.get(first)), joinLines(answerLines, answerFirst + 1, answerSecond, true));
        addWritingQuestion(result, String.valueOf(nextNo + 1), sectionForLine(lines, writing + 1),
                joinLines(lines, second + 1, answerStart, false),
                sectionFullScore(lines.get(second)), joinLines(answerLines, answerSecond + 1, answerLines.size(), true));
    }

    private static void addWritingQuestion(List<ParsedQuestion> result, String no, String section, String content, BigDecimal score, String answer)
    {
        if (content.isEmpty() || findQuestion(result, no) != null)
        {
            return;
        }
        ParsedQuestion question = new ParsedQuestion();
        question.questionNo = no;
        question.section = section;
        question.content = content;
        question.questionType = TYPE_COMPOSITION;
        question.score = score;
        question.answer = answer;
        result.add(question);
    }

    private static int findAnswerStart(List<String> lines)
    {
        for (int i = 0; i < lines.size(); i++)
        {
            if (isAnswerHeading(lines.get(i)))
            {
                return i;
            }
        }
        return lines.size();
    }

    /**
     * 判断一行是不是答案区标题：先去掉空白、两侧的【】和末尾括注再匹配，
     * 兼容「【参考答案】」「参考答案（含评分标准）」这类写法。
     */
    private static boolean isAnswerHeading(String line)
    {
        if (line == null)
        {
            return false;
        }
        String n = line.replaceAll("\\s+", "");
        if (n.startsWith("【") && n.endsWith("】") && n.length() > 2)
        {
            n = n.substring(1, n.length() - 1);
        }
        n = n.replaceAll("[（(][^（）()]{0,20}[）)]$", "");
        return ANSWER_SECTION.matcher(n).matches();
    }

    private static int findLine(List<String> lines, int from, int to, String prefix, String contains)
    {
        if (from < 0)
        {
            from = 0;
        }
        for (int i = from; i < to; i++)
        {
            String line = lines.get(i);
            if (line.startsWith(prefix) && (contains == null || line.contains(contains)))
            {
                return i;
            }
        }
        return -1;
    }

    private static String joinLines(List<String> lines, int from, int to, boolean removeVersionLabel)
    {
        StringBuilder content = new StringBuilder();
        if (from < 0 || to < 0)
        {
            return "";
        }
        for (int i = from; i < to && i < lines.size(); i++)
        {
            String line = lines.get(i).trim();
            if (line.isEmpty() || (removeVersionLabel && line.matches("(?i)One possible version:?")))
            {
                continue;
            }
            if (content.length() > 0)
            {
                content.append('\n');
            }
            content.append(line);
        }
        return content.toString();
    }

    private static BigDecimal sectionFullScore(String line)
    {
        Matcher full = FULL_SCORE.matcher(line);
        return full.find() ? new BigDecimal(full.group(1)) : new BigDecimal("5");
    }

    private static ParsedQuestion findQuestion(List<ParsedQuestion> questions, String no)
    {
        for (ParsedQuestion question : questions)
        {
            if (no.equals(question.questionNo))
            {
                return question;
            }
        }
        return null;
    }

    private static int parseQuestionNo(String no)
    {
        try
        {
            return Integer.parseInt(no);
        }
        catch (Exception ignored)
        {
            return Integer.MAX_VALUE;
        }
    }

    /**
     * 把参考答案区里的答案回填到题目上。
     *
     * 支持三种写法：
     * 1. 连续题号：1-5 BACBD / 1～5：BACBD
     * 2. 逐题客观题答案：1.B 2.C 或每题一行 1. B
     * 3. 逐题文字答案：16. 答案内容；未写新题号的后续行作为该题答案续段
     */
    private static void applyAnswers(List<ParsedQuestion> questions, List<String> answerLines)
    {
        if (questions == null || questions.isEmpty() || answerLines == null || answerLines.isEmpty())
        {
            return;
        }
        java.util.Map<String, ParsedQuestion> byNo = new java.util.HashMap<>();
        for (ParsedQuestion q : questions)
        {
            if (q.questionNo != null)
            {
                byNo.put(q.questionNo, q);
            }
        }
        String textAnswerNo = null;
        for (String line : answerLines)
        {
            String text = line.replace('\u00a0', ' ').trim();
            if (text.isEmpty())
            {
                continue;
            }
            if (ANSWER_SUBSECTION.matcher(text).matches() || isSectionHeader(text))
            {
                textAnswerNo = null;
                continue;
            }
            Matcher rm = ANSWER_RANGE.matcher(text);
            if (rm.find())
            {
                int from = Integer.parseInt(rm.group(1));
                int to = Integer.parseInt(rm.group(2));
                String letters = rm.group(3).replace(" ", "").toUpperCase();
                for (int i = 0; i < letters.length() && from + i <= to; i++)
                {
                    assignAnswer(byNo, String.valueOf(from + i), String.valueOf(letters.charAt(i)));
                }
                textAnswerNo = null;
                continue;
            }

            // 同一行可排列多个客观题答案；只有带选项的题才按这种简写解析
            boolean objectiveLine = false;
            Matcher tm = ANSWER_TOKEN.matcher(text);
            while (tm.find())
            {
                String no = tm.group(2);
                ParsedQuestion q = byNo.get(no);
                if (q != null && !q.options.isEmpty())
                {
                    assignAnswer(byNo, no, tm.group(3).toUpperCase());
                    objectiveLine = true;
                }
            }
            if (objectiveLine)
            {
                textAnswerNo = null;
                continue;
            }

            Matcher im = ANSWER_ITEM.matcher(text);
            if (im.matches())
            {
                String no = im.group(1);
                ParsedQuestion q = byNo.get(no);
                if (q != null)
                {
                    String answer = cleanAnswerText(im.group(2));
                    if (!q.options.isEmpty() && answer.matches("[A-Ha-h]{1,8}"))
                    {
                        assignAnswer(byNo, no, answer.toUpperCase());
                    }
                    else
                    {
                        q.answer = answer;
                    }
                    textAnswerNo = no;
                }
                continue;
            }

            // 主观题参考答案常有多段，遇到下一个题号前都归入当前题
            if (textAnswerNo != null)
            {
                ParsedQuestion q = byNo.get(textAnswerNo);
                if (q != null)
                {
                    q.answer = q.answer == null || q.answer.isEmpty() ? text : q.answer + "\n" + text;
                }
            }
        }
    }

    private static String cleanAnswerText(String text)
    {
        String value = text == null ? "" : text.trim();
        Matcher label = ANSWER_LABEL.matcher(value);
        if (label.matches())
        {
            value = label.group(1).trim();
        }
        // 答案前常重复标注分值：1.(3分)C → C；只留真正的答案内容
        return value.replaceFirst("^[（(]\\s*\\d+(?:\\.\\d+)?\\s*分\\s*[)）]\\s*", "");
    }

    /** 客观题答案回填：保存答案字母；有选项时同时用于正确选项打标 */
    private static void assignAnswer(java.util.Map<String, ParsedQuestion> byNo, String no, String letters)
    {
        ParsedQuestion q = byNo.get(no);
        if (q == null || letters == null || letters.isEmpty())
        {
            return;
        }
        q.answer = letters;
        if (!q.options.isEmpty() && letters.length() > 1)
        {
            // 多个字母就是多选；单个字母不覆盖题型（大题标题里可能已经写明「多选」）
            q.questionType = TYPE_MULTI;
        }
    }

    /** 大题标题行（一、选择题 / 第二部分 非选择题 / （一）阅读题）是否真的带题型信息 */
    private static boolean hasSectionTopic(String line)
    {
        if (line == null)
        {
            return false;
        }
        String s = line.trim();
        s = s.replaceAll("^第[一二三四五六七八九十]+[部分节卷]", "");
        s = s.replaceAll("^[一二三四五六七八九十]+[、.．]", "");
        s = s.replaceAll("^[（(][一二三四五六七八九十]+[）)]", "");
        s = s.replaceAll("[（(][^）)]*[）)]", "");
        s = s.replaceAll("[\\s\\u3000：:、，,。.；;]", "");
        return s.length() >= 2;
    }

    /**
     * 从指定行往前回溯所属大题标题：判定规则与 parseLines 保持一致，
     * 只有带题型信息的大题标题才作为归属，避免「第一节（共5小题…）」覆盖上级大题。
     */
    private static String sectionForLine(List<String> lines, int index)
    {
        String section = null;
        int end = Math.min(index, lines.size());
        for (int i = 0; i < end; i++)
        {
            String line = lines.get(i);
            if (isAnswerHeading(line))
            {
                break;
            }
            if (isSectionHeader(line) && hasSectionTopic(line))
            {
                section = line;
            }
        }
        return section;
    }

    /**
     * 取某个大题（或其后小节）下的短文正文，用于正文里挖空、题目由答案补出来的题型
     * （七选五、语法填空等）：从小节标题之后开始，到选项块、下一小节/下一大题或答案区之前，
     * 保证每道小题都带上所属的短文材料，任何科目都按同一规则处理。
     */
    private static String passageForSection(List<String> lines, String sectionName)
    {
        if (sectionName == null || sectionName.trim().isEmpty())
        {
            return null;
        }
        int answerStart = findAnswerStart(lines);
        String target = sectionName.trim();
        int bigStart = -1;
        int start = -1;
        for (int i = 0; i < answerStart; i++)
        {
            String line = lines.get(i);
            if (!isSectionHeader(line))
            {
                continue;
            }
            if (line.trim().equals(target))
            {
                bigStart = i;
                start = i;
                continue;
            }
            if (bigStart < 0)
            {
                continue;
            }
            if (hasSectionTopic(line))
            {
                // 已经进入下一个大题，短文到此为止
                break;
            }
            // 同一大题下的小节标题（第一节/第二节）：短文从小节标题之后开始
            start = i;
        }
        if (start < 0)
        {
            return null;
        }
        return passageFrom(lines, start);
    }

    /** 取某一行的上级小节正文：从最近的小节/大题标题之后开始，到选项块、下一小节或答案区之前 */
    private static String passageForLine(List<String> lines, int index)
    {
        int start = -1;
        for (int i = Math.min(index, lines.size() - 1); i >= 0; i--)
        {
            if (isSectionHeader(lines.get(i)))
            {
                start = i;
                break;
            }
        }
        return start < 0 ? null : passageFrom(lines, start);
    }

    /** 从标题行之后开始收集短文正文，遇到下一处标题、答案区或选项块即停止 */
    private static String passageFrom(List<String> lines, int start)
    {
        int answerStart = findAnswerStart(lines);
        StringBuilder buf = new StringBuilder();
        for (int i = start + 1; i < answerStart; i++)
        {
            String line = lines.get(i);
            if (isSectionHeader(line) || isAnswerHeading(line))
            {
                break;
            }
            // 选项块（A. … B. …）不属于短文正文
            if (buf.length() > 0 && !splitOptionLine(line).isEmpty())
            {
                break;
            }
            if (buf.length() > 0)
            {
                buf.append('\n');
            }
            buf.append(line);
        }
        return buf.length() == 0 ? null : buf.toString().trim();
    }

    /**
     * 按题号在原文正文中定位题目所在行，返回其所属大题标题；正文里找不到该题号时返回 null。
     * 兼容「56. 题干」「(56) ___」「__56__」等编号写法。
     */
    private static String sectionForQuestionNo(List<String> lines, String no)
    {
        if (no == null || no.isEmpty())
        {
            return null;
        }
        int answerStart = findAnswerStart(lines);
        for (int i = 0; i < answerStart; i++)
        {
            if (lineContainsNo(lines.get(i), no))
            {
                return sectionForLine(lines, i + 1);
            }
        }
        return null;
    }

    /** 一行里是否出现指定题号：行首题号、括号题号或下划线空格编号 */
    private static boolean lineContainsNo(String line, String no)
    {
        if (line == null)
        {
            return false;
        }
        if (line.matches("^\\s*" + no + "\\s*[.、．)）].*") || line.matches("^[（(]\\s*" + no + "\\s*[）)].*"))
        {
            return true;
        }
        Matcher blank = BLANK_NO.matcher(line);
        while (blank.find())
        {
            if (blank.group(1).equals(no))
            {
                return true;
            }
        }
        return false;
    }

    /** 原文中定位不到题号时，按题号就近继承已有题目的所属大题 */
    private static String nearestSection(List<ParsedQuestion> result, String no)
    {
        int target = parseQuestionNo(no);
        String lower = null;
        int lowerNo = -1;
        String upper = null;
        int upperNo = Integer.MAX_VALUE;
        for (ParsedQuestion q : result)
        {
            if (q.section == null || q.section.trim().isEmpty() || q.questionNo == null)
            {
                continue;
            }
            int qNo = parseQuestionNo(q.questionNo);
            if (qNo <= target && qNo > lowerNo)
            {
                lowerNo = qNo;
                lower = q.section;
            }
            else if (qNo > target && qNo < upperNo)
            {
                upperNo = qNo;
                upper = q.section;
            }
        }
        return lower != null ? lower : upper;
    }

    private static boolean isSectionHeader(String line)
    {
        if (!SECTION.matcher(line).lookingAt())
        {
            return false;
        }
        // 必须带题型关键字或「每题 X 分」才算标题，避免把「一、……题目内容」误当成标题。
        // 关键字覆盖语文、数学、英语、物理、化学、生物、政治、历史、地理等各科的常见大题说法
        return line.contains("每题") || line.contains("每小题") || line.contains("满分") || line.contains("选择") || line.contains("填空")
                || line.contains("判断") || line.contains("简答") || line.contains("解答") || line.contains("计算")
                || line.contains("作文") || line.contains("写作") || line.contains("阅读") || line.contains("语言")
                || line.contains("综合") || line.contains("实验") || line.contains("探究") || line.contains("分析")
                || line.contains("评析") || line.contains("回答") || line.contains("论述") || line.contains("作图")
                || line.contains("翻译") || line.contains("默写") || line.contains("名著") || line.contains("对话")
                || line.contains("听力") || line.contains("实践") || line.contains("材料");
    }

    /** 题干已有内容才允许挂选项，避免把 "A." 开头的普通句子误认成选项 */
    private static boolean canBeOption(StringBuilder body)
    {
        return body != null && body.length() > 0;
    }

    /** 结算题干：提取分值、判断题型 */
    private static void finish(ParsedQuestion q, StringBuilder body)
    {
        String content = body == null ? "" : body.toString().trim();
        Matcher sm = SCORE.matcher(content);
        if (sm.find())
        {
            try
            {
                q.score = new BigDecimal(sm.group(1));
            }
            catch (Exception ignored)
            {
                // 分值解析失败时保留默认值
            }
        }
        // 题干里直接写了「答案：B」时一并取走，避免把答案留在题干里
        Matcher am = INLINE_ANSWER.matcher(content);
        if (am.find())
        {
            q.answer = am.group(1).toUpperCase();
            content = (content.substring(0, am.start()) + content.substring(am.end())).trim();
        }
        else if (q.options.isEmpty())
        {
            Matcher textAnswer = INLINE_TEXT_ANSWER.matcher(content);
            if (textAnswer.find())
            {
                q.answer = textAnswer.group(1).trim();
                content = (content.substring(0, textAnswer.start()) + content.substring(textAnswer.end())).trim();
            }
        }
        q.content = content;
        if (!q.options.isEmpty())
        {
            q.questionType = content.contains("多选") || content.contains("多项选择")
                    || (q.answer != null && q.answer.length() > 1) ? TYPE_MULTI : TYPE_SINGLE;
        }
        else if (content.contains("作文") || content.contains("写作"))
        {
            q.questionType = TYPE_COMPOSITION;
        }
        else if (content.contains("填空") || content.contains("___") || content.contains("＿＿"))
        {
            q.questionType = TYPE_BLANK;
        }
        else
        {
            q.questionType = TYPE_ESSAY;
        }
        if (q.content.isEmpty())
        {
            q.content = "第 " + q.questionNo + " 题";
        }
    }
}

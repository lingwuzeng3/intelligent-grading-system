package com.ruoyi.grading.doc;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.grading.domain.PaperImportRequest;
import com.ruoyi.grading.domain.XdExam;
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.mapper.XdExamCourseMapper;
import com.ruoyi.grading.mapper.XdExamMapper;
import com.ruoyi.grading.mapper.XdPaperMapper;
import com.ruoyi.grading.mapper.XdQuestionMapper;
import com.ruoyi.grading.omr.OmrBlockCropper;
import com.ruoyi.grading.service.IXdQuestionService;

/**
 * 试卷文件导入服务：把老师在系统外出的 PDF/Word 试卷直接变成一份可改卷的试卷。
 *
 * 流程：
 * 1. 校验考试科目（必须先建好考试与考试科目，试卷挂在科目下）；
 * 2. 解析文件里的题目与「参考答案」区；
 * 3. 新建试卷并写入题目（客观题答案同时写到选项的正确标记，扫描判分只认这个）；
 * 4. 原文件存到 profile 目录；PDF直接逐页渲染，Word先转PDF再渲染，供原版式预览与打印。
 *
 * @author swz
 * @date 2026-11-04
 */
@Service
public class PaperFileImportService
{
    private static final Logger log = LoggerFactory.getLogger(PaperFileImportService.class);

    /** 原卷预览最多渲染页数，防止超大文件拖垮服务 */
    private static final int MAX_PREVIEW_PAGES = 60;

    /** 预览图渲染分辨率：110 DPI 足够看清卷面，文件也不至于过大 */
    private static final int PREVIEW_DPI = 110;

    /** 旧试卷首次打开时重新生成一次无答案预览 */
    private static final String QUESTION_PREVIEW_MARKER = "questions-only-v1.flag";

    /** 预览图后台生成中的标记文件，避免生成期间重复触发 Word 转 PDF */
    private static final String PREVIEW_BUILDING_FLAG = "preview-building.flag";

    /** 原卷预览属重活（Word 转 PDF + 逐页渲染），放到后台线程执行，导入接口先返回 */
    private static final ExecutorService PREVIEW_EXECUTOR = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "paper-preview-builder");
        t.setDaemon(true);
        return t;
    });

    /** 与题目解析器一致的答案区独立标题，覆盖各科常见叫法（评分参考 / 参考答案与评分标准 / 答案与解析等） */
    private static final Pattern PREVIEW_ANSWER_SECTION = Pattern.compile(
            "^(?:(?:[^，。！？；：【】\\n]{0,40}?)(?:参考答案与试题解析|参考答案及试题解析|参考答案与评分标准|参考答案及评分标准"
                    + "|参考答案与评分细则|参考答案及评分细则|参考答案与评分意见|参考答案及评分意见|参考答案与解析|参考答案及解析"
                    + "|答案与评分标准|答案及评分标准|答案与解析|答案及解析|参考答案|评分参考|评分标准|评分细则|标准答案"
                    + "|试题答案|答案详解|答案解析|答案速查)|答案)\\s*[:：]?$");

    /** 可用 grading.paper.converter 配置为其它环境的 soffice 绝对路径 */
    @Value("${grading.paper.converter:soffice}")
    private String converterCommand;

    @Autowired
    private PaperDocumentImportService documentImportService;

    @Autowired
    private XdExamCourseMapper examCourseMapper;

    @Autowired
    private XdExamMapper examMapper;

    @Autowired
    private XdPaperMapper paperMapper;

    @Autowired
    private XdQuestionMapper questionMapper;

    @Autowired
    private IXdQuestionService questionService;

    /**
     * 导入试卷文件：新建试卷 + 写入题目 + 保存原卷与预览图。
     *
     * @param file         试卷文件（PDF / DOCX）
     * @param examCourseId 考试科目（试卷挂在科目下）
     * @param paperId      已有试卷ID（可选）：选择考试生成的试卷时直接写入该卷，不再新建
     * @param paperName    试卷名称，为空时沿用已有试卷名或取文件名
     * @param schoolName   学校名称，为空时默认取考试所属学校
     * @return 导入结果（试卷ID、题目数、总分、预览图地址等）
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importPaper(MultipartFile file, Long examCourseId, Long paperId, String paperName,
            String schoolName)
    {
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("请上传试卷文件（支持 PDF 与 Word）");
        }
        if (examCourseId == null && paperId == null)
        {
            throw new ServiceException("请先选择考试科目；若还没有，请先在「考试科目」里新建考试与科目");
        }
        // 选了已有试卷就以试卷所属科目为准，避免科目选错把题写到别的卷
        XdPaper target = null;
        if (paperId != null)
        {
            target = paperMapper.selectXdPaperByPaperId(paperId);
            if (target == null)
            {
                throw new ServiceException("所选试卷不存在或已删除，请重新选择");
            }
            if (target.getExamCourseId() != null)
            {
                if (examCourseId != null && !examCourseId.equals(target.getExamCourseId()))
                {
                    throw new ServiceException("所选试卷不属于该考试科目，请重新选择");
                }
                examCourseId = target.getExamCourseId();
            }
        }
        XdExamCourse course = examCourseMapper.selectXdExamCourseByExamCourseId(examCourseId);
        if (course == null)
        {
            throw new ServiceException("考试科目不存在，请先在「考试科目」里新建考试与科目");
        }

        PaperDocumentImportService.ParseResult parsed = documentImportService.parse(file);
        List<PaperDocumentParser.ParsedQuestion> questions = parsed.getQuestions();
        if (questions == null || questions.isEmpty())
        {
            throw new ServiceException("没有从文件里解析出题目：请确认题号（如「1.」）与选项（如「A.」）单独成行，且文件不是纯图片扫描件");
        }

        String original = file.getOriginalFilename();
        String baseName = original == null ? "导入试卷" : original.replaceAll("(?i)\\.(docx|pdf)$", "");
        String name = StringUtils.isNotEmpty(paperName) ? paperName.trim()
                : (target != null && StringUtils.isNotEmpty(target.getPaperName()) ? target.getPaperName() : baseName);
        String title = name;

        // 学校名称默认取考试所属学校，前端不再需要手填
        if (StringUtils.isEmpty(schoolName))
        {
            XdExam exam = examMapper.selectXdExamByExamId(course.getExamId());
            if (exam != null)
            {
                schoolName = exam.getSchoolName();
            }
        }

        BigDecimal total = BigDecimal.ZERO;
        int answerCount = 0;
        int objective = 0;
        for (PaperDocumentParser.ParsedQuestion q : questions)
        {
            total = total.add(q.getScore() == null ? new BigDecimal("5") : q.getScore());
            if (StringUtils.isNotEmpty(q.getAnswer()))
            {
                answerCount++;
            }
            if (PaperDocumentParser.TYPE_SINGLE.equals(q.questionType)
                    || PaperDocumentParser.TYPE_MULTI.equals(q.questionType))
            {
                objective++;
            }
        }
        // 试卷类型：全客观 1、全主观 2、混合 3
        String paperType = objective == 0 ? "2" : (objective == questions.size() ? "1" : "3");

        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();
        // target 为空时按考试科目新建试卷；否则把题目直接补写进考试已生成的那张试卷
        boolean create = target == null;
        XdPaper paper = create ? new XdPaper() : target;
        if (create)
        {
            paper.setExamId(course.getExamId());
            paper.setExamCourseId(course.getExamCourseId());
            paper.setCourseId(course.getCourseId());
            paper.setPaperSize("A3");
            paper.setStatus("0");
            paper.setDelFlag("0");
            paper.setCreateBy(username);
            paper.setCreateTime(now);
        }
        paper.setPaperName(name);
        paper.setPaperTitle(title);
        paper.setTotalScore(total);
        paper.setQuestionCount(questions.size());
        paper.setPaperType(paperType);
        paper.setUpdateBy(username);
        paper.setUpdateTime(now);
        if (StringUtils.isNotEmpty(schoolName))
        {
            paper.setSchoolName(schoolName);
        }
        if (create)
        {
            paperMapper.insertXdPaper(paper);
        }
        else
        {
            // 重新导入同一张试卷：旧题目软删、旧原卷与预览页清空，避免新旧题号和旧页残留
            questionMapper.deleteXdQuestionByPaperId(paper.getPaperId());
            cleanPaperFiles(paper.getPaperId());
            paperMapper.updateXdPaper(paper);
        }
        Long savedPaperId = paper.getPaperId();
        if (savedPaperId == null)
        {
            throw new ServiceException("试卷创建失败，请稍后重试");
        }

        // 原卷与预览图按试卷分目录存放，预览接口直接扫这个目录
        String dir = "grading/paper/" + savedPaperId;
        byte[] bytes;
        try
        {
            bytes = file.getBytes();
        }
        catch (Exception e)
        {
            throw new ServiceException("试卷文件读取失败：" + e.getMessage());
        }
        String ext = extOf(original);
        String sourceUrl = OmrBlockCropper.saveToProfile(bytes, dir, "source" + ext);
        if (sourceUrl != null)
        {
            paper.setPaperFile(sourceUrl);
            paper.setUpdateBy(username);
            paper.setUpdateTime(now);
            paperMapper.updateXdPaper(paper);
        }
        // 原卷预览不再使用结构化题目拼版：PDF直接按原页渲染，DOCX先转换成PDF保留原分页
        // Word 转 PDF 与逐页渲染耗时较长，改为后台生成，导入接口立即返回，预览页生成完成后即可查看
        if (!".pdf".equals(ext) && !".docx".equals(ext))
        {
            throw new ServiceException("仅支持 PDF 与 DOCX 试卷文件");
        }
        byte[] previewBytes = bytes;
        PREVIEW_EXECUTOR.submit(() -> buildPreview(savedPaperId, ext, dir, previewBytes));

        PaperImportRequest request = new PaperImportRequest();
        request.setPaperId(savedPaperId);
        request.setCategory(course.getCourseName());
        String gradeName = course.getGradeName();
        request.setStage(gradeName != null && gradeName.matches(".*(初一|初二|初三|七年级|八年级|九年级).*")
                ? "初中" : "高中");
        request.setQuestions(questions);
        int count = questionService.importFromDocument(request);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("paperId", savedPaperId);
        data.put("paperName", name);
        data.put("questionCount", count);
        data.put("bankQuestionCount", count);
        data.put("totalScore", total);
        data.put("answerCount", answerCount);
        data.put("usedOcr", parsed.isUsedOcr());
        data.put("fileUrl", sourceUrl);
        data.put("previewPages", new ArrayList<String>());
        data.put("previewPending", true);
        return data;
    }

    /** 后台生成原卷预览图：PDF 直接渲染，DOCX 先转 PDF 保留原分页 */
    private void buildPreview(Long paperId, String ext, String dir, byte[] bytes)
    {
        File outputDir = new File(RuoYiConfig.getProfile(), "upload/" + dir);
        File buildingFlag = new File(outputDir, PREVIEW_BUILDING_FLAG);
        try
        {
            if (!outputDir.isDirectory() && !outputDir.mkdirs())
            {
                log.warn("试卷 {} 预览目录创建失败，跳过预览生成", paperId);
                return;
            }
            Files.write(buildingFlag.toPath(), new byte[0]);
            if (".pdf".equals(ext))
            {
                renderPreviewPages(bytes, dir);
            }
            else
            {
                File sourceFile = new File(outputDir, "source.docx");
                renderPreviewPages(convertDocxToPdf(sourceFile), dir);
            }
            log.info("试卷 {} 原卷预览生成完成", paperId);
        }
        catch (Exception e)
        {
            log.warn("试卷 {} 原卷预览生成失败：{}", paperId, e.getMessage());
        }
        finally
        {
            buildingFlag.delete();
        }
    }

    /** 重新导入同一张试卷时清掉旧原卷与旧预览页，避免页数变少后残留旧页 */
    private void cleanPaperFiles(Long paperId)
    {
        File dir = new File(RuoYiConfig.getProfile(), "upload/grading/paper/" + paperId);
        File[] files = dir.listFiles();
        if (files == null)
        {
            return;
        }
        for (File f : files)
        {
            String n = f.getName().toLowerCase();
            if (n.startsWith("page-") || n.startsWith("source.") || n.equals(QUESTION_PREVIEW_MARKER))
            {
                try
                {
                    Files.deleteIfExists(f.toPath());
                }
                catch (IOException ignored)
                {
                }
            }
        }
    }

    /**
     * 原卷预览图：导入时按页渲染的图片地址，按页号排序。
     *
     * @param paperId 试卷ID
     */
    public List<String> previewPages(Long paperId)
    {
        List<String> urls = new ArrayList<>();
        if (paperId == null)
        {
            return urls;
        }
        File dir = new File(RuoYiConfig.getProfile(), "upload/grading/paper/" + paperId);
        File[] files = dir.listFiles((d, n) -> n.toLowerCase().startsWith("page-") && n.toLowerCase().endsWith(".jpg"));
        boolean hasSource = new File(dir, "source.pdf").isFile() || new File(dir, "source.docx").isFile();
        boolean needsQuestionPreview = hasSource && !new File(dir, QUESTION_PREVIEW_MARKER).isFile();
        if (files == null || files.length == 0 || needsQuestionPreview)
        {
            // 兼容旧试卷：首次打开时补生成页图，并排除原文件末尾的参考答案区
            generateMissingPreview(paperId, dir);
            files = dir.listFiles((d, n) -> n.toLowerCase().startsWith("page-") && n.toLowerCase().endsWith(".jpg"));
        }
        if (hasSource && !new File(dir, QUESTION_PREVIEW_MARKER).isFile())
        {
            // 转换失败时宁可提示页图未生成，也不能把含答案的旧页图发给学生卷预览
            return urls;
        }
        if (files == null || files.length == 0)
        {
            return urls;
        }
        List<File> sorted = new ArrayList<>();
        for (File f : files)
        {
            sorted.add(f);
        }
        sorted.sort(Comparator.comparingInt(f -> pageNoOf(f.getName())));
        for (File f : sorted)
        {
            urls.add(Constants.RESOURCE_PREFIX + "/upload/grading/paper/" + paperId + "/" + f.getName());
        }
        return urls;
    }

    private void generateMissingPreview(Long paperId, File dir)
    {
        if (new File(dir, PREVIEW_BUILDING_FLAG).isFile())
        {
            log.info("试卷 {} 预览正在后台生成，本次先返回空页图", paperId);
            return;
        }
        try
        {
            String relativeDir = "grading/paper/" + paperId;
            File docx = new File(dir, "source.docx");
            File pdf = new File(dir, "source.pdf");
            if (pdf.isFile())
            {
                renderPreviewPages(Files.readAllBytes(pdf.toPath()), relativeDir);
            }
            else if (docx.isFile())
            {
                renderPreviewPages(convertDocxToPdf(docx), relativeDir);
            }
        }
        catch (Exception e)
        {
            log.warn("试卷 {} 原卷页图补生成失败：{}", paperId, e.getMessage());
        }
    }

    /** Windows优先调用本机Word/WPS，其它环境使用LibreOffice，均保留原始分页与卷面内容 */
    private byte[] convertDocxToPdf(File sourceFile)
    {
        if (sourceFile == null || !sourceFile.isFile())
        {
            throw new ServiceException("找不到原Word文件，无法生成原版式预览");
        }
        if (System.getProperty("os.name", "").toLowerCase().contains("win"))
        {
            try
            {
                return convertDocxToPdfByWord(sourceFile);
            }
            catch (Exception e)
            {
                log.warn("Word/WPS原卷转换失败，改用LibreOffice：{}", e.getMessage());
            }
        }
        return convertDocxToPdfByLibreOffice(sourceFile);
    }

    /** 调用本机Word/WPS导出PDF，避免重新拼版造成文章、表格或分页丢失 */
    private byte[] convertDocxToPdfByWord(File sourceFile) throws Exception
    {
        File outputDir = sourceFile.getParentFile();
        File pdfFile = new File(outputDir, "source.pdf");
        File convertLog = new File(outputDir, "word-convert.log");
        Files.deleteIfExists(pdfFile.toPath());
        String source = sourceFile.getAbsolutePath().replace("'", "''");
        String target = pdfFile.getAbsolutePath().replace("'", "''");
        String script = "$source='" + source + "';$target='" + target + "';"
                + "$word=$null;$doc=$null;$converted=$false;"
                + "foreach($progId in @('Word.Application','KWPS.Application')){"
                + "try{"
                + "$word=New-Object -ComObject $progId;$word.Visible=$false;$word.DisplayAlerts=0;"
                + "$doc=$word.Documents.Open($source,$false,$true);$doc.ExportAsFixedFormat($target,17);"
                + "if(Test-Path -LiteralPath $target){$converted=$true}"
                + "}catch{}"
                + "finally{"
                + "if($doc -ne $null){try{$doc.Close($false)}catch{}};"
                + "if($word -ne $null){try{$word.Quit()}catch{}};"
                + "$doc=$null;$word=$null};"
                + "if($converted){break}};"
                + "if($converted -and (Test-Path -LiteralPath $target)){exit 0};exit 1";
        Process process = null;
        try
        {
            process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-Command", script).redirectErrorStream(true).redirectOutput(convertLog).start();
            if (!process.waitFor(120, TimeUnit.SECONDS))
            {
                process.destroyForcibly();
                throw new ServiceException("Word/WPS原卷转换超时");
            }
            // 部分WPS版本导出成功后关闭COM会返回RPC错误，因此以本次实际生成的PDF为准
            if (!pdfFile.isFile() || pdfFile.length() == 0)
            {
                throw new ServiceException("Word/WPS未生成PDF，转换日志：" + convertLog.getAbsolutePath());
            }
            return Files.readAllBytes(pdfFile.toPath());
        }
        finally
        {
            if (process != null && process.isAlive())
            {
                process.destroyForcibly();
            }
        }
    }

    /** LibreOffice作为非Windows环境及本机Word/WPS不可用时的备用转换器 */
    private byte[] convertDocxToPdfByLibreOffice(File sourceFile)
    {
        File outputDir = sourceFile.getParentFile();
        File pdfFile = new File(outputDir, "source.pdf");
        File convertLog = new File(outputDir, "convert.log");
        String converter = resolveConverter();
        Process process = null;
        try
        {
            String userProfile = new File(outputDir, "lo-profile").toURI().toString();
            process = new ProcessBuilder(converter, "-env:UserInstallation=" + userProfile,
                    "--headless", "--nologo", "--nofirststartwizard", "--convert-to", "pdf",
                    "--outdir", outputDir.getAbsolutePath(), sourceFile.getAbsolutePath())
                    .redirectErrorStream(true).redirectOutput(convertLog).start();
            if (!process.waitFor(120, TimeUnit.SECONDS))
            {
                process.destroyForcibly();
                throw new ServiceException("Word原卷转换超时，请重新打开预览");
            }
            if (process.exitValue() != 0 || !pdfFile.isFile())
            {
                throw new ServiceException("Word原卷转换失败，请检查LibreOffice安装及转换日志：" + convertLog.getAbsolutePath());
            }
            return Files.readAllBytes(pdfFile.toPath());
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("Word原卷转换已中断");
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (java.io.IOException e)
        {
            throw new ServiceException("Word原卷转换失败：本机未找到可用的 Word/WPS 或 LibreOffice（soffice），"
                    + "请安装其中之一，或配置 grading.paper.converter 指向 soffice 可执行文件");
        }
        catch (Exception e)
        {
            throw new ServiceException("Word原卷转换失败：" + e.getMessage());
        }
        finally
        {
            if (process != null && process.isAlive())
            {
                process.destroyForcibly();
            }
        }
    }

    private String resolveConverter()
    {
        if (converterCommand != null && !"soffice".equals(converterCommand.trim()))
        {
            return converterCommand.trim();
        }
        String[] candidates = {
                System.getProperty("user.home") + "/.local/lib/libreoffice/program/soffice.com",
                "C:/Program Files/LibreOffice/program/soffice.com",
                "C:/Program Files (x86)/LibreOffice/program/soffice.com",
                "/usr/bin/soffice", "/usr/local/bin/soffice", "/opt/homebrew/bin/soffice"
        };
        for (String candidate : candidates)
        {
            if (new File(candidate).isFile())
            {
                return candidate;
            }
        }
        return "soffice";
    }

    /** PDF按原页渲染学生卷：答案单独起页则排除后续页，同页则遮住答案标题以下区域 */
    private List<String> renderPreviewPages(byte[] bytes, String dir)
    {
        List<String> urls = new ArrayList<>();
        File outputDir = new File(RuoYiConfig.getProfile(), "upload/" + dir);
        File[] stalePages = outputDir.listFiles((d, n) -> n.startsWith("page-") && n.endsWith(".jpg"));
        if (stalePages != null)
        {
            for (File stale : stalePages)
            {
                stale.delete();
            }
        }
        File marker = new File(outputDir, QUESTION_PREVIEW_MARKER);
        marker.delete();
        try (PDDocument doc = PDDocument.load(bytes))
        {
            PDFRenderer renderer = new PDFRenderer(doc);
            int pages = Math.min(doc.getNumberOfPages(), MAX_PREVIEW_PAGES);
            for (int i = 0; i < pages; i++)
            {
                try
                {
                    AnswerSectionStripper stripper = new AnswerSectionStripper();
                    stripper.setStartPage(i + 1);
                    stripper.setEndPage(i + 1);
                    String pageText = stripper.getText(doc);
                    boolean answerSection = stripper.hasAnswerSection();
                    if (answerSection && !hasQuestionContentBeforeAnswer(pageText, stripper.getAnswerHeading()))
                    {
                        log.info("原卷第 {} 页起为参考答案，学生卷预览不再包含该页及后续页", i + 1);
                        break;
                    }
                    if (answerSection && stripper.getAnswerTop() == Float.MAX_VALUE)
                    {
                        log.warn("原卷第 {} 页答案位置读取失败，已排除该页及后续页", i + 1);
                        break;
                    }

                    BufferedImage img = renderer.renderImageWithDPI(i, PREVIEW_DPI, ImageType.RGB);
                    if (answerSection)
                    {
                        // TextPosition与渲染图均使用页面顶部为起点，遮罩前留出少量行距
                        float scale = img.getHeight() / doc.getPage(i).getCropBox().getHeight();
                        int answerY = Math.max(0, Math.round(stripper.getAnswerTop() * scale) - Math.round(4 * scale));
                        Graphics2D graphics = img.createGraphics();
                        try
                        {
                            graphics.setColor(java.awt.Color.WHITE);
                            graphics.fillRect(0, answerY, img.getWidth(), img.getHeight() - answerY);
                        }
                        finally
                        {
                            graphics.dispose();
                        }
                    }
                    String url = OmrBlockCropper.saveToProfile(OmrBlockCropper.toJpegBytes(img), dir,
                            "page-" + (i + 1) + ".jpg");
                    if (url != null)
                    {
                        urls.add(url);
                    }
                    if (answerSection)
                    {
                        log.info("原卷第 {} 页题目与答案同页，学生卷仅保留答案标题上方的题目", i + 1);
                        break;
                    }
                }
                catch (Exception e)
                {
                    log.warn("第 {} 页渲染失败：{}", i + 1, e.getMessage());
                }
            }
            outputDir.mkdirs();
            marker.createNewFile();
        }
        catch (Exception e)
        {
            log.warn("PDF 预览图生成失败：{}", e.getMessage());
        }
        return urls;
    }

    private static boolean hasQuestionContentBeforeAnswer(String pageText, String answerHeading)
    {
        int answerAt = pageText == null || answerHeading == null ? -1 : pageText.indexOf(answerHeading);
        String before = answerAt >= 0 ? pageText.substring(0, answerAt) : "";
        String questionContent = before.replaceAll("(?m)^.*第\\s*页.*$", "")
                // 答案页顶部会重复印卷名（2026年普通高等学校招生全国统一考试（全国Ⅰ卷）），不算题目内容
                .replaceAll("(?m)^.*(?:普通高等学校招生|统一考试|模拟考试|学业水平考试|联考).*$", "")
                .replaceAll("[\\s_\\-—–|｜]+", "");
        return !questionContent.isEmpty();
    }

    /** 同时取得答案区标题和其页面纵坐标，避免按图片行数估算造成误遮题目 */
    private static class AnswerSectionStripper extends PDFTextStripper
    {
        private String answerHeading;
        private float answerTop = Float.MAX_VALUE;

        AnswerSectionStripper() throws IOException
        {
            super();
            setSortByPosition(true);
        }

        @Override
        protected void writeString(String text, List<TextPosition> textPositions) throws IOException
        {
            String normalized = text == null ? "" : text.replaceAll("\\s+", "");
            // 去掉【】和末尾括注，兼容「【参考答案】」「参考答案（含评分标准）」
            if (normalized.startsWith("【") && normalized.endsWith("】") && normalized.length() > 2)
            {
                normalized = normalized.substring(1, normalized.length() - 1);
            }
            normalized = normalized.replaceAll("[（(][^（）()]{0,20}[）)]$", "");
            if (answerHeading == null && PREVIEW_ANSWER_SECTION.matcher(normalized).matches())
            {
                answerHeading = text.trim();
                for (TextPosition position : textPositions)
                {
                    answerTop = Math.min(answerTop, position.getYDirAdj());
                }
            }
            super.writeString(text, textPositions);
        }

        boolean hasAnswerSection()
        {
            return answerHeading != null;
        }

        String getAnswerHeading()
        {
            return answerHeading;
        }

        float getAnswerTop()
        {
            return answerTop;
        }
    }

    private static String extOf(String fileName)
    {
        if (fileName == null)
        {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot).toLowerCase();
    }

    private static int pageNoOf(String name)
    {
        try
        {
            return Integer.parseInt(name.replaceAll("[^0-9]", ""));
        }
        catch (Exception e)
        {
            return Integer.MAX_VALUE;
        }
    }
}

package com.ruoyi.grading.doc;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.grading.ocr.OcrClient;
import com.ruoyi.grading.service.IGradingSwitchService;

/**
 * 试卷文件导入：Word(.docx) / PDF → 题目初稿。
 *
 * 流程：先按文字层提取（PDF 文字层、Word 段落），解析出题号/题干/选项/分值；
 * 扫描件 PDF 没有文字层时，若智能阅卷开关开启，则逐页渲染后走云端 OCR 兜底。
 * 解析结果只作为初稿返回给前端确认，不直接入库。
 *
 * @author swz
 * @date 2026-11-03
 */
@Service
public class PaperDocumentImportService
{
    private static final Logger log = LoggerFactory.getLogger(PaperDocumentImportService.class);

    /** 上传体积上限：试卷 PDF 一般 1~5MB，50MB 足够且能挡住误传 */
    private static final long MAX_BYTES = 50L * 1024 * 1024;

    @Autowired(required = false)
    private OcrClient ocrClient;

    @Autowired
    private IGradingSwitchService gradingSwitchService;

    /**
     * 解析上传的试卷文件，返回题目初稿
     *
     * @param file 上传的 .docx / .pdf
     */
    public ParseResult parse(MultipartFile file)
    {
        if (file == null || file.isEmpty())
        {
            throw new ServiceException("请选择要导入的试卷文件");
        }
        if (file.getSize() > MAX_BYTES)
        {
            throw new ServiceException("文件超过 50MB，请压缩后再导入");
        }
        String fileName = file.getOriginalFilename();
        String lower = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        if (!lower.endsWith(".docx"))
        {
            throw new ServiceException("只支持 .docx 格式的试卷文件（.doc 请先另存为 .docx）");
        }

        byte[] bytes;
        try
        {
            bytes = file.getBytes();
        }
        catch (Exception e)
        {
            throw new ServiceException("文件读取失败：" + e.getMessage());
        }

        List<String> lines;
        try
        {
            lines = PaperDocumentParser.extractLines(fileName, bytes);
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            log.warn("试卷文件 {} 文字层提取失败: {}", fileName, e.getMessage());
            throw new ServiceException("文件解析失败：" + e.getMessage());
        }

        List<PaperDocumentParser.ParsedQuestion> questions = PaperDocumentParser.parseLines(lines);
        boolean usedOcr = false;

        // 没有文字层（扫描件/拍照转 PDF）或文字层里找不到题号时，走 OCR 兜底
        if (questions.isEmpty() && lower.endsWith(".pdf"))
        {
            questions = parseByOcr(bytes);
            usedOcr = true;
        }

        if (questions.isEmpty())
        {
            throw new ServiceException(usedOcr
                    ? "OCR 未能从文件中识别出题目，请确认文件清晰完整，或改用 .docx 导入"
                    : "未从文件中解析出题目：题号需形如「1.」「1、」「1．」开头，可先在 Word 中整理格式后重试");
        }

        ParseResult result = new ParseResult();
        result.setQuestions(questions);
        result.setLineCount(lines.size());
        result.setUsedOcr(usedOcr);
        return result;
    }

    /** OCR 兜底：PDF 逐页渲染后识别文字，再按同一套规则解析题目 */
    private List<PaperDocumentParser.ParsedQuestion> parseByOcr(byte[] bytes)
    {
        if (gradingSwitchService != null && !gradingSwitchService.isSmartEnabled())
        {
            throw new ServiceException("该 PDF 没有文字层（扫描件），且「智能阅卷」开关已关闭，无法 OCR 识别，请改用 .docx 导入");
        }
        if (ocrClient == null)
        {
            throw new ServiceException("OCR 服务未配置，无法识别扫描件 PDF，请改用 .docx 导入");
        }
        List<String> ocrLines = PdfOcrTextExtractor.extract(bytes, ocrClient);
        if (ocrLines == null || ocrLines.isEmpty())
        {
            return new ArrayList<>();
        }
        return PaperDocumentParser.parseLines(ocrLines);
    }

    /**
     * 解析结果：题目初稿 + 诊断信息
     */
    public static class ParseResult
    {
        /** 解析出的题目 */
        private List<PaperDocumentParser.ParsedQuestion> questions = new ArrayList<>();

        /** 提取到的文本行数，用于判断是否真的读到了内容 */
        private int lineCount;

        /** 是否走了 OCR 兜底 */
        private boolean usedOcr;

        public List<PaperDocumentParser.ParsedQuestion> getQuestions()
        {
            return questions;
        }

        public void setQuestions(List<PaperDocumentParser.ParsedQuestion> questions)
        {
            this.questions = questions;
        }

        public int getLineCount()
        {
            return lineCount;
        }

        public void setLineCount(int lineCount)
        {
            this.lineCount = lineCount;
        }

        public boolean isUsedOcr()
        {
            return usedOcr;
        }

        public void setUsedOcr(boolean usedOcr)
        {
            this.usedOcr = usedOcr;
        }
    }
}

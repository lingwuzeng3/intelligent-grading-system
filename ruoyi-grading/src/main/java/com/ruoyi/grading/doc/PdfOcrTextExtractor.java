package com.ruoyi.grading.doc;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.ruoyi.grading.ocr.OcrClient;

/**
 * 图片型 PDF 的 OCR 文本提取：把每页渲染成位图，交给云端 OCR 识别后按行返回。
 *
 * 用于试卷文档导入的兜底路径：PDF 没有文字层（扫描件、拍照转 PDF）时，
 * PDFBox 提取不到任何字符，此时逐页渲染 + OCR 才能拿到题目文本。
 *
 * @author swz
 * @date 2026-11-02
 */
public class PdfOcrTextExtractor
{
    private static final Logger log = LoggerFactory.getLogger(PdfOcrTextExtractor.class);

    /** 渲染 DPI：200 对印刷体足够，再高只增加上传体积与 OCR 耗时 */
    public static final int DEFAULT_DPI = 200;

    /** 单页最长边上限，超过则等比缩小，避开云 OCR 的尺寸与 7MB 体积限制 */
    private static final int MAX_EDGE = 2000;

    /** JPEG 压缩质量试探值，超过体积上限时逐步下调 */
    private static final float[] QUALITIES = { 0.85f, 0.7f, 0.55f };

    /** 单页图片体积上限（云 OCR 接口限制 7MB，这里留出余量） */
    private static final int MAX_PAGE_BYTES = 5 * 1024 * 1024;

    private PdfOcrTextExtractor()
    {
    }

    /**
     * 按默认 DPI 提取 PDF 全部页面的文字
     *
     * @param pdfBytes  PDF 二进制
     * @param ocrClient OCR 客户端
     * @return 按页顺序拼接的文本行
     */
    public static List<String> extract(byte[] pdfBytes, OcrClient ocrClient)
    {
        return extract(pdfBytes, ocrClient, DEFAULT_DPI);
    }

    /**
     * 提取 PDF 全部页面的文字
     *
     * @param pdfBytes  PDF 二进制
     * @param ocrClient OCR 客户端
     * @param dpi       渲染分辨率
     * @return 按页顺序拼接的文本行
     */
    public static List<String> extract(byte[] pdfBytes, OcrClient ocrClient, int dpi)
    {
        List<String> lines = new ArrayList<>();
        if (pdfBytes == null || pdfBytes.length == 0 || ocrClient == null)
        {
            return lines;
        }
        try (PDDocument doc = PDDocument.load(pdfBytes))
        {
            PDFRenderer renderer = new PDFRenderer(doc);
            int pages = doc.getNumberOfPages();
            for (int i = 0; i < pages; i++)
            {
                try
                {
                    BufferedImage image = renderer.renderImageWithDPI(i, dpi, ImageType.RGB);
                    byte[] jpeg = toJpeg(scaleIfTooLarge(image));
                    if (jpeg.length == 0)
                    {
                        continue;
                    }
                    List<String> pageLines = ocrClient.recognizeGeneralLines(jpeg);
                    if (pageLines == null || pageLines.isEmpty())
                    {
                        // 云 OCR 有 QPS 限制，单页空结果多为瞬时限流，稍等后重试一次
                        Thread.sleep(300);
                        pageLines = ocrClient.recognizeGeneralLines(jpeg);
                    }
                    if (pageLines != null && !pageLines.isEmpty())
                    {
                        lines.addAll(pageLines);
                    }
                }
                catch (Exception e)
                {
                    // 单页失败不影响其它页，最终由调用方判断是否识别到题目
                    log.warn("PDF 第 {} 页 OCR 失败: {}", i + 1, e.getMessage());
                }
            }
        }
        catch (Exception e)
        {
            log.error("PDF 渲染失败: {}", e.getMessage());
        }
        return lines;
    }

    /** 最长边超过上限时等比缩小 */
    private static BufferedImage scaleIfTooLarge(BufferedImage src)
    {
        int w = src.getWidth();
        int h = src.getHeight();
        int maxEdge = Math.max(w, h);
        if (maxEdge <= MAX_EDGE)
        {
            return src;
        }
        double ratio = (double) MAX_EDGE / maxEdge;
        int nw = Math.max(1, (int) Math.round(w * ratio));
        int nh = Math.max(1, (int) Math.round(h * ratio));
        BufferedImage dst = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, nw, nh, null);
        }
        finally
        {
            g.dispose();
        }
        return dst;
    }

    /** 转 JPEG，体积超限时逐级降低质量 */
    private static byte[] toJpeg(BufferedImage img)
    {
        for (float quality : QUALITIES)
        {
            try
            {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                writeJpeg(img, out, quality);
                byte[] bytes = out.toByteArray();
                if (bytes.length > 0 && bytes.length <= MAX_PAGE_BYTES)
                {
                    return bytes;
                }
            }
            catch (Exception e)
            {
                log.warn("图片转 JPEG 失败: {}", e.getMessage());
            }
        }
        return new byte[0];
    }

    private static void writeJpeg(BufferedImage img, ByteArrayOutputStream out, float quality) throws Exception
    {
        javax.imageio.ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (javax.imageio.stream.ImageOutputStream ios = ImageIO.createImageOutputStream(out))
        {
            writer.setOutput(ios);
            javax.imageio.plugins.jpeg.JPEGImageWriteParam param =
                    new javax.imageio.plugins.jpeg.JPEGImageWriteParam(java.util.Locale.ROOT);
            param.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality);
            writer.write(null, new javax.imageio.IIOImage(img, null, null), param);
            ios.flush();
        }
        finally
        {
            writer.dispose();
        }
    }
}

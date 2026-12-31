package com.ruoyi.grading.omr;

import java.awt.image.BufferedImage;

/**
 * OMR 图像处理工具（纯 Java，零外部依赖）
 *
 * 负责答题卡图片的灰度判读，识别填涂区域。
 *
 * @author swz
 * @date 2026-10-27
 */
public class OmrImageUtils
{
    /** 判定为"暗像素"的灰度阈值（0~255，越小越严） */
    public static final int DARK_THRESHOLD = 150;

    /**
     * 计算指定区域内"暗像素"占比（使用默认全局阈值 {@link #DARK_THRESHOLD}）。
     */
    public static double darkRatio(BufferedImage img, int x, int y, int w, int h)
    {
        return darkRatio(img, x, y, w, h, DARK_THRESHOLD);
    }

    /**
     * 计算指定区域内"暗像素"占比，阈值可由调用方指定。
     * 用于光照不均时按空白区域灰度动态调整暗像素判定线。
     */
    public static double darkRatio(BufferedImage img, int x, int y, int w, int h, int threshold)
    {
        return darkRatioAndMeanGray(img, x, y, w, h, threshold)[0];
    }

    /**
     * 计算指定区域的平均灰度（0~255，越小越黑）。
     * 涂满的选项框平均灰度显著低于空白框，是比"暗像素占比"更稳定的填涂判据，
     * 尤其在光照不均、纸张偏灰时。
     */
    public static double meanGray(BufferedImage img, int x, int y, int w, int h)
    {
        return darkRatioAndMeanGray(img, x, y, w, h, DARK_THRESHOLD)[1];
    }

    /**
     * 单次遍历同时计算「暗像素占比」与「平均灰度」。
     * 选项判读需要这两个特征，分开调用会对同一窗口遍历两遍；
     * 合并后像素读取次数减半，是 OMR 识别的主要性能优化点。
     *
     * @return double[] { darkRatio, meanGray }
     */
    public static double[] darkRatioAndMeanGray(BufferedImage img, int x, int y, int w, int h, int threshold)
    {
        if (w <= 0 || h <= 0)
        {
            return new double[] { 0, 255 };
        }
        int x0 = Math.max(0, x);
        int y0 = Math.max(0, y);
        int x1 = Math.min(img.getWidth(), x + w);
        int y1 = Math.min(img.getHeight(), y + h);
        int rw = x1 - x0;
        int rh = y1 - y0;
        if (rw <= 0 || rh <= 0)
        {
            return new double[] { 0, 255 };
        }
        // 一次性取出整个区域的像素，避免逐像素 getRGB 的方法调用开销
        int[] pixels = img.getRGB(x0, y0, rw, rh, null, 0, rw);
        long total = 0;
        long dark = 0;
        long sum = 0;
        for (int i = 0; i < pixels.length; i++)
        {
            int rgb = pixels[i];
            int gray = (int) (((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114);
            total++;
            sum += gray;
            if (gray < threshold)
            {
                dark++;
            }
        }
        double ratio = total == 0 ? 0 : (double) dark / total;
        double mean = total == 0 ? 255 : (double) sum / total;
        return new double[] { ratio, mean };
    }

    /**
     * 根据涂黑占比与判定阈值计算判定置信度。
     * 占比越接近阈值越模糊（置信度越低），越远离阈值越清晰（置信度越高）。
     *
     * @param ratio     暗像素占比
     * @param threshold 本次判定使用的阈值
     * @return 0.0 ~ 1.0
     */
    public static double confidence(double ratio, double threshold)
    {
        if (threshold <= 0)
        {
            return 1.0;
        }
        double d = Math.abs(ratio - threshold) / threshold;
        return Math.max(0, Math.min(1, d));
    }
}

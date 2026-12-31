package com.ruoyi.grading.omr;

import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * OMR 几何矫正工具（纯 Java，零外部依赖）
 *
 * 1. 定位点检测：在答题卡照片中检测黑色实心方块（装订线定位块）的质心，
 *    通过网格化暗度统计 + 连通域合并实现，可排除条码/二维码/手写内容的干扰。
 * 2. 仿射对齐：将检测到的定位点与模板标定的定位点做最优匹配（全排列枚举），
 *    求解仿射变换（旋转/缩放/平移），支持任意角度旋转的照片自动对齐。
 *
 * @author swz
 * @date 2026-10-27
 */
public class OmrGeometricCorrection
{
    /** 灰度暗阈值：彩色/浅黑印刷块的灰度普遍在 100~150，放到 150 才能不漏检 */
    private static final int DARK_GRAY = 150;

    /** 网格判定为"黑块"的暗像素占比阈值 */
    private static final double CELL_DARK_RATIO = 0.55;

    /** 合并后整块判定为"实心定位块"的暗像素占比阈值（排除条码/二维码纹理） */
    private static final double BLOCK_DARK_RATIO = 0.45;

    /** 定位点宽高比上限（排除条码等长条形区域） */
    private static final double MAX_ASPECT = 3.0;

    /** 最优仿射的判定阈值：平均点误差 / 目标空间对角线 */
    private static final double FIT_ERROR_THRESHOLD = 0.03;

    /**
     * 全排列枚举的点数上限。
     * 模板可以标定任意数量的定位点，但 n! 增长极快：8 个点 4 万种、10 个点 360 万种、12 个点 4.8 亿种，
     * 之前的实现会把全部排列new成数组存进 List，点多时直接 OutOfMemoryError 并把扫描拖到超时。
     */
    private static final int MAX_PERMUTE_POINTS = 6;

    /** 定位点坐标 */
    public static class Pt
    {
        public double x;
        public double y;

        public Pt() {}

        public Pt(double x, double y)
        {
            this.x = x;
            this.y = y;
        }
    }

    /** 点变换接口：把目标空间坐标映射回源空间（用于判读时逆映射采样） */
    public interface Transform
    {
        double[] apply(double x, double y);

        /**
         * 非分配版本：把结果写入 out，避免逐像素判读时创建大量临时数组（大幅降低 GC 压力）。
         */
        default void applyInto(double x, double y, double[] out)
        {
            double[] p = apply(x, y);
            out[0] = p[0];
            out[1] = p[1];
        }
    }

    /** 仿射变换：tx = a*sx + b*sy + c; ty = d*sx + e*sy + f */
    public static class Affine implements Transform
    {
        public double a = 1, b = 0, c = 0, d = 0, e = 1, f = 0;

        @Override
        public double[] apply(double x, double y)
        {
            return new double[] { a * x + b * y + c, d * x + e * y + f };
        }

        @Override
        public void applyInto(double x, double y, double[] out)
        {
            out[0] = a * x + b * y + c;
            out[1] = d * x + e * y + f;
        }

        /** 求逆变换（目标空间 -> 源空间） */
        public Affine inverse()
        {
            double det = a * e - b * d;
            if (Math.abs(det) < 1e-12)
            {
                return null;
            }
            Affine inv = new Affine();
            inv.a = e / det;
            inv.b = -b / det;
            inv.c = (-c * e + b * f) / det;
            inv.d = -d / det;
            inv.e = a / det;
            inv.f = (c * d - a * f) / det;
            return inv;
        }
    }

    /**
     * 单应性（透视）变换：u = (h00*x + h01*y + h02) / w, v = (h10*x + h11*y + h12) / w，
     * w = h20*x + h21*y + h22（h22 固定为 1）。
     * 用于手机斜拍产生的透视畸变校正（4 个定位点）。
     */
    public static class Homography implements Transform
    {
        public double h00 = 1, h01 = 0, h02 = 0, h10 = 0, h11 = 1, h12 = 0, h20 = 0, h21 = 0, h22 = 1;

        @Override
        public double[] apply(double x, double y)
        {
            double w = h20 * x + h21 * y + h22;
            if (Math.abs(w) < 1e-12)
            {
                return new double[] { h00 * x + h01 * y + h02, h10 * x + h11 * y + h12 };
            }
            return new double[] { (h00 * x + h01 * y + h02) / w, (h10 * x + h11 * y + h12) / w };
        }

        @Override
        public void applyInto(double x, double y, double[] out)
        {
            double w = h20 * x + h21 * y + h22;
            if (Math.abs(w) < 1e-12)
            {
                out[0] = h00 * x + h01 * y + h02;
                out[1] = h10 * x + h11 * y + h12;
                return;
            }
            out[0] = (h00 * x + h01 * y + h02) / w;
            out[1] = (h10 * x + h11 * y + h12) / w;
        }

        /** 求逆变换（目标空间 -> 源空间），3x3 矩阵求逆 */
        public Homography inverse()
        {
            double det = h00 * (h11 * h22 - h12 * h21) - h01 * (h10 * h22 - h12 * h20) + h02 * (h10 * h21 - h11 * h20);
            if (Math.abs(det) < 1e-12)
            {
                return null;
            }
            Homography inv = new Homography();
            inv.h00 = (h11 * h22 - h12 * h21) / det;
            inv.h01 = (h02 * h21 - h01 * h22) / det;
            inv.h02 = (h01 * h12 - h02 * h11) / det;
            inv.h10 = (h12 * h20 - h10 * h22) / det;
            inv.h11 = (h00 * h22 - h02 * h20) / det;
            inv.h12 = (h02 * h10 - h00 * h12) / det;
            inv.h20 = (h10 * h21 - h11 * h20) / det;
            inv.h21 = (h01 * h20 - h00 * h21) / det;
            inv.h22 = (h00 * h11 - h01 * h10) / det;
            return inv;
        }

        /** 仿射部分行列式（近似局部 Jacobian 的符号，用于排除镜像/翻面） */
        public double det2()
        {
            return h00 * h11 - h01 * h10;
        }

        /** 近似旋转角（弧度），用于排除 90/180/270 度错位 */
        public double rotationAngle()
        {
            return Math.atan2(h10, h00);
        }
    }

    /**
     * 在预测位置附近的小窗口内找暗像素质心。
     *
     * 用于整图扫描漏检时的兜底：模板定位点本来就标在真实黑块上，按百分比投到照片后，
     * 只要照片大致正向，真实黑块必落在预测点附近，局部取重心即可稳定命中。
     *
     * @param img         学生答题卡照片
     * @param predicted   预测坐标（照片像素坐标）
     * @param radiusRatio 搜索半径占图短边的比例
     * @return 命中的质心（未命中的点会被跳过）
     */
    public static List<Pt> refinePoints(BufferedImage img, List<Pt> predicted, double radiusRatio)
    {
        List<Pt> out = new ArrayList<>();
        for (Pt p : refinePointsExact(img, predicted, radiusRatio))
        {
            if (p != null)
            {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * 与 {@link #refinePoints} 相同，但保持与预测点一一对应：未命中的位置返回 null，
     * 便于调用方直接把命中点与模板点按顺序配对求解变换。
     */
    public static List<Pt> refinePointsExact(BufferedImage img, List<Pt> predicted, double radiusRatio)
    {
        return refinePointsExact(img, predicted, radiusRatio, null, null);
    }

    /**
     * 同上，但复用调用方已读出的像素与暗像素积分图。
     * 同一次矫正会按多个旋转角度反复做局部搜索，每次都重算整图积分图在高分辨率照片上非常耗时
     * （7MP 照片一次约 30MB 临时数组，4 个角度 × 2 轮就是几百 MB 的垃圾）。
     *
     * @param pixels   整幅图 ARGB 像素（为 null 时内部读取）
     * @param integral 暗像素积分图（为 null 时内部计算）
     */
    public static List<Pt> refinePointsExact(BufferedImage img, List<Pt> predicted, double radiusRatio, int[] pixels,
            int[] integral)
    {
        List<Pt> out = new ArrayList<>();
        if (img == null || predicted == null)
        {
            return out;
        }
        int w = img.getWidth();
        int h = img.getHeight();
        int[] px = pixels != null ? pixels : img.getRGB(0, 0, w, h, null, 0, w);
        // 暗像素积分图：用于在搜索窗口内快速定位「最暗的小方块」，而不是被周围的印刷文字带偏
        int stride = w + 1;
        int[] sums = integral != null ? integral : darkIntegral(px, w, h);
        int radius = Math.max(8, (int) Math.round(Math.min(w, h) * radiusRatio));
        int core = Math.max(5, (int) Math.round(Math.min(w, h) * 0.012));
        for (Pt p : predicted)
        {
            int cx = (int) Math.round(p.x);
            int cy = (int) Math.round(p.y);
            int x0 = Math.max(0, cx - radius);
            int y0 = Math.max(0, cy - radius);
            int x1 = Math.min(w - 1, cx + radius);
            int y1 = Math.min(h - 1, cy + radius);
            int bestX = -1;
            int bestY = -1;
            int bestCount = -1;
            for (int y = y0; y + core <= y1 + 1; y++)
            {
                for (int x = x0; x + core <= x1 + 1; x++)
                {
                    int count = areaSum(sums, stride, x, y, core);
                    if (count > bestCount)
                    {
                        bestCount = count;
                        bestX = x;
                        bestY = y;
                    }
                }
            }
            if (bestX < 0 || bestCount < core * core / 2)
            {
                out.add(null);
                continue;
            }
            long sumX = 0;
            long sumY = 0;
            long cnt = 0;
            for (int y = bestY; y < bestY + core; y++)
            {
                int rowBase = y * w;
                for (int x = bestX; x < bestX + core; x++)
                {
                    int rgb = px[rowBase + x];
                    int gray = (int) (((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114);
                    if (gray < DARK_GRAY)
                    {
                        sumX += x;
                        sumY += y;
                        cnt++;
                    }
                }
            }
            out.add(cnt == 0 ? null : new Pt((double) sumX / cnt, (double) sumY / cnt));
        }
        return out;
    }

    /** 暗像素积分图（首行首列补 0），用于窗口内 O(1) 统计暗像素数量；整图算一次即可复用 */
    public static int[] darkIntegral(int[] pixels, int w, int h)
    {
        int stride = w + 1;
        int[] integral = new int[stride * (h + 1)];
        for (int y = 0; y < h; y++)
        {
            int rowBase = y * w;
            int prevRow = y * stride;
            int curRow = (y + 1) * stride;
            int rowSum = 0;
            for (int x = 0; x < w; x++)
            {
                int rgb = pixels[rowBase + x];
                int gray = (int) (((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114);
                if (gray < DARK_GRAY)
                {
                    rowSum++;
                }
                integral[curRow + x + 1] = integral[prevRow + x + 1] + rowSum;
            }
        }
        return integral;
    }

    private static int areaSum(int[] integral, int stride, int x, int y, int size)
    {
        int x2 = x + size;
        int y2 = y + size;
        return integral[y2 * stride + x2] - integral[y * stride + x2] - integral[y2 * stride + x] + integral[y * stride + x];
    }

    /**
     * 估算纸张在照片中的包围盒。
     *
     * 手机拍的答题卡常常只占画面一部分：桌面、阴影等背景是深色或带颜色的，
     * 只用「暗度」区分会把浅色桌面也当成纸张。这里同时要求「够亮」且「几乎无色彩差异」
     * （纸张是白的，色差小；木桌/桌布通常有明显色差），再取这些格子覆盖的行列范围。
     *
     * @param img 学生答题卡照片
     * @return {左, 上, 右, 下, 格子边长}，右上均为像素坐标（右/下为不包含的边界）；估不出来时返回整幅照片
     */
    public static int[] paperBounds(BufferedImage img)
    {
        int w = img.getWidth();
        int h = img.getHeight();
        return paperBounds(img.getRGB(0, 0, w, h, null, 0, w), w, h);
    }

    /**
     * 同上，但直接复用已读出的像素数组：一张照片上会做多次网格统计（定位块检测、纸张包围盒），
     * 每次都调用 getRGB 复制整幅图在高分辨率照片上开销很大。
     */
    public static int[] paperBounds(int[] pixels, int w, int h)
    {
        int cell = Math.max(4, Math.min(w, h) / 200);
        int gw = (int) Math.ceil((double) w / cell);
        int gh = (int) Math.ceil((double) h / cell);
        int[] total = new int[gw * gh];
        int[] paper = new int[gw * gh];
        for (int py = 0; py < h; py++)
        {
            int gy = Math.min(gh - 1, py / cell);
            int rowBase = py * w;
            for (int px = 0; px < w; px++)
            {
                int gx = Math.min(gw - 1, px / cell);
                int idx = gy * gw + gx;
                total[idx]++;
                int rgb = pixels[rowBase + px];
                int r = (rgb >> 16) & 0xff;
                int g = (rgb >> 8) & 0xff;
                int b = rgb & 0xff;
                int gray = (int) (r * 0.299 + g * 0.587 + b * 0.114);
                int sat = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                if (gray >= 150 && sat < 40)
                {
                    paper[idx]++;
                }
            }
        }
        int[] paperCol = new int[gw];
        int[] paperRow = new int[gh];
        for (int gy = 0; gy < gh; gy++)
        {
            for (int gx = 0; gx < gw; gx++)
            {
                int idx = gy * gw + gx;
                if (total[idx] > 0 && (double) paper[idx] / total[idx] >= 0.5)
                {
                    paperCol[gx]++;
                    paperRow[gy]++;
                }
            }
        }
        int left = gw;
        int right = -1;
        int top = gh;
        int bottom = -1;
        for (int gx = 0; gx < gw; gx++)
        {
            if (paperCol[gx] >= Math.max(1, gh / 4))
            {
                left = Math.min(left, gx);
                right = Math.max(right, gx);
            }
        }
        for (int gy = 0; gy < gh; gy++)
        {
            if (paperRow[gy] >= Math.max(1, gw / 4))
            {
                top = Math.min(top, gy);
                bottom = Math.max(bottom, gy);
            }
        }
        if (right < left || bottom < top)
        {
            // 估不出来（整幅都很暗或都带色）就退回整幅照片
            return new int[] { 0, 0, w, h, cell };
        }
        return new int[] { left * cell, top * cell, Math.min(w, (right + 1) * cell), Math.min(h, (bottom + 1) * cell),
                cell };
    }

    /**
     * 检测答题卡照片中的定位块质心（最多返回 maxCount 个）。
     *
     * 只保留贴近纸张边缘的实心黑块；再按「离纸张四角最近 + 空间分布最开」挑选，
     * 让返回的定位块尽量落在纸张四角，而不是全挤在同一侧的深黑印刷块上。
     *
     * @param img 学生答题卡照片
     * @param maxCount 最多返回数量
     * @return 质心列表（源图像素坐标）
     */
    public static List<Pt> detectMarkPoints(BufferedImage img, int maxCount)
    {
        return detectMarkPoints(img, maxCount, null, null);
    }

    /**
     * 同上，但复用调用方已读出的像素数组与纸张包围盒（同一张照片要做多套网格检测，只读一次图）。
     *
     * @param pixels       整幅图的 ARGB 像素（为 null 时内部自行读取）
     * @param paperBounds  纸张包围盒（为 null 时内部自行估算）
     */
    public static List<Pt> detectMarkPoints(BufferedImage img, int maxCount, int[] pixels, int[] paperBounds)
    {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] px = pixels != null ? pixels : img.getRGB(0, 0, w, h, null, 0, w);
        int[] pb = paperBounds != null ? paperBounds : paperBounds(px, w, h);
        return detectMarkPoints(w, h, px, pb, maxCount, 200, 4, 4.0);
    }

    /**
     * 小定位标记检测：部分答题卡（如 A3 语文卡）四角的定位标记只是一小段黑条（十几像素），
     * 按常规网格既容易被「相邻格连不成块」断开，又会被最小面积下限滤掉。
     * 这里改用更细的网格、更小的面积下限再检测一遍，作为 {@link #detectMarkPoints} 的补充。
     *
     * @param img 学生答题卡照片
     * @param maxCount 最多返回数量
     * @return 质心列表（源图像素坐标）
     */
    public static List<Pt> detectSmallMarkPoints(BufferedImage img, int maxCount)
    {
        return detectSmallMarkPoints(img, maxCount, null, null);
    }

    /** 同上，复用已读出的像素数组与纸张包围盒 */
    public static List<Pt> detectSmallMarkPoints(BufferedImage img, int maxCount, int[] pixels, int[] paperBounds)
    {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] px = pixels != null ? pixels : img.getRGB(0, 0, w, h, null, 0, w);
        int[] pb = paperBounds != null ? paperBounds : paperBounds(px, w, h);
        return detectMarkPoints(w, h, px, pb, maxCount, 320, 3, 1.2);
    }

    /**
     * @param cellDivisor 网格边长 = 短边 / cellDivisor
     * @param minCell     网格边长下限
     * @param minCells    定位块最小面积（以网格格数计）
     */
    private static List<Pt> detectMarkPoints(int w, int h, int[] pixels, int[] paperBounds, int maxCount,
            int cellDivisor, int minCell, double minCells)
    {
        int cell = Math.max(minCell, Math.min(w, h) / cellDivisor);
        int gw = (int) Math.ceil((double) w / cell);
        int gh = (int) Math.ceil((double) h / cell);
        int[] darkCount = new int[gw * gh];
        int[] totalCount = new int[gw * gh];

        if (pixels == null)
        {
            // 理论上不会走到：公开重载已补齐像素数组，这里只做兜底
            return new ArrayList<>();
        }
        for (int py = 0; py < h; py++)
        {
            int gy = Math.min(gh - 1, py / cell);
            int rowBase = py * w;
            for (int px = 0; px < w; px++)
            {
                int gx = Math.min(gw - 1, px / cell);
                int idx = gy * gw + gx;
                totalCount[idx]++;
                int rgb = pixels[rowBase + px];
                int gray = (int) (((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114);
                if (gray < DARK_GRAY)
                {
                    darkCount[idx]++;
                }
            }
        }

        int[] pb = paperBounds;
        // 纸张包围盒已换算成像素，这里按本次检测自己的网格边长换算成格号（两次检测的网格大小不同）
        int paperLeft = pb[0] / cell;
        int paperTop = pb[1] / cell;
        int paperRight = pb[2] / cell;
        int paperBottom = pb[3] / cell;

        // 标记高暗度网格（纸张以外的区域不参与，排除桌面、阴影等深色背景）
        boolean[][] solid = new boolean[gh][gw];
        for (int gy = 0; gy < gh; gy++)
        {
            for (int gx = 0; gx < gw; gx++)
            {
                int idx = gy * gw + gx;
                solid[gy][gx] = gy >= paperTop && gy <= paperBottom && gx >= paperLeft && gx <= paperRight
                        && totalCount[idx] > 0 && (double) darkCount[idx] / totalCount[idx] > CELL_DARK_RATIO;
            }
        }

        // 连通域合并（BFS）
        boolean[][] visited = new boolean[gh][gw];
        List<long[]> blocks = new ArrayList<>();
        for (int gy = 0; gy < gh; gy++)
        {
            for (int gx = 0; gx < gw; gx++)
            {
                if (!solid[gy][gx] || visited[gy][gx])
                {
                    continue;
                }
                long minX = gx, minY = gy, maxX = gx, maxY = gy, totalDark = 0;
                Deque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[] { gx, gy });
                visited[gy][gx] = true;
                while (!queue.isEmpty())
                {
                    int[] cur = queue.poll();
                    int cx = cur[0], cy = cur[1];
                    minX = Math.min(minX, cx);
                    minY = Math.min(minY, cy);
                    maxX = Math.max(maxX, cx);
                    maxY = Math.max(maxY, cy);
                    totalDark += darkCount[cy * gw + cx];
                    int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
                    for (int[] dir : dirs)
                    {
                        int nx = cx + dir[0], ny = cy + dir[1];
                        if (nx >= 0 && nx < gw && ny >= 0 && ny < gh && solid[ny][nx] && !visited[ny][nx])
                        {
                            visited[ny][nx] = true;
                            queue.add(new int[] { nx, ny });
                        }
                    }
                }
                blocks.add(new long[] { minX, minY, maxX, maxY, totalDark });
            }
        }

        // 过滤：实心度、宽高比、尺寸
        List<double[]> candidates = new ArrayList<>();
        for (long[] b : blocks)
        {
            long minX = b[0], minY = b[1], maxX = b[2], maxY = b[3], totalDark = b[4];
            double bw = (maxX - minX + 1) * cell;
            double bh = (maxY - minY + 1) * cell;
            double area = bw * bh;
            if (area <= 0)
            {
                continue;
            }
            double solidity = totalDark / area;
            double aspect = Math.max(bw, bh) / Math.min(bw, bh);
            if (solidity < BLOCK_DARK_RATIO || aspect > MAX_ASPECT)
            {
                continue;
            }
            if (totalDark < cell * cell * minCells)
            {
                continue;
            }
            double cx = (minX + maxX + 1) / 2.0 * cell;
            double cy = (minY + maxY + 1) / 2.0 * cell;
            // 定位点位于纸张边缘（装订线），排除纸张内部的涂点/大字块；
            // 这里以「纸张包围盒」而不是整幅照片为参照：手机拍的照片里纸张只占画面一部分，
            // 按照片边缘算会把纸张四角的定位块误判为内部块丢弃。余量取纸张尺寸的 12%。
            double paperX0 = paperLeft * cell;
            double paperX1 = Math.min(w, (paperRight + 1) * cell);
            double paperY0 = paperTop * cell;
            double paperY1 = Math.min(h, (paperBottom + 1) * cell);
            double mx = (paperX1 - paperX0) * 0.12;
            double my = (paperY1 - paperY0) * 0.12;
            if (cx > paperX0 + mx && cx < paperX1 - mx && cy > paperY0 + my && cy < paperY1 - my)
            {
                continue;
            }
            candidates.add(new double[] { cx, cy, totalDark });
        }

        if (candidates.size() <= maxCount)
        {
            List<Pt> all = new ArrayList<>();
            for (double[] c : candidates)
            {
                all.add(new Pt(c[0], c[1]));
            }
            return all;
        }
        // 按「离纸张四角最近」挑选：定位块本来就在纸张四角，
        // 而标题、涂黑的题号、大段文字等深黑印刷块往往更黑更大，
        // 单纯按暗度排序会把它们选中。这里对纸张包围盒的四个角各取最近的候选。
        double px0 = paperLeft * cell;
        double px1 = Math.min(w, (paperRight + 1) * cell);
        double py0 = paperTop * cell;
        double py1 = Math.min(h, (paperBottom + 1) * cell);
        double[][] corners = { { px0, py0 }, { px1, py0 }, { px0, py1 }, { px1, py1 } };
        boolean[] used = new boolean[candidates.size()];
        List<Pt> result = new ArrayList<>();
        for (double[] corner : corners)
        {
            int bestIdx = -1;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < candidates.size(); i++)
            {
                if (used[i])
                {
                    continue;
                }
                double d = Math.hypot(candidates.get(i)[0] - corner[0], candidates.get(i)[1] - corner[1]);
                if (d < bestDist)
                {
                    bestDist = d;
                    bestIdx = i;
                }
            }
            if (bestIdx < 0)
            {
                break;
            }
            used[bestIdx] = true;
            result.add(new Pt(candidates.get(bestIdx)[0], candidates.get(bestIdx)[1]));
        }
        return result;
    }

    /**
     * 求解最优仿射变换（源定位点 -> 目标定位点）。
     * 枚举源点全排列（最多 {@value #MAX_PERMUTE_POINTS} 个点，即 720 种），每个排列用前 3 对点解仿射，
     * 以全部点对的平均误差评分，取最优；误差超过阈值视为匹配失败返回 null。
     *
     * @param srcPts 源图检测到的定位点
     * @param dstPts 模板空间定位点
     * @return 最优仿射；失败返回 null
     */
    public static Affine bestAffine(List<Pt> srcPts, List<Pt> dstPts)
    {
        int n = Math.min(MAX_PERMUTE_POINTS, Math.min(srcPts.size(), dstPts.size()));
        if (n < 3)
        {
            return null;
        }
        List<Pt> src = srcPts.subList(0, n);
        List<Pt> dst = dstPts.subList(0, n);

        double maxX = 0, maxY = 0, minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        for (Pt p : dst)
        {
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
        }
        double diag = Math.hypot(maxX - minX, maxY - minY);
        if (diag <= 0)
        {
            return null;
        }

        int[] idx = new int[n];
        for (int i = 0; i < n; i++)
        {
            idx[i] = i;
        }
        Affine[] best = { null };
        double[] bestErr = { Double.MAX_VALUE };
        forEachPermutation(idx, 0, perm -> {
            Affine aff = solve3(src.get(perm[0]), src.get(perm[1]), src.get(perm[2]),
                    dst.get(0), dst.get(1), dst.get(2));
            if (aff == null)
            {
                return;
            }
            // 排除镜像（反射）变换：正确对齐只含旋转+等比缩放，行列式必为正
            if (aff.a * aff.e - aff.b * aff.d < 0)
            {
                return;
            }
            double err = 0;
            for (int i = 0; i < n; i++)
            {
                double[] t = aff.apply(src.get(perm[i]).x, src.get(perm[i]).y);
                err += Math.hypot(t[0] - dst.get(i).x, t[1] - dst.get(i).y);
            }
            err = err / n / diag;
            // 合理性惩罚：真实对齐应只有旋转+等比缩放，错切或非等比缩放说明排列错误
            double m1 = aff.a * aff.a + aff.b * aff.b;
            double m2 = aff.d * aff.d + aff.e * aff.e;
            double skew = Math.abs(aff.a * aff.d + aff.b * aff.e) / Math.max(1e-9, (m1 + m2) / 2);
            double s1 = Math.sqrt(m1), s2 = Math.sqrt(m2);
            double scaleDiff = Math.abs(s1 - s2) / Math.max(1e-9, (s1 + s2) / 2);
            err = err + 2 * (skew + scaleDiff);
            if (err < bestErr[0])
            {
                bestErr[0] = err;
                best[0] = aff;
            }
        });
        if (best[0] != null && bestErr[0] <= FIT_ERROR_THRESHOLD)
        {
            return best[0];
        }
        return null;
    }

    /**
     * 求解最优单应性变换（源定位点 -> 目标定位点），用于透视畸变校正。
     * 枚举源点前 4 个的全排列（最多 {@value #MAX_PERMUTE_POINTS} 个点，即 720 种），每种用 4 对点解单应性，
     * 排除镜像（仿射部分行列式为负）与大角度旋转错位，以全部点对的平均误差 +
     * 透视强度惩罚评分，取最优。
     *
     * @param srcPts 源图检测到的定位点
     * @param dstPts 模板空间定位点
     * @return 最优单应性；失败返回 null
     */
    public static Homography bestHomography(List<Pt> srcPts, List<Pt> dstPts)
    {
        int n = Math.min(MAX_PERMUTE_POINTS, Math.min(srcPts.size(), dstPts.size()));
        if (n < 4)
        {
            return null;
        }
        List<Pt> src = srcPts.subList(0, n);
        List<Pt> dst = dstPts.subList(0, n);

        double maxX = 0, maxY = 0, minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        for (Pt p : dst)
        {
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
        }
        double diag = Math.hypot(maxX - minX, maxY - minY);
        if (diag <= 0)
        {
            return null;
        }

        int[] idx = new int[n];
        for (int i = 0; i < n; i++)
        {
            idx[i] = i;
        }
        Homography[] best = { null };
        double[] bestScore = { Double.MAX_VALUE };
        forEachPermutation(idx, 0, perm -> {
            Homography h = solveHomography4(src.get(perm[0]), src.get(perm[1]), src.get(perm[2]), src.get(perm[3]),
                    dst.get(0), dst.get(1), dst.get(2), dst.get(3));
            if (h == null)
            {
                return;
            }
            // 排除镜像/翻面：仿射部分行列式必须为正
            if (h.det2() <= 0)
            {
                return;
            }
            // 排除大角度旋转错位（正常拍照旋转一般不超过 ±90°）
            double ang = Math.abs(h.rotationAngle());
            if (ang > Math.PI / 2 + 0.01)
            {
                return;
            }
            // 全部点对的平均重投影误差
            double err = 0;
            for (int i = 0; i < n; i++)
            {
                double[] t = h.apply(src.get(perm[i]).x, src.get(perm[i]).y);
                err += Math.hypot(t[0] - dst.get(i).x, t[1] - dst.get(i).y);
            }
            err = err / n / diag;
            // 透视强度惩罚：轻微斜拍时 h20/h21 接近 0，强畸变时增大
            double persp = Math.hypot(h.h20, h.h21) * diag;
            double score = err + 0.2 * persp;
            if (score < bestScore[0])
            {
                bestScore[0] = score;
                best[0] = h;
            }
        });
        return best[0];
    }

    /**
     * 用指定的 4 对点求解单应性（不做全排列枚举）。
     *
     * 四角定位块近似中心对称时，全排列里会有多个「误差同样为 0」的解（含镜像、错位配对），
     * 调用方需要自己按顺序配对（例如枚举 4 种旋转）时用这个方法，避免选到错误的配对。
     */
    public static Homography homography4(Pt s1, Pt s2, Pt s3, Pt s4, Pt d1, Pt d2, Pt d3, Pt d4)
    {
        return solveHomography4(s1, s2, s3, s4, d1, d2, d3, d4);
    }

    /** 用 4 对点求解单应性（8 自由度，高斯消元解 8x8 线性方程组） */
    private static Homography solveHomography4(Pt s1, Pt s2, Pt s3, Pt s4, Pt d1, Pt d2, Pt d3, Pt d4)
    {
        double[] sx = { s1.x, s2.x, s3.x, s4.x };
        double[] sy = { s1.y, s2.y, s3.y, s4.y };
        double[] dx = { d1.x, d2.x, d3.x, d4.x };
        double[] dy = { d1.y, d2.y, d3.y, d4.y };

        double[][] A = new double[8][9];
        for (int i = 0; i < 4; i++)
        {
            int r1 = 2 * i;
            int r2 = 2 * i + 1;
            A[r1][0] = sx[i];
            A[r1][1] = sy[i];
            A[r1][2] = 1;
            A[r1][6] = -dx[i] * sx[i];
            A[r1][7] = -dx[i] * sy[i];
            A[r1][8] = dx[i];

            A[r2][3] = sx[i];
            A[r2][4] = sy[i];
            A[r2][5] = 1;
            A[r2][6] = -dy[i] * sx[i];
            A[r2][7] = -dy[i] * sy[i];
            A[r2][8] = dy[i];
        }

        if (!gaussSolve(A, 8))
        {
            return null;
        }
        Homography h = new Homography();
        h.h00 = A[0][8];
        h.h01 = A[1][8];
        h.h02 = A[2][8];
        h.h10 = A[3][8];
        h.h11 = A[4][8];
        h.h12 = A[5][8];
        h.h20 = A[6][8];
        h.h21 = A[7][8];
        h.h22 = 1;
        return h;
    }

    /** 高斯消元（部分主元），解 n 元线性方程组 A[n][n+1] */
    private static boolean gaussSolve(double[][] A, int n)
    {
        for (int col = 0; col < n; col++)
        {
            int pivot = col;
            for (int r = col + 1; r < n; r++)
            {
                if (Math.abs(A[r][col]) > Math.abs(A[pivot][col]))
                {
                    pivot = r;
                }
            }
            if (Math.abs(A[pivot][col]) < 1e-12)
            {
                return false;
            }
            if (pivot != col)
            {
                double[] tmp = A[pivot];
                A[pivot] = A[col];
                A[col] = tmp;
            }
            double div = A[col][col];
            for (int c = col; c <= n; c++)
            {
                A[col][c] /= div;
            }
            for (int r = 0; r < n; r++)
            {
                if (r == col)
                {
                    continue;
                }
                double factor = A[r][col];
                if (Math.abs(factor) < 1e-15)
                {
                    continue;
                }
                for (int c = col; c <= n; c++)
                {
                    A[r][c] -= factor * A[col][c];
                }
            }
        }
        return true;
    }

    /** 用 3 对点求解仿射变换（克拉默法则） */
    private static Affine solve3(Pt s1, Pt s2, Pt s3, Pt d1, Pt d2, Pt d3)
    {
        double det = s1.x * (s2.y - s3.y) - s2.x * (s1.y - s3.y) + s3.x * (s1.y - s2.y);
        if (Math.abs(det) < 1e-9)
        {
            return null;
        }
        Affine aff = new Affine();
        aff.a = (d1.x * (s2.y - s3.y) - d2.x * (s1.y - s3.y) + d3.x * (s1.y - s2.y)) / det;
        aff.b = -(d1.x * (s2.x - s3.x) - d2.x * (s1.x - s3.x) + d3.x * (s1.x - s2.x)) / det;
        aff.c = (d1.x * (s2.x * s3.y - s3.x * s2.y) - d2.x * (s1.x * s3.y - s3.x * s1.y) + d3.x * (s1.x * s2.y - s2.x * s1.y)) / det;
        aff.d = (d1.y * (s2.y - s3.y) - d2.y * (s1.y - s3.y) + d3.y * (s1.y - s2.y)) / det;
        aff.e = -(d1.y * (s2.x - s3.x) - d2.y * (s1.x - s3.x) + d3.y * (s1.x - s2.x)) / det;
        aff.f = (d1.y * (s2.x * s3.y - s3.x * s2.y) - d2.y * (s1.x * s3.y - s3.x * s1.y) + d3.y * (s1.x * s2.y - s2.x * s1.y)) / det;
        return aff;
    }

    /**
     * 用「已配对」的多对定位点做最小二乘单应性拟合。
     *
     * 定位点通常沿答题卡四条边分布，只用 4 个点求解时，页面中部的外推误差会被放大到上百像素，
     * 主观题题块按百分比裁剪就会明显偏上/偏下。点对数量多于 4 时用全部点最小二乘拟合，
     * 并对残差异常点做剔除后重拟合，精度和稳定性都明显更好。
     *
     * @param srcPts 照片上检测到的点（与 dstPts 一一对应）
     * @param dstPts 模板空间的点
     * @return 源 -> 目标的单应性；点太少或退化时返回 null
     */
    public static Homography fitHomography(List<Pt> srcPts, List<Pt> dstPts)
    {
        if (srcPts == null || dstPts == null || srcPts.size() < 4 || srcPts.size() != dstPts.size())
        {
            return null;
        }
        List<Pt> src = new ArrayList<>(srcPts);
        List<Pt> dst = new ArrayList<>(dstPts);
        for (int round = 0; round < 3; round++)
        {
            Homography h = fitHomographyOnce(src, dst);
            if (h == null)
            {
                return null;
            }
            if (src.size() < 8)
            {
                return h;
            }
            double[] errs = new double[src.size()];
            for (int i = 0; i < errs.length; i++)
            {
                double[] t = h.apply(src.get(i).x, src.get(i).y);
                errs[i] = Math.hypot(t[0] - dst.get(i).x, t[1] - dst.get(i).y);
            }
            double[] sorted = errs.clone();
            Arrays.sort(sorted);
            double median = sorted[sorted.length / 2];
            int worst = 0;
            for (int i = 1; i < errs.length; i++)
            {
                if (errs[i] > errs[worst])
                {
                    worst = i;
                }
            }
            // 没有明显外点就收敛；最多剔除 1/4 的点，避免把正确点删光
            if (errs[worst] <= Math.max(2.5 * median, 3.0) || src.size() <= Math.max(4, srcPts.size() / 4))
            {
                return h;
            }
            src.remove(worst);
            dst.remove(worst);
        }
        return fitHomographyOnce(src, dst);
    }

    /**
     * 稳健版最小二乘拟合（RANSAC）：定位点密集分布在答题卡边缘，局部搜索可能把某个点吸到相邻的定位块上，
     * 直接全量最小二乘会被这些错误配对带偏。先随机取 4 对点求精确单应性，统计内点，
     * 再用全部内点做最小二乘重拟合，既抗错误配对又保留多点的精度。
     */
    public static Homography fitHomographyRobust(List<Pt> srcPts, List<Pt> dstPts)
    {
        if (srcPts == null || dstPts == null || srcPts.size() < 4 || srcPts.size() != dstPts.size())
        {
            return null;
        }
        int n = srcPts.size();
        if (n <= 6)
        {
            return fitHomography(srcPts, dstPts);
        }
        double maxX = 0, maxY = 0, minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        for (Pt p : dstPts)
        {
            maxX = Math.max(maxX, p.x);
            maxY = Math.max(maxY, p.y);
            minX = Math.min(minX, p.x);
            minY = Math.min(minY, p.y);
        }
        double diag = Math.hypot(maxX - minX, maxY - minY);
        if (diag <= 1e-6)
        {
            return null;
        }
        double thr = Math.max(1.5, diag * 0.01);
        java.util.Random rnd = new java.util.Random(20261027L);
        int need = Math.max(4, n / 3);
        Homography bestModel = null;
        boolean[] bestInliers = null;
        int bestCount = 0;
        double bestErr = Double.MAX_VALUE;
        for (int it = 0; it < 300; it++)
        {
            int[] idx = new int[4];
            for (int k = 0; k < 4; k++)
            {
                boolean dup;
                do
                {
                    idx[k] = rnd.nextInt(n);
                    dup = false;
                    for (int j = 0; j < k; j++)
                    {
                        if (idx[k] == idx[j])
                        {
                            dup = true;
                        }
                    }
                }
                while (dup);
            }
            Homography h = solveHomography4(srcPts.get(idx[0]), srcPts.get(idx[1]), srcPts.get(idx[2]), srcPts.get(idx[3]),
                    dstPts.get(idx[0]), dstPts.get(idx[1]), dstPts.get(idx[2]), dstPts.get(idx[3]));
            if (h == null || h.det2() <= 0)
            {
                continue;
            }
            boolean[] inl = new boolean[n];
            int cnt = 0;
            double sum = 0;
            for (int i = 0; i < n; i++)
            {
                double[] t = h.apply(srcPts.get(i).x, srcPts.get(i).y);
                double r = Math.hypot(t[0] - dstPts.get(i).x, t[1] - dstPts.get(i).y);
                if (r <= thr)
                {
                    inl[i] = true;
                    cnt++;
                    sum += r;
                }
            }
            double mean = cnt == 0 ? Double.MAX_VALUE : sum / cnt;
            if (cnt > bestCount || (cnt == bestCount && mean < bestErr))
            {
                bestCount = cnt;
                bestErr = mean;
                bestInliers = inl;
                bestModel = h;
            }
        }
        if (bestModel == null || bestCount < need)
        {
            return null;
        }
        List<Pt> src = new ArrayList<>();
        List<Pt> dst = new ArrayList<>();
        for (int i = 0; i < n; i++)
        {
            if (bestInliers[i])
            {
                src.add(srcPts.get(i));
                dst.add(dstPts.get(i));
            }
        }
        Homography refined = fitHomography(src, dst);
        return refined != null ? refined : bestModel;
    }

    /** 一次归一化最小二乘拟合（不带外点剔除） */
    private static Homography fitHomographyOnce(List<Pt> src, List<Pt> dst)
    {
        int n = src.size();
        double sx0 = Double.MAX_VALUE, sx1 = -Double.MAX_VALUE, sy0 = Double.MAX_VALUE, sy1 = -Double.MAX_VALUE;
        double dx0 = Double.MAX_VALUE, dx1 = -Double.MAX_VALUE, dy0 = Double.MAX_VALUE, dy1 = -Double.MAX_VALUE;
        for (Pt p : src)
        {
            sx0 = Math.min(sx0, p.x);
            sx1 = Math.max(sx1, p.x);
            sy0 = Math.min(sy0, p.y);
            sy1 = Math.max(sy1, p.y);
        }
        for (Pt p : dst)
        {
            dx0 = Math.min(dx0, p.x);
            dx1 = Math.max(dx1, p.x);
            dy0 = Math.min(dy0, p.y);
            dy1 = Math.max(dy1, p.y);
        }
        double sw = sx1 - sx0, sh = sy1 - sy0, dw = dx1 - dx0, dh = dy1 - dy0;
        if (sw <= 1e-6 || sh <= 1e-6 || dw <= 1e-6 || dh <= 1e-6)
        {
            return null;
        }
        // 归一化到 [0,1]：两边坐标量级差异大（照片像素 vs 模板百分比）时，直接解法方程会很病态
        double[][] m = new double[8][8];
        double[] v = new double[8];
        for (int i = 0; i < n; i++)
        {
            double x = (src.get(i).x - sx0) / sw;
            double y = (src.get(i).y - sy0) / sh;
            double u = (dst.get(i).x - dx0) / dw;
            double w = (dst.get(i).y - dy0) / dh;
            addEquation(m, v, new double[] { x, y, 1, 0, 0, 0, -u * x, -u * y }, u);
            addEquation(m, v, new double[] { 0, 0, 0, x, y, 1, -w * x, -w * y }, w);
        }
        double[] sol = solveLinear(m, v);
        if (sol == null)
        {
            return null;
        }
        Homography hn = new Homography();
        hn.h00 = sol[0];
        hn.h01 = sol[1];
        hn.h02 = sol[2];
        hn.h10 = sol[3];
        hn.h11 = sol[4];
        hn.h12 = sol[5];
        hn.h20 = sol[6];
        hn.h21 = sol[7];
        hn.h22 = 1;
        // 组合归一化矩阵：H = B * Hn * A（A 把原坐标归一化，B 把归一化结果还原到目标坐标）
        double[][] a = { { 1 / sw, 0, -sx0 / sw }, { 0, 1 / sh, -sy0 / sh }, { 0, 0, 1 } };
        double[][] b = { { dw, 0, dx0 }, { 0, dh, dy0 }, { 0, 0, 1 } };
        double[][] hh = { { hn.h00, hn.h01, hn.h02 }, { hn.h10, hn.h11, hn.h12 }, { hn.h20, hn.h21, hn.h22 } };
        double[][] t = multiply(multiply(b, hh), a);
        if (Math.abs(t[2][2]) < 1e-12)
        {
            return null;
        }
        Homography out = new Homography();
        out.h00 = t[0][0] / t[2][2];
        out.h01 = t[0][1] / t[2][2];
        out.h02 = t[0][2] / t[2][2];
        out.h10 = t[1][0] / t[2][2];
        out.h11 = t[1][1] / t[2][2];
        out.h12 = t[1][2] / t[2][2];
        out.h20 = t[2][0] / t[2][2];
        out.h21 = t[2][1] / t[2][2];
        out.h22 = 1;
        return out;
    }

    private static void addEquation(double[][] m, double[] v, double[] row, double rhs)
    {
        for (int i = 0; i < row.length; i++)
        {
            if (row[i] == 0)
            {
                continue;
            }
            for (int j = 0; j < row.length; j++)
            {
                m[i][j] += row[i] * row[j];
            }
            v[i] += row[i] * rhs;
        }
    }

    private static double[][] multiply(double[][] x, double[][] y)
    {
        double[][] r = new double[3][3];
        for (int i = 0; i < 3; i++)
        {
            for (int j = 0; j < 3; j++)
            {
                r[i][j] = x[i][0] * y[0][j] + x[i][1] * y[1][j] + x[i][2] * y[2][j];
            }
        }
        return r;
    }

    /** 高斯消元（部分主元），奇异时返回 null */
    private static double[] solveLinear(double[][] a, double[] b)
    {
        int n = b.length;
        double[][] m = new double[n][n + 1];
        for (int i = 0; i < n; i++)
        {
            System.arraycopy(a[i], 0, m[i], 0, n);
            m[i][n] = b[i];
        }
        for (int col = 0; col < n; col++)
        {
            int pivot = col;
            for (int r = col + 1; r < n; r++)
            {
                if (Math.abs(m[r][col]) > Math.abs(m[pivot][col]))
                {
                    pivot = r;
                }
            }
            if (Math.abs(m[pivot][col]) < 1e-12)
            {
                return null;
            }
            double[] tmp = m[col];
            m[col] = m[pivot];
            m[pivot] = tmp;
            for (int r = 0; r < n; r++)
            {
                if (r == col)
                {
                    continue;
                }
                double f = m[r][col] / m[col][col];
                for (int c = col; c <= n; c++)
                {
                    m[r][c] -= f * m[col][c];
                }
            }
        }
        double[] x = new double[n];
        for (int i = 0; i < n; i++)
        {
            x[i] = m[i][n] / m[i][i];
        }
        return x;
    }

    /** 排列遍历回调 */
    private interface PermVisitor
    {
        void visit(int[] perm);
    }

    /** 全排列（原地回溯、逐个回调，不缓存排列结果，避免点多时把堆撑爆） */
    private static void forEachPermutation(int[] arr, int start, PermVisitor visitor)
    {
        if (start == arr.length - 1)
        {
            visitor.visit(arr);
            return;
        }
        for (int i = start; i < arr.length; i++)
        {
            int tmp = arr[start];
            arr[start] = arr[i];
            arr[i] = tmp;
            forEachPermutation(arr, start + 1, visitor);
            tmp = arr[start];
            arr[start] = arr[i];
            arr[i] = tmp;
        }
    }
}

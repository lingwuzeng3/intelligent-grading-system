package com.ruoyi.grading.omr;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 批量标定辅助：把教师按行列等分出来的「一格一题」自动收紧到选项区。
 *
 * 手工标定的痛点是每个题块都要判断「框里含不含题号」：框宽了会把题号当第一个选项，
 * 整排错位一格；框窄了又会切掉最后一个选项。这里改成先在空白样图上量出选项框的
 * 实际位置，把题块收缩到「从第一个选项框到最后一个选项框」，题号自然被排除在外，
 * 于是标定出来的题块一律是「纯选项」，不需要再一个个点开关。
 *
 * @author swz
 * @date 2026-11-18
 */
public class OmrTemplateAligner
{
    /** 单题块的自动对齐结果 */
    public static class Result
    {
        /** 在入参 blocks 里的下标，前端按序写回 */
        public int index;

        /** 题号（原样带回，便于前端校对） */
        public String no;

        /** 对齐后的百分比坐标（未对齐时原样返回入参） */
        public double x;
        public double y;
        public double w;
        public double h;

        /** 量到的选项框数（未对齐为 0） */
        public int optionCount;

        /** 是否对齐成功 */
        public boolean aligned;

        /** 是否顺带剔除了题号（说明原题块含题号前缀） */
        public boolean removedQuestionNo;

        /** 是否靠「就近搜索」才量到选项区（说明等分格子与题目行差了一点） */
        public boolean recovered;

        /** 未对齐原因 */
        public String reason;
    }

    private OmrTemplateAligner()
    {
    }

    /**
     * 题型：只有单选题（1）与多选题（2）有选项框，才需要收紧到选项区。
     * 填空/简答/作文/阅读理解等题块是一个整块的作答区域，收紧反而会把答题范围切掉。
     */
    private static boolean hasOptionBoxes(Object type)
    {
        if (type == null)
        {
            return true;
        }
        String t = String.valueOf(type).trim();
        return "1".equals(t) || "2".equals(t);
    }

    /**
     * 对一批题块做自动对齐。
     *
     * @param sample 空白样图（同一页）
     * @param blocks 入参：每项含 x/y/w/h（百分比）、no，可选 type（1 单选 / 2 多选）
     */
    public static List<Result> align(BufferedImage sample, List<Map<String, Object>> blocks)
    {
        List<Result> results = new ArrayList<>();
        if (sample == null || blocks == null)
        {
            return results;
        }
        int imgW = sample.getWidth();
        int imgH = sample.getHeight();
        int size = blocks.size();
        // 分两遍做。第一遍只「量」：逐块找出选项区，记下一行字的上下沿与左右范围，先不落坐标。
        // 为什么不能一遍落：同一张卡上每道题的字高本来完全一样，量出来却会差好几个像素——
        // 题块窗口切到了字母上沿、扫描略有倾斜，都会让某一块的字带偏窄或偏宽。各自按自己的
        // 字带定高度，界面上一排题块就参差不齐（实测英语卡 1.0%/1.6%/1.9% 三种高度混在一起）。
        // 所以第二遍统一用「本页最宽的那条字带」给所有选择题块定高度，高度才会齐。
        int[] band = new int[size * 4];
        int[] counts = new int[size];
        boolean[] removed = new boolean[size];
        boolean[] ok = new boolean[size];
        for (int i = 0; i < size; i++)
        {
            Map<String, Object> b = blocks.get(i);
            Result r = new Result();
            r.index = i;
            r.no = b.get("no") == null ? "" : String.valueOf(b.get("no"));
            double px = toDouble(b.get("x"));
            double py = toDouble(b.get("y"));
            double pw = toDouble(b.get("w"));
            double ph = toDouble(b.get("h"));
            // 先按原值兜底：对齐失败时前端保留等分结果，不会把题块搞丢
            r.x = px;
            r.y = py;
            r.w = pw;
            r.h = ph;
            results.add(r);

            if (pw <= 0 || ph <= 0)
            {
                r.reason = "题块尺寸无效";
                continue;
            }
            // 非选择题没有选项框：直接保留原范围，不做任何收紧
            if (!hasOptionBoxes(b.get("type")))
            {
                r.reason = "非选择题（填空/简答/作文/阅读等）不做选项区对齐，按框选范围保存";
                continue;
            }
            int bx = (int) Math.round(px / 100.0 * imgW);
            int by = (int) Math.round(py / 100.0 * imgH);
            int bw = (int) Math.round(pw / 100.0 * imgW);
            int bh = (int) Math.round(ph / 100.0 * imgH);
            int[] region = OmrOptionLocator.detectOptionRegion(sample, bx, by, bw, bh);
            if (region == null)
            {
                // 批量等分是把框选区域均分，而真实答题卡的行列间距并不相等：
                // 模板 17 六列间距 13.4/13.2/13.7/14.3/16.3%，最后两列比前面宽 20% 以上。
                // 均分到后面，格子就整体偏出半行半列，框内只剩半道题 + 空白，
                // 投影量不出一排规整的选项框。这类"只差一点"的块占失败的绝大多数，
                // 直接在附近平移窗口再找一次即可救回，不必让教师手工重框。
                region = detectRegionNearby(sample, bx, by, bw, bh);
                if (region != null)
                {
                    r.recovered = true;
                }
            }
            if (region == null)
            {
                r.reason = "框内及周边都没找到成排的选项框（格子与题目行错开了），已保留原范围";
                continue;
            }
            band[i * 4] = region[0];
            band[i * 4 + 1] = region[1];
            band[i * 4 + 2] = region[2];
            band[i * 4 + 3] = region[3];
            counts[i] = region[4];
            removed[i] = region[5] == 1;
            ok[i] = true;
        }
        // 本页统一字带高度：取各块里最高的那条，但最多比中位数高 4px ——
        // 单块量歪（把分段线或邻行的边也算进来）时不至于把整页都撑高。
        int target = 0;
        int[] bandHs = new int[size];
        int bandCnt = 0;
        for (int i = 0; i < size; i++)
        {
            if (ok[i])
            {
                bandHs[bandCnt++] = band[i * 4 + 3] - band[i * 4 + 1] + 1;
            }
        }
        if (bandCnt > 0)
        {
            int[] sorted = java.util.Arrays.copyOf(bandHs, bandCnt);
            java.util.Arrays.sort(sorted);
            int med = sorted[bandCnt / 2];
            target = Math.min(sorted[bandCnt - 1], med + 4);
        }
        for (int i = 0; i < size; i++)
        {
            if (!ok[i])
            {
                continue;
            }
            Result r = results.get(i);
            Map<String, Object> b = blocks.get(i);
            int bx = (int) Math.round(toDouble(b.get("x")) / 100.0 * imgW);
            int by = (int) Math.round(toDouble(b.get("y")) / 100.0 * imgH);
            int bw = (int) Math.round(toDouble(b.get("w")) / 100.0 * imgW);
            int bh = (int) Math.round(toDouble(b.get("h")) / 100.0 * imgH);
            int x0 = band[i * 4];
            int y0 = band[i * 4 + 1];
            int x1 = band[i * 4 + 2];
            int y1 = band[i * 4 + 3];
            // 横向只留一点余量：贴得太紧时抗锯齿和边框会被切掉
            int padX = Math.max(2, (x1 - x0 + 1) / 40);
            // 纵向固定留 4px：识别时按这个范围再定位一次采样窗，窗口正好等于字高时
            // 分组容差只剩 4px，框内字母与括号之间 5~6px 的缝会被切开、判成不规则
            // （实测英语卡题 38/39 因此读不出选项）。留 4px 后容差回到 5~6，与标定时一致。
            int padY = 4;
            // 高度统一按本页字带，纵向以本题字带中心对齐，不改变题与题之间的相对位置
            int center = (y0 + y1) / 2;
            int ny0 = center - target / 2;
            int ny1 = ny0 + target - 1;
            // 限制在原题块附近，防止误检把题块拉到相邻题上（水平留 25%，垂直留 60%——
            // 就近搜索救回的那批块，量到的排本来就在原格上下半格以内）
            int loX = Math.max(0, bx - bw / 4);
            int hiX = Math.min(imgW - 1, bx + bw + bw / 4);
            int loY = Math.max(0, by - bh * 3 / 5);
            int hiY = Math.min(imgH - 1, by + bh + bh * 3 / 5);
            int nx0 = clamp(x0 - padX, loX, hiX);
            int nx1 = clamp(x1 + padX, loX, hiX);
            ny0 = clamp(ny0 - padY, loY, hiY);
            ny1 = clamp(ny1 + padY, loY, hiY);
            if (nx1 - nx0 < 8 || ny1 - ny0 < 6)
            {
                r.reason = "对齐后的范围过小，已保留原范围";
                continue;
            }
            // 自检：识别时是拿这块范围（带余量）再定位一次采样窗的。标定这边量到的范围如果
            // 识别那边复现不出来（边界把字母切掉、再分组就散了），对齐反而更糟——留着等分范围
            // 至少还能识别，收紧成识别不了的边界就整题读不出来。所以量完必须按最终范围回代一次。
            if (OmrOptionLocator.detectBoxes(sample, nx0, ny0, nx1 - nx0 + 1, ny1 - ny0 + 1,
                    counts[i], false, false, null) == null)
            {
                r.reason = "选项区量出来了，但按该范围反查选项框不稳定，已保留原范围";
                continue;
            }
            r.x = round1(nx0 * 100.0 / imgW);
            r.y = round1(ny0 * 100.0 / imgH);
            r.w = round1((nx1 - nx0 + 1) * 100.0 / imgW);
            r.h = round1((ny1 - ny0 + 1) * 100.0 / imgH);
            r.optionCount = counts[i];
            r.removedQuestionNo = removed[i];
            r.aligned = true;
        }
        return results;
    }

    /**
     * 在题块附近平移窗口再找一次选项区。
     *
     * 适用于「等分格子与题目行差半格」的情形：格子里只剩半道题和空白，量不出一排框。
     * 做法是把窗口上下放大三分之一、左右放大四分之一（多吃一点上下文，让行带收紧有东西可选），
     * 再按由近到远的顺序在上下 0.6 格高、左右 0.2 格宽的范围内平移。
     *
     * 关键是「不许跑到隔壁题」：量到的选项排中心必须仍在原格中心 0.7 个格高、0.4 个格宽
     * 之内。行距通常约等于格高，超过 0.7 就已经在下一题身上了。
     */
    private static int[] detectRegionNearby(BufferedImage sample, int bx, int by, int bw, int bh)
    {
        int dyStep = Math.max(2, bh / 5);
        int dxStep = Math.max(2, bw / 8);
        int maxDy = Math.max(2, (int) (bh * 0.6));
        int maxDx = Math.max(2, (int) (bw * 0.2));
        // 窗口比原格略大：格子上沿切掉字母、下沿压到分段线时，扩一点才能量全。
        // 但不能扩太多——窗口高度一旦超过 1.5 个格高，两行的墨迹会被行带合并成一条，
        // 量出来的「一排」其实是两行拼的（实测题 5 量成 5 个框、高度 2.4 格）。
        int nw = bw + Math.max(4, bw / 4);
        int nh = bh + Math.max(4, bh / 3);
        int offX = (nw - bw) / 2;
        int offY = (nh - bh) / 2;
        // 先纯垂直（等分格子最常见的偏差方向），再斜向，最后纯水平
        int[][] dirs = { { 0, -1 }, { 0, 1 }, { -1, -1 }, { 1, -1 }, { -1, 1 }, { 1, 1 }, { -1, 0 }, { 1, 0 } };
        for (int ring = 1; ring <= 4; ring++)
        {
            int dy = Math.min(maxDy, dyStep * ring);
            int dx = Math.min(maxDx, dxStep * ring);
            for (int[] d : dirs)
            {
                int wx = bx + d[0] * dx - offX;
                int wy = by + d[1] * dy - offY;
                int[] r = OmrOptionLocator.detectOptionRegion(sample, wx, wy, nw, nh);
                if (r == null || !nearOriginal(r, bx, by, bw, bh))
                {
                    continue;
                }
                // 量到的高度超过原格 1.3 倍：多半把分段横线或相邻行并进来了，
                // 这种「救回来」比保留原范围更糟——框看着对上了，识别却读两个选项
                if (r[3] - r[1] + 1 > bh * 1.3 + 2)
                {
                    continue;
                }
                // 量到的宽度不到原格的 40%：只套住了半个选项区，识别照样会漏
                if (r[2] - r[0] + 1 < bw * 0.4)
                {
                    continue;
                }
                return r;
            }
        }
        return null;
    }

    /** 量到的选项区是否仍在原题块身上（中心偏移不超过 0.7 格高 / 0.4 格宽） */
    private static boolean nearOriginal(int[] r, int bx, int by, int bw, int bh)
    {
        int cx = (r[0] + r[2]) / 2;
        int cy = (r[1] + r[3]) / 2;
        int ox = bx + bw / 2;
        int oy = by + bh / 2;
        return Math.abs(cy - oy) <= bh * 0.7 && Math.abs(cx - ox) <= bw * 0.4;
    }

    private static int clamp(int v, int lo, int hi)
    {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    private static double round1(double v)
    {
        return Math.round(v * 10) / 10.0;
    }

    private static double toDouble(Object o)
    {
        if (o == null)
        {
            return 0;
        }
        if (o instanceof Number)
        {
            return ((Number) o).doubleValue();
        }
        try
        {
            return Double.parseDouble(String.valueOf(o).trim());
        }
        catch (NumberFormatException e)
        {
            return 0;
        }
    }
}

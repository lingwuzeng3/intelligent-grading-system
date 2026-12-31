package com.ruoyi.grading.omr;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * 客观题选项框定位与涂点打分。
 *
 * 核心思路：不再按题块宽度「等分」去猜选项位置，而是在空白样图上量出每个选项框的
 * 真实坐标，再拿同一个坐标在学生图上与样图逐格相减，得到「学生自己涂上去的墨」。
 *
 * 为什么必须这么做：
 * 1. 题块是教师手绘的，宽度随题号位数变化（「1」与「11」差一格），等分必然偏；
 * 2. 偏半格时采样窗会同时压住本格和邻格 → 单选判成「AB」；
 * 3. 偏一格时采样窗整个落在行距空白上 → 整列判成未作答。
 *
 * 差分的好处是印刷字母、边框、纸纹、光照、阴影在两次采样中完全一致，相减即被抵消，
 * 剩下的只有学生涂的墨，因此不需要再依赖全局灰度阈值。
 *
 * @author swz
 * @date 2026-11-18
 */
public class OmrOptionLocator
{
    /** 涂点得分下限：得分 1.0 表示整格涂黑，0 表示与空白底版完全一致 */
    public static final double FILL_SCORE = 0.45;

    /** 单选专用下限：单选只输出一个选项，误判代价小，门槛略低以兜住轻涂 */
    public static final double FILL_SCORE_SINGLE = 0.35;

    /** 得分归 1.0 所需的暗像素占比差：实心涂黑与空白相差约 0.7，取 0.5 让半涂也能拿到高分 */
    public static final double DELTA_DARK_FULL = 0.50;

    /** 得分归 1.0 所需的平均灰度差（0~255） */
    public static final double DELTA_GRAY_FULL = 60.0;

    private OmrOptionLocator()
    {
    }

    /**
     * 在空白样图上定位题块内每个选项框的真实位置。
     *
     * 沿选项排列方向做墨迹投影（横排按列、竖排按行），把连续墨迹并成「墨迹组」，
     * 每组是一「方框边框 + 框内字母」。题号也在同一行，但选项框一定落在最右侧
     * count 组，所以取最后 count 组即可，不必猜题号有多宽。
     * 取到组后用组内墨迹把格子上下收紧到框本身，避免采样窗含进行距空白。
     *
     * 宽度、间距一致性校验不通过时返回 null（说明题块框到了相邻行或题干文字），
     * 由调用方决定是否退回等分。
     *
     * @param sample   空白样图
     * @param bx/by/bw/bh 题块像素范围
     * @param count    题库配置的选项数
     * @param vertical 选项是否竖排（上下排列）
     * @param hasQuestionNo 题块标定时是否勾了「含题号」——仅作参考，剔不剔题号改由框线几何判断
     *                      （教师很容易错勾/漏勾，按开关走会整排错位一格）
     * @param outCount 输出：卡面上实际量到的选项框数量（可为 null）
     * @return 每个选项的 {x0, y0, x1, y1}（含端点）；定位失败返回 null
     */
    public static int[][] detectBoxes(BufferedImage sample, int bx, int by, int bw, int bh, int count,
            boolean vertical, boolean hasQuestionNo, int[] outCount)
    {
        if (outCount != null)
        {
            // outCount[0]=量到的框数；outCount[1]=1 表示开关可能标错（详见下方赋值处）
            for (int i = 0; i < outCount.length; i++)
            {
                outCount[i] = 0;
            }
        }
        if (sample == null || count < 1)
        {
            return null;
        }
        int x0 = Math.max(0, bx);
        int y0 = Math.max(0, by);
        int x1 = Math.min(sample.getWidth() - 1, bx + bw);
        int y1 = Math.min(sample.getHeight() - 1, by + bh);
        int rw = x1 - x0 + 1;
        int rh = y1 - y0 + 1;
        if (rw < count * 4 || rh < 6)
        {
            return null;
        }
        List<int[]> groups = inkGroups(sample, x0, y0, x1, y1, vertical);
        // 横排时先把竖直范围收紧到一行文字，再按列分组。
        // 合并容差是按「垂直于排列方向」的厚度算的：题块比一行字高时（语文卡 28px、字 15px），
        // 容差从 4 涨到 6，正好把相邻两个选项框之间 5px 的缝也合上，整排被并成一大组，
        // 定位直接失败退回等分。收紧到文字行后容差回到 3~4，才是真实框间距。
        int gy0 = y0;
        int gy1 = y1;
        if (!vertical)
        {
            List<int[]> bands = inkGroups(sample, x0, y0, x1, y1, true);
            if (!bands.isEmpty())
            {
                int best = 0;
                int bestLen = -1;
                for (int i = 0; i < bands.size(); i++)
                {
                    int len = bands.get(i)[1] - bands.get(i)[0] + 1;
                    if (len > bestLen)
                    {
                        bestLen = len;
                        best = i;
                    }
                }
                int by0 = y0 + bands.get(best)[0];
                int by1 = y0 + bands.get(best)[1];
                if (by1 - by0 + 1 >= 6)
                {
                    gy0 = by0;
                    gy1 = by1;
                    groups = inkGroups(sample, x0, gy0, x1, gy1, false);
                }
            }
        }
        // 题号本身也会形成一组墨迹，而题块可能是从题号开始画的。
        // 若卡面选项比题库配置多（七选五 A~G，题库只配了 A~D），按「最后 count 组」取
        // 会把 A~C 整段丢掉，学生涂的 C 落在窗口外 → 整题判成未作答。
        // 所以改由 chooseGroups 决定「剔不剔首组」，并一律以卡面量到的框数为准。
        List<int[]> picked = chooseGroups(sample, x0, gy0, x1, gy1, groups, count, hasQuestionNo, vertical);
        if (picked == null || !isRegular(picked, count))
        {
            // 收紧到字带后，分组容差按字带高度算（22px → 5px），而答案卡上「括号 + 字母」
            // 之间的缝有时就有 5~6px：一个选项框被切成两三个碎片，一题变成 6~8 组，
            // 校验直接判否（实测政治卡题 7：22px 高时切成 8 组，26~30px 高时是干净的 4 组）。
            // 这时退回「按整个题块高度分组」再试一次：容差随窗口厚度变大，能重新并回整框。
            // 只在这条收紧路径失败时才退，正常的块不受影响。
            List<int[]> wide = inkGroups(sample, x0, y0, x1, y1, vertical);
            List<int[]> widePicked = chooseGroups(sample, x0, y0, x1, y1, wide, count, hasQuestionNo, vertical);
            if (widePicked != null && isRegular(widePicked, count))
            {
                groups = wide;
                picked = widePicked;
                gy0 = y0;
                gy1 = y1;
            }
            else
            {
                return null;
            }
        }
        if (outCount != null && outCount.length > 1)
        {
            // 只有「首组明显像题号、却还是被留在选项里」才提示教师：
            // 说明几何判据没把握剔它，这题很可能整排错位一格（涂 A 判成 B）。
            // 已经自动剔掉的就不再打扰——标定开关写错是常态，能自愈就不该报错。
            boolean keptHead = picked == groups;
            boolean headLikeNo = groups.size() > count
                    && headLooksLikeQuestionNo(sample, x0, gy0, x1, gy1, groups, vertical);
            outCount[1] = (keptHead && headLikeNo) ? 1 : 0;
        }
        int measured = picked.size();
        if (outCount != null && outCount.length > 0)
        {
            outCount[0] = measured;
        }
        int[][] cells = new int[measured][];
        for (int i = 0; i < measured; i++)
        {
            int[] g = picked.get(i);
            if (vertical)
            {
                cells[i] = new int[] { x0, y0 + g[0], x1, y0 + g[1] };
            }
            else
            {
                int gx0 = x0 + g[0];
                int gx1 = x0 + g[1];
                int[] rows = inkRows(sample, gx0, gx1, gy0, gy1);
                cells[i] = new int[] { gx0, rows[0], gx1, rows[1] };
            }
        }
        return cells;
    }

    /** 选项框最多按字母数计（A~Z），超过说明框里混进了题干文字或相邻题 */
    private static final int MAX_OPTIONS = 26;

    /**
     * 沿排列方向做墨迹投影并合并成组：一组 = 一个选项框（外框 + 框内字母）。
     *
     * @param vertical true 表示选项上下排列（按行投影），false 表示左右排列（按列投影）
     * @return 每组在排列方向上的 {起, 止}（相对 x0/y0 的偏移）
     */
    private static List<int[]> inkGroups(BufferedImage sample, int x0, int y0, int x1, int y1, boolean vertical)
    {
        int rw = x1 - x0 + 1;
        int rh = y1 - y0 + 1;
        int len = vertical ? rh : rw;
        int thick = vertical ? rw : rh;
        // 只统计中间一段厚度：题块上下可能压到相邻行，这里避开
        int inset = Math.max(1, thick / 8);
        // 题块下沿经常压到分段横线（第 40 题就是这样）。横线在整行几乎全暗，
        // 按「有暗像素就算墨」统计会把整个题块并成一组，定位直接失效、退回等分。
        // 先把这类「通栏」的行整行剔掉，只留下文字本身，分组逻辑保持原样。
        boolean[] skip = new boolean[thick];
        for (int t = 0; t < thick; t++)
        {
            int dark = 0;
            for (int u = 0; u < len; u++)
            {
                int px = vertical ? (x0 + t) : (x0 + u);
                int py = vertical ? (y0 + u) : (y0 + t);
                if (grayAt(sample, px, py) < OmrImageUtils.DARK_THRESHOLD)
                {
                    dark++;
                }
            }
            skip[t] = dark > len * 0.6;
        }
        int[] prof = new int[len];
        for (int i = 0; i < len; i++)
        {
            int dark = 0;
            for (int t = inset; t < thick - inset; t++)
            {
                if (skip[t])
                {
                    continue;
                }
                int px = vertical ? (x0 + t) : (x0 + i);
                int py = vertical ? (y0 + i) : (y0 + t);
                if (grayAt(sample, px, py) < OmrImageUtils.DARK_THRESHOLD)
                {
                    dark++;
                }
            }
            prof[i] = dark;
        }
        // 合并框内墨迹：框内字母与边框之间的空隙很小，框与框之间的空隙明显更大
        int gapTol = Math.max(2, Math.round(thick * 0.22f));
        List<int[]> groups = new ArrayList<>();
        int start = -1;
        int lastInk = -1;
        for (int i = 0; i < len; i++)
        {
            if (prof[i] <= 0)
            {
                continue;
            }
            if (start >= 0 && i - lastInk <= gapTol)
            {
                lastInk = i;
                continue;
            }
            if (start >= 0)
            {
                groups.add(new int[] { start, lastInk });
            }
            start = i;
            lastInk = i;
        }
        if (start >= 0)
        {
            groups.add(new int[] { start, lastInk });
        }
        groups = mergeFragments(groups);
        return splitHeadIfTooWide(prof, groups);
    }

    /**
     * 首组明显比其余组宽（约两倍）时，从组内最大的空隙处拆开。
     *
     * 题号与第一个选项框之间的留白很小，合并容差稍大便把「1」和「A」并成一组：宽度约等于
     * 两个选项框，题号判据再也看不到「更窄的首组」，题块就把题号也框了进去
     * （实测语文卡题 19：首组 31px，其余 15~16px）。拆开后首组恢复成题号，才能正常剔除。
     */
    private static List<int[]> splitHeadIfTooWide(int[] prof, List<int[]> groups)
    {
        if (groups.size() < 3)
        {
            return groups;
        }
        int n = groups.size();
        int[] ws = new int[n - 1];
        for (int i = 1; i < n; i++)
        {
            ws[i - 1] = groups.get(i)[1] - groups.get(i)[0] + 1;
        }
        int[] sorted = ws.clone();
        java.util.Arrays.sort(sorted);
        int median = sorted[sorted.length / 2];
        int[] head = groups.get(0);
        int headW = head[1] - head[0] + 1;
        if (headW < median * 1.5f)
        {
            return groups;
        }
        // 组内最大的一段空白就是题号与 A 之间那道缝
        int bestLen = 0;
        int cut = -1;
        int runStart = -1;
        for (int i = head[0]; i <= head[1]; i++)
        {
            if (prof[i] <= 0)
            {
                if (runStart < 0)
                {
                    runStart = i;
                }
            }
            else if (runStart >= 0)
            {
                int len = i - runStart;
                if (len > bestLen)
                {
                    bestLen = len;
                    cut = runStart + len / 2;
                }
                runStart = -1;
            }
        }
        if (cut < 0 || cut - head[0] < 3 || head[1] - cut < 3)
        {
            return groups;
        }
        List<int[]> out = new ArrayList<>();
        out.add(new int[] { head[0], cut });
        out.add(new int[] { cut + 1, head[1] });
        for (int i = 1; i < n; i++)
        {
            out.add(groups.get(i));
        }
        return out;
    }

    /**
     * 把小碎片并回相邻组。
     *
     * 括号与字母之间的距离并不恒定：约 0.22 的合并容差下，一个「D)」有时会被拆成「D」和「)」
     * 两组，于是框数比真实选项多 1，题号判据也跟着失效
     * （实测语文卡题 10：9 组里混进一个宽 2px 的碎片，最终没剔题号，题块把题号也框了进去）。
     *
     * 两条判据并用：
     * ① 间距：框内碎片只是被一条细缝切开，缝宽明显小于框与框之间的正常间距；
     * ② 宽度：碎片本身比正常选项框窄得多（实测语文卡七选五的 F 框扫描断裂成 8px + 1px 两片，
     * 裂缝 4px 与「题号—A」的留白完全一样大，只靠间距判据永远分不开，必须看宽度）。
     *
     * 题号保护：首组若是题号，它与 A 的留白和框内裂缝同宽，绝不能在 i==0 处放开合并，
     * 否则题号会粘到 A 上变成「一个宽组」，整排错位一格。只有「首组是明显碎片（宽不到中位
     * 一半）且两片几乎贴住」才允许并，兜住 A 自身扫描断裂的情况。
     */
    private static List<int[]> mergeFragments(List<int[]> groups)
    {
        if (groups.size() < 3)
        {
            return groups;
        }
        List<int[]> cur = new ArrayList<>(groups);
        boolean changed = true;
        while (changed && cur.size() >= 3)
        {
            changed = false;
            int n = cur.size();
            int[] widths = new int[n];
            for (int i = 0; i < n; i++)
            {
                widths[i] = cur.get(i)[1] - cur.get(i)[0] + 1;
            }
            int[] ws = widths.clone();
            java.util.Arrays.sort(ws);
            int medianW = ws[ws.length / 2];
            int[] gaps = new int[n - 1];
            for (int i = 0; i < n - 1; i++)
            {
                gaps[i] = cur.get(i + 1)[0] - cur.get(i)[1] - 1;
            }
            int[] sorted = gaps.clone();
            java.util.Arrays.sort(sorted);
            int medianGap = sorted[sorted.length / 2];
            // 向下取整：间距中位数 6 时上限是 3，不能四舍五入成 4 —— 题号与第一个选项框的
            // 留白恰好是 4，进位后会把它俩并成一组，题号就再也剔不掉了。
            int limit = Math.max(2, (int) Math.floor(medianGap * 0.6f));
            for (int i = 0; i < n - 1; i++)
            {
                // 相邻两组「都」明显窄于中位宽度 → 是同一个框扫描断裂出的两片，间距放宽到中位间距也允许并。
                // 必须要求两片都窄：碎片挨着正常框时若也放开，会把正常选项框误并成一个大组
                // （实测语文卡题 6：A~D 里混进的 5px 碎片把 C、D 连成 36px 一组，整块判定失败）。
                boolean bothNarrow = widths[i] < medianW * 0.7 && widths[i + 1] < medianW * 0.7;
                if (gaps[i] > limit && !(bothNarrow && gaps[i] <= Math.max(limit, medianGap)))
                {
                    continue;
                }
                List<int[]> next = new ArrayList<>();
                for (int k = 0; k < n; k++)
                {
                    if (k == i)
                    {
                        next.add(new int[] { cur.get(i)[0], cur.get(i + 1)[1] });
                        continue;
                    }
                    if (k == i + 1)
                    {
                        continue;
                    }
                    next.add(cur.get(k));
                }
                cur = next;
                changed = true;
                break;
            }
        }
        return cur;
    }

    /**
     * 标定用：在一段框选区域里自动找出「选项区」的实际范围，供批量标定把题块收紧到纯选项。
     *
     * 与识别时的 detectBoxes 不同，这里不知道题库配了几个选项，所以不做数量约束，
     * 只做「分组 + 判断题号 + 取首尾选项框的外接矩形」。
     *
     * @return {x0, y0, x1, y1, 选项框数, 是否剔掉了题号}；找不到返回 null
     */
    public static int[] detectOptionRegion(BufferedImage sample, int bx, int by, int bw, int bh)
    {
        if (sample == null)
        {
            return null;
        }
        int x0 = Math.max(0, bx);
        int y0 = Math.max(0, by);
        int x1 = Math.min(sample.getWidth() - 1, bx + bw);
        int y1 = Math.min(sample.getHeight() - 1, by + bh);
        if (x1 - x0 < 12 || y1 - y0 < 6)
        {
            return null;
        }
        // 步骤一：把垂直范围收紧到「最高的一条墨迹行」。
        // 批量等分出来的格子通常比一道题高，下沿会压到下一题或分段横线；不收窄的话，
        // 列投影会把两行的墨迹混在一起，题号判据也随之失效——表现为整块没剔题号，
        // 识别时整排错位一格（实测：不收窄时 36 题读成 D，收窄后读成 C）。
        List<int[]> rowBands = inkGroups(sample, x0, y0, x1, y1, true);
        int ty0 = y0;
        int ty1 = y1;
        if (!rowBands.isEmpty())
        {
            int bestIdx = 0;
            int bestLen = -1;
            for (int i = 0; i < rowBands.size(); i++)
            {
                int len = rowBands.get(i)[1] - rowBands.get(i)[0] + 1;
                if (len > bestLen)
                {
                    bestLen = len;
                    bestIdx = i;
                }
            }
            // 只有一条行带时同样要收紧：合并容差是按垂直厚度算的，框留白越多容差越大，
            // 26px 高的框容差会到 6，正好等于/超过题号与 A 之间的 4px 留白，两者被并成一组，
            // 题号就再也剔不掉（实测语文卡题 10 因此把题号框进了题块）。
            int by0 = y0 + rowBands.get(bestIdx)[0];
            int by1 = y0 + rowBands.get(bestIdx)[1];
            if (by1 - by0 + 1 >= 6)
            {
                ty0 = by0;
                ty1 = by1;
            }
        }
        // 步骤二：这一行内做列投影——选项框彼此分开，能分出 N 组
        List<int[]> colGroups = inkGroups(sample, x0, ty0, x1, ty1, false);
        if (colGroups.size() >= 2 && colGroups.size() <= MAX_OPTIONS)
        {
            return buildRegion(sample, x0, ty0, x1, ty1, colGroups, true);
        }
        // 步骤三：兜底——选项上下排列（一列 A/B/C/D）。
        // 只对「比宽还高」的区域试竖排：横长的题块上做行投影，会把一行字按笔画的高低切成几段，
        // 凑出一排「竖排选项」的假结果（实测英语卡 F 框断裂的一块，被切成 4 段，对齐后完全错位）。
        // 横长区域步骤二失败就是失败，宁可保留原范围。
        if (y1 - y0 > x1 - x0)
        {
            List<int[]> vGroups = inkGroups(sample, x0, y0, x1, y1, true);
            if (vGroups.size() >= 2 && vGroups.size() <= MAX_OPTIONS)
            {
                return buildRegion(sample, x0, y0, x1, y1, vGroups, false);
            }
        }
        return null;
    }

    /** 把量到的墨迹组转成 {外接框, 框数, 是否剔题号} */
    private static int[] buildRegion(BufferedImage sample, int x0, int y0, int x1, int y1,
            List<int[]> groups, boolean horizontal)
    {
        // 题号自成一组：判出来就剔掉，题块从此只含选项
        int from = headLooksLikeQuestionNo(sample, x0, y0, x1, y1, groups, !horizontal) ? 1 : 0;
        int count = groups.size() - from;
        if (count < 2 || count > MAX_OPTIONS)
        {
            return null;
        }
        // 宽度或间距忽大忽小，说明框选区域切进了相邻列/行，量到的组不是一排干净的选项框。
        // 这种情况宁可不收紧（保留原范围），也不能把题块缩到错误位置。
        if (!isRegular(groups.subList(from, groups.size()), count))
        {
            return null;
        }
        int a = groups.get(from)[0];
        int b = groups.get(groups.size() - 1)[1];
        int[] out = new int[6];
        if (!horizontal)
        {
            out[0] = x0;
            out[1] = y0 + a;
            out[2] = x1;
            out[3] = y0 + b;
        }
        else
        {
            int gx0 = x0 + a;
            int gx1 = x0 + b;
            // 逐个选项框量上下沿，再取中位数。
            // 不能对「第一个框到最后一个框」整段量一次：扫描件多少有点倾斜，跨度 300px 的
            // 七选五一排，左端和右端能差 5~8px，整段取极值等于把倾斜也算进框高，
            // 于是同一次对齐里 3 选项的块高 1.0%、7 选项的块高 1.6%，看着忽高忽低。
            // 每个框只跨 20 多像素，各自量出来的才是真正的字高，取中位数就与跨度无关了。
            int n = groups.size() - from;
            int[] tops = new int[n];
            int[] bots = new int[n];
            for (int i = 0; i < n; i++)
            {
                int[] g = groups.get(from + i);
                int[] rows = inkRows(sample, x0 + g[0], x0 + g[1], y0, y1);
                tops[i] = rows[0];
                bots[i] = rows[1];
            }
            int top = median(tops);
            int bot = median(bots);
            // 量到的一排「框」只有几个像素高，说明那不是选项框，而是横线、下划线或题干残影
            if (bot - top + 1 < 8)
            {
                return null;
            }
            out[0] = gx0;
            out[1] = top;
            out[2] = gx1;
            out[3] = bot;
        }
        out[4] = count;
        out[5] = from > 0 ? 1 : 0;
        return out;
    }

    /**
     * 从量到的墨迹组里挑出「选项框」那几组。
     *
     * 关键约定：卡面量到几组就是几个选项，不按题库配置截断；只有首组被几何判据认定为
     * 题号时才剔掉它。量到的组数与题库配置一致时，首组不可能是题号（否则选项就少一个）。
     *
     * 之所以不再「取最后 count 组」：题库与卡面不一致是常态（七选五 A~G 而题库只录 A~D），
     * 按题库数量截断会把 A~C 整段丢掉，学生涂的 C 落在采样窗之外，整题判成未作答。
     *
     * 之所以不把 hasQuestionNo 开关当决策依据：教师标定时很容易漏勾/错勾（批量生成时尤其如此），
     * 开关写错就整排错位一格（涂 A 判成 B）。开关只用来事后提示，剔不剔题号一律看框线几何。
     */
    private static List<int[]> chooseGroups(BufferedImage sample, int x0, int y0, int x1, int y1,
            List<int[]> groups, int count, boolean hasQuestionNo, boolean vertical)
    {
        int size = groups.size();
        if (size < count)
        {
            return null;
        }
        // 组数与选项数吻合：首组是选项，不能剔
        if (size == count)
        {
            return groups;
        }
        // 组数多出来：要么卡面选项比题库多（七选五 A~G 而题库只录 A~D），要么首组是题号。
        // 全靠「首组有没有外框竖边」区分：题号只是字形，两侧稀疏；真选项框两侧接近满高。
        // 判不出来时宁可不剔，避免把真选项 A 当成题号切掉、整排错位一格。
        return headLooksLikeQuestionNo(sample, x0, y0, x1, y1, groups, vertical)
                ? groups.subList(1, size) : groups;
    }

    /**
     * 首组墨迹是否是题号。
     *
     * 主判据是「有没有外框」：选项框带左右两条竖直边框，整列几乎全是暗像素；
     * 题号只是字形，两侧列稀疏。实测同一行里选项框两侧竖边密度 0.67、题号 0.29，
     * 差一倍以上，比「宽度更窄」稳得多（题号「36」的宽度其实和选项框相当）。
     * 判不出来时再看宽度与留白。
     */
    private static boolean headLooksLikeQuestionNo(BufferedImage sample, int x0, int y0, int x1, int y1,
            List<int[]> groups, boolean vertical)
    {
        if (groups.size() < 3)
        {
            return false;
        }
        // 判据一：首组没有外框竖边
        if (!vertical)
        {
            double headEdge = edgeDensity(sample, x0 + groups.get(0)[0], y0, x0 + groups.get(0)[1], y1);
            double[] edges = new double[groups.size() - 1];
            for (int i = 1; i < groups.size(); i++)
            {
                edges[i - 1] = edgeDensity(sample, x0 + groups.get(i)[0], y0, x0 + groups.get(i)[1], y1);
            }
            java.util.Arrays.sort(edges);
            double median = edges[edges.length / 2];
            // 题号的竖边比选项框弱，但弱多少取决于字体粗细：语文卡上题号左右边密度 0.69、
            // 选项框 0.92（比值 0.75），旧阈值刚好卡在边界上判不出来，题号被留在题块里。
            // 放宽到 0.85 并用绝对值兜底：真选项框的竖边接近满高，不会低到 0.85 以下。
            if (median > 0.25 && headEdge < 0.85 && headEdge < median * 0.85)
            {
                return true;
            }
        }
        int n = groups.size() - 1;
        int[] widths = new int[n];
        for (int i = 0; i < n; i++)
        {
            int[] g = groups.get(i + 1);
            widths[i] = g[1] - g[0] + 1;
        }
        java.util.Arrays.sort(widths);
        double median = widths[n / 2];
        double headW = groups.get(0)[1] - groups.get(0)[0] + 1;
        if (headW < median * 0.85)
        {
            return true;
        }
        // 判据三：题号与第一个选项框之间通常比选项框之间更宽
        double headGap = groups.get(1)[0] - groups.get(0)[1] - 1;
        double sum = 0;
        for (int i = 1; i < groups.size() - 1; i++)
        {
            sum += groups.get(i + 1)[0] - groups.get(i)[1] - 1;
        }
        double avg = sum / (groups.size() - 2);
        return headGap > avg * 1.6 + 2;
    }

    /**
     * 一格墨迹「左右两条竖直边框」的密度：取最左/最右各两列里较暗的一列，两侧取小值。
     * 选项框两侧都有边 → 接近框高被覆盖的比例；题号只有字形，两侧稀疏 → 明显偏小。
     */
    private static double edgeDensity(BufferedImage img, int gx0, int gy0, int gx1, int gy1)
    {
        int h = gy1 - gy0 + 1;
        if (h < 3 || gx1 <= gx0)
        {
            return 0;
        }
        double left = Math.max(colDarkRatio(img, gx0, gy0, gy1), colDarkRatio(img, Math.min(gx0 + 1, gx1), gy0, gy1));
        double right = Math.max(colDarkRatio(img, gx1, gy0, gy1), colDarkRatio(img, Math.max(gx1 - 1, gx0), gy0, gy1));
        // 两侧都要有边才算「框」：题号只有一端有笔画，取小值即可拉开差距
        return Math.min(left, right);
    }

    private static double colDarkRatio(BufferedImage img, int x, int gy0, int gy1)
    {
        int h = gy1 - gy0 + 1;
        if (h <= 0)
        {
            return 0;
        }
        int dark = 0;
        for (int y = gy0; y <= gy1; y++)
        {
            if (grayAt(img, x, y) < OmrImageUtils.DARK_THRESHOLD)
            {
                dark++;
            }
        }
        return (double) dark / h;
    }

    /**
     * 校验一组墨迹组「像不像一排选项框」：宽度相近、间距相近，且数量不至于离谱。
     * 不通过说明组里混进了题干文字、分段横线或相邻列的痕迹，宁可不定位也不要错位。
     */
    private static boolean isRegular(List<int[]> groups, int count)
    {
        int size = groups.size();
        if (size < Math.max(1, count) || size > Math.max(count, 4) + 6)
        {
            return false;
        }
        int minW = Integer.MAX_VALUE;
        int maxW = 0;
        int minGap = Integer.MAX_VALUE;
        int maxGap = 0;
        int prevEnd = -1;
        for (int[] g : groups)
        {
            int w = g[1] - g[0] + 1;
            minW = Math.min(minW, w);
            maxW = Math.max(maxW, w);
            if (prevEnd >= 0)
            {
                int gap = g[0] - prevEnd - 1;
                minGap = Math.min(minGap, gap);
                maxGap = Math.max(maxGap, gap);
            }
            prevEnd = g[1];
        }
        if (maxW > minW * 1.8)
        {
            return false;
        }
        return minGap == Integer.MAX_VALUE || maxGap <= Math.max(4, minGap * 1.9);
    }

    /**
     * 等分兜底：样图不可用或定位失败时，按选项数把选项区切成 count 个格子。
     * 窗口比例与旧版采样保持一致，便于出问题时与历史结果对照。
     */
    public static int[][] equalCells(int bx, int by, int bw, int bh, int count, boolean vertical)
    {
        int[][] cells = new int[Math.max(1, count)][];
        for (int i = 0; i < cells.length; i++)
        {
            if (vertical)
            {
                double ch = (double) bh / cells.length;
                int y0 = by + (int) Math.round(ch * i + ch * 0.15);
                int y1 = by + (int) Math.round(ch * i + ch * 0.85);
                cells[i] = new int[] { bx + (int) Math.round(bw * 0.15), y0,
                        bx + (int) Math.round(bw * 0.85) - 1, Math.max(y0, y1) };
            }
            else
            {
                double cw = (double) bw / cells.length;
                int x0 = bx + (int) Math.round(cw * i + cw * 0.15);
                int x1 = bx + (int) Math.round(cw * i + cw * 0.85);
                cells[i] = new int[] { x0, by + (int) Math.round(bh * 0.15),
                        Math.max(x0, x1), by + (int) Math.round(bh * 0.85) - 1 };
            }
        }
        return cells;
    }

    /**
     * 单格统计：内缩 1/12 避开边框线与抗锯齿，返回 {暗像素占比, 平均灰度}。
     */
    public static double[] cellStats(BufferedImage img, int[] box)
    {
        if (img == null || box == null)
        {
            return new double[] { 0, 255 };
        }
        int w = box[2] - box[0] + 1;
        int h = box[3] - box[1] + 1;
        if (w < 3 || h < 3)
        {
            return new double[] { 0, 255 };
        }
        int ix = Math.max(0, w / 12);
        int iy = Math.max(0, h / 12);
        return OmrImageUtils.darkRatioAndMeanGray(img, box[0] + ix, box[1] + iy, w - 2 * ix, h - 2 * iy,
                OmrImageUtils.DARK_THRESHOLD);
    }

    /**
     * 涂点得分 0~1：与同位置的空白底版逐格相减，涂得越实分越高。
     * 没有底版时返回 -1，由调用方退回相对判据。
     */
    public static double fillScore(BufferedImage work, BufferedImage sample, int[] box)
    {
        if (sample == null)
        {
            return -1;
        }
        double[] stu = cellStats(work, box);
        double[] ref = cellStats(sample, box);
        return scoreOf(stu[0] - ref[0], ref[1] - stu[1]);
    }

    /** 由「暗占比差 + 灰度差」换算得分：两个特征取较大者，实心涂黑与淡涂都能覆盖 */
    public static double scoreOf(double deltaDark, double deltaGray)
    {
        return clamp01(Math.max(deltaDark / DELTA_DARK_FULL, deltaGray / DELTA_GRAY_FULL));
    }

    public static double clamp01(double v)
    {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    /**
     * 在给定列范围内，取「一道题那一行字」的上下沿 {top, bottom}；找不到时返回搜索范围本身。
     *
     * 不能简单取「有墨的最上一行到最下一行」：题块窗口常常比一行字高，上沿压到上一题、
     * 下沿压到下一题（实测英语卡题 31 的窗口 51px 高，把题 32 的字母也框了进来，量成 41px），
     * 于是同一次对齐出来的题块高度有 1.0% 也有 2.0%，界面上看着忽高忽低。
     * 这里按「连续墨迹段」切分，取墨量最大的那一段——完整的一行字墨量必然大于
     * 相邻行露进来的一小截，也大于横线、下划线。
     */
    private static int[] inkRows(BufferedImage img, int xa, int xb, int ya, int yb)
    {
        int rh = yb - ya + 1;
        int[] dark = new int[rh];
        int total = 0;
        for (int i = 0; i < rh; i++)
        {
            int c = 0;
            for (int x = xa; x <= xb; x++)
            {
                if (grayAt(img, x, ya + i) < OmrImageUtils.DARK_THRESHOLD)
                {
                    c++;
                }
            }
            dark[i] = c;
            total += c;
        }
        if (total == 0)
        {
            return new int[] { ya, yb };
        }
        // 行内笔画之间（字母与括号之间）最多断 2 行；两行文字的行距明显更大，能分开
        int gapTol = 2;
        int bestTop = -1;
        int bestBot = -1;
        int bestInk = -1;
        int start = -1;
        int lastInk = -1;
        int ink = 0;
        for (int i = 0; i <= rh; i++)
        {
            boolean has = i < rh && dark[i] > 0;
            if (has)
            {
                if (start < 0)
                {
                    start = i;
                    ink = 0;
                }
                lastInk = i;
                ink += dark[i];
                continue;
            }
            if (start < 0)
            {
                continue;
            }
            if (i < rh && i - lastInk <= gapTol)
            {
                continue;
            }
            // 段结束：比墨量，同墨量取更高的一段（完整一行字）
            int len = lastInk - start + 1;
            if (len >= 5 && (ink > bestInk || (ink == bestInk && len > bestBot - bestTop + 1)))
            {
                bestInk = ink;
                bestTop = start;
                bestBot = lastInk;
            }
            start = -1;
        }
        if (bestTop < 0 || bestBot - bestTop < 4)
        {
            return new int[] { ya, yb };
        }
        return new int[] { ya + bestTop, ya + bestBot };
    }

    private static int median(int[] v)
    {
        int[] s = v.clone();
        java.util.Arrays.sort(s);
        return s[s.length / 2];
    }

    private static int grayAt(BufferedImage img, int x, int y)
    {
        int rgb = img.getRGB(x, y);
        return (int) (((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114);
    }
}

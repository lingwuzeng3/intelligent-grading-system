package com.ruoyi.grading.omr;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.grading.domain.XdOmrTemplate;

/**
 * 答题卡题块裁剪工具
 *
 * 把「题块坐标（百分比）+ 定位点几何矫正」的底层能力从识别流程中抽出，
 * 供主观题切割图落盘、阅卷端按题预览等场景复用。
 *
 * 坐标约定与 OmrRecognitionService 保持一致：均为相对目标空间的百分比（0~100）。
 *
 * @author swz
 * @date 2026-10-30
 */
public class OmrBlockCropper
{
    private static final Logger log = LoggerFactory.getLogger(OmrBlockCropper.class);

    /** 超过该边长改用「降采样解码」，避免整幅解码时内存溢出（A3 600dpi 约 7000 万像素） */
    private static final int SUBSAMPLE_EDGE = 5000;

    /** 回源下载单张图片的体积上限 */
    private static final long MAX_DOWNLOAD_BYTES = 60L * 1024 * 1024;

    /** 单页读入的最大边长，超过则先等比缩小再处理（模板画布约 2000px，4000px 仍有两倍过采样） */
    private static final int MAX_LOAD_EDGE = 4000;

    /** 题块/区域：no 题号，type 题型，x/y/w/h 百分比坐标，page 所属页号（1 基，空或 0 表示各页通用） */
    public static class Block
    {
        public int no;
        public String type;
        public double x;
        public double y;
        public double w;
        public double h;
        public Integer page;
    }

    /**
     * 读图结果：image 为 null 时 reason 说明失败原因。
     * 识别失败提示要能直接告诉教师「哪个文件、什么原因、该怎么办」，
     * 只回一句「读取失败」会让排查全靠翻服务器日志。
     */
    public static class LoadResult
    {
        /** 解码后的图片；失败为 null */
        public final BufferedImage image;

        /** 失败原因（成功为 null） */
        public final String reason;

        /** 实际尝试读取的位置：文件绝对路径或远端地址 */
        public final String location;

        LoadResult(BufferedImage image, String reason, String location)
        {
            this.image = image;
            this.reason = reason;
            this.location = location;
        }

        static LoadResult ok(BufferedImage image, String location)
        {
            return new LoadResult(image, null, location);
        }

        static LoadResult fail(String reason, String location)
        {
            return new LoadResult(null, reason, location);
        }
    }

    /** 读取答题卡图片（支持 /profile 开头的相对地址与绝对地址） */
    public static BufferedImage loadImage(String url)
    {
        return loadImageDetail(url).image;
    }

    /**
     * 读取答题卡图片并带回失败原因。
     *
     * 相比只返回 null，这里补齐了三条排查路径：
     * 1. 本地 profile 目录找不到时，若地址是绝对 URL 则回源下载（历史数据里存过别的机器的完整地址）；
     * 2. 解码前先读图片头拿尺寸，超大图走降采样解码，避免整幅解码把堆打爆；
     * 3. 格式不支持、文件不存在、内存不足分别给出不同的原因文案。
     */
    public static LoadResult loadImageDetail(String url)
    {
        if (url == null || url.trim().isEmpty())
        {
            return LoadResult.fail("图片地址为空", "");
        }
        String raw = url.trim();
        String rel = stripHost(raw);
        File file = new File(RuoYiConfig.getProfile() + rel);
        if (!file.exists())
        {
            File alt = new File(rel);
            if (alt.exists())
            {
                file = alt;
            }
        }
        if (file.exists() && file.isFile())
        {
            return decodeFile(file);
        }
        // 本地没有：绝对地址时回源下载，覆盖「另一台机器上传、本机只有 URL」的情况
        if (raw.startsWith("http://") || raw.startsWith("https://"))
        {
            LoadResult remote = download(raw);
            if (remote.image != null)
            {
                return remote;
            }
            return LoadResult.fail("本地无此文件，回源下载也失败（" + remote.reason + "）", raw);
        }
        log.error("答题卡图片文件不存在: {}", file.getAbsolutePath());
        return LoadResult.fail("文件不存在：" + file.getAbsolutePath(), file.getAbsolutePath());
    }

    /** 去掉协议与域名，只留路径；不是绝对地址时原样返回 */
    private static String stripHost(String url)
    {
        String rel = url;
        if (rel.startsWith("http://") || rel.startsWith("https://"))
        {
            int slash = rel.indexOf('/', rel.indexOf("//") + 2);
            rel = slash > 0 ? rel.substring(slash) : rel;
        }
        return rel.startsWith(Constants.RESOURCE_PREFIX) ? rel.substring(Constants.RESOURCE_PREFIX.length()) : rel;
    }

    /** 解码本地文件，失败时给出可执行的原因 */
    private static LoadResult decodeFile(File file)
    {
        try
        {
            BufferedImage img = readImage(file);
            if (img == null)
            {
                return LoadResult.fail("文件不是可识别的图片格式（支持 JPG/PNG/BMP），请转成 JPG 后重新上传",
                        file.getAbsolutePath());
            }
            return LoadResult.ok(limitSize(img, file.getName()), file.getAbsolutePath());
        }
        catch (OutOfMemoryError e)
        {
            log.error("答题卡图片过大导致内存不足: {}", file.getAbsolutePath());
            return LoadResult.fail("图片过大，解码时内存不足，请压缩到 4000px 以内后重新上传", file.getAbsolutePath());
        }
        catch (Exception e)
        {
            log.error("读取答题卡图片失败: {} {}", file.getAbsolutePath(), e.getMessage());
            return LoadResult.fail("图片解码异常：" + e.getMessage(), file.getAbsolutePath());
        }
    }

    /**
     * 用 ImageReader 解码：先读头部尺寸，超大图按整数倍降采样再解，
     * 4000 万像素以上的照片整幅解码很容易 OutOfMemoryError。
     */
    private static BufferedImage readImage(File file) throws Exception
    {
        try (javax.imageio.stream.ImageInputStream iis = ImageIO.createImageInputStream(file))
        {
            if (iis == null)
            {
                return null;
            }
            java.util.Iterator<javax.imageio.ImageReader> it = ImageIO.getImageReaders(iis);
            if (!it.hasNext())
            {
                return null;
            }
            javax.imageio.ImageReader reader = it.next();
            try
            {
                reader.setInput(iis, true, true);
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                javax.imageio.ImageReadParam param = reader.getDefaultReadParam();
                int maxEdge = Math.max(w, h);
                if (maxEdge > SUBSAMPLE_EDGE)
                {
                    int sub = Math.max(2, maxEdge / SUBSAMPLE_EDGE + 1);
                    param.setSourceSubsampling(sub, sub, 0, 0);
                    log.info("答题卡照片 {}x{} 超大，按 1/{} 降采样解码: {}", w, h, sub, file.getName());
                }
                return reader.read(0, param);
            }
            finally
            {
                reader.dispose();
            }
        }
    }

    /**
     * 长边压到 MAX_LOAD_EDGE 以内。
     * 600dpi 的 A3 照片单页可达 7000 万像素，后续定位块检测、纸面轮廓、重采样都要遍历全图，
     * 摆正目标是 2000px 级的模板画布，长边压到 4000px 仍有两倍过采样，识别精度不受影响。
     */
    private static BufferedImage limitSize(BufferedImage img, String name)
    {
        int maxEdge = Math.max(img.getWidth(), img.getHeight());
        if (maxEdge <= MAX_LOAD_EDGE)
        {
            return img;
        }
        double scale = (double) MAX_LOAD_EDGE / maxEdge;
        int nw = Math.max(1, (int) Math.round(img.getWidth() * scale));
        int nh = Math.max(1, (int) Math.round(img.getHeight() * scale));
        BufferedImage scaled = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(img, 0, 0, nw, nh, null);
        g.dispose();
        log.info("答题卡照片 {}x{} 超过 {}px，已缩放到 {}x{} 后处理: {}", img.getWidth(), img.getHeight(),
                MAX_LOAD_EDGE, nw, nh, name);
        return scaled;
    }

    /** 回源下载图片：本地文件缺失但库里存的是完整 URL 时的兜底 */
    private static LoadResult download(String url)
    {
        java.net.HttpURLConnection conn = null;
        try
        {
            conn = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(8000);
            conn.setInstanceFollowRedirects(true);
            int code = conn.getResponseCode();
            if (code != 200)
            {
                return LoadResult.fail("HTTP " + code, url);
            }
            try (java.io.InputStream in = conn.getInputStream())
            {
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                long total = 0;
                while ((n = in.read(buf)) > 0)
                {
                    total += n;
                    if (total > MAX_DOWNLOAD_BYTES)
                    {
                        return LoadResult.fail("远端图片超过 60MB", url);
                    }
                    bos.write(buf, 0, n);
                }
                BufferedImage img = ImageIO.read(new java.io.ByteArrayInputStream(bos.toByteArray()));
                if (img == null)
                {
                    return LoadResult.fail("远端内容不是可识别的图片", url);
                }
                log.info("答题卡图片本地缺失，已回源下载: {} -> {}x{}", url, img.getWidth(), img.getHeight());
                return LoadResult.ok(limitSize(img, url), url);
            }
        }
        catch (Exception e)
        {
            return LoadResult.fail(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage(), url);
        }
        finally
        {
            if (conn != null)
            {
                conn.disconnect();
            }
        }
    }

    /**
     * 题块 JSON 解析器的统一配置。
     *
     * 必须忽略未知字段：前端「对齐本页题块」会在题块上写入 hasQuestionNo 等附加属性，
     * 一旦 Jackson 因为多出一个字段就整体抛错，parseBlocks 直接返回空列表，
     * 切割会报「模板尚未标注题块」、整卷切不出图——而这些字段本身对裁剪毫无影响。
     */
    private static ObjectMapper mapper()
    {
        ObjectMapper m = new ObjectMapper();
        m.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return m;
    }

    /** 解析题块 JSON 数组 */
    public static List<Block> parseBlocks(String json)
    {
        List<Block> list = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
        {
            return list;
        }
        try
        {
            List<Block> parsed = mapper().readValue(json, new TypeReference<List<Block>>() {});
            return parsed == null ? list : parsed;
        }
        catch (Exception e)
        {
            log.warn("解析题块JSON失败: {}", e.getMessage());
            return list;
        }
    }

    /** 解析题块 JSON 数组，只保留属于第 pageNo 页的题块（未标页码的视为通用，各页都用） */
    public static List<Block> parseBlocks(String json, int pageNo)
    {
        List<Block> list = new ArrayList<>();
        for (Block b : parseBlocks(json))
        {
            if (b != null && (b.page == null || b.page <= 0 || b.page == pageNo))
            {
                list.add(b);
            }
        }
        return list;
    }

    /** 解析区域（姓名区/考号区/条码区/缺考框）：兼容旧版单个对象与新版按页数组 */
    public static Block parseArea(String json)
    {
        List<Block> list = parseAreas(json);
        return list.isEmpty() ? null : list.get(0);
    }

    /** 解析区域列表：旧版是单个对象，新版按页各存一个，存成数组 */
    public static List<Block> parseAreas(String json)
    {
        List<Block> list = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
        {
            return list;
        }
        try
        {
            String t = json.trim();
            if (t.startsWith("["))
            {
                list.addAll(mapper().readValue(t, new TypeReference<List<Block>>() {}));
            }
            else
            {
                list.add(mapper().readValue(t, Block.class));
            }
        }
        catch (Exception e)
        {
            log.warn("解析区域JSON失败: {}", e.getMessage());
            return list;
        }
        list.removeIf(b -> b == null || b.w <= 0 || b.h <= 0);
        return list;
    }

    /** 解析区域，且该区域必须属于第 pageNo 页（未标页码的视为各页通用） */
    public static Block parseArea(String json, int pageNo)
    {
        for (Block b : parseAreas(json))
        {
            if (b.page == null || b.page <= 0 || b.page == pageNo)
            {
                return b;
            }
        }
        return null;
    }

    /**
     * 计算目标空间 -> 源空间的逆变换：优先 4 点单应性，不足退回 3 点仿射
     *
     * @param image    待处理的答题卡原图
     * @param template 模板（提供标定好的定位点）
     * @param targetW  目标空间宽度（取模板样图宽度）
     * @param targetH  目标空间高度
     */
    public static OmrGeometricCorrection.Transform computeInverse(BufferedImage image, XdOmrTemplate template,
            int targetW, int targetH)
    {
        return computeInverse(image, template, targetW, targetH, 0);
    }

    /**
     * 计算逆变换，并按页取定位点：正反面模板各自一套定位点，互不干扰。
     *
     * @param pageNo 样图页号（1 基）；传 0 表示不区分页，使用全部定位点
     */
    public static OmrGeometricCorrection.Transform computeInverse(BufferedImage image, XdOmrTemplate template,
            int targetW, int targetH, int pageNo)
    {
        return computeInverse(image, null, template, targetW, targetH, pageNo);
    }

    /**
     * 计算逆变换。
     *
     * 四角定位块本身近似中心对称：把照片转 90° 或 270° 都能让四个角点对上，
     * 光靠定位点无法判断方向（会出现整页倒置）。因此这里先收集所有候选变换，
     * 再用模板空白样图做归一化互相关打分，选方向真正正确的那一个。
     *
     * @param sample 模板空白样图（按页），用于判定方向；可为 null（此时取第一个候选）
     */
    public static OmrGeometricCorrection.Transform computeInverse(BufferedImage image, BufferedImage sample,
            XdOmrTemplate template, int targetW, int targetH, int pageNo)
    {
        List<OmrGeometricCorrection.Pt> templatePts = parsePoints(template.getMarkPoints(), targetW, targetH, pageNo);
        if (templatePts.size() < 3)
        {
            // 模板未标定位点：交给调用方按百分比直接映射
            return null;
        }
        int iw = image.getWidth();
        int ih = image.getHeight();
        // 整幅图只读一次像素：下面两套定位块检测、以及候选打分都要遍历全图，
        // 高分辨率照片上重复 getRGB 是扫描慢的主要原因之一
        int[] photoPixels = image.getRGB(0, 0, iw, ih, null, 0, iw);
        int[] photoPaperBounds = OmrGeometricCorrection.paperBounds(photoPixels, iw, ih);
        // 纸面边界算完再抹白外圈：扫描仪黑边、桌面暗边、画面边角都会把「找最暗小方块」的局部搜索
        // 拉到画面边缘（实测四角会命中 (7,7)、(1589,992) 这类边角），拟合出来的整页会整体下移一成。
        // 只抹检测用的像素副本，warpToTarget 仍用原图，切出来的图不受影响。
        int margin = (int) Math.round(Math.min(iw, ih) * 0.05);
        for (int y = 0; y < ih; y++)
        {
            for (int x = 0; x < iw; x++)
            {
                if (x < margin || y < margin || x >= iw - margin || y >= ih - margin)
                {
                    photoPixels[y * iw + x] = 0xFFFFFF;
                }
            }
        }
        List<OmrGeometricCorrection.Transform> candidates = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        // 命中率加权：与 candidates 一一对应。四角模板匹配置信度很高时给它一点加成，
        // 因为它的「标记命中」会被检测用的抹白像素副本压低（四角黑条正好在抹白带里）。
        List<Double> bonuses = new ArrayList<>();

        // 0) 纸面轮廓候选：纸张边界（黑边/桌面上取出的白纸矩形）通常比定位块更稳。
        //    定位块漏检或误配对时会收敛出「整页缩成一小团」的退化解，导致切图全是斜条纹；
        //    这里直接按纸面矩形与模板页四角对齐，生成 0/90/180/270 四个候选参与打分。
        int[] pb = photoPaperBounds;
        int pw = pb[2] - pb[0];
        int ph = pb[3] - pb[1];
        if (pw > 0 && ph > 0)
        {
            double paperAspect = (double) pw / ph;
            for (int ang : new int[] { 0, 90, 180, 270 })
            {
                int tw = (ang % 180 == 0) ? targetW : targetH;
                int th = (ang % 180 == 0) ? targetH : targetW;
                // 方向必须和纸张轮廓一致：A3 横版答题卡竖着扫进照片后，纸面是竖的，
                // 0°/180° 会把横版模板硬塞进竖版纸面，上下留出大片空白，属于方向选错
                if (Math.abs(Math.log(((double) tw / th) / paperAspect)) > 0.15)
                {
                    continue;
                }
                double s = Math.min((double) pw / tw, (double) ph / th);
                if (s <= 0)
                {
                    continue;
                }
                double ox = pb[0] + (pw - tw * s) / 2.0;
                double oy = pb[1] + (ph - th * s) / 2.0;
                double a;
                double b;
                double c;
                double d;
                double e;
                double f;
                if (ang == 90)
                {
                    a = 0; b = -1; c = targetH;
                    d = 1; e = 0; f = 0;
                }
                else if (ang == 180)
                {
                    a = -1; b = 0; c = targetW;
                    d = 0; e = -1; f = targetH;
                }
                else if (ang == 270)
                {
                    a = 0; b = 1; c = 0;
                    d = -1; e = 0; f = targetW;
                }
                else
                {
                    a = 1; b = 0; c = 0;
                    d = 0; e = 1; f = 0;
                }
                OmrGeometricCorrection.Affine aff = new OmrGeometricCorrection.Affine();
                aff.a = a * s;
                aff.b = b * s;
                aff.c = c * s + ox;
                aff.d = d * s;
                aff.e = e * s;
                aff.f = f * s + oy;
                candidates.add(aff);
                labels.add("纸面 " + ang + "°");
                bonuses.add(0D);
            }
        }

        // 1) 整图检测 4 个定位块，按四边形环序枚举 4 种旋转（两个环绕方向，镜像解会被行列式剔除）。
        //    四角定位块近似中心对称，若放开全排列，会有多个「误差同为 0」的解，
        //    包括整页倒置的配对，所以这里只接受有序配对。
        //    先用常规网格检测；部分卡片（A3 语文卡）的定位标记只是十几像素的小黑条，
        //    常规网格会漏检，再用更细的网格补一遍，两套候选一起打分。
        List<OmrGeometricCorrection.Pt> tplQuad = orderQuad(templatePts);
        try
        {
            addQuadCandidates(OmrGeometricCorrection.detectMarkPoints(image, 4, photoPixels, photoPaperBounds), tplQuad,
                    "检测配对 ", iw, ih, targetW, targetH, candidates, labels);
            addQuadCandidates(
                    OmrGeometricCorrection.detectSmallMarkPoints(image, 4, photoPixels, photoPaperBounds), tplQuad,
                    "小定位块配对 ", iw, ih, targetW, targetH, candidates, labels);
        }
        catch (Exception e)
        {
            log.warn("整图定位块检测异常: {}", e.getMessage());
        }
        padBonuses(bonuses, candidates.size());

        // 2) 四角精配：定位点里真正的四角黑块是唯一不重复的标记。
        //    周期排列的小定位条在局部搜索里会互相「抢点」，把整体尺度带偏（实测偏差可达 30%），
        //    只对四角做局部匹配能稳定求准。方向仍交给样图打分决定。
        //    像素与暗像素积分图整图只算一次：下面多角度局部搜索都要用。
        int[] photoIntegral = OmrGeometricCorrection.darkIntegral(photoPixels, iw, ih);
        for (int ang : angleOrder(iw, ih, targetW, targetH))
        {
            int tw = (ang % 180 == 0) ? targetW : targetH;
            int th = (ang % 180 == 0) ? targetH : targetW;
            OmrGeometricCorrection.Transform inv = refineByCorners(image, photoPixels, photoIntegral, tplQuad, ang, tw,
                    th, iw, ih, targetW, targetH);
            if (inv != null)
            {
                candidates.add(inv);
                labels.add("四角 " + ang + "°");
                bonuses.add(0D);
            }
        }

        // 2.1) 四角黑条模板匹配：上面「四角」走的是「暗像素积分图里找最暗的小方块」，
        //      但检测用的像素副本把外圈 5% 抹白了（避免抢到桌面黑边），而四角黑条离页边只有 3%~4%，
        //      整块都落在抹白带里，候选因此缺失（英语卡实测四角命中 0 个，只剩被周期错配的小定位块）。
        //      这里直接从样图四角裁黑条做归一化互相关（NCC）模板匹配：只看局部原始像素，
        //      不依赖阈值/连通域，也不会被周期性小定位条抢点。
        if (sample != null)
        {
            try
            {
                padBonuses(bonuses, candidates.size());
                addCornerMatchCandidates(image, sample, tplQuad, iw, ih, targetW, targetH, candidates, labels,
                        bonuses);
            }
            catch (Exception e)
            {
                log.warn("四角黑条模板匹配异常: {}", e.getMessage());
            }
        }

        // 3) 四角也配不上时（纸面被裁、只拍到部分答题卡），再用全部定位点按角度兜底：
        //    把模板定位点旋到该角度当作预测位置，在附近局部找黑块质心，命中点与模板点按顺序配对，再迭代细化残差
        if (candidates.isEmpty())
        {
            for (int ang : angleOrder(iw, ih, targetW, targetH))
            {
                int tw = (ang % 180 == 0) ? targetW : targetH;
                int th = (ang % 180 == 0) ? targetH : targetW;
                OmrGeometricCorrection.Transform inv = refineByAngle(image, photoPixels, photoIntegral, templatePts,
                        ang, tw, th, iw, ih, targetW, targetH);
                if (inv != null)
                {
                    candidates.add(inv);
                    labels.add("旋转 " + ang + "°");
                    bonuses.add(0D);
                }
            }
        }

        if (candidates.isEmpty())
        {
            log.warn("定位点矫正失败：模板点 {} 个、照片 {}x{}、样图 {}x{}（templateId={}）", templatePts.size(), iw, ih,
                    targetW, targetH, template.getTemplateId());
            return null;
        }

        // 4) 四角定位块是同一种黑方块，整页倒置 180° 后仍然能「点对点」对上（自洽但方向相反）。
        //    求解只会收敛到其中一种方向，这里把每个候选的 180° 翻转版本也作为候选，
        //    交给样图版面剖面相关判定正倒；否则遇到倒置解又没有相反候选时必然切图错位。
        int count = candidates.size();
        for (int i = 0; i < count; i++)
        {
            candidates.add(flip180(candidates.get(i), targetW, targetH));
            labels.add(labels.get(i) + "翻转180°");
            bonuses.add(bonuses.get(i));
        }

        // 4.1) 剔除退化解：定位块误配对时会把整页映射成极小的区域（例如 6856px 的照片只占 250px），
        //      切图就变成一片斜条纹。真实答题卡至少占照片四分之一宽高，按此过滤后再打分。
        List<OmrGeometricCorrection.Transform> valid = new ArrayList<>();
        List<String> validLabels = new ArrayList<>();
        List<Double> validBonuses = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++)
        {
            if (plausible(candidates.get(i), iw, ih, targetW, targetH))
            {
                valid.add(candidates.get(i));
                validLabels.add(labels.get(i));
                validBonuses.add(bonuses.get(i));
            }
            else
            {
                log.info("丢弃退化的定位候选「{}」（映射区域过小，templateId={}）", labels.get(i),
                        template.getTemplateId());
            }
        }
        if (!valid.isEmpty())
        {
            candidates = valid;
            labels = validLabels;
            bonuses = validBonuses;
        }

        // 4.2) 纸面朝向约束：A3 横版答题卡只能短边进纸时，扫出来的照片是竖版，
        //      必须旋转 90°/270° 才能贴合横版模板。周期性定位条会让 0°/180° 候选也能「自洽」收敛，
        //      一旦它们标记命中率略高，整页方向就被选错，表现为切割图横躺、条码区裁错、考号识别失败。
        //      这里在纸面轮廓可靠且与模板长宽比明显不一致时，只保留按纸面矩形对齐的旋转候选，
        //      方向的正倒交给样图版面剖面判定（纸面候选的四角与模板四角一一对应，命中率分不出正倒）。
        boolean paperOriented = false;
        if (pw > 0 && ph > 0)
        {
            boolean needRotate = Math.abs(Math.log(((double) pw / ph) / ((double) targetW / targetH))) > 0.15;
            if (needRotate)
            {
                // 实测该扫描仪 A3 双面：第 1 页（正面）需逆时针 90°（纸面 270°），
                // 第 2 页（反面）因纸张翻面与正面相差 180°，需顺时针 90°（纸面 90°）。
                String want = pageNo >= 2 ? "90°" : "270°";
                List<OmrGeometricCorrection.Transform> rotated = new ArrayList<>();
                List<String> rotatedLabels = new ArrayList<>();
                List<Double> rotatedBonuses = new ArrayList<>();
                // 1) 优先纸面矩形候选的精确角度（排除 180° 翻转版本，翻转会再次把方向倒回去）
                for (int i = 0; i < candidates.size(); i++)
                {
                    String label = labels.get(i);
                    if (label.startsWith("纸面") && !label.contains("翻转") && label.contains(want))
                    {
                        rotated.add(candidates.get(i));
                        rotatedLabels.add(label);
                        rotatedBonuses.add(bonuses.get(i));
                    }
                }
                // 2) 纸面候选缺失时放宽到任意纸面旋转候选
                if (rotated.isEmpty())
                {
                    for (int i = 0; i < candidates.size(); i++)
                    {
                        String label = labels.get(i);
                        if (label.startsWith("纸面") && (label.contains("90°") || label.contains("270°")))
                        {
                            rotated.add(candidates.get(i));
                            rotatedLabels.add(label);
                            rotatedBonuses.add(bonuses.get(i));
                        }
                    }
                }
                // 3) 连纸面候选都没有时，退回所有旋转候选（交给样图剖面判定）
                if (rotated.isEmpty())
                {
                    for (int i = 0; i < candidates.size(); i++)
                    {
                        String label = labels.get(i);
                        if (label.contains("90°") || label.contains("270°"))
                        {
                            rotated.add(candidates.get(i));
                            rotatedLabels.add(label);
                            rotatedBonuses.add(bonuses.get(i));
                        }
                    }
                }
                if (!rotated.isEmpty())
                {
                    log.info("纸面轮廓 {}x{} 与模板 {}x{} 方向不一致，第 {} 页按{}方向保留候选 {} 个（共 {} 个）：{}", pw, ph,
                            targetW, targetH, pageNo, pageNo >= 2 ? "顺时针90°" : "逆时针90°", rotated.size(),
                            candidates.size(), rotatedLabels);
                    candidates = rotated;
                    labels = rotatedLabels;
                    bonuses = rotatedBonuses;
                    paperOriented = true;
                }
            }
        }

        // 5) 没有模板样图时只能靠长宽比剔除被拉伸的候选（答题卡长宽比不会变，纯旋转/缩放才是真解）。
        //    有样图时不做这层过滤：定位点周期排列，错误方向的解也能自洽地收敛（长宽比可能恰好合格），
        //    之前「只剩 1 个候选就直接返回」正是把方向错误的解直接当成结果的根源。
        //    改为始终用样图给全部候选打分，由版面剖面相关定方向。
        List<OmrGeometricCorrection.Transform> shapes = new ArrayList<>();
        List<String> shapeLabels = new ArrayList<>();
        if (sample == null)
        {
            for (int i = 0; i < candidates.size(); i++)
            {
                if (keepAspect(candidates.get(i), targetW, targetH))
                {
                    shapes.add(candidates.get(i));
                    shapeLabels.add(labels.get(i));
                }
            }
        }
        if (shapes.isEmpty())
        {
            shapes = candidates;
            shapeLabels = labels;
        }
        if (sample == null)
        {
            log.info("定位点矫正：使用候选「{}」（共 {} 个候选，templateId={}，照片 {}x{}）", shapeLabels.get(0),
                    shapes.size(), template.getTemplateId(), iw, ih);
            return shapes.get(0);
        }

        // 5) 选出方向正确的一个候选。
        //    四个角上的定位块形状完全相同，整页倒置 180° 后同样能「点对点」对上，光看角点分辨不出方向。
        //    其余定位标记是「上边一排 + 左边一列」的不对称排布：方向对了能一一落到真实黑块上，
        //    倒置后会落到下方/右侧的空白区域，命中率会明显下降——据此定方向。
        //    模板只有四角、没有额外标记条时命中率拉不开差距，再用模板样图的版面剖面相关兜底。
        int tw = sample.getWidth();
        int th = sample.getHeight();
        int[] tp = sample.getRGB(0, 0, tw, th, null, 0, tw);
        double[] trackScores = new double[shapes.size()];
        double[] profileScores = new double[shapes.size()];
        for (int i = 0; i < shapes.size(); i++)
        {
            trackScores[i] = trackScore(shapes.get(i), templatePts, photoIntegral, iw, ih) + bonuses.get(i);
            double[] score = inkScore(shapes.get(i), photoPixels, iw, ih, tp, tw, th);
            profileScores[i] = score[2];
            log.info("定位点候选「{}」标记命中 {}，覆盖率 {}，二值相关 {}，剖面相关 {}", shapeLabels.get(i),
                    String.format("%.3f", trackScores[i]), String.format("%.3f", score[0]),
                    String.format("%.3f", score[1]), String.format("%.3f", score[2]));
        }
        // 命中率定方向；命中率打平（模板只有四角、没有额外标记条）时用版面剖面相关兜底。
        // 剖面相关对 A3 双面卡很关键：正反两面相差 180°，纸面轮廓一样，只有版式剖面能分出正倒。
        int best = 0;
        if (paperOriented)
        {
            // 纸面候选的四角与模板四角一一对应，标记命中率分不出正倒，直接用版面剖面定方向
            for (int i = 1; i < shapes.size(); i++)
            {
                if (profileScores[i] > profileScores[best])
                {
                    best = i;
                }
            }
        }
        else
        {
            for (int i = 1; i < shapes.size(); i++)
            {
                if (trackScores[i] > trackScores[best]
                        || (Math.abs(trackScores[i] - trackScores[best]) <= 0.02 && profileScores[i] > profileScores[best]))
                {
                    best = i;
                }
            }
        }
        log.info("定位点矫正：选用「{}」（标记命中 {}，剖面相关 {}，共 {} 个候选，templateId={}，照片 {}x{}）",
                shapeLabels.get(best), String.format("%.3f", trackScores[best]),
                String.format("%.3f", profileScores[best]), shapes.size(), template.getTemplateId(), iw, ih);

        // 6) 用全部定位点迭代细化。
        //    只用四角拟合：4 个点各有几像素检出误差，放大到整页就是 1%~2% 的尺度误差，
        //    离四角越远的题块偏得越多（实测第 56 题的答题行能偏出 30~60px，切图就会和标定对不上）。
        //    这里把全部定位点投到照片上、就近找黑块质心、重拟合，半径逐轮缩小，
        //    避免一开始半径太大抢到隔壁的周期性标记点（相邻标记只隔三十来像素）。
        OmrGeometricCorrection.Transform refined = refineAllMarks(shapes.get(best), templatePts, image, photoPixels,
                photoIntegral, iw, ih);
        if (refined == null)
        {
            refined = shapes.get(best);
        }
        // 6.1) 方向复核：定位点只有四角时，正立与倒置都能「点对点」自洽（四角完全对称），
        //      而纸面朝向又被硬性限定成一个角度，一旦猜反整页就是倒的——实测这批扫描件第 1 页
        //      需要顺时针 90°，代码按逆时针 90° 处理，切出来的图上下颠倒、坐标全落到别处。
        //      细化之后尺度已经对上，版面剖面相关才有判别力（正立为正、倒置为负），据此复核一次。
        double dirScore = profileNcc(refined, photoPixels, iw, ih, tp, tw, th);
        OmrGeometricCorrection.Transform flipped = refineAllMarks(flip180(refined, tw, th), templatePts, image,
                photoPixels, photoIntegral, iw, ih);
        if (flipped != null)
        {
            double flipScore = profileNcc(flipped, photoPixels, iw, ih, tp, tw, th);
            if (flipScore > dirScore + 0.10)
            {
                log.info("定位点矫正：整页方向倒置，剖面相关由 {} 提升到 {}，改用翻转 180° 的结果（templateId={}）",
                        String.format("%.3f", dirScore), String.format("%.3f", flipScore),
                        template.getTemplateId());
                refined = flipped;
            }
        }
        return refined;
    }

    /**
     * 在已定方向的变换基础上，用全部定位点迭代细化（预测 → 就近找黑块质心 → 重拟合相似变换）。
     *
     * 半径从大到小：第一轮容忍四角拟合的尺度误差，后面收紧，避免把相邻的周期性标记当成同一个点。
     * 拟合仍限定为相似变换（等比缩放 + 旋转 + 平移），不会把纸面拟合成拉伸/剪切的形状。
     */
    private static OmrGeometricCorrection.Transform refineAllMarks(OmrGeometricCorrection.Transform seed,
            List<OmrGeometricCorrection.Pt> marks, BufferedImage image, int[] pixels, int[] integral, int iw, int ih)
    {
        // 只有四角定位点的模板（语文/英语等 A3 卡）也允许细化：
        // 纸面矩形映射到模板画布时，纸边与设计稿画布并不重合（实测横向差 3.7%），
        // 整页左端偏 -30px、右端偏 +17px，题块正好差在题号上。四角同样能定出相似变换，
        // 只要初始半径放大到能兜住这点尺度误差即可；低于 4 点则无法兼顾旋转与尺度，直接放弃。
        if (seed == null || marks == null || marks.size() < 4)
        {
            return seed;
        }
        OmrGeometricCorrection.Transform inv = seed;
        // 标记少（只有四角）时预测位置本身误差可达 2%~3% 页宽，首轮半径要给足；
        // 标记多（上边一排 + 左边一列）时相邻标记只隔三十来像素，半径必须收紧，免得抢到隔壁点。
        double[] radii = marks.size() <= 6 ? new double[] { 0.030, 0.014, 0.008 }
                : new double[] { 0.015, 0.010, 0.007 };
        double[] p = new double[2];
        for (int round = 0; round < radii.length; round++)
        {
            List<OmrGeometricCorrection.Pt> predicted = new ArrayList<>();
            for (OmrGeometricCorrection.Pt m : marks)
            {
                inv.applyInto(m.x, m.y, p);
                predicted.add(new OmrGeometricCorrection.Pt(p[0], p[1]));
            }
            List<OmrGeometricCorrection.Pt> hit = OmrGeometricCorrection.refinePointsExact(image, predicted,
                    radii[round], pixels, integral);
            List<OmrGeometricCorrection.Pt> src = new ArrayList<>();
            List<OmrGeometricCorrection.Pt> dst = new ArrayList<>();
            double sum = 0;
            for (int i = 0; i < marks.size(); i++)
            {
                OmrGeometricCorrection.Pt h = hit.get(i);
                if (h == null)
                {
                    continue;
                }
                double d = Math.hypot(h.x - predicted.get(i).x, h.y - predicted.get(i).y);
                // 第一轮之后剔除明显跑偏的点（多半是抢到了相邻标记或别的墨迹）
                if (round > 0 && d > Math.min(iw, ih) * 0.005)
                {
                    continue;
                }
                src.add(h);
                dst.add(marks.get(i));
                sum += d * d;
            }
            if (src.size() < 3)
            {
                log.info("定位点细化第{}轮命中不足（{}），保留上一轮结果", round, src.size());
                break;
            }
            OmrGeometricCorrection.Transform next = fitSimilarity(src, dst);
            if (next == null)
            {
                break;
            }
            inv = next;
            log.info("定位点细化第{}轮：命中 {} 个，残差 RMS {}px", round, src.size(),
                    String.format("%.1f", Math.sqrt(sum / src.size())));
        }
        return inv;
    }

    /**
     * 定位标记命中率：把模板定位点投到照片上，检查附近是否真有黑块。
     *
     * 答题卡的定位标记是「上边一排 + 左边一列」的不对称排布：方向正确时能一一落到真实黑块上；
     * 整页倒置 180° 后这些标记会落到下方/右侧的空白区域，命中率明显下降。
     * 四个角上的定位块完全一样，两个方向都能对上，不能用来判断方向。
     *
     * @return 命中比例 0~1
     */
    private static double trackScore(OmrGeometricCorrection.Transform inv, List<OmrGeometricCorrection.Pt> marks,
            int[] integral, int iw, int ih)
    {
        if (marks == null || marks.isEmpty())
        {
            return 0D;
        }
        int stride = iw + 1;
        int radius = Math.max(9, (int) Math.round(Math.min(iw, ih) * 0.02));
        int core = Math.max(5, (int) Math.round(Math.min(iw, ih) * 0.008));
        int need = core * core / 2;
        double[] p = new double[2];
        int hits = 0;
        for (OmrGeometricCorrection.Pt m : marks)
        {
            inv.applyInto(m.x, m.y, p);
            int cx = (int) Math.round(p[0]);
            int cy = (int) Math.round(p[1]);
            int x0 = Math.max(0, cx - radius);
            int y0 = Math.max(0, cy - radius);
            int x1 = Math.min(iw - 1, cx + radius);
            int y1 = Math.min(ih - 1, cy + radius);
            int bestCount = 0;
            for (int y = y0; y + core <= y1 + 1; y++)
            {
                for (int x = x0; x + core <= x1 + 1; x++)
                {
                    int count = integral[(y + core) * stride + x + core] - integral[y * stride + x + core]
                            - integral[(y + core) * stride + x] + integral[y * stride + x];
                    if (count > bestCount)
                    {
                        bestCount = count;
                    }
                }
            }
            if (bestCount >= need)
            {
                hits++;
            }
        }
        return (double) hits / marks.size();
    }

    /**
     * 把检测到的 4 个定位块与模板四角做有序配对，生成所有可行的逆变换候选。
     *
     * @param marks    照片中检测到的定位块
     * @param tplQuad  模板定位点（已按 左上/右上/右下/左下 定序）
     * @param tag      候选标签前缀（用于日志区分是哪套检测）
     */
    private static void addQuadCandidates(List<OmrGeometricCorrection.Pt> marks,
            List<OmrGeometricCorrection.Pt> tplQuad, String tag, int iw, int ih, int targetW, int targetH,
            List<OmrGeometricCorrection.Transform> out, List<String> labels)
    {
        if (marks.size() != 4 || tplQuad.size() != 4)
        {
            return;
        }
        List<OmrGeometricCorrection.Pt> det = orderByAngle(marks);
        for (int rev = 0; rev < 2; rev++)
        {
            List<OmrGeometricCorrection.Pt> d = new ArrayList<>(det);
            if (rev == 1)
            {
                java.util.Collections.reverse(d);
            }
            for (int k = 0; k < 4; k++)
            {
                OmrGeometricCorrection.Homography h = OmrGeometricCorrection.homography4(
                        d.get((k + 0) % 4), d.get((k + 1) % 4), d.get((k + 2) % 4), d.get((k + 3) % 4),
                        tplQuad.get(0), tplQuad.get(1), tplQuad.get(2), tplQuad.get(3));
                if (h == null || h.det2() <= 0)
                {
                    continue;
                }
                OmrGeometricCorrection.Transform inv = h.inverse();
                if (inv != null && consistent(inv, iw, ih, targetW, targetH))
                {
                    out.add(inv);
                    labels.add(tag + k + (rev == 1 ? "R" : ""));
                }
            }
        }
    }

    /**
     * 只按模板四角做局部精配：把假设角度下的四角预测位置在照片上找黑块质心，
     * 用相似变换（旋转 + 等比缩放 + 平移）拟合，再小半径迭代一次。
     *
     * 答题卡四角是整张卡上唯一的四角定位块，不像装订线小定位条那样周期性重复，
     * 因此不会出现「点对到隔壁定位条」而把整体尺度带偏的问题。
     *
     * @param ang 假设的照片旋转角（模板上方向量应旋转到该角度）
     * @return 目标空间 -> 照片空间的逆变换；四角匹配不足或方向不符时返回 null
     */
    private static OmrGeometricCorrection.Transform refineByCorners(BufferedImage image, int[] pixels, int[] integral,
            List<OmrGeometricCorrection.Pt> corners, int ang, int tw, int th, int iw, int ih, int targetW,
            int targetH)
    {
        if (corners.size() != 4)
        {
            return null;
        }
        double sx = (double) iw / tw;
        double sy = (double) ih / th;
        List<OmrGeometricCorrection.Pt> predicted = new ArrayList<>();
        for (OmrGeometricCorrection.Pt p : corners)
        {
            OmrGeometricCorrection.Pt rp = rotatePoint(p, targetW, targetH, ang);
            predicted.add(new OmrGeometricCorrection.Pt(rp.x * sx, rp.y * sy));
        }
        OmrGeometricCorrection.Transform inv = null;
        double radius = 0.12;
        for (int iter = 0; iter < 2; iter++)
        {
            if (inv != null)
            {
                predicted = new ArrayList<>();
                for (OmrGeometricCorrection.Pt p : corners)
                {
                    double[] q = inv.apply(p.x, p.y);
                    predicted.add(new OmrGeometricCorrection.Pt(q[0], q[1]));
                }
                radius = 0.03;
            }
            List<OmrGeometricCorrection.Pt> exact = OmrGeometricCorrection.refinePointsExact(image, predicted, radius,
                    pixels, integral);
            List<OmrGeometricCorrection.Pt> src = new ArrayList<>();
            List<OmrGeometricCorrection.Pt> dst = new ArrayList<>();
            for (int i = 0; i < exact.size(); i++)
            {
                if (exact.get(i) != null)
                {
                    src.add(exact.get(i));
                    dst.add(corners.get(i));
                }
            }
            if (src.size() < 3)
            {
                break;
            }
            OmrGeometricCorrection.Transform next = fitSimilarity(src, dst);
            if (next == null)
            {
                break;
            }
            inv = next;
        }
        if (inv == null)
        {
            return null;
        }
        log.info("[OMR矫正] 四角{}°：{}", ang, describe(inv));
        if (!directionOk(inv, targetW, targetH, ang))
        {
            log.info("[OMR矫正] 四角{}° 方向校验不通过，丢弃该候选", ang);
            return null;
        }
        if (!consistent(inv, iw, ih, targetW, targetH))
        {
            return null;
        }
        return inv;
    }

    /**
     * 四角黑条模板匹配候选：从样图四角各裁一块黑条模板，在照片上按「角点 × 粗略缩放」预测位置
     * 做由粗到细的归一化互相关（NCC）搜索，得到 4 个实测中心后求单应变换。
     *
     * 与 {@link #refineByCorners} 的区别：后者靠暗像素积分图找「最暗的小方块」，
     * 检测用的像素副本又把照片外圈 5% 抹白了，而四角黑条离页边只有 3%~4%，会被整块抹掉；
     * 模板匹配直接读局部原始像素，既不受抹白影响，也不会像周期性小定位条那样错配一个周期。
     *
     * @param corners 模板四角（左上、右上、右下、左下）
     */
    private static void addCornerMatchCandidates(BufferedImage image, BufferedImage sample,
            List<OmrGeometricCorrection.Pt> corners, int iw, int ih, int targetW, int targetH,
            List<OmrGeometricCorrection.Transform> out, List<String> labels, List<Double> bonuses)
    {
        if (corners.size() != 4)
        {
            return;
        }
        int sw = sample.getWidth();
        int sh = sample.getHeight();
        int[] sp = sample.getRGB(0, 0, sw, sh, null, 0, sw);
        // 粗搜图整图只缩一次（1/4），四个角度的候选共用
        int cw = Math.max(16, iw / 4);
        int ch = Math.max(16, ih / 4);
        BufferedImage coarse = new BufferedImage(cw, ch, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = coarse.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, 0, 0, cw, ch, Color.WHITE, null);
        g.dispose();
        float[] cg = toGray(coarse.getRGB(0, 0, cw, ch, null, 0, cw));

        for (int ang : angleOrder(iw, ih, targetW, targetH))
        {
            double[] confidence = new double[1];
            OmrGeometricCorrection.Transform inv = matchCornerBars(image, sp, sw, sh, cg, cw, ch, corners, ang, iw,
                    ih, targetW, targetH, confidence);
            if (inv != null)
            {
                out.add(inv);
                labels.add("四角匹配 " + ang + "°");
                // 四角黑条都匹配得很扎实（NCC 很高）时给命中率一点加成：
                // trackScore 用的是抹白后的像素副本，四角黑条会被整块抹掉，命中率天然吃亏。
                // 加成只给高置信结果，低置信（例如 A3 语文卡的小定位条，NCC 只有 0.5 左右）不加，避免抢掉原有正确候选。
                bonuses.add(confidence[0] >= 0.8 ? 0.5 : 0D);
            }
        }
    }

    /**
     * 用一个假设角度做四角黑条模板匹配并求解逆变换。
     *
     * 粗搜在 1/4 图上进行（窗口 ±12% 页宽），定位到大致位置后回全分辨率局部精搜一次，
     * 最后把 4 个实测中心与模板四角按顺序交给 {@link #solve}。
     *
     * @return 目标空间 -> 照片空间的逆变换；任一角匹配失败或方向不符时返回 null
     */
    private static OmrGeometricCorrection.Transform matchCornerBars(BufferedImage image, int[] sp, int sw, int sh,
            float[] cg, int cw, int ch, List<OmrGeometricCorrection.Pt> corners, int ang, int iw, int ih,
            int targetW, int targetH, double[] confidence)
    {
        // 黑条本体约 1.4% 页宽 × 0.8% 页宽，四周再留一点白纸：
        // 让 NCC 同时约束「黑条」和「黑条周围是白的」，避免匹配到成块的文字/条码。
        // 照片旋转 90°/270° 时黑条变竖条，长宽要跟着交换。
        int coreW = (ang % 180 == 0) ? Math.max(6, (int) Math.round(0.014 * targetW))
                : Math.max(4, (int) Math.round(0.008 * targetW));
        int coreH = (ang % 180 == 0) ? Math.max(4, (int) Math.round(0.008 * targetW))
                : Math.max(6, (int) Math.round(0.014 * targetW));
        int margin = Math.max(2, (int) Math.round(0.006 * targetW));
        int halfW = coreW / 2 + margin;
        int halfH = coreH / 2 + margin;

        double ckx = (double) cw / targetW;
        double cky = (double) ch / targetH;
        double fkx = (double) iw / targetW;
        double fky = (double) ih / targetH;
        int coarseRadius = Math.max(8, (int) Math.round(0.12 * Math.min(cw, ch)));
        int fineRadius = Math.max(8, (int) Math.round(0.006 * Math.min(iw, ih)));

        List<OmrGeometricCorrection.Pt> measured = new ArrayList<>();
        double minNcc = Double.MAX_VALUE;
        for (OmrGeometricCorrection.Pt p : corners)
        {
            OmrGeometricCorrection.Pt rp = rotatePoint(p, targetW, targetH, ang);
            int pw = Math.max(7, (int) Math.round(2.0 * halfW * ckx));
            int ph = Math.max(5, (int) Math.round(2.0 * halfH * cky));
            float[] template = cornerPatch(sp, sw, sh, p, ang, targetW, targetH, halfW, halfH, pw, ph);
            double[] coarseHit = nccSearch(cg, cw, ch, template, pw, ph, (int) Math.round(rp.x * ckx),
                    (int) Math.round(rp.y * cky), coarseRadius, 2);
            if (coarseHit == null || coarseHit[2] < 0.4)
            {
                return null;
            }
            // 全分辨率精搜：模板按页面缩放比放大，只读取预测位置附近的一小块原始像素
            int fw = Math.max(9, (int) Math.round(2.0 * halfW * fkx));
            int fh = Math.max(9, (int) Math.round(2.0 * halfH * fky));
            float[] fineTemplate = cornerPatch(sp, sw, sh, p, ang, targetW, targetH, halfW, halfH, fw, fh);
            int fx = (int) Math.round(coarseHit[0] * 4);
            int fy = (int) Math.round(coarseHit[1] * 4);
            int rx0 = Math.max(0, fx - fw / 2 - fineRadius);
            int ry0 = Math.max(0, fy - fh / 2 - fineRadius);
            int rx1 = Math.min(iw, fx + fw - fw / 2 + fineRadius);
            int ry1 = Math.min(ih, fy + fh - fh / 2 + fineRadius);
            int rw = rx1 - rx0;
            int rh = ry1 - ry0;
            double mx = coarseHit[0] * 4;
            double my = coarseHit[1] * 4;
            double fineScore = -1;
            if (rw > fw && rh > fh)
            {
                float[] region = toGray(image.getRGB(rx0, ry0, rw, rh, null, 0, rw));
                double[] fineHit = nccSearch(region, rw, rh, fineTemplate, fw, fh, fx - rx0, fy - ry0, fineRadius,
                        2);
                if (fineHit != null)
                {
                    fineScore = fineHit[2];
                    if (fineHit[2] >= 0.4)
                    {
                        mx = rx0 + fineHit[0];
                        my = ry0 + fineHit[1];
                    }
                }
            }
            measured.add(new OmrGeometricCorrection.Pt(mx, my));
            minNcc = Math.min(minNcc, Math.max(coarseHit[2], fineScore));
            log.info("[OMR矫正] 四角匹配{}°：粗搜 NCC {}，精搜 NCC {}", ang,
                    String.format("%.3f", coarseHit[2]), String.format("%.3f", fineScore));
        }
        confidence[0] = minNcc;

        List<OmrGeometricCorrection.Pt> src = new ArrayList<>();
        List<OmrGeometricCorrection.Pt> dst = new ArrayList<>();
        for (int i = 0; i < 4; i++)
        {
            src.add(measured.get(i));
            dst.add(corners.get(i));
        }
        OmrGeometricCorrection.Transform inv = solve(src, dst);
        if (inv == null)
        {
            return null;
        }
        if (!directionOk(inv, targetW, targetH, ang))
        {
            log.info("[OMR矫正] 四角匹配{}° 方向校验不通过，丢弃该候选", ang);
            return null;
        }
        if (!consistent(inv, iw, ih, targetW, targetH))
        {
            return null;
        }
        log.info("[OMR矫正] 四角匹配{}°：{}", ang, describe(inv));
        return inv;
    }

    /**
     * 从样图角点裁一块黑条模板，并按输出尺寸重采样（角度只用于把模板转到假设的照片方向）。
     *
     * @param p     样图空间的角点（未旋转）
     * @param halfW 模板半宽（旋转后模板空间像素）
     * @param halfH 模板半高
     * @param pw    输出模板宽
     * @param ph    输出模板高
     */
    private static float[] cornerPatch(int[] sp, int sw, int sh, OmrGeometricCorrection.Pt p, int ang, int targetW,
            int targetH, int halfW, int halfH, int pw, int ph)
    {
        OmrGeometricCorrection.Pt rp = rotatePoint(p, targetW, targetH, ang);
        float[] out = new float[pw * ph];
        for (int j = 0; j < ph; j++)
        {
            double ry = rp.y - halfH + (j + 0.5) * (2.0 * halfH) / ph;
            for (int i = 0; i < pw; i++)
            {
                double rx = rp.x - halfW + (i + 0.5) * (2.0 * halfW) / pw;
                OmrGeometricCorrection.Pt q = unrotatePoint(rx, ry, targetW, targetH, ang);
                int x = Math.max(0, Math.min(sw - 1, (int) Math.round(q.x)));
                int y = Math.max(0, Math.min(sh - 1, (int) Math.round(q.y)));
                out[j * pw + i] = (float) gray(sp[y * sw + x]);
            }
        }
        return out;
    }

    /**
     * 归一化互相关（NCC）滑窗搜索。
     *
     * @param gray   灰度图（行优先）
     * @param tpl    模板
     * @param cx/cy  搜索中心
     * @param radius 搜索半径
     * @param stride 搜索步长（粗搜用 2 提速）
     * @return {中心x, 中心y, NCC}；模板无纹理或窗口越界时返回 null
     */
    private static double[] nccSearch(float[] gray, int gw, int gh, float[] tpl, int pw, int ph, int cx, int cy,
            int radius, int stride)
    {
        int n = pw * ph;
        double meanT = 0;
        for (int i = 0; i < n; i++)
        {
            meanT += tpl[i];
        }
        meanT /= n;
        double varT = 0;
        for (int i = 0; i < n; i++)
        {
            double d = tpl[i] - meanT;
            varT += d * d;
        }
        if (varT <= 1e-6)
        {
            return null;
        }
        int x0 = Math.max(pw / 2, cx - radius);
        int y0 = Math.max(ph / 2, cy - radius);
        int x1 = Math.min(gw - (pw - pw / 2), cx + radius);
        int y1 = Math.min(gh - (ph - ph / 2), cy + radius);
        if (x0 > x1 || y0 > y1)
        {
            return null;
        }
        double best = -2D;
        int bestX = cx;
        int bestY = cy;
        for (int y = y0; y <= y1; y += stride)
        {
            for (int x = x0; x <= x1; x += stride)
            {
                int px0 = x - pw / 2;
                int py0 = y - ph / 2;
                double sum = 0;
                double sum2 = 0;
                double dot = 0;
                int idx = 0;
                for (int j = 0; j < ph; j++)
                {
                    int row = (py0 + j) * gw + px0;
                    for (int i = 0; i < pw; i++)
                    {
                        double v = gray[row + i];
                        sum += v;
                        sum2 += v * v;
                        dot += tpl[idx++] * v;
                    }
                }
                double meanI = sum / n;
                double varI = sum2 - n * meanI * meanI;
                if (varI <= 1e-3)
                {
                    continue;
                }
                double score = (dot - n * meanT * meanI) / Math.sqrt(varT * varI);
                if (score > best)
                {
                    best = score;
                    bestX = x;
                    bestY = y;
                }
            }
        }
        return new double[] { bestX, bestY, best };
    }

    /** 补齐加成列表，保证与候选列表一一对应（未显式加权的候选补 0） */
    private static void padBonuses(List<Double> bonuses, int size)
    {
        while (bonuses.size() < size)
        {
            bonuses.add(0D);
        }
    }

    /** 把 ARGB 像素数组转成灰度数组（NCC 需要反复取值，先转好避免重复计算） */
    private static float[] toGray(int[] pixels)
    {
        float[] out = new float[pixels.length];
        for (int i = 0; i < pixels.length; i++)
        {
            out[i] = (float) gray(pixels[i]);
        }
        return out;
    }

    /** 旋转空间坐标反算回样图坐标，与 {@link #rotatePoint} 互为逆变换 */
    private static OmrGeometricCorrection.Pt unrotatePoint(double x, double y, int w, int h, int ang)
    {
        switch (ang)
        {
            case 90:
                return new OmrGeometricCorrection.Pt(y, h - x);
            case 180:
                return new OmrGeometricCorrection.Pt(w - x, h - y);
            case 270:
                return new OmrGeometricCorrection.Pt(w - y, x);
            default:
                return new OmrGeometricCorrection.Pt(x, y);
        }
    }

    /**
     * 最小二乘相似变换：求「模板坐标 -> 照片坐标」的旋转 + 等比缩放 + 平移。
     * 只允许等比缩放，避免三点拟合把答题卡拉成长宽比错误的形状。
     */
    private static OmrGeometricCorrection.Transform fitSimilarity(List<OmrGeometricCorrection.Pt> src,
            List<OmrGeometricCorrection.Pt> dst)
    {
        int n = Math.min(src.size(), dst.size());
        if (n < 3)
        {
            return null;
        }
        double mx = 0, my = 0, ux = 0, uy = 0;
        for (int i = 0; i < n; i++)
        {
            mx += src.get(i).x;
            my += src.get(i).y;
            ux += dst.get(i).x;
            uy += dst.get(i).y;
        }
        mx /= n;
        my /= n;
        ux /= n;
        uy /= n;
        double ar = 0, ai = 0, den = 0;
        for (int i = 0; i < n; i++)
        {
            double zx = src.get(i).x - mx;
            double zy = src.get(i).y - my;
            double wx = dst.get(i).x - ux;
            double wy = dst.get(i).y - uy;
            // 复数最小二乘：z = a * w，a = Σ(z·conj(w)) / Σ|w|²
            ar += zx * wx + zy * wy;
            ai += zy * wx - zx * wy;
            den += wx * wx + wy * wy;
        }
        if (den < 1e-9)
        {
            return null;
        }
        ar /= den;
        ai /= den;
        if (Math.hypot(ar, ai) < 1e-6)
        {
            return null;
        }
        OmrGeometricCorrection.Affine aff = new OmrGeometricCorrection.Affine();
        aff.a = ar;
        aff.b = -ai;
        aff.d = ai;
        aff.e = ar;
        aff.c = mx - (ar * ux - ai * uy);
        aff.f = my - (ai * ux + ar * uy);
        return aff;
    }

    /**
     * 构造「整页倒置 180°」的同一候选：把目标空间坐标先翻转再交给原变换。
     * 四角定位块/点阵是镜像对称的，倒置解同样能把点对上，仅靠定位点分辨不出来。
     */
    private static OmrGeometricCorrection.Transform flip180(final OmrGeometricCorrection.Transform inv, final int tw,
            final int th)
    {
        return new OmrGeometricCorrection.Transform()
        {
            @Override
            public double[] apply(double x, double y)
            {
                return inv.apply(tw - x, th - y);
            }

            @Override
            public void applyInto(double x, double y, double[] out)
            {
                inv.applyInto(tw - x, th - y, out);
            }
        };
    }

    /**
     * 退化校验：模板整页映射到照片后，包围盒至少占照片 1/4 宽高。
     * 定位块误配对会把整页缩成照片里的一个小点，切出来的题块全是斜条纹，
     * 这类解必须在打分前剔除，不能靠版面相关碰运气选出来。
     */
    private static boolean plausible(OmrGeometricCorrection.Transform inv, int iw, int ih, int tw, int th)
    {
        double[][] corners = { { 0, 0 }, { tw, 0 }, { 0, th }, { tw, th } };
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (double[] c : corners)
        {
            double[] p = inv.apply(c[0], c[1]);
            minX = Math.min(minX, p[0]);
            minY = Math.min(minY, p[1]);
            maxX = Math.max(maxX, p[0]);
            maxY = Math.max(maxY, p[1]);
        }
        return maxX - minX >= iw * 0.25 && maxY - minY >= ih * 0.25;
    }

    /**
     * 长宽比校验：局部 Jacobian 在 x/y 方向的长度应基本一致（纯旋转 + 等比缩放）。
     * 照片套错方向时会被强行拉伸成另一个长宽比，这种候选直接排除。
     */
    private static boolean keepAspect(OmrGeometricCorrection.Transform inv, int targetW, int targetH)
    {
        double cx = targetW / 2.0;
        double cy = targetH / 2.0;
        double step = Math.min(targetW, targetH) * 0.05;
        double[] o = inv.apply(cx, cy);
        double[] px = inv.apply(cx + step, cy);
        double[] py = inv.apply(cx, cy + step);
        double lx = Math.hypot(px[0] - o[0], px[1] - o[1]);
        double ly = Math.hypot(py[0] - o[0], py[1] - o[1]);
        if (lx <= 0 || ly <= 0)
        {
            return false;
        }
        double ratio = lx / ly;
        return ratio > 0.8 && ratio < 1.25;
    }

    /** 墨迹阈值：低于该灰度视为有印刷/手写内容 */
    private static final int INK_GRAY = 185;

    /**
     * 样图墨迹打分：[0] 覆盖率、[1] 网格相关系数。
     *
     * 按候选变换把模板样图的墨迹投到照片上：覆盖率只看「样图有墨迹的位置照片是否也有」，
     * 相关系数同时惩罚「照片多出的墨迹」，对方向错误更敏感。
     * 网格每格多点采样，避免细线被单点采样漏掉。
     */
    private static double[] inkScore(OmrGeometricCorrection.Transform inv, int[] sp, int sw, int sh, int[] tp, int tw,
            int th)
    {
        final int gw = 96;
        final int sub = 4;
        int gh = Math.max(48, (int) Math.round(gw * th / (double) tw));
        boolean[][] photoInk = new boolean[gh][gw];
        boolean[][] sampleInk = new boolean[gh][gw];
        for (int gy = 0; gy < gh; gy++)
        {
            for (int gx = 0; gx < gw; gx++)
            {
                for (int sy = 0; sy < sub; sy++)
                {
                    int tY = Math.min(th - 1, (int) ((gy + (sy + 0.5) / sub) * th / gh));
                    for (int sx = 0; sx < sub; sx++)
                    {
                        int tX = Math.min(tw - 1, (int) ((gx + (sx + 0.5) / sub) * tw / gw));
                        if (gray(tp[tY * tw + tX]) < INK_GRAY)
                        {
                            sampleInk[gy][gx] = true;
                        }
                        double[] p = inv.apply(tX, tY);
                        int px = (int) Math.round(p[0]);
                        int py = (int) Math.round(p[1]);
                        if (px >= 0 && py >= 0 && px < sw && py < sh && gray(sp[py * sw + px]) < INK_GRAY)
                        {
                            photoInk[gy][gx] = true;
                        }
                    }
                }
            }
        }
        // 匹配容忍 1 格偏差（照片按网格采样会丢细线）
        int both = 0;
        int onlySample = 0;
        int onlyPhoto = 0;
        int neither = 0;
        for (int gy = 0; gy < gh; gy++)
        {
            for (int gx = 0; gx < gw; gx++)
            {
                boolean p = nearInk(photoInk, gx, gy);
                if (sampleInk[gy][gx])
                {
                    if (p)
                    {
                        both++;
                    }
                    else
                    {
                        onlySample++;
                    }
                }
                else if (p)
                {
                    onlyPhoto++;
                }
                else
                {
                    neither++;
                }
            }
        }
        int total = both + onlySample;
        double coverage = total == 0 ? 0D : (double) both / total;
        // Phi 相关系数（2x2 表的皮尔逊相关）：同时惩罚「照片多出的墨迹」
        double denom = Math.sqrt((double) (both + onlySample) * (both + onlyPhoto) * (onlySample + neither)
                * (onlyPhoto + neither));
        double phi = denom > 0 ? ((double) both * neither - (double) onlySample * onlyPhoto) / denom : 0D;
        return new double[] { coverage, phi, profileNcc(inv, sp, sw, sh, tp, tw, th) };
    }

    /**
     * 版面剖面互相关：把整页缩成粗网格后，分别算「行剖面」「列剖面」与样图的相关系数，取两者之和。
     *
     * 整页二维逐格比对对手写/文字的位置极敏感：定位点有 1% 左右的残差，
     * 密集文字就会整片错开，相关系数被压到 0 附近，无法分辨方向。
     * 沿行/列求平均能把这个小错位的细节噪声抵掉，只留下版面大结构
     * （标题带、准考证号区、选择题区、主观题框的位置），
     * 方向正确时为正、倒置时行列剖面同时翻转、相关系数明显为负。
     */
    private static double profileNcc(OmrGeometricCorrection.Transform inv, int[] sp, int sw, int sh, int[] tp, int tw,
            int th)
    {
        final int gw = 32;
        final int sub = 4;
        int gh = Math.max(8, (int) Math.round(gw * th / (double) tw));
        double[] a = new double[gw * gh];
        double[] b = new double[gw * gh];
        for (int gy = 0; gy < gh; gy++)
        {
            for (int gx = 0; gx < gw; gx++)
            {
                double sumA = 0;
                double sumB = 0;
                for (int i = 0; i < sub; i++)
                {
                    int tY = Math.min(th - 1, (int) ((gy + (i + 0.5) / sub) * th / gh));
                    for (int j = 0; j < sub; j++)
                    {
                        int tX = Math.min(tw - 1, (int) ((gx + (j + 0.5) / sub) * tw / gw));
                        sumB += gray(tp[tY * tw + tX]);
                        double[] p = inv.apply(tX, tY);
                        int px = (int) Math.round(p[0]);
                        int py = (int) Math.round(p[1]);
                        sumA += (px >= 0 && py >= 0 && px < sw && py < sh) ? gray(sp[py * sw + px]) : 255D;
                    }
                }
                int idx = gy * gw + gx;
                a[idx] = sumA / (sub * sub);
                b[idx] = sumB / (sub * sub);
            }
        }
        // 行剖面 / 列剖面：沿另一方向求平均，抵掉 1% 左右的细节错位
        double[] rowA = new double[gh];
        double[] rowB = new double[gh];
        double[] colA = new double[gw];
        double[] colB = new double[gw];
        for (int gy = 0; gy < gh; gy++)
        {
            for (int gx = 0; gx < gw; gx++)
            {
                int idx = gy * gw + gx;
                rowA[gy] += a[idx] / gw;
                rowB[gy] += b[idx] / gw;
                colA[gx] += a[idx] / gh;
                colB[gx] += b[idx] / gh;
            }
        }
        return ncc(rowA, rowB) + ncc(colA, colB);
    }

    /** 均值中心化后的皮尔逊相关系数 */
    private static double ncc(double[] a, double[] b)
    {
        double meanA = 0;
        double meanB = 0;
        for (int i = 0; i < a.length; i++)
        {
            meanA += a[i];
            meanB += b[i];
        }
        meanA /= a.length;
        meanB /= a.length;
        double cov = 0;
        double va = 0;
        double vb = 0;
        for (int i = 0; i < a.length; i++)
        {
            double da = a[i] - meanA;
            double db = b[i] - meanB;
            cov += da * db;
            va += da * da;
            vb += db * db;
        }
        if (va <= 1e-6 || vb <= 1e-6)
        {
            return 0D;
        }
        return cov / Math.sqrt(va * vb);
    }

    private static boolean nearInk(boolean[][] ink, int gx, int gy)
    {
        int h = ink.length;
        int w = ink[0].length;
        for (int dy = -1; dy <= 1; dy++)
        {
            for (int dx = -1; dx <= 1; dx++)
            {
                int x = gx + dx;
                int y = gy + dy;
                if (x >= 0 && y >= 0 && x < w && y < h && ink[y][x])
                {
                    return true;
                }
            }
        }
        return false;
    }

    private static double gray(int rgb)
    {
        return ((rgb >> 16) & 0xff) * 0.299 + ((rgb >> 8) & 0xff) * 0.587 + (rgb & 0xff) * 0.114;
    }

    /**
     * 估算「摆正后的扫描页」相对模板样图的整体平移偏差。
     *
     * 定位点候选选错时，整页内容往往不是被拉伸而是整体平移（实测英语卡上移约 12% 页高），
     * 用行/列墨迹剖面互相关求出平移量，裁剪前把坐标补偿回去，比继续调整候选评分更能兜住错位。
     *
     * @return {dx, dy}：扫描页内容相对样图向右/向下的偏移像素；裁剪坐标需加上该偏移
     */
    public static int[] alignShift(BufferedImage page, BufferedImage sample)
    {
        if (page == null || sample == null)
        {
            return new int[] { 0, 0 };
        }
        BufferedImage p = page;
        if (p.getWidth() != sample.getWidth() || p.getHeight() != sample.getHeight())
        {
            p = resizeTo(p, sample.getWidth(), sample.getHeight());
            if (p == null)
            {
                return new int[] { 0, 0 };
            }
        }
        int w = sample.getWidth();
        int h = sample.getHeight();
        double[] pageRows = inkProfile(p, true);
        double[] sampleRows = inkProfile(sample, true);
        double[] pageCols = inkProfile(p, false);
        double[] sampleCols = inkProfile(sample, false);
        int[] ry = bestLag(sampleRows, pageRows, Math.max(1, (int) (h * 0.18)));
        int[] rx = bestLag(sampleCols, pageCols, Math.max(1, (int) (w * 0.18)));
        // 剖面相关过弱说明没有可靠的平移关系（例如空页、方向也不对），此时不做补偿
        int dx = rx[1] >= 250 ? rx[0] : 0;
        int dy = ry[1] >= 250 ? ry[0] : 0;
        return new int[] { dx, dy };
    }

    /**
     * 把「摆正后的扫描页」精确对齐到样图：同时求整体缩放与平移。
     *
     * 只按纸面轮廓摆正时，纸边与设计稿画布并不重合——实测语文 A3 卡横向差 3.7%，
     * 表现在图上就是左栏内容偏左 30px、右栏偏右 17px：左栏切图把题号裁掉、右栏切图带进边框线，
     * 而标定页面（直接画在样图上）看起来完全正常，于是「标定与切割图对不上」。
     * 这里用行/列墨迹剖面做「缩放 × 平移」二维搜索，把这点系统性偏差量出来。
     *
     * @return 样图坐标 -> 扫描页坐标 的变换（含缩放）；无法可靠估计时返回 null
     */
    public static OmrGeometricCorrection.Transform alignToSample(BufferedImage page, BufferedImage sample)
    {
        if (page == null || sample == null)
        {
            return null;
        }
        BufferedImage p = page;
        if (p.getWidth() != sample.getWidth() || p.getHeight() != sample.getHeight())
        {
            p = resizeTo(p, sample.getWidth(), sample.getHeight());
            if (p == null)
            {
                return null;
            }
        }
        if (p.getWidth() < 64 || p.getHeight() < 64)
        {
            return null;
        }
        double[] fx = fitAxis(inkProfile(sample, false), inkProfile(p, false));
        double[] fy = fitAxis(inkProfile(sample, true), inkProfile(p, true));
        if (fx == null || fy == null)
        {
            return null;
        }
        // 缩放差异超过 6% 说明这不是同一版面的卡（样图被换过、或整页被裁掉一块），
        // 强行补偿只会把题块拉到别的位置，宁可不补
        if (Math.abs(fx[0] - 1) > 0.06 || Math.abs(fy[0] - 1) > 0.06)
        {
            log.info("摆正后与样图缩放差异过大（x {}、y {}），判定为不同版面，不做对齐补偿",
                    String.format("%.3f", fx[0]), String.format("%.3f", fy[0]));
            return null;
        }
        OmrGeometricCorrection.Affine aff = new OmrGeometricCorrection.Affine();
        aff.a = fx[0];
        aff.c = fx[1];
        aff.e = fy[0];
        aff.f = fy[1];
        log.info("摆正后与样图对齐：横向 ×{} 平移 {}px，纵向 ×{} 平移 {}px", String.format("%.4f", fx[0]),
                String.format("%.1f", fx[1]), String.format("%.4f", fy[0]), String.format("%.1f", fy[1]));
        return aff;
    }

    /**
     * 单轴「缩放 + 平移」拟合：在 ref[i] 与 cur[s*i + o] 之间找相关系数最大的 (s, o)。
     *
     * 剖面只反映「这一行/列有没有墨」，对亮度、笔画粗细不敏感，
     * 因此浅色扫描件与印刷样图之间也能比出可信的相对位置。
     *
     * @return {s, o}；相关太弱（< 0.5）返回 null
     */
    private static double[] fitAxis(double[] ref, double[] cur)
    {
        int n = Math.min(ref.length, cur.length);
        if (n < 64)
        {
            return null;
        }
        // 原始剖面是一根根「答题线」的尖峰（每根只有 1~2px 高、间隔三四十像素），
        // 平移差 1px 相关系数就从 0.6 掉到 0，网格搜索根本踩不中峰顶。
        // 先做移动平均把峰抹成包络，搜到大致位置后再收窄，才能稳定收敛。
        int blur = Math.max(2, n / 250);
        double[] refB = smooth(ref, blur);
        double[] curB = smooth(cur, blur);
        int step = Math.max(1, n / 700);
        int lag = Math.max(4, (int) Math.round(n * 0.04));
        int oStep = Math.max(1, n / 500);
        double bestScore = -2;
        double bestS = 1;
        double bestO = 0;
        // 粗搜：缩放 0.94~1.06（步长 0.5%），平移 ±4% 页宽/高
        for (double s = 0.94; s <= 1.06001; s += 0.005)
        {
            for (int o = -lag; o <= lag; o += oStep)
            {
                double sc = corr(refB, curB, n, step, s, o);
                if (sc > bestScore)
                {
                    bestScore = sc;
                    bestS = s;
                    bestO = o;
                }
            }
        }
        if (bestScore < 0.5)
        {
            return null;
        }
        // 细搜：在粗搜结果附近按 1px、0.1% 收敛
        double fineS = bestS;
        double fineO = bestO;
        for (double s = bestS - 0.006; s <= bestS + 0.0061; s += 0.001)
        {
            for (int o = (int) Math.round(bestO) - oStep; o <= (int) Math.round(bestO) + oStep; o++)
            {
                double sc = corr(refB, curB, n, step, s, o);
                if (sc > bestScore)
                {
                    bestScore = sc;
                    fineS = s;
                    fineO = o;
                }
            }
        }
        log.info("  剖面拟合：缩放 {} 平移 {} 相关 {}", String.format("%.4f", fineS),
                String.format("%.1f", fineO), String.format("%.3f", bestScore));
        return new double[] { fineS, fineO };
    }

    /** 移动平均（半径 r），用于把尖峰剖面抹成便于搜索的包络 */
    private static double[] smooth(double[] a, int r)
    {
        int n = a.length;
        double[] pre = new double[n + 1];
        for (int i = 0; i < n; i++)
        {
            pre[i + 1] = pre[i] + a[i];
        }
        double[] out = new double[n];
        for (int i = 0; i < n; i++)
        {
            int lo = Math.max(0, i - r);
            int hi = Math.min(n, i + r + 1);
            out[i] = (pre[hi] - pre[lo]) / (hi - lo);
        }
        return out;
    }

    /** ref[i] 与 cur[s*i+o] 的皮尔逊相关系数（越界点跳过） */
    private static double corr(double[] ref, double[] cur, int n, int step, double s, double o)
    {
        double ma = 0;
        double mb = 0;
        int cnt = 0;
        for (int i = 0; i < n; i += step)
        {
            int j = (int) Math.round(s * i + o);
            if (j < 0 || j >= n)
            {
                continue;
            }
            ma += ref[i];
            mb += cur[j];
            cnt++;
        }
        if (cnt < 24)
        {
            return -2;
        }
        ma /= cnt;
        mb /= cnt;
        double num = 0;
        double da = 0;
        double db = 0;
        for (int i = 0; i < n; i += step)
        {
            int j = (int) Math.round(s * i + o);
            if (j < 0 || j >= n)
            {
                continue;
            }
            double x = ref[i] - ma;
            double y = cur[j] - mb;
            num += x * y;
            da += x * x;
            db += y * y;
        }
        if (da <= 1e-9 || db <= 1e-9)
        {
            return -2;
        }
        return num / Math.sqrt(da * db);
    }

    /** 统计每行/每列的墨迹占比，作为版面剖面 */
    private static double[] inkProfile(BufferedImage img, boolean rows)
    {
        int w = img.getWidth();
        int h = img.getHeight();
        double[] p = new double[rows ? h : w];
        if (rows)
        {
            for (int y = 0; y < h; y++)
            {
                int c = 0;
                for (int x = 0; x < w; x++)
                {
                    if (gray(img.getRGB(x, y)) < 140)
                    {
                        c++;
                    }
                }
                p[y] = c / (double) w;
            }
        }
        else
        {
            for (int x = 0; x < w; x++)
            {
                int c = 0;
                for (int y = 0; y < h; y++)
                {
                    if (gray(img.getRGB(x, y)) < 140)
                    {
                        c++;
                    }
                }
                p[x] = c / (double) h;
            }
        }
        return p;
    }

    /**
     * 在 ±maxLag 内找让 page[i + lag] 最接近 sample[i] 的平移量。
     *
     * @return {lag, 相关系数 × 1000}
     */
    private static int[] bestLag(double[] sample, double[] page, int maxLag)
    {
        int n = sample.length;
        int bestLag = 0;
        double bestScore = -1;
        for (int lag = -maxLag; lag <= maxLag; lag++)
        {
            int from = Math.max(0, -lag);
            int to = Math.min(n, page.length - lag);
            int cnt = to - from;
            if (cnt < n / 3)
            {
                continue;
            }
            double sa = 0, sb = 0;
            for (int i = from; i < to; i++)
            {
                sa += sample[i];
                sb += page[i + lag];
            }
            double ma = sa / cnt;
            double mb = sb / cnt;
            double num = 0, da = 0, db = 0;
            for (int i = from; i < to; i++)
            {
                double a = sample[i] - ma;
                double b = page[i + lag] - mb;
                num += a * b;
                da += a * a;
                db += b * b;
            }
            double score = (da <= 1e-9 || db <= 1e-9) ? 0 : num / Math.sqrt(da * db);
            if (score > bestScore)
            {
                bestScore = score;
                bestLag = lag;
            }
        }
        return new int[] { bestLag, (int) Math.round(bestScore * 1000) };
    }

    /** 等比缩放到指定尺寸（双线性），失败返回 null */
    private static BufferedImage resizeTo(BufferedImage src, int w, int h)
    {
        if (src == null || w <= 0 || h <= 0)
        {
            return null;
        }
        try
        {
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(src, 0, 0, w, h, Color.WHITE, null);
            g.dispose();
            return out;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * 从定位点中取出四角（按「左上、右上、右下、左下」排序）。
     *
     * 模板定位点常包含装订线上的几十个小定位条，直接取整组点既不够用也没法做角点匹配；
     * 答题卡四角是整组点里唯一位于最外侧的四个，用 x+y / x-y 的极值即可挑出来。
     */
    private static List<OmrGeometricCorrection.Pt> orderQuad(List<OmrGeometricCorrection.Pt> pts)
    {
        if (pts.size() < 4)
        {
            return pts;
        }
        OmrGeometricCorrection.Pt tl = null;
        OmrGeometricCorrection.Pt tr = null;
        OmrGeometricCorrection.Pt br = null;
        OmrGeometricCorrection.Pt bl = null;
        double minSum = Double.MAX_VALUE;
        double maxSum = -Double.MAX_VALUE;
        double minDiff = Double.MAX_VALUE;
        double maxDiff = -Double.MAX_VALUE;
        for (OmrGeometricCorrection.Pt p : pts)
        {
            double s = p.x + p.y;
            double d = p.x - p.y;
            if (s < minSum)
            {
                minSum = s;
                tl = p;
            }
            if (s > maxSum)
            {
                maxSum = s;
                br = p;
            }
            if (d > maxDiff)
            {
                maxDiff = d;
                tr = p;
            }
            if (d < minDiff)
            {
                minDiff = d;
                bl = p;
            }
        }
        List<OmrGeometricCorrection.Pt> out = new ArrayList<>();
        out.add(tl);
        out.add(tr);
        out.add(br);
        out.add(bl);
        // 极端点重合说明定位点排布退化（同一角落堆了多个点），此时四角配对不可用
        for (int i = 0; i < out.size(); i++)
        {
            for (int j = i + 1; j < out.size(); j++)
            {
                if (out.get(i) == out.get(j))
                {
                    return pts;
                }
            }
        }
        return out;
    }

    /** 按绕质心的极角排序，得到四边形环序（起点任意，后续用旋转枚举覆盖） */
    private static List<OmrGeometricCorrection.Pt> orderByAngle(List<OmrGeometricCorrection.Pt> pts)
    {
        double cx = 0;
        double cy = 0;
        for (OmrGeometricCorrection.Pt p : pts)
        {
            cx += p.x;
            cy += p.y;
        }
        final double fx = cx / pts.size();
        final double fy = cy / pts.size();
        List<OmrGeometricCorrection.Pt> out = new ArrayList<>(pts);
        out.sort((a, b) -> Double.compare(Math.atan2(a.y - fy, a.x - fx), Math.atan2(b.y - fy, b.x - fx)));
        return out;
    }

    /** 四个候选角度的尝试顺序：先试与照片宽高比最接近的方向（横拍/竖拍只有一个是对的） */
    private static int[] angleOrder(int iw, int ih, int tw, int th)
    {
        final double photoAspect = (double) iw / ih;
        Integer[] angles = { 0, 90, 180, 270 };
        Arrays.sort(angles, (a, b) -> Double.compare(angleDeviation(a, photoAspect, tw, th),
                angleDeviation(b, photoAspect, tw, th)));
        int[] out = new int[angles.length];
        for (int i = 0; i < angles.length; i++)
        {
            out[i] = angles[i];
        }
        return out;
    }

    private static double angleDeviation(int ang, double photoAspect, int tw, int th)
    {
        double rotatedAspect = (ang % 180 == 0) ? (double) tw / th : (double) th / tw;
        return Math.abs(Math.log(photoAspect / rotatedAspect));
    }

    /**
     * 在指定角度下求解逆变换：首轮按旋转变换投影作种子、大半径局部搜索，
     * 次轮用上一轮结果投影、小半径搜索，修正白边/裁边带来的整体偏移。
     */
    private static OmrGeometricCorrection.Transform refineByAngle(BufferedImage image, int[] pixels, int[] integral,
            List<OmrGeometricCorrection.Pt> templatePts, int ang, int tw, int th, int iw, int ih, int targetW,
            int targetH)
    {
        OmrGeometricCorrection.Transform inv = null;
        for (int iter = 0; iter < 2; iter++)
        {
            List<OmrGeometricCorrection.Pt> predicted = new ArrayList<>();
            if (inv == null)
            {
                double sx = (double) iw / tw;
                double sy = (double) ih / th;
                for (OmrGeometricCorrection.Pt p : templatePts)
                {
                    OmrGeometricCorrection.Pt rp = rotatePoint(p, targetW, targetH, ang);
                    predicted.add(new OmrGeometricCorrection.Pt(rp.x * sx, rp.y * sy));
                }
            }
            else
            {
                for (OmrGeometricCorrection.Pt p : templatePts)
                {
                    double[] q = inv.apply(p.x, p.y);
                    predicted.add(new OmrGeometricCorrection.Pt(q[0], q[1]));
                }
            }
            double radius = inv == null ? 0.12 : 0.05;
            List<OmrGeometricCorrection.Pt> exact = OmrGeometricCorrection.refinePointsExact(image, predicted, radius,
                    pixels, integral);
            List<OmrGeometricCorrection.Pt> src = new ArrayList<>();
            List<OmrGeometricCorrection.Pt> dst = new ArrayList<>();
            for (int i = 0; i < exact.size(); i++)
            {
                if (exact.get(i) != null)
                {
                    src.add(exact.get(i));
                    dst.add(templatePts.get(i));
                }
            }
            if (src.size() < 3)
            {
                break;
            }
            // 这里的定位点常常是「上边一排 + 左边一列」的 L 形，点集接近退化：
            // 用单应性（8 自由度）会把整页尺度拟合成 9 倍、100 倍这种荒谬解，
            // 方向校验又把唯一正确的 0° 候选丢掉，最后只剩一个旋转 90° 的错误解。
            // 兜底路径只要求旋转+等比缩放+平移，用相似变换更稳。
            OmrGeometricCorrection.Transform next = fitSimilarity(src, dst);
            if (next == null)
            {
                next = solve(src, dst);
            }
            if (next == null)
            {
                break;
            }
            log.info("[OMR矫正] 角度{} 第{}轮：匹配点{}，{}", ang, iter, src.size(), describe(next));
            // 定位块是周期性排列的，180° 翻转后仍然能把点对到点上（自洽但方向是错的），
            // 必须校验「模板上方」在照片里的朝向是否与假设角度一致，否则整页会上下颠倒、切图全错
            if (!directionOk(next, targetW, targetH, ang))
            {
                log.info("[OMR矫正] 角度{} 方向校验不通过，丢弃该候选", ang);
                break;
            }
            if (!consistent(next, iw, ih, targetW, targetH))
            {
                if (inv == null)
                {
                    return null;
                }
                break;
            }
            inv = next;
        }
        return inv;
    }

    /**
     * 把源图按逆变换重采样到模板空间：输出与模板样图同尺寸、方向一致的正向图像。
     * 变换后所有题块/选项/区域都能按百分比轴对齐裁剪与采样，
     * 不再受照片横竖方向、旋转、透视、裁边影响（直接取旋转后的包围盒会切出歪斜内容）。
     *
     * @param inverse 目标空间 -> 源空间的逆变换
     */
    public static BufferedImage warpToTarget(BufferedImage src, OmrGeometricCorrection.Transform inverse, int targetW,
            int targetH)
    {
        if (src == null || inverse == null || targetW <= 0 || targetH <= 0)
        {
            return src;
        }
        int sw = src.getWidth();
        int sh = src.getHeight();
        int[] pixels = src.getRGB(0, 0, sw, sh, null, 0, sw);
        int[] out = new int[targetW * targetH];
        // 复用同一个坐标数组，避免每个像素都新建数组导致 GC 抖动甚至内存溢出
        double[] p = new double[2];
        for (int y = 0; y < targetH; y++)
        {
            for (int x = 0; x < targetW; x++)
            {
                inverse.applyInto(x + 0.5, y + 0.5, p);
                double fx = p[0];
                double fy = p[1];
                if (fx < 0 || fy < 0 || fx >= sw - 1 || fy >= sh - 1)
                {
                    out[y * targetW + x] = 0xFFFFFF;
                }
                else
                {
                    out[y * targetW + x] = bilinear(pixels, sw, sh, fx, fy);
                }
            }
        }
        BufferedImage dst = new BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB);
        dst.setRGB(0, 0, targetW, targetH, out, 0, targetW);
        return dst;
    }

    private static int bilinear(int[] pixels, int w, int h, double fx, double fy)
    {
        int x0 = (int) fx;
        int y0 = (int) fy;
        int x1 = Math.min(x0 + 1, w - 1);
        int y1 = Math.min(y0 + 1, h - 1);
        double dx = fx - x0;
        double dy = fy - y0;
        int c00 = pixels[y0 * w + x0];
        int c10 = pixels[y0 * w + x1];
        int c01 = pixels[y1 * w + x0];
        int c11 = pixels[y1 * w + x1];
        int r = interpolation(c00, c10, c01, c11, dx, dy, 16);
        int g = interpolation(c00, c10, c01, c11, dx, dy, 8);
        int b = interpolation(c00, c10, c01, c11, dx, dy, 0);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int interpolation(int c00, int c10, int c01, int c11, double dx, double dy, int shift)
    {
        double top = ((c00 >> shift) & 0xff) + ((((c10 >> shift) & 0xff) - ((c00 >> shift) & 0xff)) * dx);
        double bottom = ((c01 >> shift) & 0xff) + ((((c11 >> shift) & 0xff) - ((c01 >> shift) & 0xff)) * dx);
        return (int) Math.round(top + ((bottom - top) * dy));
    }

    /** 模板点按角度旋转到「旋转后」的模板空间（顺时针） */
    private static OmrGeometricCorrection.Pt rotatePoint(OmrGeometricCorrection.Pt p, int w, int h, int ang)
    {
        switch (ang)
        {
            case 90:
                return new OmrGeometricCorrection.Pt(h - p.y, p.x);
            case 180:
                return new OmrGeometricCorrection.Pt(w - p.x, h - p.y);
            case 270:
                return new OmrGeometricCorrection.Pt(p.y, w - p.x);
            default:
                return new OmrGeometricCorrection.Pt(p.x, p.y);
        }
    }

    /**
     * 校验变换方向与假设角度是否一致：把模板中心正上方的一点投到照片里，
     * 其方向应等于「模板上方向量按 ang 顺时针旋转」后的方向。
     */
    private static boolean directionOk(OmrGeometricCorrection.Transform inv, int tw, int th, int ang)
    {
        double cx = tw / 2.0;
        double cy = th / 2.0;
        double step = Math.min(tw, th) * 0.2;
        double[] up = inv.apply(cx, cy - step);
        double[] mid = inv.apply(cx, cy);
        double dx = up[0] - mid[0];
        double dy = up[1] - mid[1];
        double len = Math.hypot(dx, dy);
        if (len < 1e-6)
        {
            return false;
        }
        double ex = Math.sin(Math.toRadians(ang));
        double ey = -Math.cos(Math.toRadians(ang));
        double dot = (dx * ex + dy * ey) / len;
        return dot > 0.85;
    }

    /** 变换描述（调试用）：类型、旋转角、尺度 */
    private static String describe(OmrGeometricCorrection.Transform t)
    {
        if (t instanceof OmrGeometricCorrection.Homography)
        {
            OmrGeometricCorrection.Homography h = (OmrGeometricCorrection.Homography) t;
            return String.format("单应性 旋转%.1f° 缩放%.3f 透视[%.4f,%.4f]", Math.toDegrees(h.rotationAngle()),
                    Math.sqrt(Math.abs(h.det2())), h.h20, h.h21);
        }
        if (t instanceof OmrGeometricCorrection.Affine)
        {
            OmrGeometricCorrection.Affine a = (OmrGeometricCorrection.Affine) t;
            return String.format("仿射 旋转%.1f° 缩放%.3f", Math.toDegrees(Math.atan2(a.d, a.a)),
                    Math.sqrt(Math.abs(a.a * a.e - a.b * a.d)));
        }
        return t.getClass().getSimpleName();
    }

    private static OmrGeometricCorrection.Transform solve(List<OmrGeometricCorrection.Pt> src,
            List<OmrGeometricCorrection.Pt> dst)
    {
        // 这里的点对是按模板点顺序配对好的，直接用全部点做最小二乘拟合：
        // 只用前 4/6 个点会把页面正中的误差放大到上百像素，主观题按百分比裁剪就会切偏
        if (src.size() >= 6 && src.size() == dst.size())
        {
            OmrGeometricCorrection.Homography h = OmrGeometricCorrection.fitHomographyRobust(src, dst);
            if (h != null && h.inverse() != null)
            {
                return h.inverse();
            }
        }
        if (src.size() >= 4 && src.size() == dst.size())
        {
            OmrGeometricCorrection.Homography h = OmrGeometricCorrection.fitHomography(src, dst);
            if (h != null && h.inverse() != null)
            {
                return h.inverse();
            }
        }
        if (src.size() >= 4 && dst.size() >= 4)
        {
            OmrGeometricCorrection.Homography h = OmrGeometricCorrection.bestHomography(src, dst);
            if (h != null && h.inverse() != null)
            {
                return h.inverse();
            }
        }
        if (src.size() >= 3 && dst.size() >= 3)
        {
            OmrGeometricCorrection.Affine affine = OmrGeometricCorrection.bestAffine(src, dst);
            if (affine != null && affine.inverse() != null)
            {
                return affine.inverse();
            }
        }
        return null;
    }

    /** 合理性校验：模板四角映射回照片后不能跑出画面（允许 10% 余量） */
    private static boolean consistent(OmrGeometricCorrection.Transform inv, int iw, int ih, int tw, int th)
    {
        // 放宽到 25% 且允许 1 个角略微出界：手机拍照常把纸张边缘/装订线切掉一点，
        // 以前要求四角全部在图内，会把本来正确的 90°/270° 候选直接判死，只剩方向错误的候选
        double[][] corners = { { 0, 0 }, { tw, 0 }, { 0, th }, { tw, th } };
        int inside = 0;
        for (double[] c : corners)
        {
            double[] p = inv.apply(c[0], c[1]);
            if (p[0] >= -0.25 * iw && p[0] <= 1.25 * iw && p[1] >= -0.25 * ih && p[1] <= 1.25 * ih)
            {
                inside++;
            }
        }
        double[] center = inv.apply(tw / 2.0, th / 2.0);
        return inside >= 3 && center[0] >= -0.1 * iw && center[0] <= 1.1 * iw && center[1] >= -0.1 * ih
                && center[1] <= 1.1 * ih;
    }

    private static List<OmrGeometricCorrection.Pt> parsePoints(String json, int targetW, int targetH)
    {
        return parsePoints(json, targetW, targetH, 0);
    }

    /**
     * 解析定位点，并按页筛选。
     *
     * 标注里每个点可带 page 字段；不带 page 的点视为各页通用。
     * 该页专用点不足 3 个时回退为全部点，保证旧标注（完全不带 page）行为不变。
     */
    private static List<OmrGeometricCorrection.Pt> parsePoints(String json, int targetW, int targetH, int pageNo)
    {
        List<OmrGeometricCorrection.Pt> pagePts = new ArrayList<>();
        List<OmrGeometricCorrection.Pt> allPts = new ArrayList<>();
        if (json == null || json.trim().isEmpty())
        {
            return pagePts;
        }
        try
        {
            List<Map<String, Object>> list = new ObjectMapper().readValue(json,
                    new TypeReference<List<Map<String, Object>>>() {});
            for (Map<String, Object> m : list)
            {
                OmrGeometricCorrection.Pt pt = new OmrGeometricCorrection.Pt(toDouble(m.get("x")) / 100 * targetW,
                        toDouble(m.get("y")) / 100 * targetH);
                allPts.add(pt);
                if (pageMatches(m.get("page"), pageNo))
                {
                    pagePts.add(pt);
                }
            }
        }
        catch (Exception e)
        {
            log.warn("解析定位点JSON失败: {}", e.getMessage());
        }
        if (pageNo <= 0)
        {
            return allPts;
        }
        return pagePts.size() >= 3 ? pagePts : allPts;
    }

    /** 标注项的 page 与目标页是否匹配：未标页码视为通用 */
    private static boolean pageMatches(Object page, int pageNo)
    {
        if (pageNo <= 0 || page == null)
        {
            return true;
        }
        double v = toDouble(page);
        return v <= 0 || Math.round(v) == pageNo;
    }

    private static double toDouble(Object o)
    {
        if (o instanceof Number)
        {
            return ((Number) o).doubleValue();
        }
        try
        {
            return Double.parseDouble(String.valueOf(o));
        }
        catch (Exception e)
        {
            return 0D;
        }
    }

    /**
     * 裁剪目标空间矩形区域对应的源图图像。
     * 有逆变换时按四角映射取包围盒，无逆变换时按百分比直接裁剪。
     */
    public static BufferedImage cropRegion(BufferedImage src, OmrGeometricCorrection.Transform inverse,
            int tx, int ty, int tw, int th)
    {
        if (src == null || tw <= 0 || th <= 0)
        {
            return null;
        }
        int minX, minY, maxX, maxY;
        if (inverse == null)
        {
            minX = tx;
            minY = ty;
            maxX = tx + tw;
            maxY = ty + th;
        }
        else
        {
            double[] p1 = inverse.apply(tx, ty);
            double[] p2 = inverse.apply(tx + tw, ty);
            double[] p3 = inverse.apply(tx, ty + th);
            double[] p4 = inverse.apply(tx + tw, ty + th);
            double[][] ps = { p1, p2, p3, p4 };
            double mnX = Double.MAX_VALUE, mnY = Double.MAX_VALUE;
            double mxX = -Double.MAX_VALUE, mxY = -Double.MAX_VALUE;
            for (double[] p : ps)
            {
                mnX = Math.min(mnX, p[0]);
                mnY = Math.min(mnY, p[1]);
                mxX = Math.max(mxX, p[0]);
                mxY = Math.max(mxY, p[1]);
            }
            minX = (int) Math.floor(mnX);
            minY = (int) Math.floor(mnY);
            maxX = (int) Math.ceil(mxX);
            maxY = (int) Math.ceil(mxY);
        }
        int w = src.getWidth();
        int h = src.getHeight();
        minX = Math.max(0, Math.min(minX, w - 1));
        minY = Math.max(0, Math.min(minY, h - 1));
        maxX = Math.max(minX + 1, Math.min(maxX, w));
        maxY = Math.max(minY + 1, Math.min(maxY, h));
        return src.getSubimage(minX, minY, maxX - minX, maxY - minY);
    }

    /** BufferedImage -> JPEG 字节数组（统一转 RGB，避免带 alpha 通道的图写出失败） */
    public static byte[] toJpegBytes(BufferedImage img)
    {
        if (img == null)
        {
            return new byte[0];
        }
        try
        {
            BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.drawImage(img, 0, 0, Color.WHITE, null);
            g.dispose();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", out);
            return out.toByteArray();
        }
        catch (Exception e)
        {
            log.warn("图片转 JPEG 失败: {}", e.getMessage());
            return new byte[0];
        }
    }

    /**
     * 保存切割图到 profile 上传目录，返回可访问的资源地址
     *
     * @param bytes    图片字节
     * @param subDir   子目录，如 grading/block/{examCourseId}
     * @param fileName 文件名，如 sheet12_q5.jpg
     * @return 形如 /profile/upload/grading/block/1/sheet12_q5.jpg
     */
    public static String saveToProfile(byte[] bytes, String subDir, String fileName)
    {
        if (bytes == null || bytes.length == 0)
        {
            return null;
        }
        try
        {
            String dirPath = "/upload" + (subDir.startsWith("/") ? subDir : "/" + subDir);
            File dir = new File(RuoYiConfig.getProfile() + dirPath);
            if (!dir.exists() && !dir.mkdirs())
            {
                log.error("创建切割图目录失败: {}", dir.getAbsolutePath());
                return null;
            }
            File file = new File(dir, fileName);
            try (FileOutputStream fos = new FileOutputStream(file))
            {
                fos.write(bytes);
            }
            return Constants.RESOURCE_PREFIX + dirPath + "/" + fileName;
        }
        catch (Exception e)
        {
            log.error("保存切割图失败: {}", e.getMessage());
            return null;
        }
    }
}

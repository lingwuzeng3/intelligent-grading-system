package com.ruoyi.grading.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.service.impl.OmrRecognitionService;

/**
 * OMR 客观题识别Controller
 * 
 * @author swz
 * @date 2026-10-27
 */
@RestController
@RequestMapping("/grading/omr")
public class OmrRecognitionController extends BaseController
{
    private static final Logger log = LoggerFactory.getLogger(OmrRecognitionController.class);

    @Autowired
    private OmrRecognitionService omrRecognitionService;

    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;

    @Autowired
    @Qualifier("threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 识别答题卡客观题（涂点判读并自动判分）
     *
     * @param examCourseId 考试科目ID，答题卡未关联参考记录时用于自动匹配学生
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @PostMapping("/recognize/{sheetId}")
    public AjaxResult recognize(@PathVariable("sheetId") Long sheetId,
            @RequestParam(value = "examCourseId", required = false) Long examCourseId)
    {
        try
        {
            Map<String, Object> result = omrRecognitionService.recognize(sheetId, examCourseId);
            return success(result);
        }
        catch (Exception e)
        {
            // 业务异常要能定位，避免前端只看到“系统接口异常”
            log.error("[OMR识别] 答题卡 {} 识别失败: {}", sheetId, e.getMessage(), e);
            markFailed(sheetId, e.getMessage());
            String msg = e.getMessage();
            return error(msg == null || msg.trim().isEmpty() ? "客观题识别失败，请联系管理员查看后台日志" : msg);
        }
    }

    /**
     * 异步识别：立即返回，前端按 /status/{sheetId} 轮询进度
     * scanStatus: 3 识别中 / 2 识别失败 / 1 已扫描
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @PostMapping("/recognizeAsync/{sheetId}")
    public AjaxResult recognizeAsync(@PathVariable("sheetId") Long sheetId,
            @RequestParam(value = "examCourseId", required = false) Long examCourseId)
    {
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            return error("答题卡不存在");
        }
        if ("3".equals(sheet.getScanStatus()))
        {
            return error("该答题卡正在识别中，请勿重复提交");
        }
        // 先落「识别中」，避免重复提交，也便于前端立即开始轮询
        omrRecognitionService.markRecognizing(sheetId);
        threadPoolTaskExecutor.execute(() -> {
            try
            {
                omrRecognitionService.recognize(sheetId, examCourseId);
            }
            catch (Exception e)
            {
                log.error("[OMR识别] 答题卡 {} 异步识别失败: {}", sheetId, e.getMessage(), e);
                markFailed(sheetId, e.getMessage());
            }
        });
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sheetId", sheetId);
        data.put("scanStatus", "3");
        return success(data);
    }

    /**
     * 识别进度：供异步识别轮询
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:list')")
    @GetMapping("/status/{sheetId}")
    public AjaxResult status(@PathVariable("sheetId") Long sheetId)
    {
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            return error("答题卡不存在");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sheetId", sheetId);
        data.put("scanStatus", sheet.getScanStatus());
        data.put("abnormalType", sheet.getAbnormalType());
        data.put("abnormalRemark", sheet.getAbnormalRemark());
        data.put("recognizing", "3".equals(sheet.getScanStatus()));
        return success(data);
    }

    /**
     * 识别结果汇总（只读）：题数、答对数、客观题得分、失败原因
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:list')")
    @GetMapping("/result/{sheetId}")
    public AjaxResult result(@PathVariable("sheetId") Long sheetId)
    {
        return success(omrRecognitionService.recognitionResult(sheetId));
    }

    /**
     * 失败兜底写库，避免异常影响主流程返回
     */
    private void markFailed(Long sheetId, String message)
    {
        try
        {
            omrRecognitionService.markRecognizeFailed(sheetId, message);
        }
        catch (Exception ex)
        {
            log.error("[OMR识别] 答题卡 {} 写入失败标记异常: {}", sheetId, ex.getMessage(), ex);
        }
    }

    /**
     * 扫描上传：按照片识别考号并匹配学生，匹配成功后直接建答题卡
     *
     * @param body {imageUrl:"/profile/upload/xxx.jpg", examCourseId:1}
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:add')")
    @PostMapping("/scan")
    public AjaxResult scan(@RequestBody Map<String, Object> body)
    {
        try
        {
            String imageUrl = body == null || body.get("imageUrl") == null
                    ? null : String.valueOf(body.get("imageUrl"));
            Long examCourseId = body == null || body.get("examCourseId") == null
                    ? null : Long.valueOf(String.valueOf(body.get("examCourseId")));
            return success(omrRecognitionService.createSheetByScan(imageUrl, examCourseId));
        }
        catch (RuntimeException e)
        {
            log.error("[OMR识别] 扫码建卡失败: {}", e.getMessage(), e);
            String msg = e.getMessage();
            return error(msg == null || msg.trim().isEmpty() ? "扫码建卡失败，请联系管理员查看后台日志" : msg);
        }
    }

    /**
     * 按答题卡上的考号/条码自动匹配参考记录与学生
     *
     * @param examCourseId 考试科目ID；不传时取答题卡已关联参考记录的科目
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @PostMapping("/match/{sheetId}")
    public AjaxResult match(@PathVariable("sheetId") Long sheetId,
            @RequestParam(value = "examCourseId", required = false) Long examCourseId)
    {
        try
        {
            return success(omrRecognitionService.matchStudent(sheetId, examCourseId));
        }
        catch (RuntimeException e)
        {
            log.error("[OMR识别] 答题卡 {} 考号匹配失败: {}", sheetId, e.getMessage(), e);
            String msg = e.getMessage();
            return error(msg == null || msg.trim().isEmpty() ? "考号匹配失败，请联系管理员查看后台日志" : msg);
        }
    }
}

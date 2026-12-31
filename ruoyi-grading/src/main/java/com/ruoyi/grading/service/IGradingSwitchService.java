package com.ruoyi.grading.service;

/**
 * 阅卷业务开关Service接口
 *
 * 开关统一放在「系统管理 → 参数设置」中，管理员改完立即生效，无需重启。
 *
 * @author swz
 * @date 2026-10-30
 */
public interface IGradingSwitchService
{
    /** 参数键：智能阅卷开关（OCR 识别 + AI 预评） */
    public static final String KEY_SMART_ENABLED = "grading.smart.enabled";

    /**
     * 智能阅卷总开关是否开启。
     *
     * 开启（true / 未配置）：扫描后自动 OCR 识别姓名考号、自动判填空题、主观题 AI 预评；
     * 关闭（false）：跳过全部 OCR 与 AI 预评，填空与主观题全部转教师人工评阅。
     * 两条路径最终成绩一致，区别只在自动化程度。
     */
    public boolean isSmartEnabled();
}

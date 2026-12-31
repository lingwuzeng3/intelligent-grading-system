package com.ruoyi.grading.ai.impl;

import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.ruoyi.grading.ai.AiScoringClient;

/**
 * OpenAI 兼容接口的主观题 AI 预评实现。
 *
 * 通过 chat/completions 接口调用任意 OpenAI 兼容大模型（DeepSeek / 通义 / 文心 / Qwen 等），
 * 要求模型输出 JSON：{"score": 分数, "suggest": "评语"}。
 * 未配置 ai.scoring.api-key 时 isAvailable() 返回 false，所有方法安全返回 null。
 *
 * @author swz
 * @date 2026-10-27
 */
@Component
public class OpenAiCompatScoringClient implements AiScoringClient
{
    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatScoringClient.class);

    private static final Pattern SCORE_PATTERN = Pattern.compile("\"score\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
    private static final Pattern SUGGEST_PATTERN = Pattern.compile("\"suggest\"\\s*:\\s*\"([^\"]*)\"");

    @Value("${ai.scoring.base-url:}")
    private String baseUrl;

    @Value("${ai.scoring.api-key:}")
    private String apiKey;

    @Value("${ai.scoring.model:}")
    private String model;

    @Override
    public boolean isAvailable()
    {
        return baseUrl != null && !baseUrl.isBlank()
                && apiKey != null && !apiKey.isBlank()
                && model != null && !model.isBlank();
    }

    @Override
    public AiScoreResult score(String questionContent, String referenceAnswer, BigDecimal fullScore, String studentAnswer)
    {
        if (!isAvailable() || studentAnswer == null || studentAnswer.trim().isEmpty())
        {
            return null;
        }
        try
        {
            String prompt = buildPrompt(questionContent, referenceAnswer, fullScore, studentAnswer);
            String resp = chat(prompt);
            return parse(resp, fullScore);
        }
        catch (Exception e)
        {
            log.error("主观题AI预评调用失败: {}", e.getMessage());
            return null;
        }
    }

    private String buildPrompt(String questionContent, String referenceAnswer, BigDecimal fullScore, String studentAnswer)
    {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一名严谨的阅卷老师，请根据以下信息对学生的作答评分，评分范围 0 到满分。\n");
        sb.append("题目：").append(questionContent == null ? "" : questionContent).append("\n");
        sb.append("参考答案：").append(referenceAnswer == null ? "" : referenceAnswer).append("\n");
        sb.append("满分：").append(fullScore == null ? "0" : fullScore.toPlainString()).append("\n");
        sb.append("学生作答：").append(studentAnswer).append("\n");
        sb.append("请只输出 JSON，格式为 {\"score\": 分数, \"suggest\": \"简短评语\"}，不要输出任何其他内容。");
        return sb.toString();
    }

    /** 调用 chat/completions，返回响应 JSON 字符串 */
    private String chat(String prompt) throws Exception
    {
        String endpoint = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        if (!endpoint.endsWith("/chat/completions"))
        {
            endpoint = endpoint + "chat/completions";
        }

        ObjectMapper om = new ObjectMapper();
        ObjectNode root = om.createObjectNode();
        root.put("model", model);
        root.put("temperature", 0.1);
        root.putArray("messages").addObject().put("role", "user").put("content", prompt);
        String payload = om.writeValueAsString(root);

        URL url = new URL(endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(60000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        try (OutputStream os = conn.getOutputStream())
        {
            os.write(payload.getBytes(StandardCharsets.UTF_8));
        }
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        if (in == null)
        {
            in = conn.getInputStream();
        }
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) != -1)
        {
            sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
        }
        in.close();
        conn.disconnect();

        // 提取 choices[0].message.content
        JsonNode node = om.readTree(sb.toString());
        String content = node.path("choices").path(0).path("message").path("content").asText();
        return content == null ? "" : content;
    }

    /** 从模型输出中解析 score 与 suggest */
    private AiScoreResult parse(String content, BigDecimal fullScore)
    {
        if (content == null || content.isBlank())
        {
            return null;
        }
        BigDecimal score = null;
        Matcher sm = SCORE_PATTERN.matcher(content);
        if (sm.find())
        {
            try
            {
                score = new BigDecimal(sm.group(1));
            }
            catch (NumberFormatException ignore)
            {
                score = null;
            }
        }
        String suggest = "";
        Matcher gm = SUGGEST_PATTERN.matcher(content);
        if (gm.find())
        {
            suggest = gm.group(1);
        }
        if (score == null)
        {
            return null;
        }
        // 分数约束到 [0, 满分]
        BigDecimal max = fullScore == null ? score : fullScore;
        if (score.compareTo(BigDecimal.ZERO) < 0)
        {
            score = BigDecimal.ZERO;
        }
        if (max.compareTo(BigDecimal.ZERO) > 0 && score.compareTo(max) > 0)
        {
            score = max;
        }
        return new AiScoreResult(score.setScale(1, java.math.RoundingMode.HALF_UP), suggest);
    }
}

package com.demo.backend.book.service;

import com.demo.backend.book.dto.BookAiRecognizeData;
import com.demo.backend.book.dto.BookAiRecognizeRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Service
public class ZhipuBookRecognitionService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final String apiKey;
    private final String endpoint;
    private final String model;

    public ZhipuBookRecognitionService(
            ObjectMapper objectMapper,
            @Value("${app.ai.zhipu.enabled:false}") boolean enabled,
            @Value("${app.ai.zhipu.api-key:}") String apiKey,
            @Value("${app.ai.zhipu.endpoint:https://open.bigmodel.cn/api/paas/v4/chat/completions}") String endpoint,
            @Value("${app.ai.zhipu.model:glm-4v-flash}") String model
    ) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.endpoint = endpoint;
        this.model = model;
    }

    public BookAiRecognizeData recognize(BookAiRecognizeRequest request) {
        if (!enabled) {
            throw new IllegalArgumentException("AI 图书识别未启用，请先配置 app.ai.zhipu.enabled=true");
        }
        if (apiKey.isBlank()) {
            throw new IllegalStateException("缺少配置: app.ai.zhipu.api-key");
        }

        String content = callZhipu(buildPrompt(request), request.imageUrl().trim());
        return parseResponse(content);
    }

    public BookAiRecognizeData recognizeByDocument(String extractedText, String manualHint, String coverImageUrl) {
        if (!enabled) {
            throw new IllegalArgumentException("AI 图书识别未启用，请先配置 app.ai.zhipu.enabled=true");
        }
        if (apiKey.isBlank()) {
            throw new IllegalStateException("缺少配置: app.ai.zhipu.api-key");
        }
        String imageUrl = coverImageUrl == null ? "" : coverImageUrl.trim();
        String prompt = buildDocumentPrompt(extractedText, manualHint);
        String content;
        try {
            content = callZhipu(prompt, imageUrl);
        } catch (HttpClientErrorException ex) {
            String body = ex.getResponseBodyAsString();
            if (body != null && body.contains("\"code\":\"1210\"")) {
                content = callZhipu(prompt, "");
            } else {
                throw ex;
            }
        }
        return parseResponse(content);
    }

    private String callZhipu(String prompt, String imageUrl) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        Map<String, Object> textItem = new LinkedHashMap<>();
        textItem.put("type", "text");
        textItem.put("text", prompt);

        Map<String, Object> userMessage = new LinkedHashMap<>();
        userMessage.put("role", "user");
        if (imageUrl == null || imageUrl.isBlank()) {
            userMessage.put("content", List.of(textItem));
        } else {
            Map<String, Object> imageItem = new LinkedHashMap<>();
            imageItem.put("type", "image_url");
            imageItem.put("image_url", Map.of("url", imageUrl));
            userMessage.put("content", List.of(textItem, imageItem));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(userMessage));
        body.put("temperature", 0.1);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(endpoint, entity, String.class);
        String bodyText = response.getBody();
        if (bodyText == null || bodyText.isBlank()) {
            throw new IllegalStateException("AI 服务返回为空");
        }

        try {
            JsonNode root = objectMapper.readTree(bodyText);
            JsonNode contentNode = root.path("choices").path(0).path("message").path("content");
            if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
                throw new IllegalStateException("AI 服务返回内容异常");
            }
            return contentNode.asText();
        } catch (Exception ex) {
            throw new IllegalStateException("解析 AI 返回失败", ex);
        }
    }

    private String buildPrompt(BookAiRecognizeRequest request) {
        StringBuilder builder = new StringBuilder();
        builder.append("你是图书信息识别助手。请根据图片识别图书信息，只输出 JSON，不要输出其他文字。\\n");
        builder.append("JSON 结构固定为: {\"name\":\"\",\"isbn\":\"\",\"author\":\"\",\"category\":\"\"}\\n");
        builder.append("要求: isbn 只保留数字或X，无法识别则返回空字符串。\n");
        if (request.ocrTextHint() != null && !request.ocrTextHint().trim().isEmpty()) {
            builder.append("以下是 OCR 提示文本，请结合判断: ").append(request.ocrTextHint().trim());
        }
        return builder.toString();
    }

    private String buildDocumentPrompt(String extractedText, String manualHint) {
        StringBuilder builder = new StringBuilder();
        builder.append("你是图书信息识别助手。请根据提供的中文图书正文片段提取信息，并只输出 JSON。\\n");
        builder.append("JSON 结构固定为: {\"name\":\"\",\"isbn\":\"\",\"author\":\"\",\"category\":\"\"}\\n");
        builder.append("规则: 无法确认的字段返回空字符串；不要虚构 ISBN；保留中文，不要乱码。\\n");
        if (manualHint != null && !manualHint.trim().isEmpty()) {
            builder.append("补充提示: ").append(manualHint.trim()).append("\\n");
        }
        builder.append("正文片段如下: ").append(extractedText == null ? "" : extractedText);
        return builder.toString();
    }

    private BookAiRecognizeData parseResponse(String content) {
        String json = extractJsonObject(content);
        try {
            JsonNode node = objectMapper.readTree(json);
            String name = text(node, "name");
            String isbn = normalizeIsbn(text(node, "isbn"));
            String author = text(node, "author");
            String category = text(node, "category");
            return new BookAiRecognizeData(
                    name,
                    isbn,
                    author,
                    category,
                    1,
                    1,
                    "上架"
            );
        } catch (Exception ex) {
            throw new IllegalStateException("AI 识别结果格式异常", ex);
        }
    }

    private String extractJsonObject(String content) {
        String normalized = content.trim();
        if (normalized.startsWith("```") && normalized.endsWith("```")) {
            normalized = normalized.replace("```json", "").replace("```", "").trim();
        }
        int start = normalized.indexOf('{');
        int end = normalized.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalStateException("AI 未返回有效 JSON");
        }
        return normalized.substring(start, end + 1);
    }

    private String text(JsonNode node, String field) {
        String value = node.path(field).asText("").trim();
        return "null".equalsIgnoreCase(value) ? "" : value;
    }

    private String normalizeIsbn(String raw) {
        return raw == null ? "" : raw.replaceAll("[^0-9Xx]", "").toUpperCase();
    }
}


package com.pomelo.ai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomelo.ai.dto.QaRequest;
import com.pomelo.ai.dto.QaResponse;
import com.pomelo.ai.entity.GoldenPomeloKnowledge;
import com.pomelo.ai.mapper.PomeloKnowledgeMapper;
import com.pomelo.ai.service.QaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class QaServiceImpl implements QaService {

    private final PomeloKnowledgeMapper productMapper;

    @Value("${pomelo.qa.api-key:}")
    private String apiKey;

    @Value("${pomelo.qa.api-url:}")
    private String apiUrl;

    @Value("${pomelo.qa.search-enabled:true}")
    private boolean searchEnabled;

    @Value("${pomelo.qa.bing-api-key:}")
    private String bingApiKey;

    private final Map<String, List<Map<String, String>>> sessions = new ConcurrentHashMap<>();
    private final Map<String, String> searchCache = new ConcurrentHashMap<>();
    private static final int MAX_HISTORY = 10;
    private static final int MAX_SESSIONS = 500;
    private static final int MAX_CACHE = 200;

    private static final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final LinkedHashMap<Pattern, String> KEYWORDS = new LinkedHashMap<>() {{
        put(Pattern.compile("产地|哪里|来自|产自|哪儿"), "origin");
        put(Pattern.compile("口感|味道|好吃|甜|酸|香|脆|嫩|风味"), "tasteDescription");
        put(Pattern.compile("价格|多少钱|贵|便宜|价位|费用"), "priceRange");
        put(Pattern.compile("规格|大小|多重|重量|几斤"), "specification");
        put(Pattern.compile("季节|什么时候|上市|时令|几月"), "seasonInfo");
        put(Pattern.compile("送礼|送人|礼物|送礼|馈赠|场景|场合|适合"), "giftSceneTags");
        put(Pattern.compile("故事|文化|历史|传统|客家"), "storyContent");
        put(Pattern.compile("营养|健康|功效|好处|价值|成分"), "nutritionalValue");
        put(Pattern.compile("保存|储藏|保鲜|存放|保质"), "preservationMethod");
        put(Pattern.compile("食用|怎么吃|吃法|搭配|做法"), "ediblePairing");
        put(Pattern.compile("品类|分类|种类|类型"), "category");
        put(Pattern.compile("标签|特点|特色|卖点|优势"), "tags");
    }};

    private static final Map<String, String> FIELD_LABELS = Map.<String, String>ofEntries(
        Map.entry("origin", "产地"),
        Map.entry("tasteDescription", "口感"),
        Map.entry("priceRange", "价格"),
        Map.entry("specification", "规格"),
        Map.entry("seasonInfo", "时令"),
        Map.entry("giftSceneTags", "适用场景"),
        Map.entry("storyContent", "产地故事"),
        Map.entry("category", "品类"),
        Map.entry("tags", "产品标签")
    );

    @Override
    public QaResponse ask(QaRequest request, String sessionId) {
        GoldenPomeloKnowledge product = productMapper.selectById(request.getProductId());
        if (product == null) {
            return QaResponse.builder()
                    .answer("抱歉，未找到该产品信息。")
                    .sessionId(sessionId)
                    .source("demo")
                    .build();
        }

        String question = request.getQuestion() != null ? request.getQuestion().trim() : "";
        String answer;

        if (!apiKey.isEmpty()) {
            answer = askProduction(product, question, sessionId);
        } else {
            answer = askDemo(product, question);
        }

        recordHistory(sessionId, question, answer);

        return QaResponse.builder()
                .answer(answer)
                .sessionId(sessionId)
                .source(apiKey.isEmpty() ? "demo" : "ai")
                .build();
    }

    // ── Web Search ──────────────────────────────────────────────

    private String searchWeb(String query) {
        if (!searchEnabled) return null;
        if (searchCache.containsKey(query)) return searchCache.get(query);

        String result = null;
        if (!bingApiKey.isEmpty()) {
            result = searchBing(query);
        }
        if (result == null) {
            result = searchDuckDuckGo(query);
        }

        if (result != null && !result.isEmpty()) {
            if (searchCache.size() >= MAX_CACHE) {
                searchCache.clear();
            }
            searchCache.put(query, result);
        }
        return result;
    }

    private String searchDuckDuckGo(String query) {
        try {
            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://api.duckduckgo.com/?q=" + encoded + "&format=json&no_html=1&skip_disambig=1";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .GET().build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(resp.body());
                StringBuilder sb = new StringBuilder();

                String abs = root.path("Abstract").asText();
                if (!abs.isEmpty()) {
                    sb.append(abs).append("\n");
                    String src = root.path("AbstractSource").asText();
                    if (!src.isEmpty()) sb.append("（来源：").append(src).append("）\n");
                }

                JsonNode topics = root.path("RelatedTopics");
                if (topics.isArray()) {
                    for (int i = 0; i < Math.min(3, topics.size()); i++) {
                        String text = topics.get(i).path("Text").asText();
                        if (!text.isEmpty()) {
                            sb.append("• ").append(text).append("\n");
                        }
                    }
                }

                String r = sb.toString().trim();
                if (!r.isEmpty()) {
                    log.debug("DuckDuckGo search result for '{}': {} chars", query, r.length());
                    return r;
                }
            }
        } catch (Exception e) {
            log.debug("DuckDuckGo search failed for '{}': {}", query, e.getMessage());
        }
        return null;
    }

    private String searchBing(String query) {
        try {
            String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);
            String url = "https://api.bing.microsoft.com/v7.0/search?q=" + encoded + "&count=3&mkt=zh-CN";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("Ocp-Apim-Subscription-Key", bingApiKey)
                    .GET().build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(resp.body());
                JsonNode pages = root.path("webPages").path("value");
                if (pages.isArray()) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < pages.size(); i++) {
                        JsonNode page = pages.get(i);
                        String name = page.path("name").asText();
                        String snippet = page.path("snippet").asText();
                        if (!snippet.isEmpty()) {
                            sb.append("• ").append(name).append("：").append(snippet).append("\n");
                        }
                    }
                    String r = sb.toString().trim();
                    if (!r.isEmpty()) {
                        log.debug("Bing search result for '{}': {} chars", query, r.length());
                        return r;
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Bing search failed for '{}': {}", query, e.getMessage());
        }
        return null;
    }

    // ── Demo Mode ───────────────────────────────────────────────

    private String askDemo(GoldenPomeloKnowledge p, String question) {
        if (question.isEmpty()) {
            return buildIntro(p);
        }

        // 1. Try web search first
        String searchResult = searchWeb(question);

        // 2. Try keyword match for product field
        String fieldMatch = null;
        for (Map.Entry<Pattern, String> entry : KEYWORDS.entrySet()) {
            if (entry.getKey().matcher(question).find()) {
                fieldMatch = entry.getValue();
                break;
            }
        }

        // 3. Build comprehensive answer
        if (searchResult != null && !searchResult.isEmpty()) {
            return buildSearchAnswer(p, question, searchResult, fieldMatch);
        }

        // 4. Fallback: keyword-only or intro
        if (fieldMatch != null) {
            return formatFieldAnswer(p, fieldMatch);
        }

        return buildIntro(p);
    }

    private String buildSearchAnswer(GoldenPomeloKnowledge p, String question, String searchResult, String fieldMatch) {
        String name = p.getPomeloName() != null ? p.getPomeloName() : "该产品";
        StringBuilder sb = new StringBuilder();
        sb.append("🔍 关于「").append(question).append("」，为您搜索到以下信息：\n\n");
        sb.append(searchResult);

        // Add product-specific info if keyword matched
        if (fieldMatch != null) {
            sb.append("\n\n---\n📦 结合本产品（").append(name).append("）：\n");
            String fieldAnswer = formatFieldAnswerRaw(p, fieldMatch);
            sb.append(fieldAnswer);
        } else {
            sb.append("\n\n---\n📦 本产品「").append(name).append("」简介：\n");
            appendBriefFields(sb, p);
        }

        sb.append("\n\n💡 如需了解更多，请继续提问。");
        return sb.toString();
    }

    private void appendBriefFields(StringBuilder sb, GoldenPomeloKnowledge p) {
        if (p.getCategory() != null) sb.append("品类：").append(p.getCategory()).append(" | ");
        if (p.getOrigin() != null) sb.append("产地：").append(p.getOrigin()).append(" | ");
        if (p.getPriceRange() != null) sb.append("价格：").append(p.getPriceRange());
        if (sb.charAt(sb.length() - 1) == '|') sb.setLength(sb.length() - 2);
        if (p.getBriefDesc() != null) sb.append("\n").append(p.getBriefDesc());
    }

    private String formatFieldAnswerRaw(GoldenPomeloKnowledge p, String field) {
        String value = switch (field) {
            case "origin" -> p.getOrigin();
            case "tasteDescription" -> p.getTasteDescription();
            case "priceRange" -> p.getPriceRange();
            case "specification" -> p.getSpecification() != null && p.getWeightRange() != null
                    ? p.getSpecification() + "，" + p.getWeightRange()
                    : p.getSpecification() != null ? p.getSpecification() : p.getWeightRange();
            case "seasonInfo" -> p.getSeasonInfo();
            case "giftSceneTags" -> p.getGiftSceneTags();
            case "storyContent" -> p.getStoryContent();
            case "category" -> p.getCategory();
            case "tags" -> p.getTags();
            default -> null;
        };
        if (value == null || value.isEmpty()) return "暂无详细记录。";
        return value;
    }

    private String formatFieldAnswer(GoldenPomeloKnowledge p, String field) {
        String value = formatFieldAnswerRaw(p, field);
        String label = FIELD_LABELS.getOrDefault(field, "");
        if (value == null || value.isEmpty()) {
            return "关于「" + label + "」，暂时没有更详细的记录。您可以换个问法试试。";
        }

        String name = p.getPomeloName() != null ? p.getPomeloName() : "该产品";
        return switch (field) {
            case "origin" -> name + "产自" + value + "。";
            case "tasteDescription" -> name + "的口感：" + value + "。";
            case "priceRange" -> name + "的价格区间为 " + value + "。";
            case "specification" -> name + "的规格为" + value + "。";
            case "seasonInfo" -> name + "的上市时令为" + value + "。";
            case "giftSceneTags" -> name + "适合以下场景：" + value + "。";
            case "storyContent" -> value;
            case "category" -> name + "属于" + value + "品类。";
            case "tags" -> name + "的特点：" + value + "。";
            default -> name + "的" + label + "：" + value + "。";
        };
    }

    private String buildIntro(GoldenPomeloKnowledge p) {
        StringBuilder sb = new StringBuilder();
        String name = p.getPomeloName() != null ? p.getPomeloName() : "该产品";
        sb.append("您好！我是「").append(name).append("」的AI助手，很高兴为您服务！\n\n");
        appendBriefFields(sb, p);
        sb.append("\n\n您可以向我提问，我会联网搜索为您提供更全面的信息。比如：\n");
        sb.append("• 产地是哪里？\n");
        sb.append("• 口感怎么样？\n");
        sb.append("• 价格多少？\n");
        sb.append("• 适合送礼吗？\n");
        sb.append("• 梅州金柚和福建蜜柚哪个好？");
        return sb.toString();
    }

    // ── Production Mode (DeepSeek) ──────────────────────────────

    private String askProduction(GoldenPomeloKnowledge p, String question, String sessionId) {
        // 1. Web search
        String searchResult = searchWeb(question);

        // 2. Build system prompt
        StringBuilder ctx = new StringBuilder();
        ctx.append("你是「客都智农」平台的AI客服助手，专门解答关于梅州特色农产品（金柚、嘉应茶、客都米）的问题。\n");
        ctx.append("请用友好热情的语气回答，控制在300字以内。\n\n");
        ctx.append("当前产品信息：\n");
        appendField(ctx, "产品名称", p.getPomeloName());
        appendField(ctx, "品类", p.getCategory());
        appendField(ctx, "产地", p.getOrigin());
        appendField(ctx, "规格", p.getSpecification());
        appendField(ctx, "重量", p.getWeightRange());
        appendField(ctx, "价格区间", p.getPriceRange());
        appendField(ctx, "上市季节", p.getSeasonInfo());
        appendField(ctx, "口感", p.getTasteDescription());
        appendField(ctx, "适用场景", p.getGiftSceneTags());
        appendField(ctx, "简介", p.getBriefDesc());
        appendField(ctx, "产地故事", p.getStoryContent());

        if (searchResult != null && !searchResult.isEmpty()) {
            ctx.append("\n联网搜索结果（请参考以下信息回答，并在最后标注参考来源）：\n");
            ctx.append(searchResult).append("\n");
            ctx.append("请结合产品信息和搜索结果，给出综合评价。如果涉及对比，请客观分析优劣。");
        } else {
            ctx.append("\n请基于以上产品信息回答用户问题。如果信息不足，诚实告知。");
        }

        try {
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", ctx.toString()));

            List<Map<String, String>> history = sessions.getOrDefault(sessionId, List.of());
            int start = Math.max(0, history.size() - MAX_HISTORY * 2);
            messages.addAll(history.subList(start, history.size()));

            messages.add(Map.of("role", "user", "content", question));

            Map<String, Object> body = new HashMap<>();
            body.put("model", "deepseek-chat");
            body.put("messages", messages);
            body.put("temperature", 0.7);
            body.put("max_tokens", 600);

            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> httpResp = httpClient.send(httpReq, HttpResponse.BodyHandlers.ofString());

            if (httpResp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(httpResp.body());
                return root.path("choices").get(0).path("message").path("content").asText();
            }
        } catch (Exception e) {
            log.warn("AI API call failed, falling back to demo mode: {}", e.getMessage());
        }
        return askDemo(p, question);
    }

    private void appendField(StringBuilder sb, String label, String value) {
        if (value != null && !value.isEmpty()) {
            sb.append("- ").append(label).append("：").append(value).append("\n");
        }
    }

    private void recordHistory(String sessionId, String question, String answer) {
        if (sessions.size() >= MAX_SESSIONS) {
            String oldest = sessions.keySet().iterator().next();
            sessions.remove(oldest);
        }
        sessions.computeIfAbsent(sessionId, k -> new ArrayList<>())
                .add(Map.of("role", "user", "content", question));
        sessions.get(sessionId)
                .add(Map.of("role", "assistant", "content", answer));
    }
}

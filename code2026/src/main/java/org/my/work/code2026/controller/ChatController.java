package org.my.work.code2026.controller;

import jakarta.annotation.Resource;
import org.my.work.code2026.common.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/ai")
public class ChatController {

    private static final int DAILY_LIMIT = 100;      // 每用户每天最多 100 次
    private static final int PER_MINUTE_LIMIT = 10;  // 每分钟最多 10 次，防脚本刷
    private static final String QUOTA_KEY = "ai:quota:";
    private static final String RATE_KEY = "ai:rate:";

    @Resource
    private StringRedisTemplate redis;

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatClient chatClient;

    public ChatController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    /**
     * 流式对话（SSE）。
     *
     * <p>用 POST 而非 GET 的两个原因：
     * 1) prompt 放 URL 会被访问日志、代理、浏览器历史记录留存，长文本还会撞 URL 长度上限，中文亦需额外编码；
     * 2) 语义上这是一次「提交」，不是「获取资源」。
     * 前端因此不能用 EventSource（它只支持 GET），改用 fetch + ReadableStream 消费。</p>
     *
     * <p>chatId 缺省时生成一次性 id —— 绝不能共用一个固定值，
     * 否则所有未传 chatId 的调用会落进同一个 ChatMemory 窗口，互相串上下文。</p>
     */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(@RequestBody Map<String, String> body) {
        Integer userId = UserContext.getUserId();
        if (userId == null) {
            return Flux.just(
                    ServerSentEvent.<String>builder("请先登录").build(),
                    ServerSentEvent.<String>builder().event("complete").build()
            );
        }

        String prompt = body.get("prompt");
        if (prompt == null || prompt.isBlank()) {
            return Flux.just(
                    ServerSentEvent.<String>builder("问题不能为空").build(),
                    ServerSentEvent.<String>builder().event("complete").build()
            );
        }
        prompt = prompt.trim();

        String rejected = checkQuota(userId);
        if (rejected != null) {
            return Flux.just(
                    ServerSentEvent.<String>builder(rejected).build(),
                    ServerSentEvent.<String>builder().event("complete").build()
            );
        }

        // 会话归属：chatId 必须带 "u{当前用户id}-" 前缀。别人的 id（u5-xxx）拿过来也用不了，
        // 服务端直接当新会话签发一个 —— 既不让读，也不给探测存在性的信号
        String ownerPrefix = "u" + userId + "-";
        String rawChatId = body.get("chatId");
        String finalChatId = (rawChatId != null && rawChatId.startsWith(ownerPrefix))
                ? rawChatId
                : ownerPrefix + UUID.randomUUID();

        log.info("AI 对话请求 userId={}, chatId={}, prompt={}", userId, finalChatId, prompt);

        Flux<ServerSentEvent<String>> sessionEvent = Flux.just(
                ServerSentEvent.<String>builder(finalChatId).event("session").build());

        Flux<ServerSentEvent<String>> answer = chatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, finalChatId))
                .stream()
                .content()
                .map(chunk -> ServerSentEvent.<String>builder(chunk).build());

        return Flux.concat(sessionEvent,answer)
                .concatWith(Flux.just(
                        ServerSentEvent.<String>builder().event("complete").build()
                ))
                .onErrorResume(e -> {
                    log.error("AI 调用失败 chatId={}", finalChatId, e);
                    return Flux.just(
                            ServerSentEvent.<String>builder("AI 服务暂时不可用，请稍后再试").build(),
                            ServerSentEvent.<String>builder().event("complete").build()
                    );
                });

    }
    private String checkQuota(Integer userId){
        try{
            String minuteKey = RATE_KEY + userId + ":" + (System.currentTimeMillis() / 60000);
            Long perMinute = redis.opsForValue().increment(minuteKey);
            if (perMinute != null && perMinute == 1L){
                redis.expire(minuteKey, Duration.ofSeconds(70));
            }
            if (perMinute != null && perMinute > PER_MINUTE_LIMIT){
                return "问得太快了，请等几秒在尝试!";
            }

            String dayKey = QUOTA_KEY + userId + ":" + LocalDate.now()
                    .format(DateTimeFormatter.BASIC_ISO_DATE);
            Long today = redis.opsForValue().increment(dayKey);
            if (today != null && today == 1L){
                redis.expire(dayKey,Duration.ofHours(26));
            }
            if (today != null && today > DAILY_LIMIT) {
                return "今天的 AI 对话次数已用完（每天 " + DAILY_LIMIT + " 次），明天再来吧";
            }
            return null;
        }catch (Exception e){
            log.warn("AI 配额检查失败，降级放行 userId={}", userId, e);
            return null;
        }
    }
}

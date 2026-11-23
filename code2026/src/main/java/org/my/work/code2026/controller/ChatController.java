package org.my.work.code2026.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/ai")
public class ChatController {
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
        String prompt = body.get("prompt");
        if (prompt == null || prompt.isBlank()) {
            return Flux.just(
                    ServerSentEvent.<String>builder("问题不能为空").build(),
                    ServerSentEvent.<String>builder().event("complete").build()
            );
        }
        prompt = prompt.trim();

        String rawChatId = body.get("chatId");
        String finalChatId = (rawChatId == null || rawChatId.isBlank())
                ? "anon-" + UUID.randomUUID()
                : rawChatId.trim();

        log.info("AI 对话请求 chatId={}, prompt={}", finalChatId, prompt);

        return chatClient.prompt()
                .user(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, finalChatId))
                .stream()
                .content()
                // 每个文本片段包装成默认事件（前端按 data 累积）
                .map(chunk -> ServerSentEvent.<String>builder(chunk).build())
                // 流结束时发一个 event: complete，前端据此收尾
                .concatWith(Flux.just(
                        ServerSentEvent.<String>builder()
                                .event("complete")
                                .build()
                ))
                .onErrorResume(e -> {
                    log.error("AI 调用失败 chatId={}", finalChatId, e);
                    return Flux.just(
                            ServerSentEvent.<String>builder("AI 服务暂时不可用，请稍后再试").build(),
                            ServerSentEvent.<String>builder().event("complete").build()
                    );
                });
    }
}

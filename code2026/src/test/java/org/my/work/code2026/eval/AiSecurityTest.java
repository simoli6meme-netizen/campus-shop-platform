package org.my.work.code2026.eval;

import org.junit.jupiter.api.Test;
import org.my.work.code2026.common.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 会话安全：未登录不能调 AI；超配额被拦。需 Redis 在跑。 */
@SpringBootTest
@AutoConfigureMockMvc
class AiSecurityTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private StringRedisTemplate redis;

    @Test
    void 未登录不能调用AI接口() throws Exception {
        mockMvc.perform(post("/ai/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"你好\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("401"));
    }

    @Test
    void 超过日配额会被拦下() throws Exception {
        String dayKey = "ai:quota:2:" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        redis.opsForValue().set(dayKey, "100");            // 直接摆到上限
        try {
            String token = jwtUtil.generate(2, "tester2", "普通用户");
            MvcResult r = mockMvc.perform(post("/ai/chat")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"prompt\":\"你好\"}"))
                    .andReturn();
            if (r.getRequest().isAsyncStarted()) {
                r = mockMvc.perform(asyncDispatch(r)).andReturn();
            }
            String body = r.getResponse().getContentAsString(StandardCharsets.UTF_8);
            System.out.println("QUOTA_BODY=" + body.replace("\n", "\\n"));
            assertTrue(body.contains("今天的 AI 对话次数已用完"));
        } finally {
            redis.delete(dayKey);
        }
    }
}

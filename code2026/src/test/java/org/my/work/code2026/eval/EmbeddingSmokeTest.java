package org.my.work.code2026.eval;

import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

/** 配置冒烟：证明容器里注入的是 Ollama 的 bge-m3，不是 DeepSeek 的 OpenAI embedding。 */
@SpringBootTest
class EmbeddingSmokeTest {

    @Autowired
    private EmbeddingModel embeddingModel;

    @Test
    void embed() {
        System.out.println("impl = " + embeddingModel.getClass().getName());
        float[] v = embeddingModel.embed("想吃不胖的主食");
        System.out.println("dim = " + v.length);

        List<float[]> batch = embeddingModel.embed(List.of("麻辣辣条", "全麦欧包"));
        System.out.println("batch = " + batch.size() + " 条, dim = " + batch.get(0).length);
    }
}

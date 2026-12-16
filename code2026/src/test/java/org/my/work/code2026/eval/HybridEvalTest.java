package org.my.work.code2026.eval;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.my.work.code2026.entity.Goods;
import org.my.work.code2026.service.HybridSearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.util.List;

@SpringBootTest
class HybridEvalTest {

    @Autowired
    private HybridSearchService hybridSearchService;

    @Test
    void eval() throws Exception {
        ObjectMapper om = new ObjectMapper();
        List<SearchEvalTest.Case> cases = om.readValue(new File("eval/queries.json"),
                new TypeReference<List<SearchEvalTest.Case>>() {});

        int hit = 0, pos = 0, negOk = 0, neg = 0;
        for (SearchEvalTest.Case c : cases) {
            List<Integer> got = hybridSearchService.search(c.q).stream()
                    .map(Goods::getId).limit(5).toList();

            if (c.expect == null || c.expect.isEmpty()) {
                neg++;
                boolean ok = got.isEmpty();
                if (ok) negOk++;
                System.out.printf("%s %-24s 期望:无结果  实际:%s%n", ok ? "PASS" : "FAIL", c.q, got);
            } else {
                pos++;
                boolean ok = got.stream().anyMatch(c.expect::contains);
                if (ok) hit++;
                System.out.printf("%s %-24s 期望:%-10s 实际:%s%n", ok ? "PASS" : "FAIL", c.q, c.expect, got);
            }
        }
        System.out.printf("%n==== 混合检索 Recall@5 = %d/%d = %.1f%% | 负例拦截 = %d/%d ====%n",
                hit, pos, 100.0 * hit / pos, negOk, neg);
    }
}

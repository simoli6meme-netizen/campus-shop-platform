package org.my.work.code2026.eval;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.my.work.code2026.entity.Goods;
import org.my.work.code2026.service.GoodsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.util.List;

@SpringBootTest
class SearchEvalTest {
    @Autowired
    private GoodsService goodsService;

    public static class Case{
        public String q;
        public List<Integer> expect;
        public String getQ() { return q; }
        public void setQ(String q) { this.q = q; }
        public List<Integer> getExpect() { return expect; }
        public void setExpect(List<Integer> expect) { this.expect = expect; }
    }

    @Test
    void eval() throws Exception {
        ObjectMapper om = new ObjectMapper();
        List<Case> cases = om.readValue(new File("eval/queries.json"),
                new TypeReference<List<Case>>() {});

        int hit = 0, pos = 0, negOk = 0, neg = 0;
        for (Case c : cases) {
            // 走生产同一条路径：和 AiTools.searchGoods 完全一致
            Goods query = new Goods();
            query.setName(c.q);
            query.setStatus("上架");
            List<Integer> got = goodsService.selectAll(query).stream()
                    .map(Goods::getId).limit(5).toList();   // 只看前 5 条

            if (c.expect == null || c.expect.isEmpty()) {
                neg++;
                boolean ok = got.isEmpty();
                if (ok) negOk++;
                System.out.printf("%s %-22s 期望:无结果  实际:%s%n", ok ? "PASS" : "FAIL", c.q, got);
            } else {
                pos++;
                boolean ok = got.stream().anyMatch(c.expect::contains);
                if (ok) hit++;
                System.out.printf("%s %-22s 期望:%-10s 实际:%s%n", ok ? "PASS" : "FAIL", c.q, c.expect, got);
            }
        }
        System.out.printf("%n==== Recall@5 = %d/%d = %.1f%% | 负例拦截 = %d/%d ====%n",
                hit, pos, 100.0 * hit / pos, negOk, neg);
    }
}

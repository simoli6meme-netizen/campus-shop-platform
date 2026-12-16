package org.my.work.code2026.eval;

import org.junit.jupiter.api.Test;
import org.my.work.code2026.mapper.GoodsChunkMapper;
import org.my.work.code2026.service.GoodsIndexService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class GoodsIndexTest {

    @Autowired
    private GoodsIndexService goodsIndexService;

    @Autowired
    private GoodsChunkMapper goodsChunkMapper;

    @Test
    void rebuild() {
        int n = goodsIndexService.rebuildAll();
        System.out.println("已重建切片数 = " + n);
        System.out.println("表内切片数   = " + goodsChunkMapper.selectAll().size());
    }
}

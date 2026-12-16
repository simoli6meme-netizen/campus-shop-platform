package org.my.work.code2026.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.my.work.code2026.entity.Goods;
import org.my.work.code2026.entity.GoodsChunk;
import org.my.work.code2026.mapper.GoodsChunkMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HybridSearchService {
    private static final float MIN_SIM = 0.45f;
    private static final int SEMANTIC_TOP_K = 10;
    private static final int KEYWORD_TOP_K = 10;
    private static final int FINAL_TOP_K = 5;
    private static final int RRF_K = 60;

    @Resource
    private EmbeddingModel embeddingModel;
    @Resource
    private GoodsChunkMapper goodsChunkMapper;
    @Resource
    private GoodsService goodsService;

    private static final Logger log = LoggerFactory.getLogger(HybridSearchService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Goods> search(String query){
        if (query == null || query.isBlank()) return List.of();

        List<Integer> semanticIds;
        try {
            semanticIds = semanticRecall(query);
        }catch (Exception e){
            log.warn("语义召回失败，降级为纯关键词检索 query={} err={}", query, e.toString());
            semanticIds = List.of();
        }

        Goods q = new Goods();
        q.setName(query);
        q.setStatus("上架");
        List<Integer> keywordIds = goodsService.selectAll(q).stream()
                .limit(KEYWORD_TOP_K)
                .map(Goods::getId)
                .toList();

        Map<Integer,Double> fused = new HashMap<>();
        for (int i = 0;i < semanticIds.size();i++){
            fused.merge(semanticIds.get(i),1.0/(RRF_K+i+1),Double::sum);
        }
        for (int i=0;i<keywordIds.size();i++){
            fused.merge(keywordIds.get(i), 1.0 / (RRF_K + i + 1), Double::sum);
        }

        List<Goods> result = new ArrayList<>();
        for (Map.Entry<Integer,Double> e :fused.entrySet().stream()
                .sorted((a,b) -> Double.compare(b.getValue(),a.getValue()))
                .toList()){
            if (result.size() >= FINAL_TOP_K) break;
            Goods g = goodsService.selectById(e.getKey());
            if (g != null && "上架".equals(g.getStatus())){
                result.add(g);
            }
        }
        return result;

    }

    public List<Integer> semanticRecall(String query){
        float[] qv = embeddingModel.embed(query);

        Map<Integer,Float> best = new HashMap<>();
        for (GoodsChunk c : goodsChunkMapper.selectAll()){
            if (!GoodsIndexService.EMBED_MODEL.equals(c.getModel())) continue;

            float sim = cosine(qv,parseVector(c.getEmbedding()));
            if (sim < MIN_SIM) continue;
            best.merge(c.getGoodsId(),sim,Math::max);
        }
        return best.entrySet().stream()
                .sorted((a, b) -> Float.compare(b.getValue(), a.getValue()))
                .limit(SEMANTIC_TOP_K)
                .map(Map.Entry::getKey)
                .toList();
    }

    static float cosine(float[] a,float[] b){
        if (a.length != b.length) return -1f;
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            na += (double) a[i] * a[i];
            nb += (double) b[i] * b[i];
        }
        if (na == 0 || nb == 0) return 0f;
        return (float) (dot / (Math.sqrt(na) * Math.sqrt(nb)));
    }

    private float[] parseVector(String json){
        try{
            return objectMapper.readValue(json,float[].class);
        }catch (Exception e){
            throw new IllegalStateException("向量解析失败:"+e.getMessage());
        }
    }
}

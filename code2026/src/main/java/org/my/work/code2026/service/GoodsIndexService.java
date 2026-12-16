package org.my.work.code2026.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import org.my.work.code2026.entity.Goods;
import org.my.work.code2026.entity.GoodsChunk;
import org.my.work.code2026.mapper.GoodsChunkMapper;
import org.my.work.code2026.mapper.GoodsMapper;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GoodsIndexService {
    public static final String EMBED_MODEL = "bge-m3";
    public static final int MAX_CHARS = 240;
    public static final int OVERLAP = 40;

    @Resource
    private EmbeddingModel embeddingModel;
    @Resource
    private GoodsMapper goodsMapper;
    @Resource
    private GoodsChunkMapper goodsChunkMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public int rebuildAll(){
        goodsChunkMapper.deleteAll();
        int total = 0;
        for (Goods g : goodsMapper.selectAll(new Goods())){
            total += indexGoods(g);
        }
        return total;
    }

    public int reindexGoods(Integer goodsId){
        goodsChunkMapper.deleteByGoodsId(goodsId);
        Goods g = goodsMapper.selectById(goodsId);
        if (g == null){
            return 0;
        }
        return indexGoods(g);
    }

    private int indexGoods(Goods g){
        List<String> chunks = split(buildText(g));
        if (chunks.isEmpty()) return 0;

        List<float[]> vectors = embeddingModel.embed(chunks);

        int seq = 0;
        for (int i = 0;i < chunks.size();i++){
            GoodsChunk c = new GoodsChunk();
            c.setGoodsId(g.getId());
            c.setChunkSeq(seq++);
            c.setContent(chunks.get(i));
            c.setModel(EMBED_MODEL);
            c.setEmbedding(toJson(vectors.get(i)));
            goodsChunkMapper.insert(c);
        }
        return chunks.size();
    }

    private String buildText(Goods g){
        StringBuilder sb = new StringBuilder();
        if (g.getName() != null) sb.append(g.getName()).append(' ');
        if (g.getDescription() != null) sb.append(g.getDescription());
        return sb.toString().trim();
    }

    static List<String> split(String text){
        List<String> out = new ArrayList<>();
        if (text == null || text.isBlank()) return out;
        if (text.length() <= MAX_CHARS){
            out.add(text);
            return out;
        }
        for (int start = 0;start < text.length();start += MAX_CHARS - OVERLAP){
            int end = Math.min(text.length(),start + MAX_CHARS);
            out.add(text.substring(start,end));
            if (end == text.length()) break;
        }
        return out;
    }

    private String toJson(float[] v){
        try {
            return objectMapper.writeValueAsString(v);
        }catch (Exception e){
            throw new IllegalStateException("向量序列化失败",e);
        }
    }
}

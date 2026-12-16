package org.my.work.code2026.entity;

public class GoodsChunk {
    private Long id;
    private Integer goodsId;
    private Integer chunkSeq;
    private String content;
    private String model;
    private String embedding;   // JSON 字符串，读出后转 float[]

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getGoodsId() {
        return goodsId;
    }

    public void setGoodsId(Integer goodsId) {
        this.goodsId = goodsId;
    }

    public Integer getChunkSeq() {
        return chunkSeq;
    }

    public void setChunkSeq(Integer chunkSeq) {
        this.chunkSeq = chunkSeq;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getEmbedding() {
        return embedding;
    }

    public void setEmbedding(String embedding) {
        this.embedding = embedding;
    }

}

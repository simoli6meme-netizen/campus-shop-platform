package org.my.work.code2026.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.my.work.code2026.entity.GoodsChunk;

import java.util.List;

@Mapper
public interface GoodsChunkMapper {
    int insert(GoodsChunk chunk);

    int deleteAll();

    int deleteByGoodsId(Integer goodsId);

    List<GoodsChunk> selectAll();

}

package org.my.work.code2026.eval;

import org.junit.jupiter.api.Test;
import org.my.work.code2026.service.AiTools;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** 不动模型，直接调工具：确认语义检索工具能返回带标记的商品行 */
@SpringBootTest
class ToolSmokeTest {

    @Autowired
    private AiTools aiTools;

    @Test
    void semanticTool() {
        System.out.println("=== 想吃不胖的主食 ===");
        System.out.println(aiTools.searchGoodsSemantic("想吃不胖的主食"));
        System.out.println("=== 无人机航拍器（不存在的东西）===");
        System.out.println(aiTools.searchGoodsSemantic("无人机航拍器"));
        System.out.println("=== 辣条（明确商品名，应仍能出结果）===");
        System.out.println(aiTools.searchGoodsSemantic("辣条"));
    }
}

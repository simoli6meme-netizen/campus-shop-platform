package org.my.work.code2026.controller;

import jakarta.annotation.Resource;
import org.my.work.code2026.common.RequireRole;
import org.my.work.code2026.common.Result;
import org.my.work.code2026.common.UserContext;
import org.my.work.code2026.entity.SeckillActivity;
import org.my.work.code2026.service.SeckillService;
import org.springframework.web.bind.annotation.*;

/**
 * 秒杀接口：userId 统一从 JWT token 解析，不信任前端传参。
 **/
@RestController
@RequestMapping("/seckill")
public class SeckillController {

    @Resource
    private SeckillService seckillService;

    /** 活动列表：带实时剩余库存和「我是否已抢到」 */
    @GetMapping("/list")
    public Result list() {
        return Result.success(seckillService.list(UserContext.getUserId()));
    }

    /** 抢购：返回 PENDING 表示已进入异步下单 */
    @PostMapping("/{id}")
    @RequireRole("普通用户")
    public Result seckill(@PathVariable Integer id) {
        return Result.success(seckillService.seckill(id, UserContext.getUserId()));
    }

    /** 轮询下单结果：PENDING / SUCCESS / FAIL / NOT_FOUND */
    @GetMapping("/result")
    public Result result(@RequestParam Integer activityId) {
        return Result.success(seckillService.result(activityId, UserContext.getUserId()));
    }

    /** 手动预热（活动开始前调一次，或 Redis 重启后补数据） */
    @PostMapping("/preheat/{id}")
    @RequireRole("管理员")
    public Result preheat(@PathVariable Integer id) {
        seckillService.preheat(id);
        return Result.success();
    }

    /** 管理端：创建活动，库存会从商品普通库存里划拨过来 */
    @PostMapping("/activity")
    @RequireRole("管理员")
    public Result create(@RequestBody SeckillActivity activity) {
        return Result.success(seckillService.create(activity));
    }

    /** 管理端：启用 / 停用，例如 PUT /seckill/activity/1/status?status=停用 */
    @PutMapping("/activity/{id}/status")
    @RequireRole("管理员")
    public Result toggleStatus(@PathVariable Integer id, @RequestParam String status) {
        seckillService.toggleStatus(id, status);
        return Result.success();
    }

    /** 管理端：删除活动（有人抢购过则拒绝，只能停用） */
    @DeleteMapping("/activity/{id}")
    @RequireRole("管理员")
    public Result remove(@PathVariable Integer id) {
        seckillService.remove(id);
        return Result.success();
    }
}

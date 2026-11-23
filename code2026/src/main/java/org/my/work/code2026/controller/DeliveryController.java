package org.my.work.code2026.controller;

import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.my.work.code2026.common.LoginUser;
import org.my.work.code2026.common.RequireRole;
import org.my.work.code2026.common.Result;
import org.my.work.code2026.common.UserContext;
import org.my.work.code2026.entity.Delivery;
import org.my.work.code2026.service.DeliveryService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/delivery")
public class DeliveryController {

    @Resource
    private DeliveryService deliveryService;

    /**
     * 分页查询外卖员
     */
    @GetMapping("/selectPage")
    @RequireRole("管理员")
    public Result selectPage(@RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "10") Integer pageSize,
                             @RequestParam(required = false) String name) {
        PageInfo<Delivery> pageInfo = deliveryService.selectPage(pageNum, pageSize, name);
        return Result.success(pageInfo);
    }

    /**
     * 根据 ID 查询
     */
    @GetMapping("/selectById/{id}")
    public Result selectById(@PathVariable Integer id) {
        Delivery delivery = deliveryService.selectById(id);
        return Result.success(delivery);
    }

    /**
     * 删除外卖员
     */
    @DeleteMapping("/delete/{id}")
    @RequireRole("管理员")
    public Result delete(@PathVariable Integer id) {
        deliveryService.deleteById(id);
        return Result.success();
    }

    /**
     * 新增外卖员
     */
    @PostMapping("/add")
    @RequireRole("管理员")
    public Result add(@RequestBody Delivery delivery) {
        deliveryService.add(delivery);
        return Result.success();
    }

    /**
     * 修改外卖员
     */
    @PutMapping("/update")
    public Result update(@RequestBody Delivery delivery) {
        // 管理员可改任意外卖员；外卖员只能改自己
        LoginUser loginUser = UserContext.get();
        if (loginUser != null && !"管理员".equals(loginUser.getRole())
                && !loginUser.getId().equals(delivery.getId())) {
            return Result.forbidden("只能修改自己的信息");
        }
        deliveryService.update(delivery);
        return Result.success();
    }
}

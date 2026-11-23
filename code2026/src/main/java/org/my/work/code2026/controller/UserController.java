package org.my.work.code2026.controller;


import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.my.work.code2026.common.LoginUser;
import org.my.work.code2026.common.RequireRole;
import org.my.work.code2026.common.Result;
import org.my.work.code2026.common.UserContext;
import org.my.work.code2026.entity.Admin;
import org.my.work.code2026.entity.User;
import org.my.work.code2026.service.UserService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;
    /**
     *
     * @param pageNum 当前页码
     * @param pageSize 每页展示个数
     * @return 分页数据
     */
    @GetMapping("/selectPage")
    @RequireRole("管理员")
    public Result selectPage(@RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "10") Integer pageSize,
                            @RequestParam(required = false) String name){
        PageInfo<User> pageInfo=userService.selectPage(pageNum,pageSize, name);
        return Result.success(pageInfo);
    }

    @DeleteMapping("/delete/{id}")
    @RequireRole("管理员")
    public Result delete(@PathVariable Integer id){
        userService.deleteById(id);
        return Result.success();
    }

    @PostMapping("/add")
    @RequireRole("管理员")
    public Result add(@RequestBody User user){
        userService.add(user);
        return Result.success();
    }

    @PutMapping("/update")
    public Result update(@RequestBody User user){
        // 管理员可改任意用户；普通用户只能改自己
        LoginUser loginUser = UserContext.get();
        if (loginUser != null && !"管理员".equals(loginUser.getRole())
                && !loginUser.getId().equals(user.getId())) {
            return Result.forbidden("只能修改自己的信息");
        }
        userService.update(user);
        return Result.success();
    }

    /**
     * 根据ID查询
     */
    @GetMapping("/selectById/{id}")
    public Result selectById(@PathVariable Integer id) {
        User user = userService.selectById(id);
        return Result.success(user);
    }
}


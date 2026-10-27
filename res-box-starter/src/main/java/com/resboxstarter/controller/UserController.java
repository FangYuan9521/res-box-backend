package com.resboxstarter.controller;


import com.resboxcommon.face.NeedAdmin;
import com.resboxcommon.face.NeedUser;
import com.resboxcommon.utils.TokenUtil;
import result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import user.service.UserService;


@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    /**
     * 用户登录
     * @param username
     * @param password
     * @return String
     */
    @PostMapping("/login")
    public Result<?> login(@RequestParam String username, @RequestParam String password){
        String token = userService.login(username,password);
        return Result.success(token);
    }

    /**
     * 用户注册
     * @param username
     * @param password
     * @return Void
     */
    @PostMapping("/register")
    public Result<?> register(@RequestParam String username, @RequestParam String password){
        userService.register(username,password);
        return Result.success();
    }

    /**
     * 更新用户昵称
     * @param token
     * @param newNickname
     * @return Void
     */
    @PutMapping("/update/nickname")
    @NeedUser
    public Result<?> updateNickname(@RequestHeader("Authorization") String token,@RequestParam String newNickname){
        String userId = TokenUtil.getUserId(token);
        userService.updateNickname(userId,newNickname);
        return Result.success();
    }

    /**
     * 更新用户密码
     * @param token
     * @param oldPassword
     * @param newPassword
     * @return Void
     */
    @PutMapping("/update/password")
    @NeedUser
    public Result<?> updatePassword(@RequestHeader("Authorization") String token, @RequestParam String oldPassword, @RequestParam String newPassword){
        String userId = TokenUtil.getUserId(token);
        userService.updatePassword(userId, oldPassword, newPassword);
        return Result.success();
    }

    /**
     * 用户登出
     * @param token
     * @return Void
     */
    @PostMapping("/logout")
    @NeedUser
    public Result<?> logout(@RequestHeader("Authorization") String token){
        String userId = TokenUtil.getUserId(token);
        userService.logout(userId);
        return Result.success();
    }

    @GetMapping("/info")
    @NeedUser
    public Result<?> getUserInfo(@RequestHeader("Authorization") String token){
        String userId = TokenUtil.getUserId(token);
        return Result.success(userService.getUserInfo(userId));
    }

    @GetMapping("/isLogin")
    @NeedUser
    public Result<?> isLogin(){
        return Result.success();
    }

    @PostMapping("/loginAdmin")
    public Result<?> loginAdmin(@RequestParam String username, @RequestParam String password){
        return Result.success(userService.loginAdmin(username, password));
    }

    @GetMapping("/checkLoginAdmin")
    @NeedAdmin
    public Result<?> checkLoginAdmin(){
        return Result.success();
    }

    @GetMapping("/list")
    @NeedAdmin
    public Result<?> getUserInfoList(@RequestParam(required = false,defaultValue = "1") int pageNum,
                                     @RequestParam(required = false,defaultValue = "10") int pageSize){
        return Result.success(userService.getUserList(pageNum, pageSize));
    }

    @PostMapping("/ban")
    @NeedAdmin
    public Result<?> banUser(@RequestParam String userId){
        userService.banUser(userId);
        return Result.success();
    }

    @PostMapping("/reset/nickname")
    @NeedAdmin
    public Result<?> resetNickname(@RequestParam String userId){
        userService.resetNickname(userId);
        return Result.success();
    }

    @GetMapping("/role/list")
    @NeedAdmin
    public Result<?> getRoleList(){
        return Result.success(userService.getRoleList());
    }

    @PostMapping("/update/role")
    @NeedAdmin
    public Result<?> updateRole(@RequestParam String userId, @RequestParam String roleId){
        userService.updateRole(userId, roleId);
        return Result.success();
    }

}

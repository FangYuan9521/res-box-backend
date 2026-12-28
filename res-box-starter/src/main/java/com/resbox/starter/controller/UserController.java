package com.resbox.starter.controller;


import com.resbox.common.face.NeedAdmin;
import com.resbox.common.face.NeedUser;
import com.resbox.api.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.resbox.api.user.service.UserService;
import com.resbox.api.user.vo.LoginVO;

import static com.resbox.common.constant.AuthConstant.REFRESH_TOKEN_HEADER;


@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    /**
     * 用户登录：返回 accessToken（JWT，30 分钟）+ refreshToken（UUID，7 天滑动）
     */
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestParam String username, @RequestParam String password){
        LoginVO tokens = userService.login(username,password);
        return Result.success(tokens);
    }

    /**
     * 无感刷新：拿长 token 换新的短 token，长 token 同时续期
     */
    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@RequestHeader(value = REFRESH_TOKEN_HEADER, required = false) String refreshToken){
        return Result.success(userService.refresh(refreshToken));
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
     * @param userId 拦截器从短 token 解析后写入的请求属性
     * @param newNickname
     * @return Void
     */
    @PutMapping("/update/nickname")
    @NeedUser
    public Result<?> updateNickname(@RequestAttribute("userId") String userId, @RequestParam String newNickname){
        userService.updateNickname(userId,newNickname);
        return Result.success();
    }

    /**
     * 更新用户密码
     * @param userId
     * @param oldPassword
     * @param newPassword
     * @return Void
     */
    @PutMapping("/update/password")
    @NeedUser
    public Result<?> updatePassword(@RequestAttribute("userId") String userId, @RequestParam String oldPassword, @RequestParam String newPassword){
        userService.updatePassword(userId, oldPassword, newPassword);
        return Result.success();
    }

    /**
     * 用户登出：只吊销长 token，不要求短 token 仍有效
     * @param refreshToken
     * @return Void
     */
    @PostMapping("/logout")
    public Result<?> logout(@RequestHeader(value = REFRESH_TOKEN_HEADER, required = false) String refreshToken){
        userService.logout(refreshToken);
        return Result.success();
    }

    @GetMapping("/info")
    @NeedUser
    public Result<?> getUserInfo(@RequestAttribute("userId") String userId){
        return Result.success(userService.getUserInfo(userId));
    }

    @GetMapping("/isLogin")
    @NeedUser
    public Result<?> isLogin(){
        return Result.success();
    }

    @PostMapping("/loginAdmin")
    public Result<LoginVO> loginAdmin(@RequestParam String username, @RequestParam String password){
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

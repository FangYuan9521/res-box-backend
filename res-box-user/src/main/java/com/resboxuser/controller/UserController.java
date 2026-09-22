package com.resboxuser.controller;


import com.resboxcommon.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@Slf4j
@Tag(name = "用户管理接口")
public class UserController {

    @PostMapping("/login")
    public Result login(@RequestParam String username, @RequestParam String password){

        return Result.success();
    }

    @GetMapping("/test")
    public Result test(){
        return Result.success();
    }
}

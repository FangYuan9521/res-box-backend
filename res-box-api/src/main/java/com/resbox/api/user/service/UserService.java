package com.resbox.api.user.service;


import com.resbox.api.result.PageResult;
import com.resbox.api.user.vo.LoginVO;
import com.resbox.api.user.vo.RoleVO;
import com.resbox.api.user.vo.UserVO;

import java.util.List;

public interface UserService {
    LoginVO login(String username, String password);

    /** 用长 token 换新短 token，同时轮换长 token（旧 token 立即失效） */
    LoginVO refresh(String refreshToken);

    void register(String username, String password);

    void updateNickname(String userId, String nickname);


    void updatePassword(String userId, String oldPassword, String newPassword);

    /** 登出：入参是 refreshToken（长 token） */
    void logout(String refreshToken);

    LoginVO loginAdmin(String username, String password);

    UserVO getUserInfo(String userId);

    PageResult<UserVO> getUserList(int pageNum, int pageSize);

    void banUser(String userId);

    void resetNickname(String userId);

    List<RoleVO> getRoleList();

    void updateRole(String userId, String roleId);
}

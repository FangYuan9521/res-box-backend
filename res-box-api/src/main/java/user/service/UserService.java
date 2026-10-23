package user.service;


import user.vo.UserVO;

import java.util.List;

public interface UserService {
    String login(String username, String password);

    void register(String username, String password);

    void updateNickname(String userId, String nickname);


    void updatePassword(String userId, String oldPassword, String newPassword);

    void logout(String userId);

    String loginAdmin(String username, String password);

    List<UserVO> getUserInfoList(String userId);

    void banNickname(String userId);

    UserVO getUserInfo(String userId);
}

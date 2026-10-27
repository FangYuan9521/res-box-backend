package com.resboxuser.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.resboxcommon.exception.BusinessException;
import com.resboxcommon.utils.TrieUtil;
import com.resboxuser.entity.User;
import com.resboxcommon.utils.BcryptUtil;
import com.resboxcommon.utils.TokenUtil;
import com.resboxuser.mapper.RoleMapper;
import com.resboxuser.mapper.UserMapper;


import dto.ReviewMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Service;
import result.PageResult;
import user.service.UserService;
import user.vo.RoleVO;
import user.vo.UserVO;


import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Function;

import static com.resboxcommon.CONST.RabbitMQConst.*;
import static com.resboxcommon.CONST.RedisConst.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;

    private UserVO entityToUserVO(User user) {
        UserVO userVO = new UserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setNickname(user.getNickname());
        userVO.setRoleId(user.getRoleId());
        userVO.setCreateAt(user.getCreateAt());
        userVO.setStatus(user.getStatus());
        return userVO;
    }

    @Override
    public String login(String username, String password) {
        // 1. 简单参数校验（防止空/空白账号密码）
        if (username == null || username.isBlank()) {
            throw new BusinessException("用户名不能为空");
        }
        if (password == null || password.isBlank()) {
            throw new BusinessException("密码不能为空");
        }
        // 2. 判断用户是否存在
        User user = userMapper.selectByUsername(username);
        if (user == null || !BcryptUtil.verify(password, user.getPassword())) {
            throw new BusinessException("账号密码错误");
        }

        // 3. 判断用户是否已登录
        String oldToken = redisTemplate.opsForValue().get(TOKEN_USERID_KEY + user.getId());
        if (oldToken != null) {
            redisTemplate.delete(TOKEN_KEY + oldToken);
            redisTemplate.delete(TOKEN_USERID_KEY + user.getId());
            redisTemplate.delete(TOKEN_ROLE_KEY + user.getId());
        }

        // 4. 生成新token
        String newToken = TokenUtil.createToken();
        String tokenKey = TOKEN_KEY + newToken;
        String userIdBindKey = TOKEN_USERID_KEY + user.getId();
        Expiration expiration = Expiration.seconds(TOKEN_EXP);

        // 5. 存入redis
        redisTemplate.opsForValue().set(tokenKey, user.getId(), expiration);
        redisTemplate.opsForValue().set(userIdBindKey, newToken, expiration);
        redisTemplate.opsForValue().set(TOKEN_ROLE_KEY + user.getId(), user.getRoleId(), expiration);

        // 6. 返回新token
        return newToken;
    }

    @Override
    public void register(String username, String password) {
        // 1. 简单参数校验（防止空/空白账号密码）
        if (username == null || username.isBlank()) {
            throw new BusinessException("用户名不能为空");
        }
        if (password == null || password.isBlank()) {
            throw new BusinessException("密码不能为空");
        }

        // 2. 判断用户名是否已存在
        User existUser = userMapper.selectByUsername(username);
        if (existUser != null) {
            throw new BusinessException("账号已存在");
        }

        // 3. 组装用户对象
        User user = new User();
        user.setUsername(username);
        user.setPassword(BcryptUtil.encrypt(password));
        user.setNickname(username);

        // 4. 插入数据库
        userMapper.insert(user);
    }

    @Override
    public void updateNickname(String userId, String nickname) {
        // 1. 简单参数校验（防止空/空白账号密码）
        if (nickname == null || nickname.isBlank()) {
            throw new BusinessException("昵称不能为空");
        }
        // 2. 判断用户是否存在
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }

        // 3. 判断昵称是否相同
        if(nickname.equals(user.getNickname())) {
            throw new BusinessException("昵称未修改");
        }

        // 4. AC自动机审核昵称
        if(TrieUtil.containsBanWord(nickname)){
            log.info("AC自动机命中: {}", nickname);
            throw new BusinessException("昵称包含违规内容");
        }

         // 5. 发送MQ消息，进行AI审核
        ReviewMessageDTO reviewMessageDTO = new ReviewMessageDTO();
        reviewMessageDTO.setTargetId(userId);
        reviewMessageDTO.setContent(nickname);
        reviewMessageDTO.setType(1);

        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, REVIEW_ROUTING_KEY, reviewMessageDTO);

        // 6. 更新昵称
        user.setNickname(nickname);
        userMapper.updateById(user);
    }

    @Override
    public void updatePassword(String userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }

        if(!oldPassword.equals(user.getPassword())){
            throw new BusinessException("密码错误");
        }

        user.setPassword(newPassword);
        userMapper.updateById(user);
    }

    @Override
    public void logout(String userId) {
        String token = redisTemplate.opsForValue().get(TOKEN_USERID_KEY + userId);
        if (token != null) {
            redisTemplate.delete(TOKEN_KEY + token);
            redisTemplate.delete(TOKEN_USERID_KEY + userId);
        }
    }

    @Override
    public String loginAdmin(String username, String password) {
        User user = userMapper.selectByUsername(username);
        if (user == null || !BcryptUtil.verify(password, user.getPassword())) {
            throw new BusinessException("账号密码错误");
        }
        if (!"1".equals(user.getRoleId())) {
            throw new BusinessException("无权限");
        }
        log.info("管理员{}登录", username);
        // 3. 判断用户是否已登录
        String oldToken = redisTemplate.opsForValue().get(TOKEN_USERID_KEY + user.getId());
        if (oldToken != null) {
            redisTemplate.delete(TOKEN_KEY + oldToken);
            redisTemplate.delete(TOKEN_USERID_KEY + user.getId());
            redisTemplate.delete(TOKEN_ROLE_KEY + user.getId());
        }

        // 4. 生成新token
        String newToken = TokenUtil.createToken();
        String tokenKey = TOKEN_KEY + newToken;
        String userIdBindKey = TOKEN_USERID_KEY + user.getId();
        Expiration expiration = Expiration.seconds(TOKEN_EXP);

        // 5. 存入redis
        redisTemplate.opsForValue().set(tokenKey, user.getId(), expiration);
        redisTemplate.opsForValue().set(userIdBindKey, newToken, expiration);
        redisTemplate.opsForValue().set(TOKEN_ROLE_KEY + user.getId(), user.getRoleId(), expiration);

        // 6. 返回新token
        return newToken;

    }

    @Override
    public List<UserVO> getUserInfoList(String userId) {
        User user = userMapper.selectById(userId);
        if(user == null || !"1".equals(user.getRoleId())){
            throw new BusinessException("无权限");
        }
        List<UserVO> result = new ArrayList<>();
        for (User user1 : userMapper.selectList(null)) {
            UserVO userVO = entityToUserVO(user1);
            result.add(userVO);
        }

        return result;
    }

    @Override
    public void banNickname(String userId) {
        User user = userMapper.selectById(userId);
        user.setNickname(user.getUsername());
        userMapper.updateById(user);
    }

    @Override
    public UserVO getUserInfo(String userId) {
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }
        UserVO userVO = entityToUserVO(user);

        userVO.setRoleName(roleMapper.getRoleNameById(user.getRoleId()));

        return userVO;
    }

    @Override
    public PageResult<UserVO> getUserList(int pageNum, int pageSize) {
        Page<User> page = new Page<>(pageNum, pageSize);
        IPage<User> userIPage = userMapper.selectPage(page, null);

        List<UserVO> list = userIPage.getRecords().stream().map(this::entityToUserVO).toList();
        return new PageResult<>(list, userIPage.getTotal(), userIPage.getCurrent(), userIPage.getSize(), userIPage.getPages());
    }

    @Override
    public void banUser(String userId) {
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }

        if(user.getStatus() == 1){
            user.setStatus(0);
        }else{
            user.setStatus(1);
        }
        userMapper.updateById(user);
    }

    @Override
    public void resetNickname(String userId) {
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setNickname(user.getUsername());
        userMapper.updateById(user);
    }

    @Override
    public List<RoleVO> getRoleList() {
        return roleMapper.selectList(null).stream().map(e -> {
            RoleVO roleVO = new RoleVO();
            roleVO.setId(e.getId());
            roleVO.setRoleName(e.getRoleName());
            return roleVO;
        }).toList();
    }

    @Override
    public void updateRole(String userId, String roleId) {
        userMapper.updateRole(userId, roleId);
    }


}

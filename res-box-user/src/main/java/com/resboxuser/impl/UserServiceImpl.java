package com.resboxuser.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.resboxcommon.exception.BusinessException;
import com.resboxcommon.utils.RedisUtil;
import com.resboxcommon.utils.TrieUtil;
import com.resboxuser.entity.User;
import com.resboxcommon.utils.BcryptUtil;
import com.resboxcommon.utils.TokenUtil;
import com.resboxuser.mapper.RoleMapper;
import com.resboxuser.mapper.UserMapper;


import dto.ReviewMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.stereotype.Service;
import result.PageResult;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import user.service.UserService;
import user.vo.RoleVO;
import user.vo.UserVO;


import java.util.List;
import java.util.UUID;

import static com.resboxcommon.constant.RabbitMQConstant.*;
import static com.resboxcommon.constant.RedisConstant.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    private final StringRedisTemplate redisTemplate;
    private final RabbitTemplate rabbitTemplate;

    private final ObjectMapper objectMapper;

    // 用户实体转用户VO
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

    // 登录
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

        // 4. 生成新token
        String newToken = TokenUtil.createToken();

        // 5. 存入redis
        Expiration expiration = Expiration.seconds(TOKEN_EXP);

        redisTemplate.opsForValue().set(USER_ID_KEY+newToken, user.getId(), expiration);
        redisTemplate.opsForValue().set(USER_ROLE_KEY + user.getId(), user.getRoleId(), expiration);

        // 6. 返回新token
        return newToken;
    }

    // 注册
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

    // 更新昵称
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

        // 5. 更新昵称
        user.setNickname(nickname);
        userMapper.updateById(user);

        // 6. 删除缓存
        redisTemplate.delete(USER_INFO_KEY + userId);

        // 7. 发送MQ消息，进行AI审核
        ReviewMessageDTO reviewMessageDTO = new ReviewMessageDTO();
        reviewMessageDTO.setId(UUID.randomUUID().toString());
        reviewMessageDTO.setTargetId(userId);
        reviewMessageDTO.setContent(nickname);
        reviewMessageDTO.setType(1);

        rabbitTemplate.convertAndSend(DIRECT_EXCHANGE, REVIEW_ROUTING_KEY, reviewMessageDTO,new CorrelationData(UUID.randomUUID().toString()));
    }

    // 更新密码
    @Override
    public void updatePassword(String userId, String oldPassword, String newPassword) {
        // 1. 简单参数校验（防止空/空白账号密码）
        User user = userMapper.selectById(userId);
        if(user == null) {
            throw new BusinessException("用户不存在");
        }

        // 2. 判断旧密码是否正确
        if(!oldPassword.equals(user.getPassword())){
            throw new BusinessException("密码错误");
        }

        // 3. 更新密码
        user.setPassword(newPassword);
        userMapper.updateById(user);
    }

    // 登出
    @Override
    public void logout(String token) {
        // 1. 从token中获取用户id
        String userId = TokenUtil.getUserId(token);
        // 2. 删除redis缓存
        redisTemplate.delete(USER_ID_KEY + token);
        redisTemplate.delete(USER_ROLE_KEY + userId);
    }

    // 管理员登录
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

        return login(username, password);

    }

    // 获取用户信息
    @Override
    public UserVO getUserInfo(String userId) {
        User user = RedisUtil.getCacheString(USER_INFO_KEY, userId, User.class, userMapper::selectById);
        return entityToUserVO(user);
    }

    // 获取用户列表
    @Override
    public PageResult<UserVO> getUserList(int pageNum, int pageSize) {
        // 1. 分页查询用户列表
        Page<User> page = new Page<>(pageNum, pageSize);
        IPage<User> userIPage = userMapper.selectPage(page, null);

        // 2. 转换用户列表
        List<UserVO> list = userIPage.getRecords().stream().map(this::entityToUserVO).toList();
        return new PageResult<>(list, userIPage.getTotal(), userIPage.getCurrent(), userIPage.getSize(), userIPage.getPages());
    }

    // 禁用用户
    @Override
    public void banUser(String userId) {
        // 1. 修改用户状态
        userMapper.changeStatus(userId);
        // 2. 删除缓存
        redisTemplate.delete(USER_INFO_KEY + userId);
    }

    // 重置昵称
    @Override
    public void resetNickname(String userId) {
        // 1. 修改用户昵称
        userMapper.resetNickname(userId);
        // 2. 删除缓存
        redisTemplate.delete(USER_INFO_KEY + userId);
    }

    // 获取角色列表
    @Override
    public List<RoleVO> getRoleList() {
        return roleMapper.selectList(null).stream().map(e -> {
            RoleVO roleVO = new RoleVO();
            roleVO.setId(e.getId());
            roleVO.setRoleName(e.getRoleName());
            return roleVO;
        }).toList();
    }

    // 更新用户角色
    @Override
    public void updateRole(String userId, String roleId) {
        // 1. 修改用户角色
        userMapper.updateRole(userId, roleId);
        // 2. 删除缓存
        redisTemplate.delete(USER_ROLE_KEY + userId);
    }


}

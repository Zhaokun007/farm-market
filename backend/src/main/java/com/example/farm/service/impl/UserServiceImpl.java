package com.example.farm.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.farm.common.BusinessException;
import com.example.farm.common.PageResult;
import com.example.farm.common.ResultCode;
import com.example.farm.dto.LoginDTO;
import com.example.farm.dto.RegisterDTO;
import com.example.farm.dto.UpdateInfoDTO;
import com.example.farm.dto.UpdatePasswordDTO;
import com.example.farm.entity.User;
import com.example.farm.mapper.UserMapper;
import com.example.farm.service.UserService;
import com.example.farm.utils.JwtUtil;
import com.example.farm.vo.LoginVO;
import com.example.farm.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private static final int MAX_PAGE_SIZE = 100;

    @Resource
    private JwtUtil jwtUtil;

    // ==================== 注册 ====================
    /** 注册：校验角色与账号唯一，BCrypt 加密密码后入库。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(RegisterDTO dto) {
        // 1. 角色只能是 farmer / buyer，不允许注册成 admin
        if (!"farmer".equals(dto.getRole()) && !"buyer".equals(dto.getRole())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "角色只能是农户或买家");
        }

        // 账号统一去掉首尾空格，避免出现 “ abc ” 和 “abc” 两个账号
        String username = StrUtil.trim(dto.getUsername());

        // 2. 账号唯一校验
        Long count = baseMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "账号已存在，请更换");
        }

        // 3. 组装并加密密码
        User user = new User();
        user.setUsername(username);
        user.setPassword(BCrypt.hashpw(dto.getPassword()));
        user.setName(username);
        user.setPhone(dto.getPhone());
        user.setRole(dto.getRole());
        user.setStatus(1);
        try {
            baseMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册同名账号时由唯一索引兜底
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "账号已存在，请更换");
        }
        log.info("用户注册成功：id={}, username={}, role={}", user.getId(), username, dto.getRole());
    }

    // ==================== 登录 ====================
    /** 登录：校验账号密码与封禁状态，签发 token 并更新最后登录时间。 */
    @Override
    public LoginVO login(LoginDTO dto) {
        User user = baseMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, StrUtil.trim(dto.getUsername())));

        // 账号不存在和密码错误统一提示，防止账号枚举
        if (user == null || !BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "账号或密码错误");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "账号已被封禁，请联系管理员");
        }

        // 生成 token
        String token = jwtUtil.createToken(user.getId(), user.getRole());

        // 更新最后登录时间（只更新这一个字段），并同步到返回对象，避免响应里是上一次登录时间
        LocalDateTime loginTime = LocalDateTime.now();
        User update = new User();
        update.setId(user.getId());
        update.setLastLoginTime(loginTime);
        baseMapper.updateById(update);
        user.setLastLoginTime(loginTime);

        // 返回 token + 用户信息
        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setUser(toUserVO(user));
        log.info("用户登录成功：id={}, username={}, role={}", user.getId(), user.getUsername(), user.getRole());
        return vo;
    }

    // ==================== 查个人信息 ====================
    /** 查询用户信息，不存在抛 404。 */
    @Override
    public UserVO getInfo(Integer userId) {
        User user = baseMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        return toUserVO(user);
    }

    // ==================== 修改个人信息 ====================
    /** 按需更新昵称、手机号、头像，未传字段保持不变。 */
    @Override
    public void updateInfo(Integer userId, UpdateInfoDTO dto) {
        LambdaUpdateWrapper<User> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(User::getId, userId);

        // 只更新传了值的字段，没传的不动
        if (StrUtil.isNotBlank(dto.getName())) {
            wrapper.set(User::getName, dto.getName());
        }
        if (StrUtil.isNotBlank(dto.getPhone())) {
            wrapper.set(User::getPhone, dto.getPhone());
        }
        if (StrUtil.isNotBlank(dto.getAvatar())) {
            wrapper.set(User::getAvatar, dto.getAvatar());
        }

        // 一个字段都没传，直接返回，避免执行空 update
        if (wrapper.getSqlSet() == null || wrapper.getSqlSet().isEmpty()) {
            return;
        }
        baseMapper.update(null, wrapper);
    }

    // ==================== 修改密码 ====================
    /** 修改密码：校验原密码，且新旧密码不能相同。 */
    @Override
    public void updatePassword(Integer userId, UpdatePasswordDTO dto) {
        User user = baseMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }

        if (!BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "原密码错误");
        }
        if (dto.getOldPassword().equals(dto.getNewPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "新密码不能与原密码相同");
        }

        User update = new User();
        update.setId(userId);
        update.setPassword(BCrypt.hashpw(dto.getNewPassword()));
        baseMapper.updateById(update);
    }

    // ==================== 管理员：用户分页列表 ====================
    /** 管理员分页查询用户，支持角色和关键字筛选。 */
    @Override
    public PageResult<UserVO> adminList(Integer pageNum, Integer pageSize, String role, String keyword) {
        // 页码和每页条数做兜底：避免 pageNum<=0 或 pageSize 过大拖垮查询
        int current = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        Page<User> page = new Page<>(current, size);

        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(role)) {
            wrapper.eq(User::getRole, role);
        }
        if (StrUtil.isNotBlank(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(User::getUsername, kw)
                    .or().like(User::getName, kw)
                    .or().like(User::getPhone, kw));
        }
        // create_time 相同秒内可能重复，追加 id 倒序保证分页顺序稳定
        wrapper.orderByDesc(User::getCreateTime).orderByDesc(User::getId);

        Page<User> result = baseMapper.selectPage(page, wrapper);
        List<UserVO> records = result.getRecords().stream()
                .map(this::toUserVO)
                .collect(Collectors.toList());
        return new PageResult<>(result.getTotal(), records);
    }

    // ==================== 管理员：封禁 / 解封 ====================
    /** 封禁或解封用户：不能操作自己和管理员账号。 */
    @Override
    public void updateStatus(Integer adminId, Integer userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "状态值只能是0或1");
        }
        if (java.util.Objects.equals(adminId, userId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "不能封禁自己");
        }

        User user = baseMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        if ("admin".equals(user.getRole())) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "不能封禁管理员账号");
        }

        User update = new User();
        update.setId(userId);
        update.setStatus(status);
        baseMapper.updateById(update);
        log.info("管理员 {} 将用户 {}({}) 状态改为 {}", adminId, userId, user.getUsername(), status);
    }

    // ==================== 工具：Entity 转 VO（去掉密码） ====================
    /** 用户实体转 VO，不包含密码字段。 */
    private UserVO toUserVO(User user) {
        UserVO vo = new UserVO();
        BeanUtil.copyProperties(user, vo);
        return vo;
    }
}

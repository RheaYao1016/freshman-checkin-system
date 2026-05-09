package com.freshman.checkin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.freshman.checkin.common.Result;
import com.freshman.checkin.dto.AuthUserInfo;
import com.freshman.checkin.dto.ActivateRequest;
import com.freshman.checkin.dto.ActivateResponse;
import com.freshman.checkin.dto.LoginRequest;
import com.freshman.checkin.dto.LoginResponse;
import com.freshman.checkin.entity.Student;
import com.freshman.checkin.entity.SysUser;
import com.freshman.checkin.exception.BusinessException;
import com.freshman.checkin.common.ResultCode;
import com.freshman.checkin.service.StudentService;
import com.freshman.checkin.service.SysUserService;
import com.freshman.checkin.util.JwtUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 认证控制器。无需登录即可访问(/api/auth/**)。
 * 负责：1) 登录(支持用户名/学号/录取编号) 2) 新生账号激活 3) 获取当前用户信息
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserService sysUserService;
    private final StudentService studentService;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthController(SysUserService sysUserService, StudentService studentService, JwtUtil jwtUtil) {
        this.sysUserService = sysUserService;
        this.studentService = studentService;
        this.jwtUtil = jwtUtil;
    }

    // KEYWORD: 登录Login JWT签发 BCrypt密码验证 三方式登录(用户名/学号/录取编号)
    @PostMapping("/login")
    public Result<LoginResponse> login(@Validated @RequestBody LoginRequest request) {
        SysUser user = findUserByLoginIdentifier(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Username or password is incorrect");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前账号已被禁用");
        }
        user.setLastLoginTime(LocalDateTime.now());
        sysUserService.updateById(user);
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        LoginResponse response = LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .build();
        return Result.success(response);
    }

    // KEYWORD: 激活activate 新生账号激活 录取编号校验 姓名身份证校验 用户名唯一性
    @PostMapping("/activate")
    public Result<ActivateResponse> activate(@Validated @RequestBody ActivateRequest request) {
        if (!Objects.equals(request.getPassword(), request.getConfirmPassword())) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "两次输入的密码不一致");
        }

        Student student = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getAdmissionNo, request.getAdmissionNo())
                .last("LIMIT 1"));
        if (student == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "未找到录取信息，请联系管理员");
        }
        if (!Objects.equals(student.getName(), request.getName()) || !matchesIdCardLast6(student.getIdCard(), request.getIdCardLast6())) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "身份校验失败");
        }
        if (student.getUserId() == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "当前录取信息尚未完成账号建档，请联系管理员");
        }

        SysUser user = sysUserService.getById(student.getUserId());
        if (user == null) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "当前录取信息尚未完成账号建档，请联系管理员");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前账号已被禁用");
        }
        if (isActivated(user, student)) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "账号已激活，请直接登录或联系管理员重置密码");
        }

        ensureLoginIdentifierAvailable(request.getUsername(), user.getId(), student.getId());

        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRealName(student.getName());
        sysUserService.updateById(user);

        return Result.success(ActivateResponse.builder()
                .username(user.getUsername())
                .realName(user.getRealName())
                .build());
    }

    @GetMapping("/me")
    public Result<AuthUserInfo> me(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Missing or invalid Authorization header");
        }
        String token = authHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Invalid or expired token");
        }
        AuthUserInfo userInfo = AuthUserInfo.builder()
                .userId(jwtUtil.getUserId(token))
                .username(jwtUtil.getUsername(token))
                .role(jwtUtil.getRole(token))
                .build();
        return Result.success(userInfo);
    }

    // KEYWORD: 三方式登录查找 用户名/录取编号/学号 findUserByLoginIdentifier
    private SysUser findUserByLoginIdentifier(String identifier) {
        SysUser user = sysUserService.getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, identifier)
                .last("LIMIT 1"));
        if (user != null) {
            return user;
        }

        Student byAdmissionNo = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getAdmissionNo, identifier)
                .last("LIMIT 1"));
        if (byAdmissionNo != null && byAdmissionNo.getUserId() != null) {
            return sysUserService.getById(byAdmissionNo.getUserId());
        }

        Student byStudentNo = studentService.getOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, identifier)
                .last("LIMIT 1"));
        if (byStudentNo != null && byStudentNo.getUserId() != null) {
            return sysUserService.getById(byStudentNo.getUserId());
        }
        return null;
    }

    private boolean matchesIdCardLast6(String idCard, String idCardLast6) {
        return StringUtils.hasText(idCard)
                && StringUtils.hasText(idCardLast6)
                && idCard.length() >= 6
                && idCard.substring(idCard.length() - 6).equals(idCardLast6);
    }

    private boolean isActivated(SysUser user, Student student) {
        return StringUtils.hasText(user.getUsername()) && !Objects.equals(user.getUsername(), student.getAdmissionNo());
    }

    private void ensureLoginIdentifierAvailable(String username, Long excludeUserId, Long studentId) {
        LambdaQueryWrapper<SysUser> userWrapper = new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username);
        if (excludeUserId != null) {
            userWrapper.ne(SysUser::getId, excludeUserId);
        }
        if (sysUserService.count(userWrapper) > 0) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "登录账号已存在");
        }

        LambdaQueryWrapper<Student> admissionWrapper = new LambdaQueryWrapper<Student>().eq(Student::getAdmissionNo, username);
        if (studentId != null) {
            admissionWrapper.ne(Student::getId, studentId);
        }
        if (studentService.count(admissionWrapper) > 0) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "登录账号不能与其他学生录取编号重复");
        }

        LambdaQueryWrapper<Student> studentNoWrapper = new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, username);
        if (studentId != null) {
            studentNoWrapper.ne(Student::getId, studentId);
        }
        if (studentService.count(studentNoWrapper) > 0) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "登录账号不能与其他学生学号重复");
        }
    }
}

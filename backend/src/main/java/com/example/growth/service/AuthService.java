package com.example.growth.service;

import com.example.growth.common.ApiException;
import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.entity.AppUser;
import com.example.growth.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Pattern USERNAME_PATTERN =
            Pattern.compile("^[\\w\\u4e00-\\u9fa5]{3,20}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @Transactional
    public Responses.UserView register(
            Requests.AuthInput input,
            HttpServletRequest request,
            HttpServletResponse response) {
        String username = validateUsername(input == null ? null : input.username());
        String password = validatePassword(input == null ? null : input.password());
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw ApiException.badRequest("该用户名已被注册");
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        userRepository.save(user);

        return authenticateAndStartSession(username, password, request, response);
    }

    public Responses.UserView login(
            Requests.AuthInput input,
            HttpServletRequest request,
            HttpServletResponse response) {
        String username = input == null || input.username() == null ? "" : input.username().trim();
        String password = input == null || input.password() == null ? "" : input.password();
        if (username.isEmpty() || password.isEmpty()) {
            throw ApiException.badRequest("请输入用户名和密码");
        }
        return authenticateAndStartSession(username, password, request, response);
    }

    private Responses.UserView authenticateAndStartSession(
            String username,
            String password,
            HttpServletRequest request,
            HttpServletResponse response) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password));
        } catch (AuthenticationException exception) {
            throw new ApiException(401, "用户名或密码不正确");
        }

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        securityContextRepository.saveContext(context, request, response);

        AppUser user = userRepository.findByUsernameIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ApiException(401, "用户名或密码不正确"));
        return new Responses.UserView(user.getId(), user.getUsername());
    }

    private String validateUsername(String value) {
        String username = value == null ? "" : value.trim();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw ApiException.badRequest("用户名需为 3-20 位字母、数字、下划线或中文");
        }
        return username;
    }

    private String validatePassword(String value) {
        String password = value == null ? "" : value;
        if (password.length() < 6 || password.length() > 32) {
            throw ApiException.badRequest("密码长度需为 6-32 位");
        }
        return password;
    }
}

package com.example.growth.controller;

import com.example.growth.dto.Requests;
import com.example.growth.dto.Responses;
import com.example.growth.entity.AppUser;
import com.example.growth.service.AuthService;
import com.example.growth.service.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;

    public AuthController(AuthService authService, CurrentUserService currentUserService) {
        this.authService = authService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/register")
    public Responses.UserView register(
            @RequestBody Requests.AuthInput input,
            HttpServletRequest request,
            HttpServletResponse response) {
        return authService.register(input, request, response);
    }

    @PostMapping("/login")
    public Responses.UserView login(
            @RequestBody Requests.AuthInput input,
            HttpServletRequest request,
            HttpServletResponse response) {
        return authService.login(input, request, response);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    @GetMapping("/me")
    public Responses.UserView me() {
        AppUser user = currentUserService.requireUser();
        return new Responses.UserView(user.getId(), user.getUsername());
    }
}

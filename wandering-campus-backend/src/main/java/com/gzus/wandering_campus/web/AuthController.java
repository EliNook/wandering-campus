package com.gzus.wandering_campus.web;

import com.gzus.wandering_campus.dto.AccountResponse;
import com.gzus.wandering_campus.dto.LoginResponse;
import com.gzus.wandering_campus.dto.LoginRequest;
import com.gzus.wandering_campus.dto.RegisterRequest;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.repository.AccountRepository;
import com.gzus.wandering_campus.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（api.md「认证与账号」模块）：注册、登录、当前用户、退出。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AccountRepository accountRepository;

    public AuthController(AuthService authService, AccountRepository accountRepository) {
        this.authService = authService;
        this.accountRepository = accountRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<AccountResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.identifier(), request.password());
    }

    @GetMapping("/me")
    public AccountResponse me(@AuthenticationPrincipal Account account) {
        return AccountResponse.from(account);
    }

    /** 无状态退出：返回 204 无响应体，客户端负责清除本地 token。 */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().build();
    }
}

package com.gzus.wandering_campus.service;

import com.gzus.wandering_campus.dto.AccountResponse;
import com.gzus.wandering_campus.dto.LoginResponse;
import com.gzus.wandering_campus.dto.RegisterRequest;
import com.gzus.wandering_campus.entity.Account;
import com.gzus.wandering_campus.exception.DuplicateEmailException;
import com.gzus.wandering_campus.exception.DuplicateUsernameException;
import com.gzus.wandering_campus.exception.InvalidCredentialsException;
import com.gzus.wandering_campus.repository.AccountRepository;
import com.gzus.wandering_campus.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 注册与登录业务：校验、查重、BCrypt 摘要存储、JWT 签发。
 */
@Service
public class AuthService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AccountRepository accountRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AccountResponse register(RegisterRequest request) {
        String identifier = request.identifier().trim();
        Account account = IdentifierValidator.isEmail(identifier)
                ? registerByEmail(identifier, request.password())
                : registerByUsername(identifier, request.password());
        return AccountResponse.from(account);
    }

    private Account registerByEmail(String email, String password) {
        if (accountRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }
        Account account = new Account();
        account.setEmail(email);
        account.setUsername(deriveUsername(email));
        account.setPasswordHash(passwordEncoder.encode(password));
        return accountRepository.save(account);
    }

    private Account registerByUsername(String username, String password) {
        if (!IdentifierValidator.isValidUsername(username)) {
            throw new IllegalArgumentException("用户名须为 2–32 字符且不含空格");
        }
        if (accountRepository.existsByUsername(username)) {
            throw new DuplicateUsernameException(username);
        }
        Account account = new Account();
        account.setUsername(username);
        account.setPasswordHash(passwordEncoder.encode(password));
        return accountRepository.save(account);
    }

    /** 邮箱注册时用户名由邮箱前缀派生，冲突时追加数字后缀（对应 api.md）。 */
    private String deriveUsername(String email) {
        String base = email.substring(0, email.indexOf('@'));
        String username = base;
        int suffix = 1;
        while (accountRepository.existsByUsername(username)) {
            suffix++;
            username = base + suffix;
        }
        return username;
    }

    public LoginResponse login(String identifier, String password) {
        String id = identifier.trim();
        Account account = accountRepository.findByUsername(id)
                .or(() -> accountRepository.findByEmail(id))
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(password, account.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        String token = jwtService.generateToken(account);
        return new LoginResponse(AccountResponse.from(account), token);
    }
}

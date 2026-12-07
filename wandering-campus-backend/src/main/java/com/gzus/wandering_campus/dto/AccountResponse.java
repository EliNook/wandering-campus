package com.gzus.wandering_campus.dto;

import com.gzus.wandering_campus.entity.Account;

/**
 * 对外公开的用户信息，不含密码或摘要（对应 api.md 的 Account 模型）。
 */
public record AccountResponse(Long id, String username, String email, String createdAt) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getUsername(),
                account.getEmail(), account.getCreatedAt().toString());
    }
}

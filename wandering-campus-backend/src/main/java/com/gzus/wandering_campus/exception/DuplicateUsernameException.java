package com.gzus.wandering_campus.exception;

/** 用户名已存在。 */
public class DuplicateUsernameException extends RuntimeException {
    public DuplicateUsernameException(String username) {
        super("用户名已存在: " + username);
    }
}

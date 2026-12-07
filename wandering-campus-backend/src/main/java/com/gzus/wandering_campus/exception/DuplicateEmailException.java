package com.gzus.wandering_campus.exception;

/** 邮箱已被注册。 */
public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String email) {
        super("邮箱已注册: " + email);
    }
}

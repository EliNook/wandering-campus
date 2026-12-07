package com.gzus.wandering_campus.exception;

/** 用户名、邮箱或密码错误。 */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("用户名、邮箱或密码错误");
    }
}

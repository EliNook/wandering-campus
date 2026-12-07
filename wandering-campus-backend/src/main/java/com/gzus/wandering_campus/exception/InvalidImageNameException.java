package com.gzus.wandering_campus.exception;

/** 图片名称非法：空、超长或包含斜杠/控制字符。 */
public class InvalidImageNameException extends RuntimeException {

    public InvalidImageNameException(String message) {
        super(message);
    }
}

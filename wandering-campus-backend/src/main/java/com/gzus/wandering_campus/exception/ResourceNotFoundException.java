package com.gzus.wandering_campus.exception;

/** 请求的资源不存在（通用 404）。 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException() {
        super("资源不存在");
    }
}

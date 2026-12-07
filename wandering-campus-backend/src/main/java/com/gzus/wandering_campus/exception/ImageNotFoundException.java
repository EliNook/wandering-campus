package com.gzus.wandering_campus.exception;

/** 图片不存在或不属于当前用户（两者返回同一错误，避免探测他人图片）。 */
public class ImageNotFoundException extends RuntimeException {

    public ImageNotFoundException() {
        super("图片不存在");
    }
}

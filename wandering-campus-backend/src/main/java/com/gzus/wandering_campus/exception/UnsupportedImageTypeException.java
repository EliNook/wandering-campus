package com.gzus.wandering_campus.exception;

/** 文件头魔数不是 PNG/JPEG/WebP。 */
public class UnsupportedImageTypeException extends RuntimeException {

    public UnsupportedImageTypeException() {
        super("仅支持 PNG、JPEG、WebP 图片");
    }
}

package com.gzus.wandering_campus.exception;

/** 图片超过 5 MiB 上限。 */
public class FileTooLargeException extends RuntimeException {

    public FileTooLargeException() {
        super("图片大小超过 5 MiB 上限");
    }
}

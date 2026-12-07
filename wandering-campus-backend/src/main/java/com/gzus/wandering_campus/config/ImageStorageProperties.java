package com.gzus.wandering_campus.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 图片存储配置：目录可由环境变量 IMAGE_STORAGE_DIR 覆盖，默认 ./uploads。
 */
@ConfigurationProperties(prefix = "image.storage")
public class ImageStorageProperties {

    /** 落盘根目录。 */
    private String dir = "./uploads";

    public String getDir() {
        return dir;
    }

    public void setDir(String dir) {
        this.dir = dir;
    }
}

package com.gzus.wandering_campus.web;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 供安全过滤器等非 MVC 层复用的 ObjectMapper。
 */
public final class ObjectMapperHolder {

    public static final ObjectMapper MAPPER = new ObjectMapper();

    private ObjectMapperHolder() {
    }
}

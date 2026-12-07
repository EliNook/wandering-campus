package com.gzus.wandering_campus.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "identifier 不能为空") String identifier,
        @NotBlank(message = "password 不能为空") String password) {
}

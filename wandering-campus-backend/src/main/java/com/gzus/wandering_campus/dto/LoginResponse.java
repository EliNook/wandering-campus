package com.gzus.wandering_campus.dto;

public record LoginResponse(AccountResponse user, String token) {
}

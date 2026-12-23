package com.bankcore.dto.response;

public record LoginResponse(String accessToken,String tokenType,Long expiresIn) {
}

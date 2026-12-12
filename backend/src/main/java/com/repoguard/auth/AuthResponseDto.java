package com.repoguard.auth;

import com.repoguard.user.UserDto;

public record AuthResponseDto(
        String accessToken,
        long expiresInSeconds,
        UserDto user
) {
}

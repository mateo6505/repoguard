package com.repoguard.user;

import com.repoguard.contract.Role;
import java.util.UUID;

public record UserDto(
        UUID id,
        String email,
        String displayName,
        Role role
) {
    public static UserDto from(UserEntity user) {
        return new UserDto(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole());
    }
}

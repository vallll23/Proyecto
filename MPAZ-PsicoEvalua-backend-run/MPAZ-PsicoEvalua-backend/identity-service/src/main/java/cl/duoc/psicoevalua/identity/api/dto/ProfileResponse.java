package cl.duoc.psicoevalua.identity.api.dto;

import cl.duoc.psicoevalua.identity.domain.UserRole;

public record ProfileResponse(
        Long id,
        String name,
        String email,
        UserRole role
) {
}

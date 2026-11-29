package cl.duoc.psicoevalua.evaluation.api.dto;

import jakarta.validation.constraints.NotBlank;

public record RedeemCodeRequest(@NotBlank String code) {
}

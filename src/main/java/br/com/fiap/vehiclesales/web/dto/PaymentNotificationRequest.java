package br.com.fiap.vehiclesales.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record PaymentNotificationRequest(
        @Schema(description = "PAID (pagamento efetuado) ou CANCELED (pagamento cancelado)", example = "PAID")
        @NotNull PaymentStatus status) {

    public enum PaymentStatus {
        PAID,
        CANCELED
    }
}

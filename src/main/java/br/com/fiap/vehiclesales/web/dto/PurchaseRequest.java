package br.com.fiap.vehiclesales.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.validator.constraints.br.CPF;

public record PurchaseRequest(
        @NotNull UUID vehicleId,
        @Schema(example = "529.982.247-25") @NotBlank @CPF(message = "CPF inválido") String buyerCpf,
        @Schema(description = "Data da venda (YYYY-MM-DD). Se omitida, usa a data atual.", example = "2026-12-11")
        LocalDate saleDate) {
}

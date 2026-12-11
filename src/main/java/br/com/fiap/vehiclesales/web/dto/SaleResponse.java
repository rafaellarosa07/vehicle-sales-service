package br.com.fiap.vehiclesales.web.dto;

import br.com.fiap.vehiclesales.domain.Sale;
import br.com.fiap.vehiclesales.domain.SaleStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SaleResponse(UUID id, UUID vehicleId, String buyerCpf, LocalDate saleDate, BigDecimal price,
                           UUID paymentCode, SaleStatus status, VehicleResponse vehicle) {

    public static SaleResponse from(Sale sale) {
        return new SaleResponse(sale.getId(), sale.getVehicle().getId(), sale.getBuyerCpf(), sale.getSaleDate(),
                sale.getPrice(), sale.getPaymentCode(), sale.getStatus(), VehicleResponse.from(sale.getVehicle()));
    }
}

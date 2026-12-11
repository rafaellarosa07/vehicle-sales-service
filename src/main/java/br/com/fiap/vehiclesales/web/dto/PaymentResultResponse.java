package br.com.fiap.vehiclesales.web.dto;

import br.com.fiap.vehiclesales.domain.Sale;
import br.com.fiap.vehiclesales.domain.SaleStatus;
import br.com.fiap.vehiclesales.domain.VehicleStatus;
import java.util.UUID;

public record PaymentResultResponse(UUID saleId, UUID paymentCode, SaleStatus status, UUID vehicleId,
                                    VehicleStatus vehicleStatus) {

    public static PaymentResultResponse from(Sale sale) {
        return new PaymentResultResponse(sale.getId(), sale.getPaymentCode(), sale.getStatus(),
                sale.getVehicle().getId(), sale.getVehicle().getStatus());
    }
}

package br.com.fiap.vehiclesales.web.dto;

import br.com.fiap.vehiclesales.domain.Sale;
import br.com.fiap.vehiclesales.domain.Vehicle;
import br.com.fiap.vehiclesales.domain.VehicleStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SoldVehicleResponse(UUID id, String brand, String model, Integer year, String color,
                                  BigDecimal price, VehicleStatus status, SaleInfo sale) {

    public record SaleInfo(UUID id, String buyerCpf, LocalDate saleDate, UUID paymentCode) {
    }

    public static SoldVehicleResponse from(Sale sale) {
        Vehicle vehicle = sale.getVehicle();
        return new SoldVehicleResponse(vehicle.getId(), vehicle.getBrand(), vehicle.getModel(), vehicle.getYear(),
                vehicle.getColor(), sale.getPrice(), vehicle.getStatus(),
                new SaleInfo(sale.getId(), sale.getBuyerCpf(), sale.getSaleDate(), sale.getPaymentCode()));
    }
}

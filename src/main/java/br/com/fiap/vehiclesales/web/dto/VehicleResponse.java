package br.com.fiap.vehiclesales.web.dto;

import br.com.fiap.vehiclesales.domain.Vehicle;
import br.com.fiap.vehiclesales.domain.VehicleStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record VehicleResponse(UUID id, String brand, String model, Integer year, String color,
                              BigDecimal price, VehicleStatus status) {

    public static VehicleResponse from(Vehicle vehicle) {
        return new VehicleResponse(vehicle.getId(), vehicle.getBrand(), vehicle.getModel(), vehicle.getYear(),
                vehicle.getColor(), vehicle.getPrice(), vehicle.getStatus());
    }
}

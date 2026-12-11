package br.com.fiap.vehiclesales.web;

import br.com.fiap.vehiclesales.service.SaleService;
import br.com.fiap.vehiclesales.service.VehicleService;
import br.com.fiap.vehiclesales.web.dto.PurchaseRequest;
import br.com.fiap.vehiclesales.web.dto.SaleResponse;
import br.com.fiap.vehiclesales.web.dto.SoldVehicleResponse;
import br.com.fiap.vehiclesales.web.dto.VehicleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints públicos (consumidos pelo frontend): listagens e compra de veículos. */
@RestController
@Tag(name = "Vendas", description = "Listagem de veículos e compra")
public class SalesController {

    private final VehicleService vehicleService;
    private final SaleService saleService;

    public SalesController(VehicleService vehicleService, SaleService saleService) {
        this.vehicleService = vehicleService;
        this.saleService = saleService;
    }

    @GetMapping("/vehicles/available")
    @Operation(summary = "Lista veículos à venda, ordenados por preço (mais barato primeiro)")
    public List<VehicleResponse> listAvailable() {
        return vehicleService.listAvailable();
    }

    @GetMapping("/vehicles/sold")
    @Operation(summary = "Lista veículos vendidos, ordenados por preço (mais barato primeiro)")
    public List<SoldVehicleResponse> listSold() {
        return vehicleService.listSold();
    }

    @PostMapping("/sales")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Efetua a venda de um veículo (CPF do comprador e data da venda); devolve o código de pagamento")
    public SaleResponse purchase(@Valid @RequestBody PurchaseRequest request) {
        return saleService.purchase(request);
    }

    @GetMapping("/sales/{id}")
    @Operation(summary = "Consulta uma venda")
    public SaleResponse findSale(@PathVariable UUID id) {
        return saleService.findById(id);
    }
}

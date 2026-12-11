package br.com.fiap.vehiclesales.web;

import br.com.fiap.vehiclesales.service.SaleService;
import br.com.fiap.vehiclesales.service.VehicleService;
import br.com.fiap.vehiclesales.service.VehicleService.UpsertResult;
import br.com.fiap.vehiclesales.web.dto.PaymentNotificationRequest;
import br.com.fiap.vehiclesales.web.dto.PaymentResultResponse;
import br.com.fiap.vehiclesales.web.dto.VehicleRequest;
import br.com.fiap.vehiclesales.web.dto.VehicleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints internos: chamados somente pelo serviço principal (vehicle-core-service) via HTTP,
 * protegidos pelo header X-Internal-Token.
 */
@RestController
@RequestMapping("/internal")
@Tag(name = "Interno", description = "Integração com o serviço principal (header X-Internal-Token)")
public class InternalController {

    private final VehicleService vehicleService;
    private final SaleService saleService;

    public InternalController(VehicleService vehicleService, SaleService saleService) {
        this.vehicleService = vehicleService;
        this.saleService = saleService;
    }

    @PutMapping("/vehicles/{id}")
    @Operation(summary = "Sincroniza (cria/atualiza) um veículo cadastrado no serviço principal")
    public ResponseEntity<VehicleResponse> upsertVehicle(@PathVariable UUID id,
                                                         @Valid @RequestBody VehicleRequest request) {
        UpsertResult result = vehicleService.upsert(id, request);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.vehicle());
    }

    @PostMapping("/payments/{paymentCode}")
    @Operation(summary = "Aplica o resultado de um pagamento (PAID ou CANCELED)")
    public PaymentResultResponse processPayment(@PathVariable UUID paymentCode,
                                                @Valid @RequestBody PaymentNotificationRequest request) {
        return saleService.processPayment(paymentCode, request.status());
    }
}

package br.com.fiap.vehiclesales.service;

import br.com.fiap.vehiclesales.domain.SaleStatus;
import br.com.fiap.vehiclesales.domain.Vehicle;
import br.com.fiap.vehiclesales.domain.VehicleStatus;
import br.com.fiap.vehiclesales.exception.BusinessException;
import br.com.fiap.vehiclesales.repository.SaleRepository;
import br.com.fiap.vehiclesales.repository.VehicleRepository;
import br.com.fiap.vehiclesales.web.dto.SoldVehicleResponse;
import br.com.fiap.vehiclesales.web.dto.VehicleRequest;
import br.com.fiap.vehiclesales.web.dto.VehicleResponse;
import java.time.Clock;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final SaleRepository saleRepository;
    private final Clock clock;

    public VehicleService(VehicleRepository vehicleRepository, SaleRepository saleRepository, Clock clock) {
        this.vehicleRepository = vehicleRepository;
        this.saleRepository = saleRepository;
        this.clock = clock;
    }

    public record UpsertResult(VehicleResponse vehicle, boolean created) {
    }

    /** Cria ou atualiza a projeção do veículo (chamado pelo serviço principal via HTTP). */
    @Transactional
    public UpsertResult upsert(UUID id, VehicleRequest request) {
        int maxYear = Year.now(clock).getValue() + 1;
        if (request.year() > maxYear) {
            throw BusinessException.badRequest("Ano do veículo não pode ser maior que " + maxYear);
        }

        Optional<Vehicle> existing = vehicleRepository.findById(id);
        if (existing.isEmpty()) {
            Vehicle created = vehicleRepository.save(new Vehicle(id, request.brand(), request.model(),
                    request.year(), request.color(), request.price()));
            return new UpsertResult(VehicleResponse.from(created), true);
        }

        Vehicle vehicle = existing.get();
        if (!vehicle.isAvailable()) {
            String reason = vehicle.getStatus() == VehicleStatus.SOLD ? "já foi vendido" : "possui venda em andamento";
            throw BusinessException.conflict("Veículo " + reason + " e não pode ser editado");
        }
        vehicle.update(request.brand(), request.model(), request.year(), request.color(), request.price());
        return new UpsertResult(VehicleResponse.from(vehicle), false);
    }

    /** Veículos à venda, do mais barato para o mais caro. */
    @Transactional(readOnly = true)
    public List<VehicleResponse> listAvailable() {
        return vehicleRepository.findByStatusOrderByPriceAscCreatedAtAsc(VehicleStatus.AVAILABLE).stream()
                .map(VehicleResponse::from)
                .toList();
    }

    /** Veículos vendidos (pagamento confirmado), do mais barato para o mais caro. */
    @Transactional(readOnly = true)
    public List<SoldVehicleResponse> listSold() {
        return saleRepository.findByStatusOrderByPrice(SaleStatus.PAID).stream()
                .map(SoldVehicleResponse::from)
                .toList();
    }
}

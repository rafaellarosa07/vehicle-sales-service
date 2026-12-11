package br.com.fiap.vehiclesales.service;

import br.com.fiap.vehiclesales.domain.Sale;
import br.com.fiap.vehiclesales.domain.SaleStatus;
import br.com.fiap.vehiclesales.domain.Vehicle;
import br.com.fiap.vehiclesales.exception.BusinessException;
import br.com.fiap.vehiclesales.repository.SaleRepository;
import br.com.fiap.vehiclesales.repository.VehicleRepository;
import br.com.fiap.vehiclesales.web.dto.PaymentNotificationRequest.PaymentStatus;
import br.com.fiap.vehiclesales.web.dto.PaymentResultResponse;
import br.com.fiap.vehiclesales.web.dto.PurchaseRequest;
import br.com.fiap.vehiclesales.web.dto.SaleResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaleService {

    private final VehicleRepository vehicleRepository;
    private final SaleRepository saleRepository;
    private final Clock clock;

    public SaleService(VehicleRepository vehicleRepository, SaleRepository saleRepository, Clock clock) {
        this.vehicleRepository = vehicleRepository;
        this.saleRepository = saleRepository;
        this.clock = clock;
    }

    /**
     * Efetua a venda: reserva o veículo de forma atômica e gera o código de pagamento.
     * A venda fica PENDING até a entidade de pagamento notificar o resultado.
     */
    @Transactional
    public SaleResponse purchase(PurchaseRequest request) {
        LocalDate today = LocalDate.now(clock);
        LocalDate saleDate = request.saleDate() == null ? today : request.saleDate();
        if (saleDate.isAfter(today)) {
            throw BusinessException.badRequest("Data da venda não pode ser futura");
        }

        if (!vehicleRepository.existsById(request.vehicleId())) {
            throw BusinessException.notFound("Veículo não encontrado");
        }
        if (vehicleRepository.reserveIfAvailable(request.vehicleId()) == 0) {
            throw BusinessException.conflict("Veículo não está disponível para venda");
        }

        Vehicle reserved = vehicleRepository.getReferenceById(request.vehicleId());
        String cpf = request.buyerCpf().replaceAll("\\D", "");
        Sale sale = saleRepository.save(new Sale(UUID.randomUUID(), reserved, cpf, saleDate, UUID.randomUUID()));
        return SaleResponse.from(sale);
    }

    @Transactional(readOnly = true)
    public SaleResponse findById(UUID id) {
        return saleRepository.findWithVehicleById(id)
                .map(SaleResponse::from)
                .orElseThrow(() -> BusinessException.notFound("Venda não encontrada"));
    }

    /**
     * Aplica o resultado do pagamento. PAID: venda paga e veículo vendido.
     * CANCELED: venda cancelada e veículo volta a ficar disponível.
     * Idempotente: reenviar o mesmo status apenas devolve o estado atual.
     */
    @Transactional
    public PaymentResultResponse processPayment(UUID paymentCode, PaymentStatus status) {
        Sale sale = saleRepository.findByPaymentCode(paymentCode)
                .orElseThrow(() -> BusinessException.notFound("Pagamento não encontrado"));

        SaleStatus target = SaleStatus.valueOf(status.name());
        if (sale.getStatus() == target) {
            return PaymentResultResponse.from(sale);
        }
        if (sale.getStatus() != SaleStatus.PENDING) {
            throw BusinessException.conflict("Pagamento já finalizado com status " + sale.getStatus());
        }

        if (target == SaleStatus.PAID) {
            sale.confirmPayment();
        } else {
            sale.cancelPayment();
        }
        return PaymentResultResponse.from(sale);
    }
}

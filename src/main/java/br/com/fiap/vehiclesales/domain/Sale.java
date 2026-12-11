package br.com.fiap.vehiclesales.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "sales")
public class Sale {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "buyer_cpf", nullable = false, length = 11)
    private String buyerCpf;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    /** Preço praticado no momento da venda. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    /** Código usado pela entidade de pagamento para notificar o resultado (webhook). */
    @Column(name = "payment_code", nullable = false, unique = true)
    private UUID paymentCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private SaleStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Sale() {
    }

    public Sale(UUID id, Vehicle vehicle, String buyerCpf, LocalDate saleDate, UUID paymentCode) {
        this.id = id;
        this.vehicle = vehicle;
        this.buyerCpf = buyerCpf;
        this.saleDate = saleDate;
        this.price = vehicle.getPrice();
        this.paymentCode = paymentCode;
        this.status = SaleStatus.PENDING;
    }

    /** Confirma o pagamento: venda paga e veículo vendido. */
    public void confirmPayment() {
        this.status = SaleStatus.PAID;
        vehicle.markSold();
    }

    /** Cancela o pagamento: venda cancelada e veículo volta a ficar disponível. */
    public void cancelPayment() {
        this.status = SaleStatus.CANCELED;
        vehicle.markAvailable();
    }

    public UUID getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public String getBuyerCpf() {
        return buyerCpf;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public UUID getPaymentCode() {
        return paymentCode;
    }

    public SaleStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

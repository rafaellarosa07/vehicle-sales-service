package br.com.fiap.vehiclesales.repository;

import br.com.fiap.vehiclesales.domain.Sale;
import br.com.fiap.vehiclesales.domain.SaleStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleRepository extends JpaRepository<Sale, UUID> {

    @Query("select s from Sale s join fetch s.vehicle where s.paymentCode = :paymentCode")
    Optional<Sale> findByPaymentCode(@Param("paymentCode") UUID paymentCode);

    @Query("select s from Sale s join fetch s.vehicle where s.id = :id")
    Optional<Sale> findWithVehicleById(@Param("id") UUID id);

    @Query("select s from Sale s join fetch s.vehicle v where s.status = :status order by s.price asc, s.saleDate asc")
    List<Sale> findByStatusOrderByPrice(@Param("status") SaleStatus status);
}

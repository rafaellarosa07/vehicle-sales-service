package br.com.fiap.vehiclesales.repository;

import br.com.fiap.vehiclesales.domain.Vehicle;
import br.com.fiap.vehiclesales.domain.VehicleStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {

    List<Vehicle> findByStatusOrderByPriceAscCreatedAtAsc(VehicleStatus status);

    /**
     * Reserva atômica: só altera o status se o veículo ainda estiver disponível,
     * evitando que duas compras simultâneas vendam o mesmo veículo.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Vehicle v set v.status = br.com.fiap.vehiclesales.domain.VehicleStatus.RESERVED "
            + "where v.id = :id and v.status = br.com.fiap.vehiclesales.domain.VehicleStatus.AVAILABLE")
    int reserveIfAvailable(@Param("id") UUID id);
}

package br.com.fiap.vehiclesales.domain;

public enum VehicleStatus {
    /** Disponível para venda. */
    AVAILABLE,
    /** Venda registrada, aguardando confirmação do pagamento. */
    RESERVED,
    /** Pagamento confirmado. */
    SOLD
}

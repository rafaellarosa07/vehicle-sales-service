package br.com.fiap.vehiclesales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.fiap.vehiclesales.repository.SaleRepository;
import br.com.fiap.vehiclesales.repository.VehicleRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SalesApiIntegrationTest {

    private static final String TOKEN = "test-token";
    private static final String VALID_CPF = "529.982.247-25";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @BeforeEach
    void cleanDatabase() {
        saleRepository.deleteAll();
        vehicleRepository.deleteAll();
    }

    // ---------- helpers ----------

    private static String vehicleJson(String brand, String model, int year, String color, String price) {
        return """
                {"brand":"%s","model":"%s","year":%d,"color":"%s","price":%s}
                """.formatted(brand, model, year, color, price);
    }

    private ResultActions upsert(UUID id, String json) throws Exception {
        return mvc.perform(put("/internal/vehicles/{id}", id)
                .header("X-Internal-Token", TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private UUID createVehicle(String model, String price) throws Exception {
        UUID id = UUID.randomUUID();
        upsert(id, vehicleJson("Toyota", model, 2022, "Prata", price)).andExpect(status().isCreated());
        return id;
    }

    private ResultActions purchase(UUID vehicleId, String cpf, String saleDate) throws Exception {
        String date = saleDate == null ? "" : ",\"saleDate\":\"" + saleDate + "\"";
        return mvc.perform(post("/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"vehicleId\":\"" + vehicleId + "\",\"buyerCpf\":\"" + cpf + "\"" + date + "}"));
    }

    private JsonNode purchaseOk(UUID vehicleId) throws Exception {
        String body = purchase(vehicleId, VALID_CPF, "2026-01-10").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body);
    }

    private ResultActions pay(String paymentCode, String status) throws Exception {
        return mvc.perform(post("/internal/payments/{code}", paymentCode)
                .header("X-Internal-Token", TOKEN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}"));
    }

    // ---------- sincronização de veículos (interno) ----------

    @Test
    void shouldCreateThenUpdateVehicle() throws Exception {
        UUID id = UUID.randomUUID();
        upsert(id, vehicleJson("Honda", "Civic", 2021, "Preto", "120000.00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        upsert(id, vehicleJson("Honda", "Civic EXL", 2021, "Branco", "115000.50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.model").value("Civic EXL"))
                .andExpect(jsonPath("$.color").value("Branco"))
                .andExpect(jsonPath("$.price").value(115000.50));
    }

    @Test
    void shouldRejectInternalCallsWithoutValidToken() throws Exception {
        mvc.perform(put("/internal/vehicles/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("Fiat", "Uno", 2010, "Azul", "20000")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("UNAUTHORIZED"));

        mvc.perform(put("/internal/vehicles/{id}", UUID.randomUUID())
                        .header("X-Internal-Token", "wrong")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson("Fiat", "Uno", 2010, "Azul", "20000")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldValidateVehiclePayload() throws Exception {
        upsert(UUID.randomUUID(), "{\"brand\":\"\",\"year\":1800,\"price\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.details", hasSize(5)));

        upsert(UUID.randomUUID(), vehicleJson("Fiat", "Uno", 2999, "Azul", "20000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Ano")));
    }

    @Test
    void shouldRejectInvalidJsonAndInvalidUuid() throws Exception {
        upsert(UUID.randomUUID(), "{invalid").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_BODY"));

        mvc.perform(get("/sales/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("INVALID_PARAMETER"));
    }

    // ---------- listagens ----------

    @Test
    void shouldListAvailableVehiclesOrderedByPriceAscending() throws Exception {
        createVehicle("Corolla", "150000");
        createVehicle("Etios", "60000");
        createVehicle("Yaris", "90000");

        mvc.perform(get("/vehicles/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].model").value("Etios"))
                .andExpect(jsonPath("$[1].model").value("Yaris"))
                .andExpect(jsonPath("$[2].model").value("Corolla"));
    }

    @Test
    void shouldListSoldVehiclesOrderedByPriceAscending() throws Exception {
        UUID expensive = createVehicle("Hilux", "300000");
        UUID cheap = createVehicle("Etios", "60000");
        createVehicle("Yaris", "90000"); // continua à venda

        pay(purchaseOk(expensive).get("paymentCode").asText(), "PAID").andExpect(status().isOk());
        pay(purchaseOk(cheap).get("paymentCode").asText(), "PAID").andExpect(status().isOk());

        mvc.perform(get("/vehicles/sold"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].model").value("Etios"))
                .andExpect(jsonPath("$[0].status").value("SOLD"))
                .andExpect(jsonPath("$[0].sale.buyerCpf").value("52998224725"))
                .andExpect(jsonPath("$[1].model").value("Hilux"));

        mvc.perform(get("/vehicles/available"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].model").value("Yaris"));
    }

    // ---------- compra ----------

    @Test
    void shouldPurchaseVehicleAndReserveIt() throws Exception {
        UUID vehicleId = createVehicle("Corolla", "150000");

        JsonNode sale = purchaseOk(vehicleId);
        assertThat(sale.get("status").asText()).isEqualTo("PENDING");
        assertThat(sale.get("buyerCpf").asText()).isEqualTo("52998224725");
        assertThat(sale.get("saleDate").asText()).isEqualTo("2026-01-10");
        assertThat(sale.get("price").decimalValue()).isEqualByComparingTo("150000");
        assertThat(sale.get("paymentCode").asText()).isNotBlank();
        assertThat(sale.get("vehicle").get("status").asText()).isEqualTo("RESERVED");

        mvc.perform(get("/vehicles/available")).andExpect(jsonPath("$", hasSize(0)));

        mvc.perform(get("/sales/{id}", sale.get("id").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vehicleId").value(vehicleId.toString()));

        // não pode vender novamente nem editar enquanto o pagamento está pendente
        purchase(vehicleId, VALID_CPF, null).andExpect(status().isConflict());
        upsert(vehicleId, vehicleJson("Toyota", "Corolla", 2022, "Prata", "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("venda em andamento")));
    }

    @Test
    void shouldUseTodayWhenSaleDateIsOmitted() throws Exception {
        UUID vehicleId = createVehicle("Corolla", "150000");
        purchase(vehicleId, "52998224725", null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.saleDate").value(LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString()));
    }

    @Test
    void shouldValidatePurchase() throws Exception {
        UUID vehicleId = createVehicle("Corolla", "150000");

        purchase(vehicleId, "123.456.789-00", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0].field").value("buyerCpf"));

        purchase(vehicleId, VALID_CPF, LocalDate.now().plusDays(5).toString())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("futura")));

        purchase(UUID.randomUUID(), VALID_CPF, null)
                .andExpect(status().isNotFound());

        mvc.perform(get("/sales/{id}", UUID.randomUUID())).andExpect(status().isNotFound());
    }

    // ---------- pagamento ----------

    @Test
    void shouldConfirmPaymentIdempotentlyAndBlockFurtherChanges() throws Exception {
        UUID vehicleId = createVehicle("Corolla", "150000");
        String code = purchaseOk(vehicleId).get("paymentCode").asText();

        pay(code, "PAID")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.vehicleStatus").value("SOLD"));

        pay(code, "PAID").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        pay(code, "CANCELED").andExpect(status().isConflict());

        upsert(vehicleId, vehicleJson("Toyota", "Corolla", 2022, "Prata", "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("já foi vendido")));
    }

    @Test
    void shouldCancelPaymentAndMakeVehicleAvailableAgain() throws Exception {
        UUID vehicleId = createVehicle("Corolla", "150000");
        String code = purchaseOk(vehicleId).get("paymentCode").asText();

        pay(code, "canceled").andExpect(status().isBadRequest()); // enum é case-sensitive
        pay(code, "CANCELED")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"))
                .andExpect(jsonPath("$.vehicleStatus").value("AVAILABLE"));

        mvc.perform(get("/vehicles/available")).andExpect(jsonPath("$", hasSize(1)));
        purchase(vehicleId, VALID_CPF, null).andExpect(status().isCreated());
    }

    @Test
    void shouldReturnNotFoundForUnknownPaymentCode() throws Exception {
        pay(UUID.randomUUID().toString(), "PAID").andExpect(status().isNotFound());
    }

    // ---------- infraestrutura ----------

    @Test
    void shouldExposeHealthAndDocs() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/does-not-exist")).andExpect(status().isNotFound());
    }
}

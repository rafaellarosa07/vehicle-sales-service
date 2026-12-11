package br.com.fiap.vehiclesales.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Vehicle Sales Service")
                .version("1.0.0")
                .description("Serviço de venda de veículos: listagens (à venda / vendidos), compra e "
                        + "processamento de pagamento. Rotas /internal/** são usadas apenas pelo serviço principal."));
    }
}

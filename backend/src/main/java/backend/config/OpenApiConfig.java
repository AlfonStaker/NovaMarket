package backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de Swagger / OpenAPI.
 * Versión SIN autenticación: no hay esquema JWT ni candados en la documentación.
 */
@Configuration
public class OpenApiConfig {

    public static final String ESQUEMA_JWT = "bearerAuth";

    @Bean
    public OpenAPI novaMarketOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("NovaMarket API")
                        .version("1.0.0")
                        .description("""
                                API REST del sistema de **inventario y ventas** de NovaMarket S.A.C.

                                **Cómo probarla**
                                Ejecuta cualquier endpoint con **Try it out**. No necesitas token.
                                """));
    }
}
package bo.ucb.rrhh.reclutamiento.shared.web;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI recruitmentOpenApi() {
        String schemeName = "basicAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("API de Reclutamiento y Recursos Humanos")
                        .description("Gestión de candidatos, currículums, convocatorias, postulaciones y ternas")
                        .version("1.0.0")
                        .contact(new Contact().name("Recursos Humanos UCB")))
                .components(new Components().addSecuritySchemes(
                        schemeName,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")
                ))
                .addSecurityItem(new SecurityRequirement().addList(schemeName));
    }
}

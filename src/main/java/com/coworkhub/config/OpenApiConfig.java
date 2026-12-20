package com.coworkhub.config;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springdoc.core.customizers.GlobalOpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.coworkhub.presentation.doc.ApiErrorResponses;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.examples.Example;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.DateTimeSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Documentación OpenAPI (RF-13): Swagger UI en /doc/swagger-ui.html y el JSON en /v3/api-docs.
 * Define el cuerpo de error común, las respuestas de error reutilizables con ejemplos,
 * el esquema de seguridad del botón Authorize y los grupos de endpoints.
 */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME = "bearerAuth";

    private static final String ERROR_SCHEMA = "ErrorResponse";
    private static final String EXAMPLE_TIMESTAMP = "2026-12-20T15:30:00Z";
    private static final List<String> TAG_ORDER = List.of("Autenticación", "Sedes", "Salas",
            "Equipamiento", "Servicios adicionales", "Planes", "Miembros", "Disponibilidad", "Reservas");

    @Bean
    public OpenAPI coworkHubOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CoWorkHub API")
                        .version("1.0.0")
                        .description("""
                                API REST de la red de coworking CoWorkHub: sedes, salas, equipamiento, \
                                servicios adicionales, planes de membresía, miembros, disponibilidad y reservas.

                                Todas las respuestas de error usan el mismo cuerpo `{error, codigo, timestamp}`. \
                                El código es la regla de negocio violada (`RN-01` a `RN-12`) o el tipo de error \
                                (`VALIDACION`, `SOLICITUD_INVALIDA`, `NO_ENCONTRADO`, ...).

                                Las fechas y horas de las reservas son locales de la sede (`yyyy-MM-ddTHH:mm:ss`).

                                Todos los endpoints de `/api` exigen un JWT: obténgalo con `POST /auth/login` y péguelo en el \
                                botón **Authorize**; vence en 60 minutos. ADMIN gestiona \
                                los catálogos; ADMIN y RECEPTIONIST gestionan miembros y reservas; un MEMBER consulta \
                                catálogos y disponibilidad, y solo accede a sus propias reservas y a su consumo."""))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token de POST /auth/login (sin el prefijo Bearer). Usuarios de prueba: "
                                        + "admin / admin123, recepcion / recepcion123, ana / ana123 y carlos / carlos123."))
                        .addSchemas(ERROR_SCHEMA, errorSchema())
                        .addResponses("Validacion", error("Datos de entrada inválidos", Map.of(
                                "validacion", example("Campo obligatorio vacío", "El nombre es obligatorio", "VALIDACION"),
                                "json", example("JSON mal formado o valor con formato incorrecto",
                                        "El cuerpo de la solicitud no es un JSON válido o tiene un valor con formato incorrecto",
                                        "SOLICITUD_INVALIDA"))))
                        .addResponses("ParametroInvalido", error("Parámetros de consulta inválidos", Map.of(
                                "faltante", example("Falta un parámetro obligatorio",
                                        "Falta el parámetro obligatorio 'fecha'", "SOLICITUD_INVALIDA"),
                                "formato", example("Valor con formato incorrecto",
                                        "El valor 'mañana' no es válido para 'fecha'", "SOLICITUD_INVALIDA"),
                                "rango", example("Rango horario invertido",
                                        "La hora de inicio debe ser anterior a la hora de fin", "SOLICITUD_INVALIDA"))))
                        .addResponses("NoAutenticado", error(
                                "Falta el token, está alterado o venció; o el usuario y la contraseña no coinciden", Map.of(
                                "sinToken", example("Sin token, o con un token alterado o vencido",
                                        "Falta el token o no es válido", "NO_AUTENTICADO"),
                                "login", example("Usuario o contraseña incorrectos en /auth/login",
                                        "Usuario o contraseña incorrectos", "NO_AUTENTICADO"))))
                        .addResponses("AccesoDenegado", error("El rol no tiene permiso, o un MEMBER pidió datos de otro miembro", Map.of(
                                "accesoDenegado", example("Un miembro consulta la reserva de otro",
                                        "No tiene permiso para realizar esta operación", "ACCESO_DENEGADO"))))
                        .addResponses("NoEncontrado", error("El recurso no existe", Map.of(
                                "noEncontrado", example("Id inexistente", "Sala con id 99 no existe", "NO_ENCONTRADO"))))
                        .addResponses("Duplicado", error("Ya existe un registro con esos datos únicos (RN-11)", Map.of(
                                "duplicado", example("Nombre repetido",
                                        "Ya existe un equipamiento llamado 'Proyector'", "RN-11"))))
                        .addResponses("EnUso", error("El recurso tiene registros relacionados y no se puede eliminar (RN-12)", Map.of(
                                "enUso", example("Sede con salas",
                                        "No se puede eliminar la sede 'CoWorkHub Centro' porque tiene salas", "RN-12"))))
                        .addResponses("ReglaReserva", error("La reserva viola una regla de negocio", bookingRuleExamples()))
                        .addResponses("FueraDeHorario", error("El rango pedido está fuera del horario de la sede (RN-03)", Map.of(
                                "fueraDeHorario", example("Antes de la apertura",
                                        "La reserva debe estar dentro del horario de la sede (07:00 a 20:00)", "RN-03"))))
                        .addResponses("Transicion", error("El estado actual no permite la operación (RN-09)", Map.of(
                                "transicion", example("Confirmar una reserva cancelada",
                                        "No se puede pasar una reserva de CANCELLED a CONFIRMED", "RN-09"))))
                        .addResponses("Cancelacion", error("La reserva no se puede cancelar", Map.of(
                                "anticipacion", example("Faltan menos de 2 horas",
                                        "La reserva no se puede cancelar con menos de 2 h de anticipación", "RN-08"),
                                "yaEmpezo", example("La reserva ya empezó",
                                        "La reserva ya empezó y no se puede cancelar", "RN-08"),
                                "estado", example("La reserva ya terminó o ya estaba cancelada",
                                        "No se puede pasar una reserva de COMPLETED a CANCELLED", "RN-09"))))
                        .addResponses("SoloPendiente", error("Los servicios solo se cambian en reservas PENDING (RN-10)", Map.of(
                                "noPendiente", example("Reserva confirmada",
                                        "Los servicios solo se pueden cambiar mientras la reserva está PENDING (estado actual: CONFIRMED)",
                                        "RN-10"))))
                        .addResponses("ErrorInterno", error("Error inesperado del servidor", Map.of(
                                "interno", example("Error no controlado", "Ocurrió un error inesperado", "ERROR_INTERNO")))))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }

    /**
     * Agrega las respuestas 401 y 500 a todas las operaciones (exigen token, y el login responde 401
     * si las credenciales no coinciden) y ordena
     * las secciones como el flujo de uso (catálogo, miembros, disponibilidad, reservas).
     * Se aplica también a cada grupo.
     */
    @Bean
    public GlobalOpenApiCustomizer commonResponsesAndTagOrder() {
        return openApi -> {
            if (openApi.getPaths() != null) {
                openApi.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> operation.getResponses()
                        .addApiResponse("401", new ApiResponse().$ref(ApiErrorResponses.UNAUTHORIZED))
                        .addApiResponse("500", new ApiResponse().$ref(ApiErrorResponses.INTERNAL))));
            }
            if (openApi.getTags() != null) {
                openApi.getTags().sort(Comparator.comparingInt(tag -> {
                    int position = TAG_ORDER.indexOf(tag.getName());
                    return position < 0 ? TAG_ORDER.size() : position;
                }));
            }
        };
    }

    @Bean
    public GroupedOpenApi allApi() {
        return GroupedOpenApi.builder()
                .group("todos")
                .displayName("Todos los endpoints")
                .pathsToMatch("/auth/**", "/api/**")
                .build();
    }

    @Bean
    public GroupedOpenApi catalogApi() {
        return GroupedOpenApi.builder()
                .group("catalogo")
                .displayName("Catálogo: sedes, salas, equipamiento, servicios y planes")
                .pathsToMatch("/api/sedes/**", "/api/salas/**", "/api/equipamientos/**",
                        "/api/servicios-adicionales/**", "/api/planes/**")
                .build();
    }

    @Bean
    public GroupedOpenApi membersApi() {
        return GroupedOpenApi.builder()
                .group("miembros")
                .displayName("Miembros y consumo")
                .pathsToMatch("/api/miembros/**")
                .build();
    }

    @Bean
    public GroupedOpenApi bookingsApi() {
        return GroupedOpenApi.builder()
                .group("reservas")
                .displayName("Disponibilidad y reservas")
                .pathsToMatch("/api/disponibilidad/**", "/api/reservas/**")
                .build();
    }

    private static Map<String, Example> bookingRuleExamples() {
        Map<String, Example> examples = new LinkedHashMap<>();
        examples.put("RN-01", example("Sala ocupada", "La sala ya está reservada en ese horario", "RN-01"));
        examples.put("RN-02", example("Duración inválida",
                "La reserva debe durar entre 30 y 480 minutos", "RN-02"));
        examples.put("RN-03", example("Fuera del horario o sin anticipación",
                "La reserva debe estar dentro del horario de la sede (07:00 a 20:00)", "RN-03"));
        examples.put("RN-04", example("Capacidad superada",
                "La sala 'Oficina Caribe' admite como máximo 4 personas", "RN-04"));
        examples.put("RN-05", example("Miembro suspendido",
                "El miembro Jorge Ramírez está suspendido y no puede reservar", "RN-05"));
        examples.put("RN-06", example("Límite de reservas activas",
                "El plan Básico permite como máximo 2 reservas activas futuras", "RN-06"));
        return examples;
    }

    private static Schema<?> errorSchema() {
        return new ObjectSchema()
                .description("Cuerpo único de todas las respuestas de error")
                .addProperty("error", new StringSchema()
                        .description("Mensaje legible").example("La sala ya está reservada en ese horario"))
                .addProperty("codigo", new StringSchema()
                        .description("Regla violada (RN-01 a RN-12) o tipo de error").example("RN-01"))
                .addProperty("timestamp", new DateTimeSchema()
                        .description("Momento del error en UTC"));
    }

    private static ApiResponse error(String description, Map<String, Example> examples) {
        MediaType mediaType = new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ERROR_SCHEMA));
        mediaType.setExamples(new TreeMap<>(examples)); // orden estable en openapi.json
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json", mediaType));
    }

    private static Example example(String summary, String message, String code) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("error", message);
        body.put("codigo", code);
        body.put("timestamp", EXAMPLE_TIMESTAMP);
        return new Example().summary(summary).value(body);
    }
}

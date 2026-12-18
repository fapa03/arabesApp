package com.cobalion.pos.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cobalion.pos.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class CatalogoIntegrationTests {

    /** Unidad PZA sembrada en V4. */
    private static final String PIEZA = "0193f2a0-0000-7000-8000-000000000201";

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    MockHttpSession admin;

    @BeforeEach
    void entrarComoAdmin() throws Exception {
        admin = (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private String crear(String json) throws Exception {
        return mvc.perform(post("/api/productos").session(admin).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void altaGeneraSkuYElDineroViajaComoTexto() throws Exception {
        String json = crear("""
                {"nombre":"Llave Stillson 14 pulgadas QWX","unidadId":"%s","precioMenudeo":"349.5",
                 "precioMayoreo":320,"costo":"250.00","codigosBarras":["7500000000017"]}
                """.formatted(PIEZA));

        assertThat((String) JsonPath.read(json, "$.sku")).matches("FER-\\d{6}");
        assertThat((String) JsonPath.read(json, "$.precioMenudeo")).isEqualTo("349.50");
        assertThat((String) JsonPath.read(json, "$.precioMayoreo")).isEqualTo("320.00");
        assertThat((String) JsonPath.read(json, "$.claveSat")).isEqualTo("01010101");
    }

    @Test
    void laBusquedaToleraErroresDeDedoYAcentos() throws Exception {
        crear("""
                {"nombre":"Rotomartillo inalámbrico prueba KZV","marca":"Bosch","unidadId":"%s","precioMenudeo":"3999"}
                """.formatted(PIEZA));
        crear("""
                {"nombre":"Tubería galvanizada prueba KZV","unidadId":"%s","precioMenudeo":"250"}
                """.formatted(PIEZA));

        mvc.perform(get("/api/productos").param("q", "rotomartio kzv").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].nombre").value("Rotomartillo inalámbrico prueba KZV"));

        mvc.perform(get("/api/productos").param("q", "TUBERIA kzv").session(admin))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].nombre").value("Tubería galvanizada prueba KZV"));
    }

    @Test
    void elCodigoDeBarrasOSkuExactoDevuelveSoloEseProducto() throws Exception {
        String json = crear("""
                {"nombre":"Candado de latón 40 mm","unidadId":"%s","precioMenudeo":"159","codigosBarras":["7509999000123"]}
                """.formatted(PIEZA));
        String sku = JsonPath.read(json, "$.sku");

        mvc.perform(get("/api/productos").param("q", "7509999000123").session(admin))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].sku").value(sku));
        mvc.perform(get("/api/productos").param("q", sku.toLowerCase()).session(admin))
                .andExpect(jsonPath("$.elementos[0].sku").value(sku));
    }

    @Test
    void unCodigoDeBarrasNoPuedeEstarEnDosProductos() throws Exception {
        crear("""
                {"nombre":"Producto A con código","unidadId":"%s","precioMenudeo":"10","codigosBarras":["7508888000111"]}
                """.formatted(PIEZA));

        mvc.perform(post("/api/productos").session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Producto B","unidadId":"%s","precioMenudeo":"10","codigosBarras":["7508888000111"]}
                                """.formatted(PIEZA)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("El código de barras 7508888000111 ya está en otro producto"));
    }

    @Test
    void editarConVersionViejaDa409YCambiarPrecioQuedaEnBitacora() throws Exception {
        String json = crear("""
                {"nombre":"Lija de agua grano 120","unidadId":"%s","precioMenudeo":"12.00"}
                """.formatted(PIEZA));
        String id = JsonPath.read(json, "$.id");
        String cambio = """
                {"nombre":"Lija de agua grano 120","unidadId":"%s","precioMenudeo":"13.50","version":%d}
                """;

        mvc.perform(put("/api/productos/" + id).session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(cambio.formatted(PIEZA, 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precioMenudeo").value("13.50"))
                .andExpect(jsonPath("$.version").value(1));

        // Otra terminal todavía tenía la versión 0.
        mvc.perform(put("/api/productos/" + id).session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(cambio.formatted(PIEZA, 0)))
                .andExpect(status().isConflict());

        Integer cambios = jdbc.queryForObject(
                "select count(*) from auditoria where accion = 'PRECIO_CAMBIADO' and entidad_id = ?::uuid",
                Integer.class, id);
        assertThat(cambios).isEqualTo(1);
    }

    @Test
    void sinCostoVerNoSeVeElCostoYSinCatalogoAdministrarNoSeCrea() throws Exception {
        crear("""
                {"nombre":"Guantes de carnaza prueba HJT","unidadId":"%s","precioMenudeo":"65","costo":"30"}
                """.formatted(PIEZA));

        mvc.perform(get("/api/productos").param("q", "guantes hjt").with(user("vendedor").authorities(
                        () -> "PRODUCTO_CONSULTAR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.elementos[0].precioMenudeo").value("65.00"))
                .andExpect(jsonPath("$.elementos[0].costo").value(nullValue()));

        mvc.perform(post("/api/productos").with(user("vendedor").authorities(() -> "PRODUCTO_CONSULTAR")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"X\",\"unidadId\":\"%s\",\"precioMenudeo\":\"1\"}".formatted(PIEZA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void validaciones() throws Exception {
        mvc.perform(post("/api/productos").session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"unidadId\":\"%s\",\"precioMenudeo\":\"-1\",\"claveSat\":\"123\"}"
                                .formatted(PIEZA)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enDevHayCatalogoDeEjemploYUnidadesConClaveSat() throws Exception {
        mvc.perform(get("/api/productos").param("q", "cemento").session(admin))
                .andExpect(jsonPath("$.elementos[0].sku").value(matchesPattern("FER-\\d{6}")));
        // Errores de ortografía típicos: s/z/c, letras de menos.
        mvc.perform(get("/api/productos").param("q", "pinsa electrisista").session(admin))
                .andExpect(jsonPath("$.elementos[0].nombre").value("Pinza de electricista 8\""));
        mvc.perform(get("/api/productos").param("q", "cemnto").session(admin))
                .andExpect(jsonPath("$.elementos[0].nombre").value("Cemento gris 50 kg"));
        // Sin ruido: "cable" no es "ajustable" y "12" no es parte de un código de barras.
        mvc.perform(get("/api/productos").param("q", "cable 12").session(admin))
                .andExpect(jsonPath("$.total").value(2));
        mvc.perform(get("/api/unidades").session(admin))
                .andExpect(jsonPath("$[?(@.codigo == 'PZA')].claveSat").value("H87"));
    }
}

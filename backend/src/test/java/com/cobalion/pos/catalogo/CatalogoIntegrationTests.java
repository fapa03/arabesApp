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
import java.util.List;
import java.util.Map;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@Import(TestcontainersConfiguration.class)
class CatalogoIntegrationTests {

    /** Unidad PZA sembrada en V4. */
    private static final String PIEZA = "0193f2a0-0000-7000-8000-000000000201";
    private static final String CAJA = "0193f2a0-0000-7000-8000-000000000202";
    private static final String METRO = "0193f2a0-0000-7000-8000-000000000208";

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
                 "precioMayoreo":320,"mayoreoDesde":6,"costo":"250.00","codigos":[{"tipo":"BARRAS","codigo":"7500000000017"}]}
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
                {"nombre":"Candado de latón 40 mm","unidadId":"%s","precioMenudeo":"159","codigos":[{"tipo":"BARRAS","codigo":"7509999000123"}]}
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
                {"nombre":"Producto A con código","unidadId":"%s","precioMenudeo":"10","codigos":[{"tipo":"BARRAS","codigo":"7508888000111"}]}
                """.formatted(PIEZA));

        mvc.perform(post("/api/productos").session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Producto B","unidadId":"%s","precioMenudeo":"10","codigos":[{"tipo":"BARRAS","codigo":"7508888000111"}]}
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

    private ResultActions guardar(MockHttpServletRequestBuilder peticion, String json) throws Exception {
        return mvc.perform(peticion.session(admin).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions buscar(String q) throws Exception {
        return mvc.perform(get("/api/productos").param("q", q).session(admin)).andExpect(status().isOk());
    }

    @Test
    void cualquierCodigoExactoEncuentraElProductoSinImportarMayusculas() throws Exception {
        String json = crear("""
                {"nombre":"Cable uso rudo VQX","unidadId":"%s","precioMenudeo":"30","codigos":[
                  {"tipo":"BARRAS","codigo":"7507777000011"},
                  {"tipo":"REFERENCIA","codigo":" P727  / 46050 / CAB-8N "},
                  {"tipo":"REFERENCIA","codigo":"PROV-VQX-1"},
                  {"tipo":"REFERENCIA","codigo":"prov-vqx-1"}]}
                """.formatted(METRO));
        String sku = JsonPath.read(json, "$.sku");
        assertThat((Integer) JsonPath.read(json, "$.codigos.length()")).isEqualTo(3);
        assertThat((String) JsonPath.read(json, "$.codigos[1].codigo")).isEqualTo("P727 / 46050 / CAB-8N");

        for (String q : List.of("7507777000011", "p727 / 46050 / cab-8n", "prov-vqx-1", "46050", "cab-8n", "P727")) {
            buscar(q).andExpect(jsonPath("$.total").value(1))
                    .andExpect(jsonPath("$.elementos[0].sku").value(sku))
                    .andExpect(jsonPath("$.elementos[0].presentacion").value(nullValue()));
        }
        assertThat(jdbc.queryForObject("select texto_busqueda from producto where sku = ?", String.class, sku))
                .contains("7507777000011", "46050", "cab-8n");
    }

    @Test
    void unaParteDeReferenciaRepetidaDevuelveTodosPeroLaReferenciaCompletaEsUnica() throws Exception {
        String producto = """
                {"nombre":"%s","unidadId":"%s","precioMenudeo":"5","codigos":[{"tipo":"%s","codigo":"%s"}]}
                """;
        crear(producto.formatted("Conector A", PIEZA, "REFERENCIA", "R1-A / 88123 / CON-A"));
        crear(producto.formatted("Conector B", PIEZA, "REFERENCIA", "R1-B / 88123 / CON-B"));

        buscar("88123").andExpect(jsonPath("$.total").value(2));
        buscar("R1-B / 88123 / CON-B").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].nombre").value("Conector B"));

        guardar(post("/api/productos"), producto.formatted("Conector C", PIEZA, "REFERENCIA", "r1-a / 88123 / con-a"))
                .andExpect(status().isConflict());
        // El mismo texto en otro tipo sí se permite.
        crear(producto.formatted("Conector D", PIEZA, "BARRAS", "R1-A / 88123 / CON-A"));
    }

    @Test
    void escanearLaCajaDevuelveElProductoConSuPresentacionYPrecio() throws Exception {
        String json = crear("""
                {"nombre":"Cable dúplex prueba caja","unidadId":"%s","precioMenudeo":"16.50","presentaciones":[
                  {"unidadId":"%s","factor":"100","codigoBarras":"7507777000103","precio":"1490"},
                  {"unidadId":"%s","factor":0.5,"codigoBarras":"7507777000110"}]}
                """.formatted(METRO, CAJA, CAJA));
        String sku = JsonPath.read(json, "$.sku");
        assertThat((String) JsonPath.read(json, "$.presentaciones[0].factor")).isEqualTo("0.5");
        assertThat((String) JsonPath.read(json, "$.presentaciones[1].precio")).isEqualTo("1490.00");

        buscar("7507777000103").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].sku").value(sku))
                .andExpect(jsonPath("$.elementos[0].presentacion.unidad").value("CAJA"))
                .andExpect(jsonPath("$.elementos[0].presentacion.factor").value("100"))
                .andExpect(jsonPath("$.elementos[0].presentacion.precio").value("1490.00"));
        // Sin precio propio: precio base × factor.
        buscar("7507777000110").andExpect(jsonPath("$.elementos[0].presentacion.precio").value("8.25"));
    }

    @Test
    void elCodigoDeUnaPresentacionNoChocaConNingunCodigoDeBarras() throws Exception {
        crear("""
                {"nombre":"Con caja","unidadId":"%s","precioMenudeo":"1","presentaciones":[
                  {"unidadId":"%s","factor":10,"codigoBarras":"7507777000202"}]}
                """.formatted(PIEZA, CAJA));
        crear("""
                {"nombre":"Con barras","unidadId":"%s","precioMenudeo":"1",
                 "codigos":[{"tipo":"BARRAS","codigo":"7507777000219"}]}
                """.formatted(PIEZA));
        String conPresentacion = """
                {"nombre":"Choca","unidadId":"%s","precioMenudeo":"1",
                 "codigos":[{"tipo":"BARRAS","codigo":"7507777000226"}],
                 "presentaciones":[{"unidadId":"%s","factor":10,"codigoBarras":"%s"}]}
                """;
        for (String repetido : List.of("7507777000202", "7507777000219", "7507777000226")) {
            guardar(post("/api/productos"), conPresentacion.formatted(PIEZA, CAJA, repetido))
                    .andExpect(status().isConflict());
        }
        guardar(post("/api/productos"), """
                {"nombre":"Choca al revés","unidadId":"%s","precioMenudeo":"1",
                 "codigos":[{"tipo":"BARRAS","codigo":"7507777000202"}]}
                """.formatted(PIEZA)).andExpect(status().isConflict());
    }

    @Test
    void editarSoloPresentacionesSubeLaVersionConservaElIdYQuedaEnBitacora() throws Exception {
        String json = crear("""
                {"nombre":"Tornillo prueba edición","unidadId":"%s","precioMenudeo":"2","presentaciones":[
                  {"unidadId":"%s","factor":50,"codigoBarras":"7507777000301","precio":"80"},
                  {"unidadId":"%s","factor":100,"codigoBarras":"7507777000318","precio":"150"}]}
                """.formatted(PIEZA, CAJA, CAJA));
        String id = JsonPath.read(json, "$.id");
        String primera = JsonPath.read(json, "$.presentaciones[0].id");
        String segunda = JsonPath.read(json, "$.presentaciones[1].id");
        String url = "/api/productos/" + id;

        // Intercambia los códigos y cambia un precio.
        String cambio = """
                {"nombre":"Tornillo prueba edición","unidadId":"%s","precioMenudeo":"2","version":%d,"presentaciones":[
                  {"id":"%s","unidadId":"%s","factor":50,"codigoBarras":"7507777000318","precio":"85"},
                  {"id":"%s","unidadId":"%s","factor":100,"codigoBarras":"7507777000301","precio":"150"}]}
                """.formatted(PIEZA, 0, primera, CAJA, segunda, CAJA);
        guardar(put(url), cambio).andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.presentaciones[0].id").value(primera))
                .andExpect(jsonPath("$.presentaciones[0].precio").value("85.00"));
        guardar(put(url), cambio).andExpect(status().isConflict());

        // Quitar una y volver a usar su código en una nueva.
        guardar(put(url), """
                {"nombre":"Tornillo prueba edición","unidadId":"%s","precioMenudeo":"2","version":1,"presentaciones":[
                  {"id":"%s","unidadId":"%s","factor":50,"codigoBarras":"7507777000318","precio":"85"},
                  {"unidadId":"%s","factor":200,"codigoBarras":"7507777000301"}]}
                """.formatted(PIEZA, primera, CAJA, CAJA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.presentaciones.length()").value(2));
        mvc.perform(get(url).session(admin))
                .andExpect(jsonPath("$.presentaciones.length()").value(2))
                .andExpect(jsonPath("$.presentaciones[1].factor").value("200"));

        // 2 al crear, 1 por el cambio y 1 por la baja.
        assertThat(jdbc.queryForObject("""
                select count(*) from auditoria where accion = 'PRECIO_CAMBIADO' and entidad_id = ?::uuid
                  and detalle ->> 'presentacion' is not null
                """, Integer.class, id)).isEqualTo(4);
    }

    @Test
    void elFactorDebeSerPositivoYEnteroSiLaUnidadBaseNoSeFracciona() throws Exception {
        String producto = """
                {"nombre":"Factor","unidadId":"%s","precioMenudeo":"1","presentaciones":[{"unidadId":"%s","factor":%s}]}
                """;
        for (String factor : List.of("0", "-1", "0.0001", "2.5")) {
            guardar(post("/api/productos"), producto.formatted(PIEZA, CAJA, factor)).andExpect(status().isBadRequest());
        }
        guardar(post("/api/productos"), producto.formatted(METRO, CAJA, "2.5")).andExpect(status().isCreated());
    }

    @Test
    void hayUnidadesParBolsaHoraYServicioConSuClaveSat() throws Exception {
        String json = mvc.perform(get("/api/unidades").session(admin)).andReturn().getResponse().getContentAsString();
        for (var e : Map.of("PAR", "PR", "BOLSA", "XBG", "HORA", "HUR", "SERV", "E48").entrySet()) {
            List<String> claves = JsonPath.read(json, "$[?(@.codigo == '" + e.getKey() + "')].claveSat");
            assertThat(claves).containsExactly(e.getValue());
        }
    }

    private String crearEtiqueta(String nombre, String porcentaje) throws Exception {
        return JsonPath.read(guardar(post("/api/etiquetas"), """
                {"nombre":"%s","porcentajeFactura":%s}
                """.formatted(nombre, porcentaje)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void elMayoreoNecesitaPrecioYCantidadMinima() throws Exception {
        String producto = """
                {"nombre":"Mayoreo prueba WKJ","unidadId":"%s","precioMenudeo":"10"%s}
                """;
        for (String incompleto : List.of(",\"precioMayoreo\":\"8\"", ",\"mayoreoDesde\":12",
                ",\"precioMayoreo\":\"8\",\"mayoreoDesde\":0", ",\"precioMayoreo\":\"8\",\"mayoreoDesde\":2.5")) {
            guardar(post("/api/productos"), producto.formatted(PIEZA, incompleto)).andExpect(status().isBadRequest());
        }
        String json = crear(producto.formatted(PIEZA, ",\"precioMayoreo\":\"8\",\"mayoreoDesde\":12"));
        assertThat((String) JsonPath.read(json, "$.mayoreoDesde")).isEqualTo("12");
        buscar("mayoreo wkj").andExpect(jsonPath("$.elementos[0].mayoreoDesde").value("12"))
                .andExpect(jsonPath("$.elementos[0].precioFactura").value(nullValue()));

        // Cambiar solo el mínimo también queda en bitácora.
        String id = JsonPath.read(json, "$.id");
        guardar(put("/api/productos/" + id),
                producto.formatted(PIEZA, ",\"precioMayoreo\":\"8\",\"mayoreoDesde\":20,\"version\":0"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        assertThat(jdbc.queryForObject("""
                select detalle -> 'mayoreoDesde' ->> 1 from auditoria
                where accion = 'PRECIO_CAMBIADO' and entidad_id = ?::uuid
                """, String.class, id)).isEqualTo("20.000");
    }

    @Test
    void laEtiquetaConReglaSubeElPrecioAlFacturarTambienEnLaCaja() throws Exception {
        String cinco = crearEtiqueta("Sobreprecio \\\"5\\\"", "5");
        String siete = crearEtiqueta("Sobreprecio 7.5", "\"7.5\"");
        String sinRegla = crearEtiqueta("Solo informativa", "null");
        String json = crear("""
                {"nombre":"Impermeabilizante facturable JQW","unidadId":"%s","precioMenudeo":"245.10",
                 "etiquetaIds":["%s","%s","%s"],
                 "presentaciones":[{"unidadId":"%s","factor":10,"codigoBarras":"7507777000400","precio":"2000"}]}
                """.formatted(PIEZA, cinco, siete, sinRegla, CAJA));
        assertThat((List<?>) JsonPath.read(json, "$.etiquetaIds")).hasSize(3);

        // Gana la regla más alta: 245.10 × 1.075 = 263.4825.
        buscar("facturable jqw").andExpect(jsonPath("$.elementos[0].precioMenudeo").value("245.10"))
                .andExpect(jsonPath("$.elementos[0].precioFactura").value("263.48"));
        buscar("7507777000400").andExpect(jsonPath("$.elementos[0].presentacion.precio").value("2000.00"))
                .andExpect(jsonPath("$.elementos[0].presentacion.precioFactura").value("2150.00"));

        // Inactiva deja de aplicar; luego se quita la regla a la otra.
        guardar(put("/api/etiquetas/" + siete),
                "{\"nombre\":\"Sobreprecio 7.5\",\"porcentajeFactura\":7.5,\"activa\":false,\"version\":0}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        buscar("facturable jqw").andExpect(jsonPath("$.elementos[0].precioFactura").value("257.36"));
        guardar(put("/api/etiquetas/" + cinco), "{\"nombre\":\"Sin sobreprecio\",\"version\":0}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.porcentajeFactura").value(nullValue()));
        buscar("facturable jqw").andExpect(jsonPath("$.elementos[0].precioFactura").value(nullValue()));

        // Cambiar solo las etiquetas del producto sube su versión.
        String id = JsonPath.read(json, "$.id");
        guardar(put("/api/productos/" + id), """
                {"nombre":"Impermeabilizante facturable JQW","unidadId":"%s","precioMenudeo":"245.10","version":0}
                """.formatted(PIEZA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1)).andExpect(jsonPath("$.etiquetaIds").isEmpty());
        assertThat(jdbc.queryForObject("""
                select count(*) from auditoria
                where accion in ('ETIQUETA_CREADA', 'ETIQUETA_CAMBIADA') and entidad_id in (?::uuid, ?::uuid)
                """, Integer.class, cinco, siete)).isEqualTo(4);
        assertThat(jdbc.queryForObject("""
                select count(*) from auditoria
                where accion = 'ETIQUETAS_DE_PRODUCTO_CAMBIADAS' and entidad_id = ?::uuid
                """, Integer.class, id)).isEqualTo(2);
    }

    @Test
    void lasEtiquetasValidanNombrePorcentajeVersionYPermiso() throws Exception {
        String id = crearEtiqueta("Etiqueta única", "10");
        guardar(post("/api/etiquetas"), "{\"nombre\":\"ETIQUETA ÚNICA\"}").andExpect(status().isConflict());
        for (String p : List.of("0", "-5", "100.01", "1.234")) {
            guardar(post("/api/etiquetas"), "{\"nombre\":\"Mala\",\"porcentajeFactura\":" + p + "}")
                    .andExpect(status().isBadRequest());
        }
        // Cambiar solo el porcentaje sube la versión: la segunda terminal recibe 409.
        String cambio = "{\"nombre\":\"Etiqueta única\",\"porcentajeFactura\":12,\"version\":0}";
        guardar(put("/api/etiquetas/" + id), cambio).andExpect(status().isOk());
        guardar(put("/api/etiquetas/" + id), cambio).andExpect(status().isConflict());

        mvc.perform(get("/api/etiquetas").with(user("vendedor").authorities(() -> "PRODUCTO_CONSULTAR")))
                .andExpect(status().isForbidden());
    }

    private String crearProveedor(String nombre, String rfc) throws Exception {
        return JsonPath.read(guardar(post("/api/proveedores"), """
                {"nombre":"%s","rfc":%s}
                """.formatted(nombre, rfc)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    private static String compra(String proveedor, String codigo, String unidad, String factor, String costo) {
        return """
                {"proveedorId":"%s","codigo":"%s","unidadCompraId":"%s","factorCompra":%s,"ultimoCosto":%s}
                """.formatted(proveedor, codigo, unidad, factor, costo);
    }

    @Test
    void dosProveedoresPuedenUsarLaMismaClavePeroUnoNoLaRepite() throws Exception {
        String uno = crearProveedor("Mayorista Uno", "null");
        String dos = crearProveedor("Mayorista Dos", "null");
        String producto = """
                {"nombre":"%s","unidadId":"%s","precioMenudeo":"16.50","proveedores":[%s]}
                """;
        String json = crear(producto.formatted("Alambre comprado por caja", METRO,
                compra(uno, " KX-100 ", CAJA, "100", "\"1080\"") + "," + compra(dos, "KX-200", METRO, "1", "11.2")));
        // En orden alfabético: "Mayorista Dos" va primero.
        assertThat((String) JsonPath.read(json, "$.proveedores[0].codigo")).isEqualTo("KX-200");
        assertThat((String) JsonPath.read(json, "$.proveedores[1].codigo")).isEqualTo("KX-100");
        assertThat((String) JsonPath.read(json, "$.proveedores[1].factorCompra")).isEqualTo("100");
        assertThat((String) JsonPath.read(json, "$.proveedores[1].ultimoCosto")).isEqualTo("1080.00");

        buscar("kx-100").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elementos[0].nombre").value("Alambre comprado por caja"));

        guardar(post("/api/productos"), producto.formatted("Choca", METRO, compra(uno, "kx-100", METRO, "1", "1")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Ese proveedor ya usa el código kx-100 en otro producto"));
        crear(producto.formatted("Otro producto, otra casa", METRO, compra(dos, "KX-100", METRO, "1", "null")));
        buscar("KX-100").andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void cambiarProveedoresSubeLaVersionYQuedaEnBitacora() throws Exception {
        String uno = crearProveedor("Casa \\\"Uno\\\"", "null");
        String dos = crearProveedor("Casa Dos", "null");
        String producto = """
                {"nombre":"Bisagra prueba proveedor","unidadId":"%s","precioMenudeo":"20","version":%d,"proveedores":[%s]}
                """;
        String json = crear(producto.formatted(PIEZA, 0, compra(uno, "B1", CAJA, "12", "90")));
        String id = JsonPath.read(json, "$.id");
        String url = "/api/productos/" + id;

        // Solo cambia el costo.
        String cambio = producto.formatted(PIEZA, 0, compra(uno, "B1", CAJA, "12", "96"));
        guardar(put(url), cambio).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.proveedores[0].ultimoCosto").value("96.00"));
        guardar(put(url), cambio).andExpect(status().isConflict());
        // Sale uno y entra otro con el mismo código; guardar lo mismo otra vez no agrega nada a la bitácora.
        guardar(put(url), producto.formatted(PIEZA, 1, compra(dos, "B1", PIEZA, "1", "8"))).andExpect(status().isOk());
        guardar(put(url), producto.formatted(PIEZA, 2, compra(dos, "B1", PIEZA, "1", "8"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.proveedores.length()").value(1))
                .andExpect(jsonPath("$.proveedores[0].proveedorId").value(dos));

        // Alta, cambio de costo, baja y alta.
        assertThat(jdbc.queryForObject("""
                select count(*) from auditoria
                where accion = 'PROVEEDOR_DE_PRODUCTO_CAMBIADO' and entidad_id = ?::uuid
                """, Integer.class, id)).isEqualTo(4);
        assertThat(jdbc.queryForObject("""
                select count(*) from auditoria where entidad_id = ?::uuid
                  and detalle #>> '{cambio,0,costo}' = '90.00' and detalle #>> '{cambio,1,costo}' = '96.00'
                """, Integer.class, id)).isEqualTo(1);
    }

    @Test
    void sinCostoVerElCostoDelProveedorNoSeVeNiSePierde() throws Exception {
        String proveedor = crearProveedor("Costo reservado", "null");
        String producto = """
                {"nombre":"Cerradura reservada","unidadId":"%s","precioMenudeo":"300","version":0,"proveedores":[%s]}
                """;
        String id = JsonPath.read(crear(producto.formatted(PIEZA, compra(proveedor, "CR-1", PIEZA, "1", "210"))), "$.id");

        mvc.perform(put("/api/productos/" + id).with(csrf())
                        .with(user("capturista").authorities(() -> "CATALOGO_ADMINISTRAR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(producto.formatted(PIEZA, compra(proveedor, "CR-2", PIEZA, "1", "1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proveedores[0].ultimoCosto").value(nullValue()));
        mvc.perform(get("/api/productos/" + id).session(admin))
                .andExpect(jsonPath("$.proveedores[0].codigo").value("CR-2"))
                .andExpect(jsonPath("$.proveedores[0].ultimoCosto").value("210.00"));
    }

    @Test
    void laUnidadDeCompraYElProveedorSeValidan() throws Exception {
        String proveedor = crearProveedor("Valida compra", "null");
        String producto = """
                {"nombre":"Compra mala","unidadId":"%s","precioMenudeo":"1","proveedores":[%s]}
                """;
        for (String mala : List.of(
                compra(proveedor, "", CAJA, "0", "1"),
                compra(proveedor, "", CAJA, "2.5", "1"),
                compra(proveedor, "", PIEZA, "10", "1"),
                compra(proveedor, "", CAJA, "10", "-1"),
                compra(PIEZA, "", CAJA, "10", "1"),
                compra(proveedor, "A", CAJA, "10", "1") + "," + compra(proveedor, "B", PIEZA, "1", "1"))) {
            guardar(post("/api/productos"), producto.formatted(PIEZA, mala)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void losProveedoresValidanNombreRfcVersionYPermiso() throws Exception {
        String id = crearProveedor("Ferretera Única", "\"fun010101ab1\"");
        guardar(post("/api/proveedores"), "{\"nombre\":\"FERRETERA ÚNICA\"}").andExpect(status().isConflict());
        guardar(post("/api/proveedores"), "{\"nombre\":\"Otra\",\"rfc\":\"FUN010101AB1\"}")
                .andExpect(status().isConflict());
        guardar(post("/api/proveedores"), "{\"nombre\":\"Otra\",\"rfc\":\"FUN01\"}")
                .andExpect(status().isBadRequest());
        // El RFC genérico de extranjeros sí se repite.
        crearProveedor("Importadora A", "\"XEXX010101000\"");
        crearProveedor("Importadora B", "\"XEXX010101000\"");

        String cambio = "{\"nombre\":\"Ferretera Única\",\"rfc\":\"FUN010101AB1\",\"activo\":false,\"version\":0}";
        guardar(put("/api/proveedores/" + id), cambio).andExpect(status().isOk())
                .andExpect(jsonPath("$.rfc").value("FUN010101AB1")).andExpect(jsonPath("$.activo").value(false));
        guardar(put("/api/proveedores/" + id), cambio).andExpect(status().isConflict());

        mvc.perform(get("/api/proveedores").with(user("vendedor").authorities(() -> "PRODUCTO_CONSULTAR")))
                .andExpect(status().isForbidden());
    }
}

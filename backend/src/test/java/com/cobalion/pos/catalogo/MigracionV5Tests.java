package com.cobalion.pos.catalogo;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** V5 sobre una base que ya tenía datos en V4: los códigos de barras no se pierden. */
@Testcontainers
class MigracionV5Tests {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Test
    void losCodigosDeBarrasPasanATipoBarras() {
        var datos = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(datos);
        Flyway.configure().dataSource(datos).target("4").load().migrate();
        jdbc.execute("""
                INSERT INTO producto (id, sku, nombre, unidad_id, precio_menudeo, texto_busqueda)
                VALUES ('0193f2a0-0000-7000-8000-000000000901', 'FER-1', 'Martillo',
                        '0193f2a0-0000-7000-8000-000000000201', 10, 'fer-1 martiyo 111 222');
                INSERT INTO producto_codigo_barras VALUES
                    ('0193f2a0-0000-7000-8000-000000000901', '111'), ('0193f2a0-0000-7000-8000-000000000901', '222');
                """);

        Flyway.configure().dataSource(datos).target("5").load().migrate();

        assertThat(jdbc.queryForList("""
                SELECT p.sku || ':' || c.tipo || ':' || c.codigo FROM producto_codigo c
                JOIN producto p ON p.id = c.producto_id ORDER BY c.codigo
                """, String.class)).containsExactly("FER-1:BARRAS:111", "FER-1:BARRAS:222");
        assertThat(jdbc.queryForObject("SELECT to_regclass('producto_codigo_barras')::text", String.class)).isNull();
    }
}

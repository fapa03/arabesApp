package com.cobalion.pos.catalogo.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ProductoRepository extends JpaRepository<Producto, UUID> {

    boolean existsBySkuIgnoreCase(String sku);

    @Query(value = "SELECT nextval('producto_sku_seq')", nativeQuery = true)
    long siguienteConsecutivoSku();

    @Query(value = """
            SELECT count(*) > 0 FROM producto_codigo_barras
            WHERE codigo = :codigo AND (CAST(:productoId AS uuid) IS NULL OR producto_id <> CAST(:productoId AS uuid))
            """, nativeQuery = true)
    boolean codigoBarrasEnUso(String codigo, UUID productoId);
}

package com.cobalion.pos.catalogo.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ProductoRepository extends JpaRepository<Producto, UUID> {

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsByLegacyOdooId(Integer legacyOdooId);

    @Query(value = "SELECT nextval('producto_sku_seq')", nativeQuery = true)
    long siguienteConsecutivoSku();

    @Query(value = """
            SELECT count(*) > 0 FROM producto_codigo
            WHERE tipo = :tipo AND upper(codigo) = upper(:codigo)
              AND (CAST(:productoId AS uuid) IS NULL OR producto_id <> CAST(:productoId AS uuid))
            """, nativeQuery = true)
    boolean codigoEnOtroProducto(String tipo, String codigo, UUID productoId);

    @Query(value = """
            SELECT count(*) > 0 FROM presentacion
            WHERE upper(codigo_barras) = upper(:codigo)
              AND (CAST(:productoId AS uuid) IS NULL OR producto_id <> CAST(:productoId AS uuid))
            """, nativeQuery = true)
    boolean codigoEnPresentacionDeOtroProducto(String codigo, UUID productoId);

    @Query(value = """
            SELECT count(*) > 0 FROM producto_proveedor
            WHERE proveedor_id = :proveedorId AND upper(codigo) = upper(:codigo)
              AND (CAST(:productoId AS uuid) IS NULL OR producto_id <> CAST(:productoId AS uuid))
            """, nativeQuery = true)
    boolean codigoDeProveedorEnOtroProducto(UUID proveedorId, String codigo, UUID productoId);
}

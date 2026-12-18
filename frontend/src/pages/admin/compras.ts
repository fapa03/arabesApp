import type { ProductoDetalle, ProductoProveedor } from '../../api/catalogo'

/** Renglón de proveedor en edición: todo como texto. `clave` solo sirve para React. */
export interface CompraEditable {
  clave: string
  proveedorId: string
  codigo: string
  /** Vacío = la misma unidad en que se vende. */
  unidadCompraId: string
  factorCompra: string
  ultimoCosto: string
}

export function aCompras(producto: ProductoDetalle | null): CompraEditable[] {
  return (producto?.proveedores ?? []).map((p) => ({
    clave: p.proveedorId,
    proveedorId: p.proveedorId,
    codigo: p.codigo ?? '',
    unidadCompraId: p.unidadCompraId === producto?.unidadId ? '' : p.unidadCompraId,
    factorCompra: p.factorCompra,
    ultimoCosto: p.ultimoCosto ?? '',
  }))
}

export function aCompraRequest(c: CompraEditable, unidadBaseId: string, veCosto: boolean): ProductoProveedor {
  const mismaUnidad = c.unidadCompraId === '' || c.unidadCompraId === unidadBaseId
  return {
    proveedorId: c.proveedorId,
    codigo: c.codigo.trim() || null,
    unidadCompraId: mismaUnidad ? unidadBaseId : c.unidadCompraId,
    factorCompra: mismaUnidad ? '1' : c.factorCompra.trim(),
    ultimoCosto: veCosto ? c.ultimoCosto.trim() || null : null,
  }
}

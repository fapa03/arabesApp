import type { PresentacionRequest, ProductoDetalle } from '../../api/catalogo'

/** Renglón en edición: todo como texto. `clave` solo sirve para React; `id` existe si ya está guardada. */
export interface PresentacionEditable {
  clave: string
  id: string | null
  unidadId: string
  factor: string
  codigoBarras: string
  precio: string
}

export function aEditables(producto: ProductoDetalle | null): PresentacionEditable[] {
  return (producto?.presentaciones ?? []).map((p) => ({
    clave: p.id,
    id: p.id,
    unidadId: p.unidadId,
    factor: p.factor,
    codigoBarras: p.codigoBarras ?? '',
    precio: p.precio ?? '',
  }))
}

export function aRequest(p: PresentacionEditable): PresentacionRequest {
  return {
    id: p.id,
    unidadId: p.unidadId,
    factor: p.factor.trim(),
    codigoBarras: p.codigoBarras.trim() || null,
    precio: p.precio.trim() || null,
  }
}

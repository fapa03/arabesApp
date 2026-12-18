import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './client'

// Tipos del API del catálogo. El dinero viaja como string con 2 decimales ("125.50").

export interface Pagina<T> {
  elementos: T[]
  total: number
  pagina: number
  tamano: number
}

export interface Unidad {
  id: string
  codigo: string
  nombre: string
  claveSat: string
  permiteFraccion: boolean
}

export interface Categoria {
  id: string
  nombre: string
}

export type TipoCodigo = 'BARRAS' | 'REFERENCIA'

export interface CodigoProducto {
  tipo: TipoCodigo
  codigo: string
}

export interface Presentacion {
  id: string
  unidadId: string
  /** Unidades base que contiene, como string ("100", "0.5"). */
  factor: string
  codigoBarras: string | null
  /** null = precio menudeo × factor. */
  precio: string | null
}

export type PresentacionRequest = Omit<Presentacion, 'id'> & { id: string | null }

export interface ProductoProveedor {
  proveedorId: string
  /** Con el que factura el proveedor. */
  codigo: string | null
  unidadCompraId: string
  /** Unidades base que trae la unidad de compra, como string ("100"). */
  factorCompra: string
  /** Sin IVA, por unidad de compra. null si no se conoce o el usuario no tiene COSTO_VER. */
  ultimoCosto: string | null
}

export interface ProductoFila {
  id: string
  sku: string
  nombre: string
  marca: string | null
  categoria: string | null
  unidad: string
  precioMenudeo: string
  precioMayoreo: string | null
  /** null si el usuario no tiene COSTO_VER. */
  costo: string | null
  activo: boolean
  /** Solo si se buscó el código de barras de una presentación; `precio` ya es el que se cobra. */
  presentacion: {
    id: string
    unidad: string
    factor: string
    precio: string
    precioFactura: string | null
  } | null
  /** Cantidad desde la que aplica precioMayoreo; null = el mayoreo no está configurado. */
  mayoreoDesde: string | null
  /** Precio si piden factura; null = el mismo. */
  precioFactura: string | null
}

export interface ProductoDetalle {
  id: string
  version: number
  sku: string
  nombre: string
  descripcion: string | null
  marca: string | null
  categoriaId: string | null
  unidadId: string
  claveSat: string
  precioMenudeo: string
  precioMayoreo: string | null
  costo: string | null
  tasaIva: string
  activo: boolean
  codigos: CodigoProducto[]
  presentaciones: Presentacion[]
  mayoreoDesde: string | null
  etiquetaIds: string[]
  proveedores: ProductoProveedor[]
}

export interface ProductoRequest {
  sku?: string | null
  nombre: string
  descripcion?: string | null
  marca?: string | null
  categoriaId?: string | null
  unidadId: string
  claveSat?: string | null
  precioMenudeo: string
  precioMayoreo?: string | null
  costo?: string | null
  codigos: CodigoProducto[]
  presentaciones: PresentacionRequest[]
  /** Va junto con precioMayoreo o ninguno. */
  mayoreoDesde?: string | null
  etiquetaIds: string[]
  proveedores: ProductoProveedor[]
  activo: boolean
  version?: number
}

export interface FiltroProductos {
  q: string
  incluirInactivos?: boolean
  pagina?: number
  tamano?: number
}

export function useProductos({ q, incluirInactivos = false, pagina = 0, tamano = 50 }: FiltroProductos) {
  const params = new URLSearchParams({
    q,
    incluirInactivos: String(incluirInactivos),
    pagina: String(pagina),
    tamano: String(tamano),
  })
  return useQuery({
    queryKey: ['productos', { q, incluirInactivos, pagina, tamano }],
    queryFn: () => api<Pagina<ProductoFila>>(`/api/productos?${params}`),
    placeholderData: keepPreviousData,
  })
}

export function useProducto(id: string | null) {
  return useQuery({
    queryKey: ['producto', id],
    queryFn: () => api<ProductoDetalle>(`/api/productos/${id}`),
    enabled: !!id,
  })
}

export function useUnidades() {
  return useQuery({ queryKey: ['unidades'], queryFn: () => api<Unidad[]>('/api/unidades'), staleTime: Infinity })
}

export function useCategorias() {
  return useQuery({ queryKey: ['categorias'], queryFn: () => api<Categoria[]>('/api/categorias') })
}

export function useCrearCategoria() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (nombre: string) =>
      api<Categoria>('/api/categorias', { method: 'POST', body: JSON.stringify({ nombre }) }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['categorias'] }),
  })
}

export function useGuardarProducto() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, datos }: { id: string | null; datos: ProductoRequest }) =>
      id
        ? api<ProductoDetalle>(`/api/productos/${id}`, { method: 'PUT', body: JSON.stringify(datos) })
        : api<ProductoDetalle>('/api/productos', { method: 'POST', body: JSON.stringify(datos) }),
    onSuccess: (producto) => {
      qc.setQueryData(['producto', producto.id], producto)
      return qc.invalidateQueries({ queryKey: ['productos'] })
    },
  })
}

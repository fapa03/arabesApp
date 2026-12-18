import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './client'

export interface Etiqueta {
  id: string
  version: number
  nombre: string
  activa: boolean
  /** Cuánto sube el precio si la nota requiere factura ("5", "7.5"); null = no cambia precios. */
  porcentajeFactura: string | null
}

export interface EtiquetaRequest {
  nombre: string
  porcentajeFactura: string | null
  activa: boolean
  version?: number
}

export function useEtiquetas() {
  return useQuery({ queryKey: ['etiquetas'], queryFn: () => api<Etiqueta[]>('/api/etiquetas') })
}

export function useGuardarEtiqueta() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, datos }: { id: string | null; datos: EtiquetaRequest }) =>
      api<Etiqueta>(id ? `/api/etiquetas/${id}` : '/api/etiquetas', {
        method: id ? 'PUT' : 'POST',
        body: JSON.stringify(datos),
      }),
    onSuccess: () =>
      // El porcentaje cambia el precio con factura de los productos.
      Promise.all([
        qc.invalidateQueries({ queryKey: ['etiquetas'] }),
        qc.invalidateQueries({ queryKey: ['productos'] }),
      ]),
  })
}

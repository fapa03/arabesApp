import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './client'

export interface Proveedor {
  id: string
  version: number
  nombre: string
  rfc: string | null
  activo: boolean
}

export interface ProveedorRequest {
  nombre: string
  rfc: string | null
  activo: boolean
  version?: number
}

export function useProveedores() {
  return useQuery({ queryKey: ['proveedores'], queryFn: () => api<Proveedor[]>('/api/proveedores') })
}

export function useGuardarProveedor() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({ id, datos }: { id: string | null; datos: ProveedorRequest }) =>
      api<Proveedor>(id ? `/api/proveedores/${id}` : '/api/proveedores', {
        method: id ? 'PUT' : 'POST',
        body: JSON.stringify(datos),
      }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['proveedores'] }),
  })
}

import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, ApiError } from '../api/client'

export type Permiso =
  | 'PRODUCTO_CONSULTAR'
  | 'NOTA_CREAR'
  | 'CAJA_COBRAR'
  | 'CAJA_CORTE'
  | 'SISTEMA_ADMINISTRAR'
  | 'CATALOGO_ADMINISTRAR'
  | 'COSTO_VER'
  | 'DASHBOARD_TODO'
  | 'DASHBOARD_SUCURSAL'
  | (string & {})

export interface Sesion {
  id: string
  username: string
  nombreCompleto: string
  roles: string[]
  permisos: Permiso[]
  sucursales: string[]
}

const CLAVE = ['sesion'] as const

/** Sesión actual; `null` si no hay usuario autenticado. */
export function useSesion() {
  return useQuery({
    queryKey: CLAVE,
    queryFn: async () => {
      try {
        return await api<Sesion>('/api/auth/me')
      } catch (e) {
        if (e instanceof ApiError && e.status === 401) return null
        throw e
      }
    },
    staleTime: 5 * 60_000,
    retry: false,
  })
}

export function useLogin() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (datos: { username: string; password: string }) =>
      api<Sesion>('/api/auth/login', { method: 'POST', body: JSON.stringify(datos) }),
    onSuccess: (sesion) => qc.setQueryData(CLAVE, sesion),
  })
}

export function useLogout() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: () => api<void>('/api/auth/logout', { method: 'POST' }),
    onSettled: () => {
      qc.setQueryData(CLAVE, null)
      qc.clear()
    },
  })
}

export function tienePermiso(sesion: Sesion | null | undefined, permiso: Permiso) {
  return !!sesion?.permisos.includes(permiso)
}

/** Pantalla de inicio según lo que el usuario puede hacer. */
export function rutaInicial(sesion: Sesion): string {
  if (tienePermiso(sesion, 'SISTEMA_ADMINISTRAR') || tienePermiso(sesion, 'DASHBOARD_SUCURSAL')) return '/admin'
  if (tienePermiso(sesion, 'CAJA_COBRAR')) return '/caja'
  if (tienePermiso(sesion, 'NOTA_CREAR')) return '/mostrador'
  return '/admin'
}

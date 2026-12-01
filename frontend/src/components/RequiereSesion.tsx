import { Navigate, Outlet } from 'react-router'
import { tienePermiso, useSesion, type Permiso } from '../auth/sesion'

/** Protege rutas: sin sesión manda a /login; sin el permiso muestra "sin acceso". */
export function RequiereSesion({ permiso }: { permiso?: Permiso }) {
  const { data: sesion, isPending } = useSesion()

  if (isPending) return <p className="p-8 text-slate-500">Cargando…</p>
  if (!sesion) return <Navigate to="/login" replace />
  if (permiso && !tienePermiso(sesion, permiso)) {
    return <p className="p-8 text-red-700">No tienes acceso a esta pantalla.</p>
  }
  return <Outlet />
}

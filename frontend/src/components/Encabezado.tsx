import { NavLink, useNavigate } from 'react-router'
import { tienePermiso, useLogout, useSesion } from '../auth/sesion'

export function Encabezado({ titulo }: { titulo: string }) {
  const { data: sesion } = useSesion()
  const logout = useLogout()
  const navigate = useNavigate()

  const enlaces = [
    { to: '/mostrador', texto: 'Mostrador', visible: tienePermiso(sesion, 'NOTA_CREAR') },
    { to: '/caja', texto: 'Caja', visible: tienePermiso(sesion, 'CAJA_COBRAR') },
    { to: '/admin', texto: 'Admin', visible: true },
  ].filter((e) => e.visible)

  return (
    <header className="flex items-center gap-6 border-b border-slate-200 bg-white px-6 py-3">
      <span className="font-bold text-orange-600">Arabes</span>
      <h1 className="font-semibold text-slate-800">{titulo}</h1>
      <nav className="flex gap-3 text-sm">
        {enlaces.map((e) => (
          <NavLink
            key={e.to}
            to={e.to}
            className={({ isActive }) =>
              isActive ? 'font-semibold text-orange-600' : 'text-slate-600 hover:text-slate-900'
            }
          >
            {e.texto}
          </NavLink>
        ))}
      </nav>
      <div className="ml-auto flex items-center gap-4 text-sm">
        <span className="text-slate-600">
          {sesion?.nombreCompleto} <span className="text-slate-400">({sesion?.roles.join(', ')})</span>
        </span>
        <button
          onClick={() => logout.mutate(undefined, { onSettled: () => navigate('/login', { replace: true }) })}
          className="rounded-lg border border-slate-300 px-3 py-1 hover:bg-slate-50"
        >
          Salir
        </button>
      </div>
    </header>
  )
}

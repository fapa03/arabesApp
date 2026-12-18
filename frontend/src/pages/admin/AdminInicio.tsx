import { Link } from 'react-router'
import { tienePermiso, useSesion, type Permiso } from '../../auth/sesion'
import { Encabezado } from '../../components/Encabezado'

interface Seccion {
  titulo: string
  descripcion: string
  ruta?: string
  permiso?: Permiso
  sprint?: string
}

const SECCIONES: Seccion[] = [
  {
    titulo: 'Catálogo',
    descripcion: 'Productos, precios, códigos de barras y categorías.',
    ruta: '/admin/catalogo',
    permiso: 'CATALOGO_ADMINISTRAR',
  },
  {
    titulo: 'Etiquetas',
    descripcion: 'Etiquetas de producto y sobreprecio al facturar.',
    ruta: '/admin/etiquetas',
    permiso: 'CATALOGO_ADMINISTRAR',
  },
  {
    titulo: 'Proveedores',
    descripcion: 'A quién se le compra. Código y costo se capturan en cada producto.',
    ruta: '/admin/proveedores',
    permiso: 'CATALOGO_ADMINISTRAR',
  },
  { titulo: 'Inventario', descripcion: 'Ubicaciones, existencias, movimientos y ajustes.', sprint: 'Sprint S2' },
  { titulo: 'Usuarios y roles', descripcion: 'Altas, permisos y PIN de autorización.', sprint: 'Pendiente S0' },
  { titulo: 'Dashboards', descripcion: 'Ventas del día, ticket promedio y métodos de pago.', sprint: 'Sprint S6' },
]

export function AdminInicio() {
  const { data: sesion } = useSesion()
  const visibles = SECCIONES.filter((s) => !s.permiso || tienePermiso(sesion, s.permiso))

  return (
    <div className="flex h-full flex-col bg-slate-50">
      <Encabezado titulo="Administración" />
      <main className="grid max-w-5xl grid-cols-1 gap-4 p-6 sm:grid-cols-2">
        {visibles.map((s) =>
          s.ruta ? (
            <Link
              key={s.titulo}
              to={s.ruta}
              className="rounded-2xl border border-slate-200 bg-white p-6 shadow-sm hover:border-orange-400"
            >
              <p className="text-lg font-semibold text-slate-800">{s.titulo}</p>
              <p className="mt-1 text-sm text-slate-600">{s.descripcion}</p>
            </Link>
          ) : (
            <div key={s.titulo} className="rounded-2xl border border-dashed border-slate-300 bg-white p-6">
              <p className="text-xs font-semibold tracking-wide text-orange-600 uppercase">{s.sprint}</p>
              <p className="mt-1 text-lg font-semibold text-slate-400">{s.titulo}</p>
              <p className="mt-1 text-sm text-slate-400">{s.descripcion}</p>
            </div>
          ),
        )}
      </main>
    </div>
  )
}

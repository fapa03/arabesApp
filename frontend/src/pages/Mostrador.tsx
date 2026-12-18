import { useState } from 'react'
import { useProductos, type ProductoFila } from '../api/catalogo'
import { Encabezado } from '../components/Encabezado'
import { dinero } from '../lib/formato'
import { useDebounced } from '../lib/useDebounced'

const conFactura = (p: ProductoFila) => (p.presentacion ? p.presentacion.precioFactura : p.precioFactura)

/**
 * Por ahora: consulta de precios (buscar por nombre, SKU o cualquier código, también el de una caja).
 * El carrito, la pantalla del cliente y "Enviar a caja" llegan en el Sprint S3, según el diseño en Figma.
 */
export function Mostrador() {
  const [texto, setTexto] = useState('')
  const q = useDebounced(texto, 200)
  const { data, isFetching } = useProductos({ q, tamano: 20 })
  const hayBusqueda = q.trim() !== ''

  return (
    <div className="flex h-full flex-col bg-slate-50">
      <Encabezado titulo="Mostrador" />
      <main className="mx-auto flex w-full max-w-4xl flex-1 flex-col overflow-hidden p-6">
        <input
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          onFocus={(e) => e.target.select()}
          placeholder="Busca un producto o escanea su código…"
          className="w-full rounded-xl border-2 border-slate-300 bg-white px-5 py-4 text-xl focus:border-orange-500 focus:outline-none"
          autoFocus
        />
        <p className="mt-2 text-sm text-slate-500">
          {hayBusqueda
            ? `${data?.total ?? 0} resultado${data?.total === 1 ? '' : 's'}${isFetching ? ' · buscando…' : ''}`
            : 'Consulta de precios. El carrito y el envío a caja llegan en el Sprint S3.'}
        </p>

        {hayBusqueda && (
          <ul className="mt-4 flex-1 space-y-2 overflow-y-auto">
            {data?.elementos.map((p) => (
              <li
                key={p.id}
                className="flex items-center gap-4 rounded-xl border border-slate-200 bg-white px-5 py-3 shadow-sm"
              >
                <div className="min-w-0 flex-1">
                  <p className="truncate text-lg font-medium text-slate-800">{p.nombre}</p>
                  <p className="text-sm text-slate-500">
                    <span className="font-mono">{p.sku}</span>
                    {p.marca && ` · ${p.marca}`}
                    {p.categoria && ` · ${p.categoria}`}
                  </p>
                </div>
                <div className="text-right">
                  <p className="text-2xl font-bold text-slate-900 tabular-nums">{dinero(p.presentacion?.precio ?? p.precioMenudeo)}</p>
                  <p className="text-xs text-slate-500">
                    {p.presentacion
                      ? `${p.presentacion.unidad} de ${p.presentacion.factor} ${p.unidad} · suelto ${dinero(p.precioMenudeo)}`
                      : `por ${p.unidad}`}
                    {!p.presentacion &&
                      p.mayoreoDesde &&
                      ` · mayoreo ${dinero(p.precioMayoreo)} desde ${p.mayoreoDesde}`}
                  </p>
                  {conFactura(p) && (
                    <p className="text-sm font-medium text-orange-700 tabular-nums">con factura {dinero(conFactura(p))}</p>
                  )}
                </div>
              </li>
            ))}
          </ul>
        )}
      </main>
    </div>
  )
}

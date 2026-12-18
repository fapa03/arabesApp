import { useState } from 'react'
import { useProducto, useProductos } from '../../api/catalogo'
import { tienePermiso, useSesion } from '../../auth/sesion'
import { Encabezado } from '../../components/Encabezado'
import { dinero } from '../../lib/formato'
import { useDebounced } from '../../lib/useDebounced'
import { ProductoForm } from './ProductoForm'

const TAMANO = 50

/** Panel lateral: `null` cerrado, `'nuevo'` alta, o el id del producto en edición. */
type Editor = null | 'nuevo' | string

export function Catalogo() {
  const { data: sesion } = useSesion()
  const veCosto = tienePermiso(sesion, 'COSTO_VER')

  const [texto, setTexto] = useState('')
  const [incluirInactivos, setIncluirInactivos] = useState(false)
  const [pagina, setPagina] = useState(0)
  const [editor, setEditor] = useState<Editor>(null)
  const q = useDebounced(texto)

  const { data, isFetching, error } = useProductos({ q, incluirInactivos, pagina, tamano: TAMANO })
  const idEdicion = editor && editor !== 'nuevo' ? editor : null
  const producto = useProducto(idEdicion)

  const total = data?.total ?? 0
  const paginas = Math.max(1, Math.ceil(total / TAMANO))

  return (
    <div className="flex h-full flex-col bg-slate-50">
      <Encabezado titulo="Catálogo" />

      <div className="flex flex-1 overflow-hidden">
        <main className="flex flex-1 flex-col overflow-hidden p-6">
          <div className="mb-4 flex flex-wrap items-center gap-3">
            <input
              value={texto}
              onChange={(e) => {
                setTexto(e.target.value)
                setPagina(0)
              }}
              placeholder="Buscar por nombre, marca, SKU o cualquier código…"
              className="w-full max-w-lg rounded-lg border border-slate-300 bg-white px-4 py-2 focus:border-orange-500 focus:ring-2 focus:ring-orange-200 focus:outline-none"
              autoFocus
            />
            <label className="flex items-center gap-2 text-sm text-slate-600">
              <input
                type="checkbox"
                checked={incluirInactivos}
                onChange={(e) => {
                  setIncluirInactivos(e.target.checked)
                  setPagina(0)
                }}
              />
              Incluir inactivos
            </label>
            <span className="text-sm text-slate-500">
              {total} producto{total === 1 ? '' : 's'}
              {isFetching && ' · buscando…'}
            </span>
            <button
              onClick={() => setEditor('nuevo')}
              className="ml-auto rounded-lg bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700"
            >
              + Nuevo producto
            </button>
          </div>

          {error && <p className="mb-3 text-sm text-red-700">{error.message}</p>}

          <div className="flex-1 overflow-auto rounded-xl border border-slate-200 bg-white">
            <table className="w-full text-sm">
              <thead className="sticky top-0 bg-slate-100 text-left text-xs tracking-wide text-slate-500 uppercase">
                <tr>
                  <th className="px-4 py-2">SKU</th>
                  <th className="px-4 py-2">Producto</th>
                  <th className="px-4 py-2">Categoría</th>
                  <th className="px-4 py-2">Unidad</th>
                  <th className="px-4 py-2 text-right">Menudeo</th>
                  <th className="px-4 py-2 text-right">Mayoreo</th>
                  {veCosto && <th className="px-4 py-2 text-right">Costo</th>}
                </tr>
              </thead>
              <tbody>
                {data?.elementos.map((p) => (
                  <tr
                    key={p.id}
                    onClick={() => setEditor(p.id)}
                    className={`cursor-pointer border-t border-slate-100 hover:bg-orange-50 ${
                      editor === p.id ? 'bg-orange-50' : ''
                    } ${p.activo ? '' : 'text-slate-400'}`}
                  >
                    <td className="px-4 py-2 font-mono text-xs">{p.sku}</td>
                    <td className="px-4 py-2">
                      <span className="font-medium">{p.nombre}</span>
                      {p.marca && <span className="ml-2 text-slate-400">{p.marca}</span>}
                      {!p.activo && <span className="ml-2 text-xs">(inactivo)</span>}
                    </td>
                    <td className="px-4 py-2 text-slate-500">{p.categoria ?? '—'}</td>
                    <td className="px-4 py-2 text-slate-500">{p.unidad}</td>
                    <td className="px-4 py-2 text-right tabular-nums">{dinero(p.precioMenudeo)}</td>
                    <td className="px-4 py-2 text-right tabular-nums">
                      {dinero(p.precioMayoreo)}
                      {p.precioMayoreo && (
                        <span className="block text-xs text-slate-400">
                          {p.mayoreoDesde ? `desde ${p.mayoreoDesde}` : 'sin mínimo: no aplica'}
                        </span>
                      )}
                    </td>
                    {veCosto && <td className="px-4 py-2 text-right text-slate-500 tabular-nums">{dinero(p.costo)}</td>}
                  </tr>
                ))}
                {data && data.elementos.length === 0 && (
                  <tr>
                    <td colSpan={7} className="px-4 py-10 text-center text-slate-400">
                      No se encontraron productos.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>

          {paginas > 1 && (
            <div className="mt-3 flex items-center justify-end gap-3 text-sm text-slate-600">
              <button
                disabled={pagina === 0}
                onClick={() => setPagina((p) => p - 1)}
                className="rounded border border-slate-300 px-3 py-1 disabled:opacity-40"
              >
                Anterior
              </button>
              Página {pagina + 1} de {paginas}
              <button
                disabled={pagina + 1 >= paginas}
                onClick={() => setPagina((p) => p + 1)}
                className="rounded border border-slate-300 px-3 py-1 disabled:opacity-40"
              >
                Siguiente
              </button>
            </div>
          )}
        </main>

        {editor && (
          <aside className="w-[34rem] shrink-0 border-l border-slate-200 bg-white">
            {editor === 'nuevo' ? (
              <ProductoForm
                key="nuevo"
                inicial={null}
                veCosto={veCosto}
                onGuardado={(p) => setEditor(p.id)}
                onCancelar={() => setEditor(null)}
              />
            ) : producto.data ? (
              <ProductoForm
                key={`${producto.data.id}-${producto.data.version}`}
                inicial={producto.data}
                veCosto={veCosto}
                onGuardado={() => setEditor(null)}
                onCancelar={() => setEditor(null)}
              />
            ) : (
              <p className="p-6 text-slate-500">{producto.error ? producto.error.message : 'Cargando…'}</p>
            )}
          </aside>
        )}
      </div>
    </div>
  )
}

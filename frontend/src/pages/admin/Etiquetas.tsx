import { useState, type FormEvent } from 'react'
import { useEtiquetas, useGuardarEtiqueta, type Etiqueta } from '../../api/etiquetas'
import { Encabezado } from '../../components/Encabezado'

const entrada =
  'w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:ring-2 focus:ring-orange-200 focus:outline-none'

/** Etiquetas de producto y su sobreprecio al facturar (ADR-028). */
export function Etiquetas() {
  const { data: etiquetas, error } = useEtiquetas()
  const [editando, setEditando] = useState<Etiqueta | 'nueva' | null>(null)
  const cerrar = () => setEditando(null)

  return (
    <div className="flex h-full flex-col bg-slate-50">
      <Encabezado titulo="Etiquetas" />
      <main className="w-full max-w-3xl overflow-y-auto p-6">
        <div className="mb-4 flex items-start gap-4">
          <p className="text-sm text-slate-600">
            Marca productos con una etiqueta. Si la etiqueta tiene sobreprecio, el producto sube ese porcentaje cuando el
            cliente pide factura. Con varias etiquetas se usa el porcentaje más alto.
          </p>
          <button
            onClick={() => setEditando('nueva')}
            className="shrink-0 rounded-lg bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700"
          >
            + Nueva etiqueta
          </button>
        </div>

        {editando && (
          <EtiquetaForm
            key={editando === 'nueva' ? 'nueva' : editando.id}
            inicial={editando === 'nueva' ? null : editando}
            onCerrar={cerrar}
          />
        )}
        {error && <p className="mb-3 text-sm text-red-700">{error.message}</p>}

        <div className="rounded-xl border border-slate-200 bg-white">
          <table className="w-full text-sm">
            <thead className="bg-slate-100 text-left text-xs tracking-wide text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-2">Etiqueta</th>
                <th className="px-4 py-2 text-right">Sobreprecio al facturar</th>
                <th className="px-4 py-2" />
              </tr>
            </thead>
            <tbody>
              {etiquetas?.map((e) => (
                <tr key={e.id} className={`border-t border-slate-100 ${e.activa ? '' : 'text-slate-400'}`}>
                  <td className="px-4 py-2 font-medium">
                    {e.nombre}
                    {!e.activa && <span className="ml-2 text-xs font-normal">(inactiva)</span>}
                  </td>
                  <td className="px-4 py-2 text-right tabular-nums">
                    {e.porcentajeFactura ? `+${e.porcentajeFactura} %` : '—'}
                  </td>
                  <td className="px-4 py-2 text-right">
                    <button
                      onClick={() => setEditando(e)}
                      aria-label={`Editar ${e.nombre}`}
                      className="text-orange-700 hover:underline"
                    >
                      Editar
                    </button>
                  </td>
                </tr>
              ))}
              {etiquetas?.length === 0 && (
                <tr>
                  <td colSpan={3} className="px-4 py-10 text-center text-slate-400">
                    Todavía no hay etiquetas.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </main>
    </div>
  )
}

function EtiquetaForm({ inicial, onCerrar }: { inicial: Etiqueta | null; onCerrar: () => void }) {
  const guardar = useGuardarEtiqueta()
  const [nombre, setNombre] = useState(inicial?.nombre ?? '')
  const [porcentaje, setPorcentaje] = useState(inicial?.porcentajeFactura ?? '')
  const [activa, setActiva] = useState(inicial?.activa ?? true)

  function enviar(e: FormEvent) {
    e.preventDefault()
    guardar.mutate(
      {
        id: inicial?.id ?? null,
        datos: {
          nombre: nombre.trim(),
          porcentajeFactura: porcentaje.trim() || null,
          activa,
          version: inicial?.version,
        },
      },
      { onSuccess: onCerrar },
    )
  }

  return (
    <form onSubmit={enviar} className="mb-4 rounded-xl border border-slate-200 bg-white p-4">
      <div className="grid grid-cols-[1fr_12rem] gap-3">
        <label className="block">
          <span className="mb-1 block text-xs font-medium text-slate-600">Nombre *</span>
          <input
            className={entrada}
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            placeholder="Sobreprecio al facturar"
            maxLength={60}
            required
            autoFocus
          />
        </label>
        <label className="block">
          <span className="mb-1 block text-xs font-medium text-slate-600">Sobreprecio al facturar (%)</span>
          <input
            className={entrada}
            value={porcentaje}
            onChange={(e) => setPorcentaje(e.target.value)}
            inputMode="decimal"
            pattern="\d{1,3}(\.\d{1,2})?"
            title="Porcentaje mayor a 0 y hasta 100, con 2 decimales como máximo"
            placeholder="Vacío = sin cambio"
          />
        </label>
      </div>
      <div className="mt-3 flex items-center gap-3">
        <label className="mr-auto flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={activa} onChange={(e) => setActiva(e.target.checked)} />
          Activa
        </label>
        <button type="button" onClick={onCerrar} className="px-3 py-2 text-sm text-slate-600">
          Cancelar
        </button>
        <button
          type="submit"
          disabled={guardar.isPending}
          className="rounded-lg bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700 disabled:opacity-50"
        >
          {guardar.isPending ? 'Guardando…' : 'Guardar'}
        </button>
      </div>
      {guardar.error && (
        <p className="mt-3 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{guardar.error.message}</p>
      )}
    </form>
  )
}

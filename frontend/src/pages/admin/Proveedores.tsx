import { useState, type FormEvent } from 'react'
import { useGuardarProveedor, useProveedores, type Proveedor } from '../../api/proveedores'
import { Encabezado } from '../../components/Encabezado'

const entrada =
  'w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:ring-2 focus:ring-orange-200 focus:outline-none'

/** A quién se le compra. Su código y costo de cada producto se capturan en el producto (ADR-028). */
export function Proveedores() {
  const { data: proveedores, error } = useProveedores()
  const [editando, setEditando] = useState<Proveedor | 'nuevo' | null>(null)

  return (
    <div className="flex h-full flex-col bg-slate-50">
      <Encabezado titulo="Proveedores" />
      <main className="w-full max-w-3xl overflow-y-auto p-6">
        <div className="mb-4 flex items-start gap-4">
          <p className="mr-auto text-sm text-slate-600">
            Da de alta a quién le compras. El código y el costo con que te vende cada producto se capturan en el
            catálogo, dentro del producto.
          </p>
          <button
            onClick={() => setEditando('nuevo')}
            className="shrink-0 rounded-lg bg-orange-600 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-700"
          >
            + Nuevo proveedor
          </button>
        </div>

        {editando && (
          <ProveedorForm
            key={editando === 'nuevo' ? 'nuevo' : editando.id}
            inicial={editando === 'nuevo' ? null : editando}
            onCerrar={() => setEditando(null)}
          />
        )}
        {error && <p className="mb-3 text-sm text-red-700">{error.message}</p>}

        <div className="rounded-xl border border-slate-200 bg-white">
          <table className="w-full text-sm">
            <thead className="bg-slate-100 text-left text-xs tracking-wide text-slate-500 uppercase">
              <tr>
                <th className="px-4 py-2">Proveedor</th>
                <th className="px-4 py-2">RFC</th>
                <th className="px-4 py-2" />
              </tr>
            </thead>
            <tbody>
              {proveedores?.map((p) => (
                <tr key={p.id} className={`border-t border-slate-100 ${p.activo ? '' : 'text-slate-400'}`}>
                  <td className="px-4 py-2 font-medium">
                    {p.nombre}
                    {!p.activo && <span className="ml-2 text-xs font-normal">(inactivo)</span>}
                  </td>
                  <td className="px-4 py-2 font-mono">{p.rfc ?? '—'}</td>
                  <td className="px-4 py-2 text-right">
                    <button
                      onClick={() => setEditando(p)}
                      aria-label={`Editar ${p.nombre}`}
                      className="text-orange-700 hover:underline"
                    >
                      Editar
                    </button>
                  </td>
                </tr>
              ))}
              {proveedores?.length === 0 && (
                <tr>
                  <td colSpan={3} className="px-4 py-10 text-center text-slate-400">
                    Todavía no hay proveedores.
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

function ProveedorForm({ inicial, onCerrar }: { inicial: Proveedor | null; onCerrar: () => void }) {
  const guardar = useGuardarProveedor()
  const [nombre, setNombre] = useState(inicial?.nombre ?? '')
  const [rfc, setRfc] = useState(inicial?.rfc ?? '')
  const [activo, setActivo] = useState(inicial?.activo ?? true)

  function enviar(e: FormEvent) {
    e.preventDefault()
    guardar.mutate(
      {
        id: inicial?.id ?? null,
        datos: { nombre: nombre.trim(), rfc: rfc.trim() || null, activo, version: inicial?.version },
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
            maxLength={120}
            required
            autoFocus
          />
        </label>
        <label className="block">
          <span className="mb-1 block text-xs font-medium text-slate-600">RFC</span>
          <input
            className={`${entrada} font-mono uppercase placeholder:normal-case`}
            value={rfc}
            onChange={(e) => setRfc(e.target.value)}
            pattern="[A-Za-zÑñ&]{3,4}\d{6}[A-Za-z0-9]{3}"
            title="12 caracteres si es empresa, 13 si es persona"
            maxLength={13}
            placeholder="Opcional"
          />
        </label>
      </div>
      <div className="mt-3 flex items-center gap-3">
        <label className="mr-auto flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={activo} onChange={(e) => setActivo(e.target.checked)} />
          Activo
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

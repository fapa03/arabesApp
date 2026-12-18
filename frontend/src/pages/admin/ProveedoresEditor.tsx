import type { Unidad } from '../../api/catalogo'
import type { Proveedor } from '../../api/proveedores'
import type { CompraEditable } from './compras'

const celda =
  'w-full rounded-lg border border-slate-300 px-2 py-1.5 text-sm focus:border-orange-500 focus:ring-2 focus:ring-orange-200 focus:outline-none disabled:bg-slate-100'

/** Quién vende el producto, con qué código, en qué unidad y a qué costo. */
export function ProveedoresEditor({
  valor,
  onCambio,
  proveedores,
  unidades,
  unidadBase,
  veCosto,
}: {
  valor: CompraEditable[]
  onCambio: (v: CompraEditable[]) => void
  proveedores: Proveedor[]
  unidades: Unidad[]
  unidadBase: Unidad | undefined
  veCosto: boolean
}) {
  const cambiar = (clave: string, cambio: Partial<CompraEditable>) =>
    onCambio(valor.map((c) => (c.clave === clave ? { ...c, ...cambio } : c)))
  const usados = new Set(valor.map((c) => c.proveedorId))
  const base = unidadBase?.codigo ?? 'unidad base'
  const quedan = proveedores.some((p) => p.activo && !usados.has(p.id))

  return (
    <fieldset>
      <legend className="mb-1 text-xs font-medium text-slate-600">Proveedores</legend>
      <div className="space-y-2">
        {valor.map((c) => {
          const mismaUnidad = c.unidadCompraId === '' || c.unidadCompraId === unidadBase?.id
          return (
            <div key={c.clave} className="rounded-lg border border-slate-200 p-2 text-xs text-slate-500">
              <div className="flex items-center gap-2">
                <select
                  aria-label="Proveedor"
                  className={celda}
                  value={c.proveedorId}
                  onChange={(e) => cambiar(c.clave, { proveedorId: e.target.value })}
                  required
                >
                  <option value="">Elige un proveedor…</option>
                  {proveedores
                    .filter((p) => p.id === c.proveedorId || (p.activo && !usados.has(p.id)))
                    .map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.nombre}
                        {!p.activo && ' (inactivo)'}
                      </option>
                    ))}
                </select>
                <button
                  type="button"
                  aria-label="Quitar proveedor"
                  title="Quitar"
                  onClick={() => onCambio(valor.filter((o) => o.clave !== c.clave))}
                  className="px-1 text-base text-slate-400 hover:text-red-700"
                >
                  ×
                </button>
              </div>
              <div className={`mt-2 grid gap-2 ${veCosto ? 'grid-cols-4' : 'grid-cols-3'}`}>
                <label>
                  Su código
                  <input
                    aria-label="Código del proveedor"
                    className={`${celda} font-mono`}
                    value={c.codigo}
                    onChange={(e) => cambiar(c.clave, { codigo: e.target.value })}
                    // El escáner termina con Enter: no debe guardar el formulario.
                    onKeyDown={(e) => e.key === 'Enter' && e.preventDefault()}
                    maxLength={60}
                  />
                </label>
                <label>
                  Se compra por
                  <select
                    aria-label="Unidad de compra"
                    className={celda}
                    value={mismaUnidad ? '' : c.unidadCompraId}
                    onChange={(e) => cambiar(c.clave, { unidadCompraId: e.target.value, factorCompra: '' })}
                  >
                    <option value="">{unidadBase?.nombre ?? 'Igual'}</option>
                    {unidades
                      .filter((u) => u.id !== unidadBase?.id)
                      .map((u) => (
                        <option key={u.id} value={u.id}>
                          {u.nombre}
                        </option>
                      ))}
                  </select>
                </label>
                <label>
                  Contiene ({base})
                  <input
                    aria-label={`Cuántas ${base} trae la unidad de compra`}
                    className={celda}
                    value={mismaUnidad ? '1' : c.factorCompra}
                    onChange={(e) => cambiar(c.clave, { factorCompra: e.target.value })}
                    disabled={mismaUnidad}
                    inputMode="decimal"
                    pattern={unidadBase?.permiteFraccion === false ? '\\d+' : '\\d+(\\.\\d{1,3})?'}
                    title={unidadBase?.permiteFraccion === false ? 'Número entero' : 'Hasta 3 decimales'}
                    placeholder="100"
                    required
                  />
                </label>
                {veCosto && (
                  <label>
                    Costo sin IVA
                    <input
                      aria-label="Último costo del proveedor"
                      className={celda}
                      value={c.ultimoCosto}
                      onChange={(e) => cambiar(c.clave, { ultimoCosto: e.target.value })}
                      inputMode="decimal"
                      pattern="\d+(\.\d{1,2})?"
                    />
                  </label>
                )}
              </div>
            </div>
          )
        })}
      </div>
      <button
        type="button"
        disabled={!quedan}
        onClick={() =>
          onCambio([
            ...valor,
            {
              clave: crypto.randomUUID(),
              proveedorId: '',
              codigo: '',
              unidadCompraId: '',
              factorCompra: '',
              ultimoCosto: '',
            },
          ])
        }
        className="mt-1 rounded-lg border border-slate-300 px-3 py-1.5 text-sm hover:bg-slate-50 disabled:opacity-50"
      >
        + Agregar proveedor
      </button>
      <p className="mt-1 text-xs text-slate-400">
        {veCosto && 'El costo es el último y por la unidad en que se compra (la caja, no el metro). '}
        Los proveedores se dan de alta en Administración → Proveedores.
      </p>
    </fieldset>
  )
}

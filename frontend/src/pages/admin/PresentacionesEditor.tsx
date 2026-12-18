import type { Unidad } from '../../api/catalogo'
import type { PresentacionEditable } from './presentaciones'

const celda =
  'w-full rounded-lg border border-slate-300 px-2 py-1.5 text-sm focus:border-orange-500 focus:ring-2 focus:ring-orange-200 focus:outline-none'

/** Otras formas de vender el producto: "caja de 100" descuenta 100 de la unidad base. */
export function PresentacionesEditor({
  valor,
  onCambio,
  unidades,
  unidadBase,
}: {
  valor: PresentacionEditable[]
  onCambio: (v: PresentacionEditable[]) => void
  unidades: Unidad[]
  unidadBase: Unidad | undefined
}) {
  const cambiar = (clave: string, cambio: Partial<PresentacionEditable>) =>
    onCambio(valor.map((p) => (p.clave === clave ? { ...p, ...cambio } : p)))

  const agregar = () =>
    onCambio([
      ...valor,
      {
        clave: crypto.randomUUID(),
        id: null,
        unidadId: unidades.find((u) => u.codigo === 'CAJA')?.id ?? unidades[0]?.id ?? '',
        factor: '',
        codigoBarras: '',
        precio: '',
      },
    ])

  const base = unidadBase?.codigo ?? 'unidad base'

  return (
    <fieldset>
      <legend className="mb-1 text-xs font-medium text-slate-600">Presentaciones</legend>
      {valor.length > 0 && (
        <table className="w-full text-left text-xs text-slate-500">
          <thead>
            <tr>
              <th className="w-32 pb-1 font-normal">Unidad</th>
              <th className="w-20 pb-1 font-normal">Contiene ({base})</th>
              <th className="pb-1 font-normal">Código de barras</th>
              <th className="w-24 pb-1 font-normal">Precio con IVA</th>
              <th className="w-6" />
            </tr>
          </thead>
          <tbody>
            {valor.map((p) => (
              <tr key={p.clave}>
                <td className="pr-1 pb-1">
                  <select
                    aria-label="Unidad de la presentación"
                    className={celda}
                    value={p.unidadId}
                    onChange={(e) => cambiar(p.clave, { unidadId: e.target.value })}
                    required
                  >
                    {unidades.map((u) => (
                      <option key={u.id} value={u.id}>
                        {u.nombre}
                      </option>
                    ))}
                  </select>
                </td>
                <td className="pr-1 pb-1">
                  <input
                    aria-label={`Cuántas ${base} contiene`}
                    className={celda}
                    value={p.factor}
                    onChange={(e) => cambiar(p.clave, { factor: e.target.value })}
                    inputMode="decimal"
                    pattern={unidadBase?.permiteFraccion === false ? '\\d+' : '\\d+(\\.\\d{1,3})?'}
                    title={unidadBase?.permiteFraccion === false ? 'Número entero' : 'Hasta 3 decimales'}
                    placeholder="100"
                    required
                  />
                </td>
                <td className="pr-1 pb-1">
                  <input
                    aria-label="Código de barras de la presentación"
                    className={`${celda} font-mono`}
                    value={p.codigoBarras}
                    onChange={(e) => cambiar(p.clave, { codigoBarras: e.target.value })}
                    // El escáner termina con Enter: no debe guardar el formulario.
                    onKeyDown={(e) => e.key === 'Enter' && e.preventDefault()}
                    maxLength={60}
                  />
                </td>
                <td className="pr-1 pb-1">
                  <input
                    aria-label="Precio de la presentación"
                    className={celda}
                    value={p.precio}
                    onChange={(e) => cambiar(p.clave, { precio: e.target.value })}
                    inputMode="decimal"
                    pattern="\d+(\.\d{1,2})?"
                    placeholder="Automático"
                  />
                </td>
                <td className="pb-1 text-center">
                  <button
                    type="button"
                    aria-label="Quitar presentación"
                    title="Quitar"
                    onClick={() => onCambio(valor.filter((o) => o.clave !== p.clave))}
                    className="text-base text-slate-400 hover:text-red-700"
                  >
                    ×
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <button
        type="button"
        onClick={agregar}
        className="mt-1 rounded-lg border border-slate-300 px-3 py-1.5 text-sm hover:bg-slate-50"
      >
        + Agregar presentación
      </button>
      <p className="mt-1 text-xs text-slate-400">
        Ej. una caja de 100. Sin precio se cobra el precio menudeo por lo que contiene.
      </p>
    </fieldset>
  )
}

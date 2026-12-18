import { useState, type FormEvent, type ReactNode } from 'react'
import {
  useCategorias,
  useCrearCategoria,
  useGuardarProducto,
  useUnidades,
  type CodigoProducto,
  type ProductoDetalle,
  type TipoCodigo,
} from '../../api/catalogo'
import { useEtiquetas } from '../../api/etiquetas'
import { useProveedores } from '../../api/proveedores'
import { aCompraRequest, aCompras } from './compras'
import { aEditables, aRequest } from './presentaciones'
import { PresentacionesEditor } from './PresentacionesEditor'
import { ProveedoresEditor } from './ProveedoresEditor'

const entrada =
  'w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-orange-500 focus:ring-2 focus:ring-orange-200 focus:outline-none'

function Campo({ etiqueta, children, ayuda }: { etiqueta: string; children: ReactNode; ayuda?: string }) {
  return (
    <label className="block">
      <span className="mb-1 block text-xs font-medium text-slate-600">{etiqueta}</span>
      {children}
      {ayuda && <span className="mt-1 block text-xs text-slate-400">{ayuda}</span>}
    </label>
  )
}

const vacioANulo = (s: string) => (s.trim() === '' ? null : s.trim())

/** Un código por línea; las referencias llevan espacios ("P727 / 46050 / CAB-8N"). */
const aCodigos = (tipo: TipoCodigo, texto: string): CodigoProducto[] =>
  texto
    .split('\n')
    .map((c) => c.trim())
    .filter(Boolean)
    .map((codigo) => ({ tipo, codigo }))

/** Alta (`inicial` = null) o edición de un producto. */
export function ProductoForm({
  inicial,
  veCosto,
  onGuardado,
  onCancelar,
}: {
  inicial: ProductoDetalle | null
  veCosto: boolean
  onGuardado: (p: ProductoDetalle) => void
  onCancelar: () => void
}) {
  const { data: unidades = [] } = useUnidades()
  const { data: categorias = [] } = useCategorias()
  const { data: etiquetas = [] } = useEtiquetas()
  const { data: proveedores = [] } = useProveedores()
  const crearCategoria = useCrearCategoria()
  const guardar = useGuardarProducto()

  const [sku, setSku] = useState(inicial?.sku ?? '')
  const [nombre, setNombre] = useState(inicial?.nombre ?? '')
  const [marca, setMarca] = useState(inicial?.marca ?? '')
  const [descripcion, setDescripcion] = useState(inicial?.descripcion ?? '')
  const [categoriaId, setCategoriaId] = useState(inicial?.categoriaId ?? '')
  const [unidadId, setUnidadId] = useState(inicial?.unidadId ?? '')
  const [claveSat, setClaveSat] = useState(inicial?.claveSat ?? '')
  const [precioMenudeo, setPrecioMenudeo] = useState(inicial?.precioMenudeo ?? '')
  const [precioMayoreo, setPrecioMayoreo] = useState(inicial?.precioMayoreo ?? '')
  const [mayoreoDesde, setMayoreoDesde] = useState(inicial?.mayoreoDesde ?? '')
  const [etiquetaIds, setEtiquetaIds] = useState(inicial?.etiquetaIds ?? [])
  const [costo, setCosto] = useState(inicial?.costo ?? '')
  const codigosDe = (tipo: TipoCodigo) =>
    (inicial?.codigos ?? [])
      .filter((c) => c.tipo === tipo)
      .map((c) => c.codigo)
      .join('\n')
  const [barras, setBarras] = useState(() => codigosDe('BARRAS'))
  const [referencias, setReferencias] = useState(() => codigosDe('REFERENCIA'))
  const [compras, setCompras] = useState(() => aCompras(inicial))
  const [presentaciones, setPresentaciones] = useState(() => aEditables(inicial))
  const [activo, setActivo] = useState(inicial?.activo ?? true)
  const [nuevaCategoria, setNuevaCategoria] = useState<string | null>(null)

  // Unidad por defecto: pieza.
  const unidadElegida = unidadId || unidades.find((u) => u.codigo === 'PZA')?.id || ''
  const unidad = unidades.find((u) => u.id === unidadElegida)
  // Una inactiva solo se muestra si el producto ya la tenía.
  const etiquetasVisibles = etiquetas.filter((e) => e.activa || inicial?.etiquetaIds.includes(e.id))

  function enviar(e: FormEvent) {
    e.preventDefault()
    // Con mutateAsync y no con el onSuccess de mutate: al guardar cambia la versión, el panel vuelve a montar este
    // formulario y React Query descarta los callbacks de un componente desmontado.
    const guardado = guardar.mutateAsync({
      id: inicial?.id ?? null,
      datos: {
        sku: inicial ? undefined : vacioANulo(sku),
        nombre: nombre.trim(),
        marca: vacioANulo(marca),
        descripcion: vacioANulo(descripcion),
        categoriaId: categoriaId || null,
        unidadId: unidadElegida,
        claveSat: vacioANulo(claveSat),
        precioMenudeo: precioMenudeo.trim(),
        precioMayoreo: vacioANulo(precioMayoreo),
        mayoreoDesde: vacioANulo(mayoreoDesde),
        etiquetaIds,
        costo: veCosto ? vacioANulo(costo) : undefined,
        codigos: [...aCodigos('BARRAS', barras), ...aCodigos('REFERENCIA', referencias)],
        proveedores: compras.map((c) => aCompraRequest(c, unidadElegida, veCosto)),
        presentaciones: presentaciones.map(aRequest),
        activo,
        version: inicial?.version,
      },
    })
    guardado.then(onGuardado, () => {}) // el error se muestra con guardar.error
  }

  function agregarCategoria() {
    if (!nuevaCategoria?.trim()) return
    crearCategoria.mutate(nuevaCategoria.trim(), {
      onSuccess: (c) => {
        setCategoriaId(c.id)
        setNuevaCategoria(null)
      },
    })
  }

  return (
    <form onSubmit={enviar} className="flex h-full flex-col">
      <div className="flex-1 space-y-4 overflow-y-auto p-6">
        <h2 className="text-lg font-semibold text-slate-800">
          {inicial ? `Editar ${inicial.sku}` : 'Nuevo producto'}
        </h2>

        {!inicial && (
          <Campo etiqueta="SKU" ayuda="Déjalo vacío para generarlo (FER-000123).">
            <input className={entrada} value={sku} onChange={(e) => setSku(e.target.value)} maxLength={30} />
          </Campo>
        )}

        <Campo etiqueta="Nombre *">
          <input
            className={entrada}
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            required
            maxLength={200}
            autoFocus
          />
        </Campo>

        <div className="grid grid-cols-2 gap-3">
          <Campo etiqueta="Marca">
            <input className={entrada} value={marca} onChange={(e) => setMarca(e.target.value)} maxLength={80} />
          </Campo>
          <Campo etiqueta="Unidad *">
            <select className={entrada} value={unidadElegida} onChange={(e) => setUnidadId(e.target.value)} required>
              {unidades.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.nombre} ({u.codigo})
                </option>
              ))}
            </select>
          </Campo>
        </div>

        <Campo etiqueta="Categoría">
          {nuevaCategoria === null ? (
            <div className="flex gap-2">
              <select className={entrada} value={categoriaId} onChange={(e) => setCategoriaId(e.target.value)}>
                <option value="">Sin categoría</option>
                {categorias.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombre}
                  </option>
                ))}
              </select>
              <button
                type="button"
                onClick={() => setNuevaCategoria('')}
                className="shrink-0 rounded-lg border border-slate-300 px-3 text-sm hover:bg-slate-50"
              >
                + Nueva
              </button>
            </div>
          ) : (
            <div className="flex gap-2">
              <input
                className={entrada}
                value={nuevaCategoria}
                onChange={(e) => setNuevaCategoria(e.target.value)}
                placeholder="Nombre de la categoría"
                maxLength={80}
              />
              <button
                type="button"
                onClick={agregarCategoria}
                className="shrink-0 rounded-lg bg-slate-800 px-3 text-sm text-white hover:bg-slate-700"
              >
                Agregar
              </button>
              <button type="button" onClick={() => setNuevaCategoria(null)} className="text-sm text-slate-500">
                Cancelar
              </button>
            </div>
          )}
          {crearCategoria.error && <p className="mt-1 text-xs text-red-700">{crearCategoria.error.message}</p>}
        </Campo>

        <div className="grid grid-cols-2 gap-3">
          <Campo etiqueta="Precio menudeo *" ayuda="Con IVA">
            <input
              className={entrada}
              value={precioMenudeo}
              onChange={(e) => setPrecioMenudeo(e.target.value)}
              inputMode="decimal"
              pattern="\d+(\.\d{1,2})?"
              required
            />
          </Campo>
          {veCosto && (
            <Campo etiqueta="Costo" ayuda="Sin IVA">
              <input
                className={entrada}
                value={costo}
                onChange={(e) => setCosto(e.target.value)}
                inputMode="decimal"
                pattern="\d+(\.\d{1,2})?"
              />
            </Campo>
          )}
        </div>

        <div className="grid grid-cols-2 gap-3">
          <Campo etiqueta="Precio mayoreo" ayuda="Con IVA. Vacío = sin mayoreo.">
            <input
              className={entrada}
              value={precioMayoreo}
              onChange={(e) => setPrecioMayoreo(e.target.value)}
              inputMode="decimal"
              pattern="\d+(\.\d{1,2})?"
              required={mayoreoDesde.trim() !== ''}
            />
          </Campo>
          <Campo etiqueta={`Mayoreo a partir de (${unidad?.codigo ?? 'unidades'})`} ayuda="Cantidad mínima en la nota.">
            <input
              className={entrada}
              value={mayoreoDesde}
              onChange={(e) => setMayoreoDesde(e.target.value)}
              inputMode="decimal"
              pattern={unidad?.permiteFraccion === false ? '\\d+' : '\\d+(\\.\\d{1,3})?'}
              title={unidad?.permiteFraccion === false ? 'Número entero' : 'Hasta 3 decimales'}
              required={precioMayoreo.trim() !== ''}
            />
          </Campo>
        </div>

        {etiquetasVisibles.length > 0 && (
          <fieldset>
            <legend className="mb-1 text-xs font-medium text-slate-600">Etiquetas</legend>
            <div className="flex flex-wrap gap-x-4 gap-y-1">
              {etiquetasVisibles.map((e) => (
                <label key={e.id} className="flex items-center gap-2 text-sm text-slate-700">
                  <input
                    type="checkbox"
                    checked={etiquetaIds.includes(e.id)}
                    onChange={(ev) =>
                      setEtiquetaIds(
                        ev.target.checked ? [...etiquetaIds, e.id] : etiquetaIds.filter((id) => id !== e.id),
                      )
                    }
                  />
                  {e.nombre}
                  {e.porcentajeFactura && ` (+${e.porcentajeFactura} %)`}
                  {!e.activa && ' (inactiva)'}
                </label>
              ))}
            </div>
          </fieldset>
        )}

        <PresentacionesEditor
          valor={presentaciones}
          onCambio={setPresentaciones}
          unidades={unidades}
          unidadBase={unidad}
        />

        <ProveedoresEditor
          valor={compras}
          onCambio={setCompras}
          proveedores={proveedores}
          unidades={unidades}
          unidadBase={unidad}
          veCosto={veCosto}
        />

        <div className="grid grid-cols-2 gap-3">
          <Campo etiqueta="Códigos de barras" ayuda="Uno por línea. Puedes escanearlos aquí.">
            <textarea
              className={`${entrada} font-mono`}
              rows={3}
              value={barras}
              onChange={(e) => setBarras(e.target.value)}
            />
          </Campo>
          <Campo etiqueta="Referencias" ayuda="La clave de la etiqueta, una por línea: P727 / 46050 / CAB-8N">
            <textarea
              className={`${entrada} font-mono`}
              rows={3}
              value={referencias}
              onChange={(e) => setReferencias(e.target.value)}
            />
          </Campo>
          <Campo etiqueta="Clave SAT de producto" ayuda="8 dígitos. Vacío = 01010101 (no existe en el catálogo).">
            <input
              className={entrada}
              value={claveSat}
              onChange={(e) => setClaveSat(e.target.value)}
              inputMode="numeric"
              pattern="\d{8}"
              maxLength={8}
            />
          </Campo>
        </div>

        <Campo etiqueta="Descripción">
          <textarea
            className={entrada}
            rows={2}
            value={descripcion}
            onChange={(e) => setDescripcion(e.target.value)}
            maxLength={2000}
          />
        </Campo>

        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input type="checkbox" checked={activo} onChange={(e) => setActivo(e.target.checked)} />
          Activo (se puede vender)
        </label>

        {guardar.error && (
          <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{guardar.error.message}</p>
        )}
      </div>

      <div className="flex justify-end gap-3 border-t border-slate-200 bg-slate-50 px-6 py-3">
        <button type="button" onClick={onCancelar} className="rounded-lg px-4 py-2 text-sm text-slate-600">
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
    </form>
  )
}

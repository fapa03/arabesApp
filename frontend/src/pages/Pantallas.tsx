import { Encabezado } from '../components/Encabezado'

// Esqueletos de cada "cara" de la app (plan, sección 1.2). Se llenan sprint por sprint.

function Pendiente({ titulo, sprint, descripcion }: { titulo: string; sprint: string; descripcion: string }) {
  return (
    <div className="flex h-full flex-col bg-slate-50">
      <Encabezado titulo={titulo} />
      <main className="flex flex-1 items-center justify-center">
        <div className="max-w-md rounded-2xl border border-dashed border-slate-300 bg-white p-8 text-center">
          <p className="text-xs font-semibold tracking-wide text-orange-600 uppercase">{sprint}</p>
          <p className="mt-2 text-slate-600">{descripcion}</p>
        </div>
      </main>
    </div>
  )
}

export function Mostrador() {
  return (
    <Pendiente
      titulo="Mostrador"
      sprint="Sprint S3"
      descripcion="Búsqueda de productos, carrito y envío de la nota a caja. Se diseña primero en Figma con los vendedores."
    />
  )
}

export function Caja() {
  return (
    <Pendiente titulo="Caja" sprint="Sprint S4" descripcion="Cola de notas, cobro, pago mixto, ticket y corte de caja." />
  )
}

export function Admin() {
  return (
    <Pendiente
      titulo="Administración"
      sprint="Sprints S1–S2"
      descripcion="Catálogo, inventario, usuarios y roles. Después: dashboards."
    />
  )
}

/** Segundo monitor del mostrador: el cliente ve su carrito en tiempo real. Sin encabezado ni menús. */
export function PantallaCliente() {
  return (
    <main className="flex h-full items-center justify-center bg-slate-900 text-white">
      <div className="text-center">
        <p className="text-4xl font-bold">Arabes Ferretería</p>
        <p className="mt-4 text-slate-400">Aquí verá el cliente su carrito (Sprint S3)</p>
      </div>
    </main>
  )
}

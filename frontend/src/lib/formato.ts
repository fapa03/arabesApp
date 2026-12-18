const pesos = new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' })

/** El dinero llega del backend como string ("125.50"); solo se convierte a número para mostrarlo. */
export function dinero(valor: string | null | undefined): string {
  if (valor == null || valor === '') return '—'
  return pesos.format(Number(valor))
}

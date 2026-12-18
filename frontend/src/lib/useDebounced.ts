import { useEffect, useState } from 'react'

/** Devuelve `valor` cuando deja de cambiar por `ms` milisegundos (para no buscar en cada tecla). */
export function useDebounced<T>(valor: T, ms = 250): T {
  const [actual, setActual] = useState(valor)
  useEffect(() => {
    const t = setTimeout(() => setActual(valor), ms)
    return () => clearTimeout(t)
  }, [valor, ms])
  return actual
}

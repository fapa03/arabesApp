// Cliente HTTP mínimo. Más adelante los tipos y funciones se generan desde el OpenAPI
// del backend (orval / openapi-typescript) y este archivo queda como la capa base.

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

function leerCookie(nombre: string): string | undefined {
  return document.cookie
    .split('; ')
    .find((c) => c.startsWith(`${nombre}=`))
    ?.split('=')[1]
}

/** Spring Security (csrf.spa) deja el token en la cookie XSRF-TOKEN y lo espera en X-XSRF-TOKEN. */
async function tokenCsrf(): Promise<string | undefined> {
  if (!leerCookie('XSRF-TOKEN')) {
    await fetch('/api/auth/csrf', { credentials: 'same-origin' })
  }
  const token = leerCookie('XSRF-TOKEN')
  return token ? decodeURIComponent(token) : undefined
}

export async function api<T>(ruta: string, init: RequestInit = {}): Promise<T> {
  const metodo = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (init.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (metodo !== 'GET' && metodo !== 'HEAD') {
    const token = await tokenCsrf()
    if (token) headers.set('X-XSRF-TOKEN', token)
  }

  const res = await fetch(ruta, { ...init, headers, credentials: 'same-origin' })
  if (!res.ok) {
    throw new ApiError(res.status, await mensajeDeError(res, `${metodo} ${ruta} → ${res.status}`))
  }
  if (res.status === 204) return undefined as T
  return (await res.json()) as T
}

/** El backend responde errores como ProblemDetail (application/problem+json) con el mensaje en `detail`. */
async function mensajeDeError(res: Response, porDefecto: string): Promise<string> {
  try {
    const cuerpo = (await res.json()) as { detail?: string }
    return cuerpo.detail || porDefecto
  } catch {
    return porDefecto
  }
}

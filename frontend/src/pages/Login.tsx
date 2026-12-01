import { useState, type FormEvent } from 'react'
import { Navigate, useNavigate } from 'react-router'
import { ApiError } from '../api/client'
import { rutaInicial, useLogin, useSesion } from '../auth/sesion'

export function Login() {
  const { data: sesion } = useSesion()
  const login = useLogin()
  const navigate = useNavigate()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')

  if (sesion) return <Navigate to={rutaInicial(sesion)} replace />

  const enviar = (e: FormEvent) => {
    e.preventDefault()
    login.mutate({ username, password }, { onSuccess: (s) => navigate(rutaInicial(s), { replace: true }) })
  }

  const error =
    login.error instanceof ApiError && login.error.status === 401
      ? 'Usuario o contraseña incorrectos'
      : login.error
        ? 'No se pudo conectar con el servidor'
        : null

  return (
    <main className="flex h-full items-center justify-center bg-slate-100">
      <form onSubmit={enviar} className="w-full max-w-sm space-y-4 rounded-2xl bg-white p-8 shadow-lg">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Arabes Ferretería</h1>
          <p className="text-sm text-slate-500">Punto de venta · Cobalion</p>
        </div>
        <label className="block">
          <span className="text-sm font-medium text-slate-700">Usuario</span>
          <input
            className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-orange-500 focus:outline-none"
            autoComplete="username"
            autoFocus
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            required
          />
        </label>
        <label className="block">
          <span className="text-sm font-medium text-slate-700">Contraseña</span>
          <input
            className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-orange-500 focus:outline-none"
            type="password"
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </label>
        {error && <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
        <button
          type="submit"
          disabled={login.isPending}
          className="w-full rounded-lg bg-orange-600 py-2.5 font-semibold text-white hover:bg-orange-700 disabled:opacity-60"
        >
          {login.isPending ? 'Entrando…' : 'Entrar'}
        </button>
      </form>
    </main>
  )
}

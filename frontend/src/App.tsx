import { Navigate, Route, Routes } from 'react-router'
import { rutaInicial, useSesion } from './auth/sesion'
import { RequiereSesion } from './components/RequiereSesion'
import { Login } from './pages/Login'
import { Admin, Caja, Mostrador, PantallaCliente } from './pages/Pantallas'

function Inicio() {
  const { data: sesion, isPending } = useSesion()
  if (isPending) return null
  return <Navigate to={sesion ? rutaInicial(sesion) : '/login'} replace />
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route element={<RequiereSesion />}>
        <Route path="/admin" element={<Admin />} />
        <Route path="/pantalla" element={<PantallaCliente />} />
      </Route>
      <Route element={<RequiereSesion permiso="NOTA_CREAR" />}>
        <Route path="/mostrador" element={<Mostrador />} />
      </Route>
      <Route element={<RequiereSesion permiso="CAJA_COBRAR" />}>
        <Route path="/caja" element={<Caja />} />
      </Route>
      <Route path="*" element={<Inicio />} />
    </Routes>
  )
}

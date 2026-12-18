import { Navigate, Route, Routes } from 'react-router'
import { rutaInicial, useSesion } from './auth/sesion'
import { RequiereSesion } from './components/RequiereSesion'
import { Login } from './pages/Login'
import { AdminInicio } from './pages/admin/AdminInicio'
import { Catalogo } from './pages/admin/Catalogo'
import { Etiquetas } from './pages/admin/Etiquetas'
import { Proveedores } from './pages/admin/Proveedores'
import { Mostrador } from './pages/Mostrador'
import { Caja, PantallaCliente } from './pages/Pantallas'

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
        <Route path="/admin" element={<AdminInicio />} />
        <Route path="/pantalla" element={<PantallaCliente />} />
      </Route>
      <Route element={<RequiereSesion permiso="CATALOGO_ADMINISTRAR" />}>
        <Route path="/admin/catalogo" element={<Catalogo />} />
        <Route path="/admin/etiquetas" element={<Etiquetas />} />
        <Route path="/admin/proveedores" element={<Proveedores />} />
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

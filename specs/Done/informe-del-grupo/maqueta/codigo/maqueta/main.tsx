import './simular'
import { useState } from 'react'
import { createRoot } from 'react-dom/client'
import { MotionConfig } from 'motion/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { HashRouter, Navigate, Route, Routes, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { ArmazonPanel } from '@/panel/Armazon'
import { ProveedorSesionPanel } from '@/panel/Sesion'
import { Informes, Ranking } from './Entradas'
import { InformeGeneral } from './InformeGeneral'
import { Pdf } from './Pdf'
import e from './Controles.module.css'
import '@/estilos/mundo.css'
import '@/estilos/tailwind.css'

const GENERAL = '/admin/vacantes/12/informe-general'

/** Solo para revisar la maqueta: no forma parte del diseño. */
function Controles() {
  const [q] = useSearchParams()
  const { pathname } = useLocation()
  const ir = useNavigate()
  const [abierto, setAbierto] = useState(() => window.innerWidth > 760)
  const vacante = q.get('vacante') ?? 'todas'
  const estado = q.get('estado') ?? 'listo'
  if (q.get('limpio')) return null
  const a = (pedida: string, v = vacante, s = estado) => {
    // Con una sola persona no hay informe: se enseña el botón apagado.
    const ruta = v === 'uno' && (pedida === GENERAL || pedida === '/pdf') ? '/admin/vacantes/12' : pedida
    ir(`${ruta}?vacante=${v}${ruta === GENERAL ? `&estado=${s}` : ''}`)
  }
  if (!abierto) return <button type="button" className={e.cerrado} onClick={() => setAbierto(true)}>Controles de la maqueta</button>
  return (
    <div className={e.controles}>
      <label>Pantalla<select value={pathname} onChange={(ev) => a(ev.target.value)}>
        <option value={GENERAL}>Informe general</option><option value="/admin/vacantes/12">Entrada desde el ranking</option><option value="/admin/vacantes/12/informes">Entrada desde Informes</option><option value="/pdf">Hojas del PDF</option>
      </select></label>
      <label>Vacante<select value={vacante} onChange={(ev) => a(pathname, ev.target.value)}>
        <option value="todas">Todas las etapas</option><option value="completa">Hasta la prueba</option><option value="cv">Solo CV</option><option value="dos">Solo 2 calificados</option><option value="uno">Solo 1 calificado</option>
      </select></label>
      <label>Estado<select value={estado} disabled={pathname !== GENERAL} onChange={(ev) => a(GENERAL, vacante, ev.target.value)}>
        <option value="listo">Generado</option><option value="sin">Sin generar</option><option value="escribiendo">Escribiendo</option><option value="viejo">Desactualizado</option><option value="error">Error de la IA</option>
      </select></label>
      <button type="button" onClick={() => setAbierto(false)}>Ocultar</button>
    </div>
  )
}

document.title = 'Maqueta · Informe general'
createRoot(document.getElementById('raiz')!).render(
  <QueryClientProvider client={new QueryClient()}>
    <ProveedorSesionPanel>
      <MotionConfig reducedMotion="user">
        <HashRouter>
          <Routes>
            <Route path="/pdf" element={<Pdf />} />
            <Route element={<ArmazonPanel />}>
              <Route path="/admin/vacantes/12" element={<Ranking />} />
              <Route path="/admin/vacantes/12/informes" element={<Informes />} />
              <Route path={GENERAL} element={<InformeGeneral />} />
            </Route>
            <Route path="*" element={<Navigate to="/admin/vacantes/12" replace />} />
          </Routes>
          <Controles />
        </HashRouter>
      </MotionConfig>
    </ProveedorSesionPanel>
  </QueryClientProvider>,
)

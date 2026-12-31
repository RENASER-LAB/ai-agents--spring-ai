import { Link, useSearchParams } from 'react-router-dom'
import piezas from '@/estilos/piezas.module.css'
import v from '@/panel/vacantes/Vacante.module.css'
import visor from '@/panel/vacantes/informes/Visor.module.css'
import { IconoDescargar } from '@/ui/Iconos'
import { VACANTE, type Escenario } from './datos'
import { n0, ordenar } from './comparar'
import e from './Entradas.module.css'

function useEscenario() {
  const [q] = useSearchParams()
  const uno = q.get('vacante') === 'uno'
  const escenario = uno ? 'completa' : (q.get('vacante') as Escenario) ?? 'todas'
  return { escenario, uno, filas: ordenar(escenario).slice(0, uno ? 1 : undefined), destino: `/admin/vacantes/12/informe-general?vacante=${escenario}&estado=sin` }
}

function Entrada({ uno, destino }: { uno: boolean; destino: string }) {
  if (!uno) return <Link className={`${piezas.acentoMenor} ${e.nuevo}`} to={destino}>Informe general</Link>
  return (
    <span className={e.falta}>
      <button type="button" disabled className={`${piezas.acentoMenor} ${e.nuevo}`} aria-describedby="por-que">Informe general</button>
      <small id="por-que">Hacen falta al menos dos postulantes calificados</small>
    </span>
  )
}

/** El botón nuevo dentro del ranking. La tabla es un resumen de la real: solo importa la entrada. */
export function Ranking() {
  const { escenario, uno, filas, destino } = useEscenario()
  return (
    <div className={v.pagina}>
      <span className={piezas.volver}>← Volver a las vacantes</span>
      <header className={v.cabecera}><div><h1>{VACANTE}</h1><p className={v.datosVacante}>Lima, tiempo completo</p></div></header>
      <div className={v.pestanas}>
        <span className={v.pestanaActiva}>Perfil integral</span>
        {escenario !== 'cv' && <span className={v.pestana}>Prueba del puesto</span>}
        {escenario === 'todas' && <><span className={v.pestana}>Simulación</span><span className={v.pestana}>Validación</span></>}
        <span className={v.pestana}>Decisión</span>
      </div>
      <div className={`${v.verInformes} ${e.dos}`}>
        <Link className={v.botonVerInformes} to={`/admin/vacantes/12/informes?vacante=${escenario}`}>Ver informes</Link>
        <Entrada uno={uno} destino={destino} />
      </div>
      <table className={e.tabla}>
        <thead><tr><th>Candidato</th><th>CV</th>{escenario !== 'cv' && <><th>Perfil</th><th>Prueba</th></>}{escenario === 'todas' && <><th>Simulación</th><th>Validación</th></>}</tr></thead>
        <tbody>{filas.map((f) => (
          <tr key={f.id}><td>{f.nombre}</td><td>{n0(f.notas.CV!)}</td>{escenario !== 'cv' && <><td>{n0(f.notas.PERFIL!)}</td><td>{f.notas.PRUEBA ? n0(f.notas.PRUEBA) : '—'}</td></>}{escenario === 'todas' && <><td>{f.notas.SIMULACION ?? '—'}</td><td>{f.notas.VALIDACION ?? '—'}</td></>}</tr>
        ))}</tbody>
      </table>
    </div>
  )
}

/** El botón nuevo dentro del visor de Informes. */
export function Informes() {
  const { escenario, uno, filas, destino } = useEscenario()
  return (
    <div className={v.pagina}>
      <Link className={piezas.volver} to={`/admin/vacantes/12?vacante=${escenario}`}>← Volver a la vacante</Link>
      <header className={v.cabecera}>
        <div><p className={visor.etiqueta}>Visor de informes</p><h1>{VACANTE}</h1></div>
        <div className={visor.cabeceraAcciones}>
          <div className={e.dos}>
            <button type="button" className={piezas.secundario}><IconoDescargar tamano={16} />&nbsp;Descargar los de toda la vacante</button>
            <Entrada uno={uno} destino={destino} />
          </div>
          <span className={visor.cuantos}>{uno ? '1 postulante' : `${filas.length} postulantes, ordenados por nota ponderada`}</span>
        </div>
      </header>
      <div className={visor.cuerpo}>
        <aside className={visor.lista}>
          {filas.map((f, i) => (
            <div key={f.id} className={i ? visor.renglon : visor.renglonActual}>
              <span className={visor.fila}>
                <span className={visor.puesto}>{f.lugar}</span><span className={visor.nombreFila}>{f.nombre}</span>
                <span className={visor.numero}>{n0(f.notas.CV!)}</span><span className={visor.numero}>{escenario === 'cv' ? '' : n0(f.notas.PERFIL!)}</span><span className={visor.numero}>{escenario === 'cv' ? '' : f.notas.PRUEBA ?? '—'}</span>
              </span>
            </div>
          ))}
        </aside>
        <div className={visor.principal}>
          <div className={visor.tarjeta}><h2 className={visor.nombre}>{filas[0]!.nombre}</h2><p>Aquí sigue el informe por etapa de siempre. En esta pantalla solo cambia el botón «Informe general».</p></div>
        </div>
      </div>
    </div>
  )
}

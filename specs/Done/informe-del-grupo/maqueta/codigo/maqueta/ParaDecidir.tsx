import { type ReactNode } from 'react'
import { motion } from 'motion/react'
import { Link } from 'react-router-dom'
import { IconoAviso } from '@/ui/Iconos'
import { PESOS, type Escenario, type Etapa, type Id } from './datos'
import { NOMBRE_ETAPA, deCuantas, n0, n1, titularDe, ventaja, type Fila } from './comparar'
import e from './ParaDecidir.module.css'

interface Props {
  filas: Fila[]
  escenario: Escenario
  /** El porqué ya escrito, o el estado en que está (sin generar, escribiendo, error). */
  texto: ReactNode
  lineas: Partial<Record<Id, string>> | null
  escribiendo: boolean
}

/** Respecto a quien va justo antes: «Casi empata con Ana, a 2,3 puntos». */
function detras(a: Fila, b: Fila) {
  const d = n1(Math.round(a.ponderada * 10) / 10 - Math.round(b.ponderada * 10) / 10).replace(',0', '')
  const puntos = d === '1' ? '1 punto' : `${d} puntos`
  return ventaja(a, b).parejos ? `Casi empata con ${a.corto}, a ${puntos}` : `A ${puntos} de ${a.corto}`
}

const CURVA = [0.16, 1, 0.3, 1] as const
const conNota = (escenario: Escenario): Etapa[] => (Object.keys(PESOS[escenario]) as Etapa[])
const CORTA: Record<Etapa, string> = { CV: 'CV', PERFIL: 'Perfil', PRUEBA: 'Prueba', SIMULACION: 'Simul.', VALIDACION: 'Valid.' }

const Nombre = ({ f, escenario, className }: { f: Fila; escenario: Escenario; className?: string }) => (
  <Link className={`${e.nombre} ${className ?? ''}`} to={`/admin/vacantes/12/informes?vacante=${escenario}`}>{f.nombre}</Link>
)
const Linea = ({ f, lineas, escribiendo }: { f: Fila } & Pick<Props, 'lineas' | 'escribiendo'>) =>
  escribiendo ? <span className={e.barrita} /> : <p className={e.linea}>{lineas?.[f.id] ?? `${f.fortaleza}.`}</p>
const Riesgo = ({ f }: { f: Fila }) => (f.riesgo?.critico ? <p className={e.critico}><IconoAviso tamano={16} /><span>{f.riesgo.texto}</span></p> : null)

/** Los cinco en columnas, con una barra por etapa: se ve en qué va mejor cada uno. */
export function ParaDecidir({ filas, escenario, texto, lineas, escribiendo }: Props) {
  const etapas = conNota(escenario)
  return (
    <div className={e.dos}>
      <div className={e.intro}><h2>{titularDe(filas)}</h2><div>{texto}</div></div>
      <ol className={e.columnas}>
        {filas.map((f, i) => (
          <li key={f.id} className={i === 0 ? e.primera : undefined}>
            <span className={e.lugar}>{f.lugar}.º</span>
            <Nombre f={f} escenario={escenario} />
            <p className={e.total}>{n1(f.ponderada)}<small className={i > 0 && ventaja(filas[i - 1]!, f).parejos ? e.empate : undefined}>{!f.completa ? deCuantas(f) : i === 0 ? 'Primer lugar' : detras(filas[i - 1]!, f)}</small></p>
            <div className={e.barras}>
              {etapas.map((et, j) => (
                <div key={et} title={NOMBRE_ETAPA[et]}>
                  <span className={e.carril}>{f.notas[et] != null
                    ? <motion.i initial={{ height: 0 }} animate={{ height: `${f.notas[et]}%` }} transition={{ delay: 0.05 * i + 0.04 * j, duration: 0.7, ease: CURVA }}><em>{n0(f.notas[et]!)}</em></motion.i>
                    : <i className={e.vacia} />}</span>
                  <small>{CORTA[et]}</small>
                </div>
              ))}
            </div>
            <div><Linea f={f} lineas={lineas} escribiendo={escribiendo} /><Riesgo f={f} /></div>
          </li>
        ))}
      </ol>
    </div>
  )
}

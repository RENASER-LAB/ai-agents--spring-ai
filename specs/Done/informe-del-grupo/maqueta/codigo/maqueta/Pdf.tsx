import { type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { EMPRESA, PREGUNTAS, VACANTE, type Escenario, type Etapa } from './datos'
import { ETAPAS, NOMBRE_ETAPA, criteriosDe, deCuantas, dueloDe, n0, n1, ordenar, textosDe, titularDe, ventaja, type Fila } from './comparar'
import { LadoALado, Pregunta } from './InformeGeneral'
import { Ir } from './Ir'
import { IconoArriba } from '@/ui/Iconos'
import e from './Pdf.module.css'

/** Cómo saldrán las hojas del PDF. A4 real: la parte 1 apaisada, el resto vertical. */
export function Pdf() {
  const [q] = useSearchParams()
  const escenario = (q.get('vacante') as Escenario) ?? 'todas'
  const completo = q.get('contenido') !== 'comparacion'
  const viejo = q.get('viejo') === '1'
  const filas = ordenar(escenario).slice(0, 5)
  const t = textosDe(escenario)
  const conPrueba = escenario !== 'cv'
  const pares = filas.slice(1).map((b, i) => ({ a: filas[i]!, b }))
  const prioridades = t.prioridades.flatMap((p) => { const f = filas.find((x) => x.id === p.quien); return f ? [{ ...p, f }] : [] })

  const hojas: Hoja[] = [
    { id: 'lado', titulo: 'Lado a lado', cuerpo: <LadoALado filas={filas} escenario={escenario} papel enlazar={completo} /> },
    ...(escenario === 'todas'
      ? [{ id: 'criterios', titulo: 'Criterio por criterio', cuerpo: <Criterios filas={filas} etapas={ETAPAS.todas.slice(0, 3)} /> },
         { id: 'criterios-2', titulo: 'Criterio por criterio, continuación', cuerpo: <Criterios filas={filas} etapas={ETAPAS.todas.slice(3)} /> }]
      : [{ id: 'criterios', titulo: 'Criterio por criterio', cuerpo: <Criterios filas={filas} etapas={ETAPAS[escenario]} /> }]),
    { id: 'frente', titulo: 'Uno frente al siguiente', cuerpo: (
      <div className={e.duelos}>
        {pares.map(({ a, b }) => { const d = dueloDe(escenario, a, b); return (
          <article key={a.id + b.id}>
            <h3>{a.corto} y {b.corto}<small>{ventaja(a, b).texto}</small></h3>
            <p><b>{a.corto} va antes.</b> {d.porque}</p><p><b>En qué es mejor {b.corto}.</b> {d.mejor}</p><p className={e.azul}><b>Qué cambiaría el orden.</b> {d.cambiaria}</p>
          </article>) })}
      </div>) },
    { id: 'importa', titulo: 'Según lo que más te importe', cuerpo: (
      <>
        <ul className={e.prioridades}>{prioridades.map((p) => <li key={p.necesitas}><span>Si necesitas {p.necesitas}</span><b>{p.f.corto}</b><span>{p.motivo}</span></li>)}</ul>
        <h2 className={e.segundo}>Preguntas de entrevista para todos</h2>
        <ol className={e.enDos}>{t.comunes.map((p) => <Pregunta key={p.pregunta} p={p} />)}</ol>
      </>) },
    ...(conPrueba ? [{ id: 'respuestas', titulo: 'La misma pregunta, distintas respuestas', cuerpo: (
      <div className={e.preguntas}>{PREGUNTAS.map((p) => (
        <section key={p.id}><h3>{p.enunciado}</h3><div>{filas.filter((f) => p.respuestas[f.id]).map((f) => (
          <article key={f.id}><b>{f.corto}</b><p>{p.respuestas[f.id]!.texto}</p><p className={e.azul}>{p.respuestas[f.id]!.demostro}</p></article>))}</div></section>))}
      </div>) }] : []),
    { id: 'entrevista', titulo: 'Qué preguntar a cada persona', cuerpo: (
      <div className={e.guia}>{filas.map((f) => <section key={f.id}><h3>{f.corto}</h3><ol>{(t.guia[f.id] ?? []).map((p) => <Pregunta key={p.pregunta} p={p} />)}</ol></section>)}</div>) },
    // Cada persona es un capítulo: su resumen y, detrás, el detalle de sus etapas.
    ...(completo ? filas.flatMap((f): Hoja[] => [
      { id: f.id, titulo: f.nombre, persona: f, cuerpo: <Persona f={f} escenario={escenario} /> },
      ...suyas(f, escenario).map((et) => ({ id: `${f.id}-${et}`, titulo: NOMBRE_ETAPA[et], persona: f, etapa: et, cuerpo: <Detalle f={f} etapa={et} /> })),
    ]) : []),
  ]
  const total = hojas.length + 1
  const pagina = (id: string) => hojas.findIndex((h) => h.id === id) + 2
  const deComparar = hojas.filter((h) => !h.persona && h.id !== 'criterios-2')
  const archivo = `${import.meta.env.DEV ? "/maqueta-pdf" : "pdf"}/${escenario}-${completo ? 'completo' : 'comparacion'}.pdf`

  return (
    <div className={e.mesa}>
      <div className={e.barra}>
        <Link to={`/admin/vacantes/12/informe-general?vacante=${escenario}`}>← Volver al informe</Link>
        <Link to={`/pdf?vacante=${escenario}&contenido=${completo ? 'comparacion' : 'completo'}`}>Ver {completo ? 'solo la comparación' : 'completo'}</Link>
        <a className={e.bajar} href={archivo} download={`Informe general - ${VACANTE} - 2026-12-30.pdf`}>Descargar este PDF ({total} hojas)</a>
      </div>
      <section className={`${e.hoja} ${e.portada}`} id="portada">
        <header><span className={e.marca}><i>EX</i> {EMPRESA}</span><span>Generado el 30/12/2026, 14:32</span></header>
        <h1>Informe general <span>{VACANTE}</span></h1>
        {viejo && <p className={e.viejo}><b>Desactualizado.</b> La prueba de Ana pasó de 84 a 89 después de escribir este informe.</p>}
        <div className={e.tesis}><h2>{titularDe(filas)}</h2><p>{escenario === 'dos' ? dueloDe(escenario, filas[0]!, filas[1]!).porque : t.porque}</p></div>
        <nav className={e.secciones} aria-label="Comparación">
          {deComparar.map((h) => <Ir key={h.id} a={h.id}><span>{h.titulo}</span><b>{pagina(h.id)}</b></Ir>)}
        </nav>
        <ol className={e.cinco}>
          {filas.map((f, i) => (
            <li key={f.id} className={i === 0 ? e.primera : undefined}>
              <h3><span>{f.lugar}.º</span> {f.nombre}</h3>
              <p className={e.gran}>{n1(f.ponderada)}<small>{escenario !== 'cv' && !f.completa ? deCuantas(f) : i > 0 && filas[i - 1]!.hechas === f.hechas ? ventaja(filas[i - 1]!, f).texto : ''}</small></p>
              <p>{t.lineas[f.id]}{f.riesgo?.critico && <em> Riesgo crítico: {f.riesgo.texto[0]!.toLowerCase() + f.riesgo.texto.slice(1)}.</em>}</p>
              <div className={e.etapas}>
                {completo && <Ir a={f.id} className={e.resumen}><span>Resumen</span><b>pág. {pagina(f.id)}</b></Ir>}
                {[...ETAPAS[escenario]].reverse().map((et) => {
                  const v = f.notas[et]
                  if (v == null) return <span key={et} className={e.sin}><span>{enPortada(et)}</span><span>Aún sin nota</span></span>
                  const fila = <><span>{enPortada(et)}</span><i><u style={{ width: `${v}%` }} /></i><strong>{n0(v)}</strong>{completo && <b>pág. {pagina(`${f.id}-${et}`)}</b>}</>
                  return completo ? <Ir key={et} a={`${f.id}-${et}`}>{fila}</Ir> : <span key={et}>{fila}</span>
                })}
              </div>
            </li>
          ))}
        </ol>
        <footer><span>Este informe compara y explica. La decisión la toma una persona.</span><span>Página 1 de {total}</span></footer>
      </section>
      {hojas.map((h, i) => (
        <section key={h.id} id={h.id} className={`${e.hoja} ${h.persona ? e.alta : ''}`}>
          <Navegar hoja={h} deComparar={deComparar} filas={completo ? filas : []} escenario={escenario} />
          {h.etapa && h.persona && <p className={e.deQuien}>{h.persona.nombre}</p>}
          {h.etapa ? <h2 className={e.titulo}>{h.titulo}</h2> : <h1 className={e.titulo}>{h.titulo}</h1>}
          <div className={e.cuerpo}>{h.cuerpo}</div>
          <footer><span>{VACANTE}. Informe general, 30/12/2026</span><span>Página {i + 2} de {total}</span></footer>
        </section>
      ))}
    </div>
  )
}

interface Hoja { id: string; titulo: string; persona?: Fila; etapa?: Etapa; cuerpo: ReactNode }
const suyas = (f: Fila, escenario: Escenario) => [...ETAPAS[escenario]].reverse().filter((et) => f.notas[et] != null)
const enPortada = (et: Etapa) => (et === 'PRUEBA' ? 'Prueba' : NOMBRE_ETAPA[et])
const CORTO: Record<string, string> = { lado: 'Lado a lado', criterios: 'Criterios', frente: 'Uno a uno', importa: 'Prioridades', respuestas: 'Respuestas', entrevista: 'Entrevista' }

/** La barra que va arriba en todas las hojas: volver al inicio y saltar a cualquier parte. */
function Navegar({ hoja, deComparar, filas, escenario }: { hoja: Hoja; deComparar: Hoja[]; filas: Fila[]; escenario: Escenario }) {
  const p = hoja.persona
  return (
    <nav className={e.navegar} aria-label="Ir a otra parte del informe">
      <div>
        <Ir a="portada" className={e.inicio}><IconoArriba tamano={13} /> Inicio</Ir>
        {p ? <Ir a="lado">Comparación</Ir> : deComparar.map((h) => <Ir key={h.id} a={h.id} actual={h.id === hoja.id.replace('-2', '')}>{CORTO[h.id]}</Ir>)}
        {filas.length > 0 && <span className={e.corte} />}
        {filas.map((f) => <Ir key={f.id} a={f.id} actual={f.id === p?.id}>{f.corto}</Ir>)}
      </div>
      {p && (
        <div className={e.segunda}>
          <Ir a={p.id} actual={!hoja.etapa}>Resumen</Ir>
          {suyas(p, escenario).map((et) => <Ir key={et} a={`${p.id}-${et}`} actual={et === hoja.etapa}>{NOMBRE_ETAPA[et]}</Ir>)}
        </div>
      )}
    </nav>
  )
}

function Criterios({ filas, etapas }: { filas: Fila[]; etapas: Etapa[] }) {
  return (
    <table className={e.criterios}>
      <thead><tr><td />{filas.map((f) => <th key={f.id}>{f.corto}</th>)}</tr></thead>
      {etapas.map((et) => (
        <tbody key={et}>
          <tr><th className={e.etapa} colSpan={filas.length + 1}>{NOMBRE_ETAPA[et]}</th></tr>
          {criteriosDe(et, filas).map((c) => (
            <tr key={c.id}><th>{c.nombre}</th>{filas.map((f) => { const v = c.notas[f.id]; return v == null ? <td key={f.id} className={e.nada}>Aún sin nota</td> : <td key={f.id}><b className={v === c.mejor ? e.azul : undefined}>{v}</b> {c.porque[f.id]}</td> })}</tr>
          ))}
        </tbody>
      ))}
    </table>
  )
}

function Persona({ f, escenario }: { f: Fila; escenario: Escenario }) {
  const guia = textosDe(escenario).guia[f.id] ?? []
  return (
    <div className={e.persona}>
      <p className={e.linea}>{textosDe(escenario).lineas[f.id]}</p>
      <div className={e.cifras}>
        <span><b>{f.lugar}.º</b>puesto</span>
        {escenario !== 'cv' && <span><b>{n1(f.ponderada)}</b>ponderada{!f.completa && `, ${deCuantas(f)}`}</span>}
        {[...ETAPAS[escenario]].reverse().map((et) => (f.notas[et] != null
          ? <Ir key={et} a={`${f.id}-${et}`}><b>{n0(f.notas[et]!)}</b>{NOMBRE_ETAPA[et]}</Ir>
          : <span key={et}><b>—</b>{NOMBRE_ETAPA[et]}, aún sin nota</span>))}
      </div>
      <dl><dt>Experiencia</dt><dd>{f.experiencia}, {f.experienciaDetalle}</dd><dt>Último puesto</dt><dd>{f.puesto}</dd><dt>Formación</dt><dd>{f.formacion}</dd><dt>Enlaces</dt><dd className={e.azul}>Currículum, LinkedIn</dd></dl>
      <div className={e.dosCol}>
        <section><h3>Puntos fuertes</h3><ul>{f.fuertes.map((x) => <li key={x}>{x}</li>)}</ul></section>
        <section><h3>Puntos a fortalecer</h3><ul>{f.mejorar.map((x) => <li key={x}>{x}</li>)}</ul></section>
      </div>
      {f.riesgo?.critico && <section className={e.critico}><h3>Riesgo crítico</h3><p>{f.riesgo.texto}.</p></section>}
      <section><h3>Por verificar en la entrevista</h3><ul>{guia.map((p) => <li key={p.pregunta}>{p.aclara} <span className={e.azul}>{p.pregunta}</span></li>)}</ul></section>
    </div>
  )
}

/** Resumida: en el PDF real va aquí el informe completo de la etapa, con el diseño que ya tiene. */
function Detalle({ f, etapa }: { f: Fila; etapa: Etapa }) {
  return (
    <div className={e.persona}>
      <p className={e.linea}>{n0(f.notas[etapa]!)} de 100</p>
      <section><h3>El porqué de cada nota</h3><ul>{criteriosDe(etapa, [f]).map((c) => <li key={c.id}><b>{c.nombre}, {c.notas[f.id]}.</b> {c.porque[f.id]}</li>)}</ul></section>
      {etapa === 'PRUEBA' && <section><h3>Preguntas y respuestas</h3>{PREGUNTAS.filter((p) => p.respuestas[f.id]).map((p) => <div key={p.id} className={e.anexo}><b>{p.enunciado}</b><p>{p.respuestas[f.id]!.texto}</p><p className={e.azul}>{p.respuestas[f.id]!.demostro}</p></div>)}</section>}
      <p className={e.nota}>Hoja resumida de la maqueta. Aquí irá el informe completo de esta etapa, con todas sus preguntas y respuestas.</p>
    </div>
  )
}

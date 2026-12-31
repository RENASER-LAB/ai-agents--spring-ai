import { useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { AnimatePresence, motion } from 'motion/react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { Button } from '@/ui/shadcn/button'
import { Checkbox } from '@/ui/shadcn/checkbox'
import { ToggleGroup, ToggleGroupItem } from '@/ui/shadcn/toggle-group'
import { IconoDescargar, IconoDesplegar, IconoPersonas } from '@/ui/Iconos'
import { useCorte } from '@/ui/useCorte'
import piezas from '@/estilos/piezas.module.css'
import { PESOS, PREGUNTAS, VACANTE, type Escenario, type Etapa, type Id, type PreguntaEntrevista } from './datos'
import { ETAPAS, NOMBRE_ETAPA, criteriosDe, deCuantas, dueloDe, leFalta, n0, n1, ordenar, textosDe, ventaja, type Fila } from './comparar'
import { ParaDecidir } from './ParaDecidir'
import { Dialog, DialogClose, DialogContent, DialogDescription, DialogTitle, DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from './ui/dialogo'
import { Ir } from './Ir'
import e from './Informe.module.css'

export type Estado = 'listo' | 'sin' | 'escribiendo' | 'viejo' | 'error'

const tramo = (n: number) => (n >= 90 ? e.t5 : n >= 80 ? e.t4 : n >= 70 ? e.t3 : n >= 60 ? e.t2 : e.t1)

export function InformeGeneral() {
  const [query, setQuery] = useSearchParams()
  const escenario = (query.get('vacante') as Escenario) ?? 'todas'
  const estado = (query.get('estado') as Estado) ?? 'listo'
  const ir = useNavigate()
  const estrecho = useCorte('(max-width: 760px)')
  const poner = (nuevo: Estado) => setQuery((q) => { q.set('estado', nuevo); return q }, { replace: true })

  const todos = useMemo(() => ordenar(escenario), [escenario])
  const primeros = useMemo(() => todos.slice(0, 5).map((f) => f.id), [todos])
  // Un informe ya escrito para las mismas personas se vuelve a mostrar sin gastar IA.
  const escritos = useRef(new Set<string>())
  const [elegidos, setElegidos] = useState<Id[]>(primeros)
  const [cambiando, setCambiando] = useState(false)
  const [par, setPar] = useState<[Id, Id]>([primeros[0]!, primeros[1]!])
  useEffect(() => { setElegidos(primeros); setPar([primeros[0]!, primeros[1]!]) }, [primeros])

  const filas = todos.filter((f) => elegidos.includes(f.id))
  const vistas = estrecho ? par.map((id) => filas.find((f) => f.id === id)).filter((f): f is Fila => !!f) : filas
  const textos = textosDe(escenario)
  const escrito = estado === 'listo' || estado === 'viejo'
  const sonLosPrimeros = elegidos.length === primeros.length && primeros.every((id) => elegidos.includes(id))

  // El titular escrito vale mientras los dos de arriba sean los mismos.
  const mismaPunta = filas[0]?.id === primeros[0] && filas[1]?.id === primeros[1]

  useEffect(() => { if (estado === 'listo') escritos.current.add(elegidos.join()) }, [estado, elegidos])

  // «Generar» termina solo; si el estado se elige desde los controles de la maqueta, se queda quieto.
  const reloj = useRef<number>(undefined)
  useEffect(() => () => window.clearTimeout(reloj.current), [])
  function generar() {
    poner('escribiendo')
    window.clearTimeout(reloj.current)
    reloj.current = window.setTimeout(() => poner('listo'), 4500)
  }
  const descargar = (contenido: string) => ir(`/pdf?vacante=${escenario}&contenido=${contenido}${estado === 'viejo' ? '&viejo=1' : ''}`)

  const secciones = [
    ['decidir', 'Para decidir'], ['lado', 'Lado a lado'], ['criterios', 'Criterio por criterio'],
    ...(escrito ? [['frente', 'Uno frente al siguiente'], ['importa', 'Según lo que te importe']] : []),
    ...(escenario !== 'cv' ? [['respuestas', 'Misma pregunta']] : []),
    ...(escrito ? [['entrevista', 'Entrevista']] : []),
  ] as [string, string][]

  return (
    <div className={e.pagina}>
      <Link className={piezas.volver} to={`/admin/vacantes/12/informes?vacante=${escenario}`}>← Volver a Informes</Link>
      <header className={e.cabecera}>
        <div>
          <h1>Informe general</h1>
          <p className={e.bajo}>
            {VACANTE}. {todos.length === filas.length ? `Los ${filas.length} calificados` : `${sonLosPrimeros ? `Los ${filas.length} primeros` : `${filas.length} personas elegidas`} de ${todos.length} calificados`}.
            {escrito && <span className={e.generado}>Generado el 30/12/2026 a las 14:32 por Lucía Paredes.</span>}
          </p>
        </div>
        <div className={e.acciones}>
          <Button variant="outline" className="h-11" disabled={todos.length <= 2 || estado === 'escribiendo'} onClick={() => setCambiando(true)}>
            <IconoPersonas tamano={18} /> Cambiar personas
          </Button>
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <Button className="h-11" disabled={!escrito}><IconoDescargar tamano={18} /> Descargar PDF <IconoDesplegar tamano={16} /></Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent>
              <DropdownMenuItem onSelect={() => descargar('completo')}>
                <b className="font-medium">Completo</b>
                <span className="text-muted-foreground">La comparación, una hoja por persona y sus informes con preguntas y respuestas</span>
              </DropdownMenuItem>
              <DropdownMenuItem onSelect={() => descargar('comparacion')}>
                <b className="font-medium">Solo la comparación</b>
                <span className="text-muted-foreground">Las primeras hojas, para compartir o imprimir</span>
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        </div>
      </header>

      <AnimatePresence initial={false}>
        {estado === 'viejo' && (
          <Aviso clave="viejo" accion={<Button className="h-11" onClick={generar}>Volver a generar</Button>}>
            <b>Desactualizado.</b> La prueba de Ana pasó de 84 a 89 después de escribir este informe. Los textos siguen siendo los de antes.
          </Aviso>
        )}
        {estado === 'error' && (
          <Aviso clave="error" mal accion={<Button className="h-11" onClick={generar}>Reintentar</Button>}>
            <b>No se pudo escribir la comparación.</b> La IA no respondió. Las notas de abajo están completas; solo faltan los textos.
          </Aviso>
        )}
      </AnimatePresence>

      <nav className={e.indice} aria-label="Partes del informe">
        {secciones.map(([id, nombre]) => (
          <button key={id} type="button" onClick={() => document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' })}>{nombre}</button>
        ))}
      </nav>

      <section id="decidir" className={e.decidir}>
        <ParaDecidir
          key={escenario + elegidos.join()}
          filas={filas} escenario={escenario} lineas={escrito ? textos.lineas : null} escribiendo={estado === 'escribiendo'}
          texto={(
            <div className={e.tesis}>
              {escrito && <motion.p initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }}>{mismaPunta && escenario !== 'dos' ? textos.porque : dueloDe(escenario, filas[0]!, filas[1]!).porque}</motion.p>}
              {estado === 'escribiendo' && <Escribiendo />}
              {(estado === 'sin' || estado === 'error') && <p>Las notas ya están comparadas. Falta escribir el porqué, qué separa a cada persona de la siguiente y qué preguntarles.</p>}
              {estado === 'sin' && <Button className="h-11" onClick={generar}>Generar informe</Button>}
            </div>
          )}
        />
      </section>

      {estrecho && filas.length > 2 && <ElegirPar filas={filas} par={par} alCambiar={setPar} />}

      <Seccion id="lado" titulo="Lado a lado" bajo="Lo mejor de cada fila va en azul.">
        <LadoALado filas={vistas} escenario={escenario} />
      </Seccion>

      <Criterios filas={vistas} escenario={escenario} />

      {!escrito && (
        <section className={e.porEscribir} aria-busy={estado === 'escribiendo'}>
          <h2>{estado === 'escribiendo' ? 'Escribiendo la comparación…' : 'Lo que falta escribir'}</h2>
          <ul>
            <li><b>Uno frente al siguiente.</b> Por qué va antes y qué cambiaría el orden.</li>
            <li><b>Según lo que te importe.</b> Quién encaja mejor en cada prioridad.</li>
            <li><b>Guía de entrevista.</b> Qué preguntar a cada persona y qué esperar.</li>
          </ul>
          {estado === 'escribiendo'
            ? <p>Puedes salir de esta página. El informe se guarda al terminar.</p>
            : <Button className="h-11" onClick={generar}>{estado === 'error' ? 'Reintentar' : 'Generar informe'}</Button>}
        </section>
      )}

      {escrito && <Duelos filas={filas} escenario={escenario} />}
      {escrito && <Prioridades filas={filas} escenario={escenario} />}
      {escenario !== 'cv' && <Respuestas filas={vistas} />}
      {escrito && <Entrevista filas={filas} escenario={escenario} />}

      <p className={e.cierre}>Este informe compara y explica. La decisión la toma una persona.</p>

      <CambiarPersonas
        key={elegidos.join()}
        abierto={cambiando}
        cerrar={() => setCambiando(false)}
        todos={todos}
        elegidos={elegidos}
        primeros={primeros}
        guardar={(ids) => {
          const enOrden = todos.filter((f) => ids.includes(f.id)).map((f) => f.id)
          setElegidos(enOrden)
          setPar([enOrden[0]!, enOrden[1]!])
          setCambiando(false)
          poner(escritos.current.has(enOrden.join()) ? 'listo' : 'sin')
        }}
      />
    </div>
  )
}

function Aviso({ clave, mal, accion, children }: { clave: string; mal?: boolean; accion: ReactNode; children: ReactNode }) {
  return (
    <motion.div key={clave} role="status" className={mal ? e.avisoMal : e.aviso} initial={{ opacity: 0, height: 0 }} animate={{ opacity: 1, height: 'auto' }} exit={{ opacity: 0, height: 0 }}>
      <div><p>{children}</p>{accion}</div>
    </motion.div>
  )
}

function Escribiendo() {
  const pasos = ['Leyendo notas y respuestas', 'Comparando a cada uno con el siguiente', 'Preparando la guía de entrevista']
  const [paso, setPaso] = useState(0)
  useEffect(() => {
    const t = window.setInterval(() => setPaso((p) => Math.min(p + 1, pasos.length - 1)), 1500)
    return () => window.clearInterval(t)
  }, [pasos.length])
  return (
    <div className={e.escribiendo} role="status">
      <span className={e.barra}><motion.i animate={{ width: `${((paso + 1) / pasos.length) * 90}%` }} transition={{ duration: 1.2 }} /></span>
      <AnimatePresence mode="wait">
        <motion.p key={paso} initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }}>{pasos[paso]}…</motion.p>
      </AnimatePresence>
    </div>
  )
}

function Seccion({ id, titulo, bajo, lado, children }: { id: string; titulo: string; bajo?: string; lado?: ReactNode; children: ReactNode }) {
  return (
    <section id={id} className={e.seccion}>
      <div className={e.titulo}>
        <div><h2>{titulo}</h2>{bajo && <p>{bajo}</p>}</div>
        {lado}
      </div>
      {children}
    </section>
  )
}

function ElegirPar({ filas, par, alCambiar }: { filas: Fila[]; par: [Id, Id]; alCambiar: (p: [Id, Id]) => void }) {
  const cambiar = (i: 0 | 1, id: Id) => {
    const nuevo: [Id, Id] = [...par]
    if (nuevo[1 - i] === id) nuevo[1 - i] = par[i]
    nuevo[i] = id
    alCambiar(nuevo)
  }
  return (
    <div className={e.elegirPar}>
      {([0, 1] as const).map((i) => (
        <label key={i}>{i ? 'con' : 'Comparar a'}
          <select value={par[i]} onChange={(ev) => cambiar(i, ev.target.value as Id)}>
            {filas.map((f) => <option key={f.id} value={f.id}>{f.lugar}.º {f.corto}</option>)}
          </select>
        </label>
      ))}
    </div>
  )
}

function Encabezados({ filas, enlazar }: { filas: Fila[]; enlazar?: boolean }) {
  return <>{filas.map((f) => <th key={f.id} scope="col"><small>{f.lugar}.º</small>{enlazar ? <Ir a={f.id}>{f.corto}</Ir> : f.corto}</th>)}</>
}

export function LadoALado({ filas, escenario, papel, enlazar }: { filas: Fila[]; escenario: Escenario; papel?: boolean; enlazar?: boolean }) {
  const etapas = ETAPAS[escenario]
  const peso = (et: Etapa) => (escenario === 'cv' ? 'es la única etapa' : PESOS[escenario][et] ? `pesa ${n0(PESOS[escenario][et]!)} %` : 'ya cuenta en Perfil Integral')
  const nota = (clave: string, titulo: string, bajo: string | undefined, valor: (f: Fila) => number | undefined, grande = false) => {
    // La ponderada solo se marca entre quienes tienen todas las etapas: con menos, no es comparable.
    const mejor = Math.max(...filas.filter((f) => !grande || f.completa).map((f) => valor(f) ?? 0))
    return (
      <tr key={clave} className={grande ? e.filaGrande : undefined}>
        <th scope="row">{titulo}{bajo && <small>{bajo}</small>}</th>
        {filas.map((f) => {
          const v = valor(f)
          if (v == null) return <td key={f.id} className={e.sinNota}>Aún sin nota</td>
          return (
            <td key={f.id} className={v === mejor && (!grande || f.completa) ? e.mejor : undefined}>
              <span className={e.valor}>{enlazar ? <Ir a={grande ? f.id : `${f.id}-${clave}`}>{grande ? n1(v) : n0(v)}</Ir> : grande ? n1(v) : n0(v)}</span>{grande && !f.completa && <small>{deCuantas(f)}</small>}
              <span className={e.pista}><motion.i initial={papel ? false : { width: 0 }} whileInView={{ width: `${v}%` }} viewport={{ once: true }} transition={{ duration: 0.7, ease: [0.16, 1, 0.3, 1] }} style={papel ? { width: `${v}%` } : undefined} /></span>
            </td>
          )
        })}
      </tr>
    )
  }
  const dato = (titulo: string, valor: (f: Fila) => ReactNode, bajo?: string) => (
    <tr key={titulo}><th scope="row">{titulo}{bajo && <small>{bajo}</small>}</th>{filas.map((f) => <td key={f.id}>{valor(f)}</td>)}</tr>
  )
  return (
    <div className={e.rueda}>
      <table className={e.tabla}>
        <thead><tr><td /><Encabezados filas={filas} enlazar={enlazar} /></tr></thead>
        <tbody>
          {escenario !== 'cv' && nota('pond', 'Nota ponderada', 'con las etapas a las que llegó', (f) => f.ponderada, true)}
          {etapas.map((et) => nota(et, NOMBRE_ETAPA[et], peso(et), (f) => f.notas[et]))}
          {dato('Experiencia', (f) => <><b>{f.experiencia}</b><small>{f.experienciaDetalle}</small></>)}
          {dato('Último puesto', (f) => f.puesto)}
          {dato('Formación', (f) => f.formacion)}
          {dato('Lo más fuerte', (f) => f.fortaleza)}
          {dato('Lo más riesgoso', (f) => (f.riesgo ? <span className={f.riesgo.critico ? e.rojo : undefined}>{f.riesgo.critico && <b>Riesgo crítico. </b>}{f.riesgo.texto}</span> : 'Ninguno encontrado'))}
          {dato('Por verificar', (f) => (f.pendientes === 1 ? '1 punto' : `${f.pendientes} puntos`))}
          {!papel && dato('Pretensión', (f) => f.pretension, 'No sale en el PDF')}
        </tbody>
      </table>
    </div>
  )
}

function Criterios({ filas, escenario }: { filas: Fila[]; escenario: Escenario }) {
  const etapas = ETAPAS[escenario]
  const [etapa, setEtapa] = useState<Etapa>(etapas[0]!)
  const actual = etapas.includes(etapa) ? etapa : etapas[0]!
  const criterios = criteriosDe(actual, filas)
  const [abierto, setAbierto] = useState<string | null>(null)
  return (
    <Seccion id="criterios" titulo="Criterio por criterio" bajo="Arriba, donde más se diferencian. Abre una fila para leer el porqué de cada nota."
      lado={etapas.length > 1 && (
        <ToggleGroup type="single" variant="outline" className="max-w-full overflow-x-auto" value={actual} onValueChange={(v) => { if (v) { setEtapa(v as Etapa); setAbierto(null) } }} aria-label="Etapa">
          {etapas.map((et) => <ToggleGroupItem key={et} value={et} className="h-11 px-4 data-[state=on]:bg-primary data-[state=on]:text-primary-foreground">{et === 'PRUEBA' ? 'Prueba' : NOMBRE_ETAPA[et]}</ToggleGroupItem>)}
        </ToggleGroup>
      )}>
      <div className={e.rueda}>
        <table className={`${e.tabla} ${e.mapa}`}>
          <thead><tr><td /><Encabezados filas={filas} /></tr></thead>
          {criterios.map((c) => (
            <tbody key={c.id}>
              <tr>
                <th scope="row">
                  <button type="button" aria-expanded={abierto === c.id} onClick={() => setAbierto(abierto === c.id ? null : c.id)}>
                    <span>{c.nombre}<small>{c.diferencia} puntos de diferencia</small></span>
                    <IconoDesplegar tamano={18} className={abierto === c.id ? e.girado : e.flecha} />
                  </button>
                </th>
                {filas.map((f) => {
                  const v = c.notas[f.id]
                  return v == null ? <td key={f.id} className={e.sinNota}>Aún sin nota</td> : <td key={f.id} className={`${e.casilla} ${tramo(v)}`}>{v}</td>
                })}
              </tr>
              {abierto === c.id && (
                <tr className={e.porques}>
                  <td />
                  {filas.map((f) => (
                    <td key={f.id}><motion.p initial={{ opacity: 0, y: -6 }} animate={{ opacity: 1, y: 0 }}>{c.porque[f.id] ?? (c.notas[f.id] == null ? '' : 'El porqué está en su informe.')}</motion.p></td>
                  ))}
                </tr>
              )}
            </tbody>
          ))}
        </table>
      </div>
    </Seccion>
  )
}

function Duelos({ filas, escenario }: { filas: Fila[]; escenario: Escenario }) {
  const pares = filas.slice(1).map((b, i) => ({ a: filas[i]!, b }))
  const [cual, setCual] = useState(0)
  const i = Math.min(cual, pares.length - 1)
  const { a, b } = pares[i]!
  const d = dueloDe(escenario, a, b)
  return (
    <Seccion id="frente" titulo="Uno frente al siguiente" bajo="Por qué va antes y qué podría cambiar el orden.">
      <div className={e.duelo}>
        {pares.length > 1 && (
          <div className={e.pares} role="group" aria-label="Elegir pareja">
            {pares.map((p, j) => (
              <button key={p.a.id + p.b.id} type="button" aria-pressed={i === j} onClick={() => setCual(j)}>
                {i === j && <motion.span layoutId="par" className={e.parActivo} transition={{ type: 'spring', stiffness: 400, damping: 36 }} />}
                <span>{p.a.corto} y {p.b.corto}</span>
                <small>{ventaja(p.a, p.b).texto}</small>
              </button>
            ))}
          </div>
        )}
        <AnimatePresence mode="wait" initial={false}>
          <motion.div key={a.id + b.id} className={e.careo} initial={{ opacity: 0, x: 16 }} animate={{ opacity: 1, x: 0 }} exit={{ opacity: 0, x: -16 }} transition={{ duration: 0.18 }}>
            <div className={e.va}><h3>{a.corto} va antes</h3><p>{d.porque}</p></div>
            <div><h3>En qué es mejor {b.corto}</h3><p>{d.mejor}</p></div>
            <div className={e.cambia}><h3>Qué cambiaría el orden</h3><p>{d.cambiaria}</p></div>
          </motion.div>
        </AnimatePresence>
      </div>
    </Seccion>
  )
}

function Prioridades({ filas, escenario }: { filas: Fila[]; escenario: Escenario }) {
  const suyas = textosDe(escenario).prioridades.flatMap((p) => { const f = filas.find((x) => x.id === p.quien); return f ? [{ ...p, f }] : [] })
  if (suyas.length === 0) return null
  return (
    <Seccion id="importa" titulo="Según lo que más te importe" bajo="El primero de la lista no siempre es quien mejor encaja.">
      <ul className={e.prioridades}>
        {suyas.map((p) => (
          <li key={p.necesitas}>
            <p className={e.necesitas}>Si necesitas <b>{p.necesitas}</b></p>
            <p className={e.elegida}><b>{p.f.corto}</b><small>va {p.f.lugar}.º</small></p>
            <p>{p.motivo}</p>
          </li>
        ))}
      </ul>
    </Seccion>
  )
}

function Respuestas({ filas }: { filas: Fila[] }) {
  const [cual, setCual] = useState(PREGUNTAS[0]!.id)
  const p = PREGUNTAS.find((x) => x.id === cual)!
  const faltan = filas.filter((f) => !p.respuestas[f.id])
  return (
    <Seccion id="respuestas" titulo="La misma pregunta, distintas respuestas"
      lado={(
        <ToggleGroup type="single" variant="outline" value={cual} onValueChange={(v) => v && setCual(v)} aria-label="Pregunta">
          {PREGUNTAS.map((x, i) => <ToggleGroupItem key={x.id} value={x.id} className="h-11 px-4 data-[state=on]:bg-primary data-[state=on]:text-primary-foreground">Pregunta {i + 1}</ToggleGroupItem>)}
        </ToggleGroup>
      )}>
      <p className={e.enunciado}>{p.enunciado}</p>
      <div className={e.respuestas}>
        {filas.filter((f) => p.respuestas[f.id]).map((f) => (
          <motion.article key={p.id + f.id} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }}>
            <h3>{f.corto}</h3>
            <blockquote>{p.respuestas[f.id]!.texto}</blockquote>
            <p><b>Lo que demostró.</b> {p.respuestas[f.id]!.demostro}</p>
          </motion.article>
        ))}
      </div>
      {faltan.length > 0 && <p className={e.pie}>{faltan.map((f) => f.corto).join(', ')} todavía no {faltan.length === 1 ? 'responde' : 'responden'} la prueba.</p>}
    </Seccion>
  )
}

export function Pregunta({ p }: { p: PreguntaEntrevista }) {
  return (
    <li className={e.pregunta}>
      <h4>{p.pregunta}</h4>
      <dl><dt>Aclara</dt><dd>{p.aclara}</dd><dt>Buena respuesta</dt><dd>{p.buena}</dd></dl>
    </li>
  )
}

function Entrevista({ filas, escenario }: { filas: Fila[]; escenario: Escenario }) {
  const t = textosDe(escenario)
  const [quien, setQuien] = useState<Id>(filas[0]!.id)
  const f = filas.find((x) => x.id === quien) ?? filas[0]!
  const suyas = t.guia[f.id] ?? [{ pregunta: `Cuéntame más sobre esto: ${f.riesgo?.texto.toLowerCase() ?? f.fortaleza.toLowerCase()}.`, aclara: 'Lo principal que quedó por verificar.', buena: 'Un ejemplo concreto que se pueda comprobar.' }]
  return (
    <Seccion id="entrevista" titulo="Guía de entrevista">
      <div className={e.entrevista}>
        <div className={e.comunes}>
          <h3>Las mismas para todos</h3>
          <ol>{t.comunes.map((p) => <Pregunta key={p.pregunta} p={p} />)}</ol>
        </div>
        <div>
          <div className={e.quienes} role="group" aria-label="Persona">
            {filas.map((x) => (
              <button key={x.id} type="button" aria-pressed={x.id === f.id} onClick={() => setQuien(x.id)}>
                {x.id === f.id && <motion.span layoutId="quien" className={e.quienActivo} transition={{ type: 'spring', stiffness: 400, damping: 36 }} />}
                {x.corto}
              </button>
            ))}
          </div>
          <motion.ol key={f.id} initial={{ opacity: 0 }} animate={{ opacity: 1 }}>{suyas.map((p) => <Pregunta key={p.pregunta} p={p} />)}</motion.ol>
        </div>
      </div>
    </Seccion>
  )
}

function CambiarPersonas({ abierto, cerrar, todos, elegidos, primeros, guardar }: { abierto: boolean; cerrar: () => void; todos: Fila[]; elegidos: Id[]; primeros: Id[]; guardar: (ids: Id[]) => void }) {
  const [ids, setIds] = useState<Id[]>(elegidos)
  const igual = ids.length === elegidos.length && ids.every((i) => elegidos.includes(i))
  const lleno = ids.length >= 5
  return (
    <Dialog open={abierto} onOpenChange={(v) => { if (!v) { setIds(elegidos); cerrar() } }}>
      <DialogContent>
        <div className="flex flex-col gap-1 border-b border-border p-5 pr-14">
          <DialogTitle className="text-xl font-medium tracking-tight">Cambiar personas</DialogTitle>
          <DialogDescription className="text-sm text-muted-foreground">Elige de 2 a 5. Para agregar a alguien, primero quita a otra persona.</DialogDescription>
        </div>
        <ul className="min-h-0 flex-1 overflow-y-auto px-2 py-2">
          {todos.map((f) => {
            const puesto = ids.includes(f.id)
            return (
              <li key={f.id}>
                <label className={`flex min-h-14 items-center gap-3 rounded-md px-3 ${!puesto && lleno ? 'opacity-50' : 'cursor-pointer hover:bg-accent'}`}>
                  <Checkbox checked={puesto} disabled={!puesto && lleno} onCheckedChange={(v) => setIds(v ? [...ids, f.id] : ids.filter((x) => x !== f.id))} />
                  <span className="w-8 text-sm text-muted-foreground">{f.lugar}.º</span>
                  <span className="min-w-0 flex-1 text-[15px]">{f.nombre}{!f.completa && <small className="block text-[13px] text-muted-foreground first-letter:uppercase">{leFalta(f)}</small>}</span>
                  <span className="text-[15px] font-medium tabular-nums">{n1(f.ponderada)}</span>
                </label>
              </li>
            )
          })}
        </ul>
        <div className="flex flex-wrap items-center gap-2 border-t border-border p-4">
          <span className="mr-auto text-sm" role="status">{ids.length} de 5</span>
          <Button variant="link" className="h-11" onClick={() => setIds(primeros)}>Volver a los {primeros.length} primeros</Button>
          <DialogClose asChild><Button variant="outline" className="h-11">Cancelar</Button></DialogClose>
          <Button className="h-11" disabled={ids.length < 2 || igual} onClick={() => guardar(ids)}>Comparar</Button>
        </div>
      </DialogContent>
    </Dialog>
  )
}

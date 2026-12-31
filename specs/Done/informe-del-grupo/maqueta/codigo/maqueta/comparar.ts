import { CRITERIOS, PERSONAS, PESOS, TEXTOS, type Criterio, type Duelo, type Escenario, type Etapa, type Id, type Persona, type Textos } from './datos'

export interface Fila extends Persona { lugar: number; ponderada: number; completa: boolean; hechas: number; total: number; faltan: Etapa[] }

export const ETAPAS: Record<Escenario, Etapa[]> = {
  todas: ['VALIDACION', 'SIMULACION', 'PRUEBA', 'PERFIL', 'CV'],
  completa: ['PRUEBA', 'PERFIL', 'CV'],
  dos: ['PRUEBA', 'PERFIL', 'CV'],
  cv: ['CV'],
}
export const NOMBRE_ETAPA: Record<Etapa, string> = { CV: 'CV', PERFIL: 'Perfil Integral', PRUEBA: 'Prueba del puesto', SIMULACION: 'Simulación', VALIDACION: 'Validación' }

/** Solo cuentan las etapas a las que la persona llegó; sus pesos se reparten entre ellas. */
function ponderar(p: Persona, escenario: Escenario) {
  const pesos = PESOS[escenario]
  const deLaVacante = Object.keys(pesos) as Etapa[]
  const suyas = deLaVacante.filter((e) => p.notas[e] != null)
  const peso = suyas.reduce((s, e) => s + pesos[e]!, 0)
  return {
    nota: suyas.reduce((s, e) => s + p.notas[e]! * pesos[e]!, 0) / peso,
    hechas: suyas.length,
    total: deLaVacante.length,
    faltan: deLaVacante.filter((e) => p.notas[e] == null),
  }
}

/** Toda la vacante en su orden: más etapas calificadas primero y, a igual número, mayor ponderada. */
export function ordenar(escenario: Escenario): Fila[] {
  const ids = Object.keys(PERSONAS) as Id[]
  const universo = escenario === 'dos' ? ids.slice(0, 2) : ids
  return universo
    .map((id) => ({ p: PERSONAS[id], ...ponderar(PERSONAS[id], escenario) }))
    .sort((a, b) => b.hechas - a.hechas || b.nota - a.nota)
    .map(({ p, nota, hechas, total, faltan }, i) => ({
      ...p, ...(escenario === 'cv' ? p.soloCv : {}), lugar: i + 1, ponderada: nota, hechas, total, faltan, completa: faltan.length === 0,
    }))
}

const CON_ARTICULO: Record<Etapa, string> = { CV: 'el CV', PERFIL: 'el Perfil Integral', PRUEBA: 'la prueba', SIMULACION: 'la Simulación', VALIDACION: 'la Validación' }
/** «le falta la prueba» o «le faltan 2 etapas». */
export const leFalta = (f: Fila) => (f.faltan.length === 1 ? `le falta ${CON_ARTICULO[f.faltan[0]!]}` : `le faltan ${f.faltan.length} etapas`)
export const deCuantas = (f: Fila) => `${f.hechas} de ${f.total} etapas`

export const n0 = (n: number) => String(Math.round(n))
export const n1 = (n: number) => n.toFixed(1).replace('.', ',')
const puntos = (d: number) => (Math.round(d * 10) / 10 === 1 ? '1 punto' : `${n1(d).replace(',0', '')} puntos`)

/** Qué tan clara es la ventaja entre dos personas seguidas. */
export function ventaja(a: Fila, b: Fila): { texto: string; parejos: boolean } {
  if (a.hechas !== b.hechas) return { texto: `A ${b.corto} ${leFalta(b)}; su lugar puede cambiar`, parejos: false }
  // Se restan las notas ya redondeadas: la cuenta tiene que cuadrar con lo que se ve.
  const d = Math.round(a.ponderada * 10) / 10 - Math.round(b.ponderada * 10) / 10
  return { texto: `${d <= 3 ? 'Casi empatados · ' : ''}${puntos(d)}`, parejos: d <= 3 }
}

export interface CriterioComparado extends Criterio { diferencia: number; mejor: number }

export function criteriosDe(etapa: Etapa, filas: Fila[]): CriterioComparado[] {
  return CRITERIOS.filter((c) => c.etapa === etapa)
    .map((c) => {
      const notas = filas.map((f) => c.notas[f.id]).filter((x): x is number => x != null)
      return { ...c, mejor: Math.max(...notas), diferencia: notas.length > 1 ? Math.max(...notas) - Math.min(...notas) : 0 }
    })
    .filter((c) => filas.some((f) => c.notas[f.id] != null))
    .sort((a, b) => b.diferencia - a.diferencia)
}

export const textosDe = (escenario: Escenario): Textos => (escenario === 'cv' ? TEXTOS.cv : (escenario === 'todas' && TEXTOS.todas) || TEXTOS.completa)

/** El texto de la IA o, si no lo hay para esa pareja, la frase hecha con los datos. */
export function dueloDe(escenario: Escenario, a: Fila, b: Fila): Duelo {
  const escrito = textosDe(escenario).duelos[`${a.id}-${b.id}`]
  if (escrito) return escrito
  const comunes = ETAPAS[escenario].flatMap((e) => criteriosDe(e, [a, b])).filter((c) => c.notas[a.id] != null && c.notas[b.id] != null)
  const porA = [...comunes].sort((x, y) => (y.notas[a.id]! - y.notas[b.id]!) - (x.notas[a.id]! - x.notas[b.id]!))
  const mejorA = porA[0]
  const mejorB = porA[porA.length - 1]
  return {
    porque: a.hechas !== b.hechas
      ? `${a.corto} tiene ${a.hechas} etapas calificadas y ${b.corto}, ${b.hechas}.`
      : `${a.corto} tiene ${n1(a.ponderada)} y ${b.corto}, ${n1(b.ponderada)}. Su mayor ventaja está en ${mejorA?.nombre.toLowerCase()}.`,
    mejor: mejorB && mejorB.notas[b.id]! > mejorB.notas[a.id]!
      ? `${b.corto} tiene mejor nota en ${mejorB.nombre.toLowerCase()}: ${mejorB.notas[b.id]} frente a ${mejorB.notas[a.id]}.`
      : `No hay un criterio en el que ${b.corto} tenga mejor nota.`,
    cambiaria: b.completa ? `Que ${b.corto} aclare lo que tiene por verificar.` : `Lo que saque ${b.corto} en lo que todavía le falta.`,
  }
}

/** El titular sale de los datos, no de la IA. */
export const titularDe = (filas: Fila[]): string => {
  const [a, b] = filas
  if (!a || !b) return ''
  if (a.hechas !== b.hechas) return `${a.corto} va en primer lugar. A ${b.corto} ${leFalta(b)}`
  const d = Math.round(a.ponderada * 10) / 10 - Math.round(b.ponderada * 10) / 10
  return d < 0.05 ? `${a.corto} y ${b.corto} tienen la misma nota` : `${a.corto} va en primer lugar, con ${puntos(d)} sobre ${b.corto}`
}

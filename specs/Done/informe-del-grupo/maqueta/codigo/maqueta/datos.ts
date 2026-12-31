/** Datos inventados de la maqueta del informe general. Ninguna persona es real. */

export type Etapa = 'CV' | 'PERFIL' | 'PRUEBA' | 'SIMULACION' | 'VALIDACION'
export type Id = 'ana' | 'bruno' | 'carla' | 'diego' | 'elena' | 'fabian' | 'gabriela' | 'hugo'
export type Escenario = 'todas' | 'completa' | 'cv' | 'dos'

export interface Persona {
  id: Id
  nombre: string
  corto: string
  notas: Partial<Record<Etapa, number>>
  experiencia: string
  experienciaDetalle: string
  puesto: string
  formacion: string
  fortaleza: string
  riesgo: { texto: string; critico: boolean } | null
  pendientes: number
  pretension: string
  fuertes: string[]
  mejorar: string[]
  /** Lo mismo, cuando la vacante solo revisa el CV. */
  soloCv?: Partial<Persona>
}

export const VACANTE = 'Analista de Recursos Humanos'
export const EMPRESA = 'Comercial Andina'
/** Cuánto pesa cada etapa según las que tenga la vacante. El CV ya cuenta dentro del Perfil Integral. */
const DOS_ETAPAS = { PERFIL: 57.14, PRUEBA: 42.86 }
export const PESOS: Record<Escenario, Partial<Record<Etapa, number>>> = {
  todas: { PERFIL: 40, PRUEBA: 30, SIMULACION: 15, VALIDACION: 15 },
  completa: DOS_ETAPAS,
  dos: DOS_ETAPAS,
  cv: { CV: 100 },
}

export const PERSONAS: Record<Id, Persona> = {
  ana: {
    id: 'ana', nombre: 'Ana Torres Quispe', corto: 'Ana',
    notas: { CV: 82, PERFIL: 84, PRUEBA: 89, SIMULACION: 86, VALIDACION: 88 },
    experiencia: '5 años', experienciaDetalle: '3 en selección masiva',
    puesto: 'Analista de selección, cadena de tiendas', formacion: 'Administración, titulada',
    fortaleza: 'Convierte datos sueltos en un plan con fechas y responsables',
    riesgo: { texto: 'Explica poco de dónde salen los costos', critico: false }, pendientes: 3, pretension: 'S/ 3 800',
    fuertes: ['Ubicó la rotación en los tres primeros meses usando los datos del caso', 'Asignó un responsable y una fecha a cada acción', 'Sostuvo una decisión impopular con argumentos'],
    mejorar: ['Detallar de dónde sale cada costo', 'Priorizar cuando no alcanza el tiempo para todo'],
    soloCv: { fortaleza: 'Tres años contratando para tiendas', riesgo: { texto: 'Un logro sin cifra de partida', critico: false }, pendientes: 1, fuertes: ['Experiencia en selección masiva para tiendas', 'Maneja hojas de cálculo avanzadas'], mejorar: ['Completar la cifra de su mejor logro'] },
  },
  bruno: {
    id: 'bruno', nombre: 'Bruno Salas Medina', corto: 'Bruno',
    notas: { CV: 91, PERFIL: 88, PRUEBA: 80, SIMULACION: 84, VALIDACION: 82 },
    experiencia: '8 años', experienciaDetalle: '4 con equipo a cargo',
    puesto: 'Coordinador de RR. HH., logística', formacion: 'Psicología, titulado',
    fortaleza: 'Ha dirigido procesos completos y lo demuestra con resultados',
    riesgo: { texto: 'Su plan no dice qué tienda cubrir primero', critico: false }, pendientes: 2, pretension: 'S/ 4 600',
    fuertes: ['Dirigió procesos completos con equipo propio', 'Respuestas claras y bien ordenadas', 'Logros con cifras que se pueden comprobar'],
    mejorar: ['Ordenar prioridades cuando todo parece urgente', 'Bajar el presupuesto al detalle'],
    soloCv: { fortaleza: 'Tres logros con cifra, fecha y alcance', riesgo: { texto: 'No separa su trabajo del de su equipo', critico: false }, pendientes: 1, fuertes: ['Cuatro años coordinando el área completa', 'Logros con cifras que se pueden comprobar'], mejorar: ['Aclarar qué parte de sus logros fue suya'] },
  },
  carla: {
    id: 'carla', nombre: 'Carla Huamán Ríos', corto: 'Carla',
    notas: { CV: 74, PERFIL: 78, PRUEBA: 81, SIMULACION: 80 },
    experiencia: '3 años', experienciaDetalle: 'todos en planillas',
    puesto: 'Asistente de planillas, clínica', formacion: 'Contabilidad, bachiller',
    fortaleza: 'Nadie más armó el presupuesto partida por partida',
    riesgo: { texto: 'Poca experiencia entrevistando candidatos', critico: false }, pendientes: 4, pretension: 'S/ 3 200',
    fuertes: ['Presupuesto completo, con supuestos escritos', 'Trabaja cómoda con hojas de cálculo grandes'],
    mejorar: ['Ganar experiencia en entrevistas', 'Pasar del diagnóstico a un plan más ambicioso'],
    soloCv: { fortaleza: 'Domina planillas y hojas de cálculo', riesgo: { texto: 'Sin experiencia directa en selección', critico: false }, pendientes: 2, fuertes: ['Redujo errores de planilla, con cifra'], mejorar: ['Sumar experiencia en selección'] },
  },
  diego: {
    id: 'diego', nombre: 'Diego Paredes León', corto: 'Diego',
    notas: { CV: 85, PERFIL: 81, PRUEBA: 72 },
    experiencia: '6 años', experienciaDetalle: '2 en el mismo rubro',
    puesto: 'Generalista de RR. HH., retail', formacion: 'Relaciones Industriales, titulado',
    fortaleza: 'Conoce el rubro y sus temporadas altas',
    riesgo: { texto: 'Las fechas de su último empleo no coinciden entre el CV y la evaluación', critico: true }, pendientes: 5, pretension: 'S/ 3 500',
    fuertes: ['Conoce la operación de tiendas por dentro', 'Trato directo con jefes de tienda'],
    mejorar: ['Definir cómo medirá si el plan funciona'],
    soloCv: { fortaleza: 'Carrera específica y dos años en el rubro', riesgo: { texto: 'Dos empleos se cruzan durante cuatro meses', critico: true }, pendientes: 3, fuertes: ['La formación más cercana al puesto', 'Conoce el rubro'], mejorar: ['Poner cifras a sus logros'] },
  },
  elena: {
    id: 'elena', nombre: 'Elena Rojas Vidal', corto: 'Elena',
    notas: { CV: 88, PERFIL: 90 },
    experiencia: '7 años', experienciaDetalle: '5 en selección',
    puesto: 'Especialista en selección, banca', formacion: 'Psicología, maestría en curso',
    fortaleza: 'La mejor evaluación del grupo en criterio y comunicación',
    riesgo: null, pendientes: 2, pretension: 'S/ 4 200',
    fuertes: ['La nota más alta en Perfil Integral', 'Explica sus decisiones con ejemplos concretos'],
    mejorar: ['Todavía no rinde la prueba del puesto'],
    soloCv: { fortaleza: 'Cinco años dedicados a selección', riesgo: { texto: 'Su experiencia es de otro rubro', critico: false }, pendientes: 1, fuertes: ['Cinco años en selección', 'Dos logros con cifras'], mejorar: ['Confirmar su tercer logro'] },
  },
  fabian: {
    id: 'fabian', nombre: 'Fabián Núñez Soto', corto: 'Fabián',
    notas: { CV: 72, PERFIL: 76 },
    experiencia: '4 años', experienciaDetalle: '1 en selección',
    puesto: 'Asistente de RR. HH., construcción', formacion: 'Administración, bachiller',
    fortaleza: 'Buen manejo de reportes para gerencia',
    riesgo: { texto: 'Ha cambiado de empleo cada año', critico: false }, pendientes: 4, pretension: 'S/ 3 000',
    fuertes: ['Reportes claros para gerencia'], mejorar: ['Profundizar en selección'],
  },
  gabriela: {
    id: 'gabriela', nombre: 'Gabriela Campos Luna', corto: 'Gabriela',
    notas: { CV: 70, PERFIL: 74 },
    experiencia: '2 años', experienciaDetalle: 'uno como practicante',
    puesto: 'Asistente de bienestar, colegio', formacion: 'Trabajo Social, titulada',
    fortaleza: 'Cercanía con las personas y buena escucha',
    riesgo: { texto: 'Poca experiencia con indicadores', critico: false }, pendientes: 5, pretension: 'S/ 2 600',
    fuertes: ['Buena escucha en situaciones difíciles'], mejorar: ['Trabajar con indicadores'],
  },
  hugo: {
    id: 'hugo', nombre: 'Hugo Benavides Cruz', corto: 'Hugo',
    notas: { CV: 68, PERFIL: 69 },
    experiencia: '3 años', experienciaDetalle: 'en administración',
    puesto: 'Asistente administrativo, transporte', formacion: 'Administración, técnico',
    fortaleza: 'Ordenado con la documentación',
    riesgo: { texto: 'Sin experiencia directa en selección', critico: false }, pendientes: 6, pretension: 'S/ 2 400',
    fuertes: ['Orden documental'], mejorar: ['Conocer el proceso de selección'],
  },
}

export interface Criterio {
  id: string
  etapa: Etapa
  nombre: string
  notas: Partial<Record<Id, number>>
  porque: Partial<Record<Id, string>>
}

export const CRITERIOS: Criterio[] = [
  { id: 'cumple', etapa: 'VALIDACION', nombre: 'Cumple lo acordado', notas: { ana: 92, bruno: 78 },
    porque: { ana: 'Entregó todo a tiempo y avisó cuando algo se movía.', bruno: 'Cumplió, aunque dos entregas llegaron un día tarde.' } },
  { id: 'aprende', etapa: 'VALIDACION', nombre: 'Aprende el puesto', notas: { ana: 90, bruno: 80 },
    porque: { ana: 'Al tercer día llevaba dos vacantes por su cuenta.', bruno: 'Pidió ayuda con el sistema hasta el final.' } },
  { id: 'equipo', etapa: 'VALIDACION', nombre: 'Trabajo con el equipo', notas: { ana: 82, bruno: 88 },
    porque: { ana: 'Buen trato; le costó pedir ayuda.', bruno: 'Los jefes de tienda lo buscaron desde el primer día.' } },
  { id: 'imprevisto', etapa: 'SIMULACION', nombre: 'Reacción ante un imprevisto', notas: { ana: 90, bruno: 78, carla: 72 },
    porque: { ana: 'Reordenó el plan en minutos cuando cayó una tienda.', bruno: 'Consultó antes de moverse y perdió tiempo.', carla: 'Siguió con el plan original.' } },
  { id: 'candidato', etapa: 'SIMULACION', nombre: 'Entrevista a un candidato', notas: { ana: 82, bruno: 92, carla: 76 },
    porque: { ana: 'Buenas preguntas, poca repregunta.', bruno: 'Consiguió ejemplos concretos y detectó una contradicción.', carla: 'Leyó la guía sin salirse de ella.' } },
  { id: 'cierre', etapa: 'SIMULACION', nombre: 'Informe de cierre', notas: { ana: 86, bruno: 82, carla: 92 },
    porque: { ana: 'Claro, con próximos pasos.', bruno: 'Completo, algo largo.', carla: 'Ordenado y con todas las cifras.' } },
  { id: 'indicadores', etapa: 'PRUEBA', nombre: 'Indicadores de seguimiento', notas: { ana: 88, bruno: 80, carla: 76, diego: 48 },
    porque: { ana: 'Eligió tres indicadores y dijo cada cuánto se revisan.', bruno: 'Buenos indicadores, sin meta para el primer mes.', carla: 'Mide el costo por contratación, pero no la permanencia.', diego: 'Propone «hacer seguimiento» sin decir qué va a medir.' } },
  { id: 'plan', etapa: 'PRUEBA', nombre: 'Plan de reclutamiento', notas: { ana: 96, bruno: 88, carla: 68, diego: 80 },
    porque: { ana: 'Plan por tienda, con fuentes, fechas y responsables.', bruno: 'Fuentes y plazos por tienda; no dice cuál cubrir primero.', carla: 'Usa una sola fuente para las seis tiendas.', diego: 'Aprovecha contactos del rubro y calcula bien los plazos.' } },
  { id: 'presupuesto', etapa: 'PRUEBA', nombre: 'Presupuesto y costos', notas: { ana: 80, bruno: 68, carla: 92, diego: 84 },
    porque: { ana: 'El total es razonable, pero no explica cada costo.', bruno: 'Da un monto global sin partidas.', carla: 'Presupuesto por partida, con los supuestos escritos.', diego: 'Compara dos escenarios de costo.' } },
  { id: 'diagnostico', etapa: 'PRUEBA', nombre: 'Diagnóstico del problema', notas: { ana: 92, bruno: 84, carla: 88, diego: 76 },
    porque: { ana: 'Encontró que la gente se va en los tres primeros meses.', bruno: 'Vio la rotación, sin separar por antigüedad.', carla: 'Cruzó salidas con turnos y sueldos.', diego: 'Atribuye todo al sueldo sin revisar los turnos.' } },
  { id: 'datos', etapa: 'PERFIL', nombre: 'Trabajo con datos', notas: { ana: 90, bruno: 78, carla: 91, diego: 70, elena: 84, fabian: 80, gabriela: 58, hugo: 66 },
    porque: { ana: 'Contó cómo usó un reporte para cambiar una fuente.', bruno: 'Usa reportes que prepara su equipo.', carla: 'Arma sus propias hojas y revisa los errores.', diego: 'Se apoya más en su experiencia que en los datos.', elena: 'Compara fuentes por permanencia, no solo por costo.' } },
  { id: 'criterio', etapa: 'PERFIL', nombre: 'Criterio para decidir', notas: { ana: 82, bruno: 90, carla: 74, diego: 83, elena: 94, fabian: 74, gabriela: 76, hugo: 68 },
    porque: { ana: 'Decide bien, aunque duda en qué dejar para después.', bruno: 'Explica qué dejó de hacer y por qué.', carla: 'Prefiere consultar antes de decidir sola.', diego: 'Resuelve rápido problemas de tienda.', elena: 'Pone un caso propio con lo que ganó y lo que perdió.' } },
  { id: 'comunicacion', etapa: 'PERFIL', nombre: 'Comunicación', notas: { ana: 80, bruno: 92, carla: 72, diego: 86, elena: 92, fabian: 75, gabriela: 84, hugo: 72 },
    porque: { ana: 'Clara; a veces adelanta la conclusión sin contexto.', bruno: 'Ordena la idea y termina con un pedido concreto.', carla: 'Correcta y breve, le falta adaptar el mensaje.', diego: 'Habla el idioma del jefe de tienda.', elena: 'Da una mala noticia con respeto y sin rodeos.' } },
  { id: 'experiencia', etapa: 'CV', nombre: 'Experiencia en el puesto', notas: { ana: 82, bruno: 95, carla: 62, diego: 90, elena: 92, fabian: 70, gabriela: 60, hugo: 58 },
    porque: { ana: 'Tres años en selección masiva para tiendas.', bruno: 'Cuatro años coordinando el área completa.', carla: 'Su experiencia es en planillas, no en selección.', diego: 'Dos años en el mismo rubro.', elena: 'Cinco años en selección, en otro rubro.' } },
  { id: 'logros', etapa: 'CV', nombre: 'Logros que se pueden comprobar', notas: { ana: 80, bruno: 92, carla: 76, diego: 74, elena: 86, fabian: 70, gabriela: 72, hugo: 66 },
    porque: { ana: 'Bajó el tiempo de contratación; falta la cifra de partida.', bruno: 'Tres logros con cifra, fecha y alcance.', carla: 'Redujo errores de planilla, con cifra.', diego: 'Menciona logros sin decir cuánto.', elena: 'Dos logros con cifras y uno por confirmar.' } },
  { id: 'formacion', etapa: 'CV', nombre: 'Formación y herramientas', notas: { ana: 84, bruno: 86, carla: 84, diego: 91, elena: 86, fabian: 76, gabriela: 78, hugo: 80 },
    porque: { ana: 'Título afín y hojas de cálculo avanzadas.', bruno: 'Título afín y manejo de sistemas de selección.', carla: 'Contabilidad y dominio de hojas de cálculo.', diego: 'Carrera específica y curso de legislación laboral.', elena: 'Título afín y maestría en curso.' } },
]

export interface PreguntaComun { id: string; criterio: string; enunciado: string; respuestas: Partial<Record<Id, { texto: string; demostro: string }>> }

export const PREGUNTAS: PreguntaComun[] = [
  { id: 'p1', criterio: 'Indicadores de seguimiento', enunciado: '¿Cómo sabrías, a los 30 días, que tu plan está funcionando?',
    respuestas: {
      ana: { texto: 'Revisaría tres cosas cada semana: cuántas vacantes siguen abiertas por tienda, cuántas personas contratadas siguen con nosotros y qué fuente las trajo. Si a los 30 días se fue más del 10 % de los nuevos, cambio la fuente de esa tienda antes de seguir contratando.', demostro: 'Mide, pone un límite y dice qué haría si no se cumple.' },
      bruno: { texto: 'Con un reporte quincenal de vacantes cubiertas y tiempo de cobertura. Lo revisaría con los jefes de tienda para corregir a tiempo. También haría una encuesta corta a los ingresantes para saber si lo que les ofrecimos es lo que encontraron.', demostro: 'Buen seguimiento con los jefes; no fija una meta.' },
      carla: { texto: 'Compararía lo gastado contra lo presupuestado y el costo por cada persona contratada. Si el costo sube más de 15 % reviso qué fuente lo está encareciendo.', demostro: 'Controla el gasto; deja fuera si la gente se queda.' },
      diego: { texto: 'Haría seguimiento constante con las tiendas y estaría atento a cualquier problema para resolverlo rápido, como he hecho en mis trabajos anteriores.', demostro: 'Muestra disposición, pero no dice qué mediría.' },
    } },
  { id: 'p2', criterio: 'Plan de reclutamiento', enunciado: 'Solo puedes cubrir dos de las seis tiendas este mes. ¿Cuáles y por qué?',
    respuestas: {
      ana: { texto: 'Las dos con más salidas en los primeros meses, porque cada semana sin cubrir recarga al resto y provoca más renuncias. A las otras cuatro les pediría un turno rotativo temporal y les daría una fecha clara.', demostro: 'Elige con datos y se hace cargo de las que esperan.' },
      bruno: { texto: 'Depende de lo que pida gerencia. Conversaría con los seis jefes de tienda, vería la urgencia de cada uno y presentaría una propuesta para decidir en conjunto.', demostro: 'Busca acuerdo, pero no llega a elegir.' },
      carla: { texto: 'Las dos donde contratar cuesta menos, para demostrar un resultado rápido y liberar presupuesto para las demás.', demostro: 'Elige con una razón de costo; no mira el impacto en la tienda.' },
      diego: { texto: 'Las del centro, porque venden más y en campaña no pueden quedarse sin gente. Ya me pasó en 2024 y tuvimos que mover personal de otras tiendas.', demostro: 'Usa su experiencia del rubro para priorizar.' },
    } },
]

export interface Duelo { porque: string; mejor: string; cambiaria: string }
export interface PreguntaEntrevista { pregunta: string; aclara: string; buena: string }
export interface Textos {
  porque: string
  lineas: Partial<Record<Id, string>>
  duelos: Record<string, Duelo>
  prioridades: { necesitas: string; quien: Id; motivo: string }[]
  comunes: PreguntaEntrevista[]
  guia: Partial<Record<Id, PreguntaEntrevista[]>>
}

const COMUNES: PreguntaEntrevista[] = [
  { pregunta: 'Cuéntame de una contratación que salió mal. ¿Qué cambiaste después?', aclara: 'Si aprende de sus errores o los explica por causas ajenas.', buena: 'Un caso real, su parte de responsabilidad y un cambio que mantuvo.' },
  { pregunta: 'Un jefe de tienda quiere contratar a alguien que no cumple el perfil. ¿Qué haces?', aclara: 'Cómo sostiene una decisión ante alguien con más cargo.', buena: 'Escucha el motivo, muestra el riesgo y propone otra salida.' },
]

export const TEXTOS: Record<'completa' | 'cv', Textos> & { todas?: Textos } = {
  completa: {
    porque: 'Ana hizo la mejor prueba del grupo: ubicó el problema con datos y lo convirtió en un plan con fechas y responsables. Bruno tiene más trayectoria y mejor evaluación, pero no llegó a decidir qué tienda cubrir primero. La diferencia es tan corta que la entrevista puede cambiar el orden.',
    lineas: {
      ana: 'Nadie pasa mejor del problema al plan. Le falta explicar los costos.',
      bruno: 'Tiene más experiencia que nadie en el grupo. Le cuesta elegir cuando hay que dejar algo fuera.',
      carla: 'Muy buen manejo de números. Ha entrevistado poco.',
      diego: 'Conoce el rubro y sus temporadas altas. Su plan no dice cómo medir si funciona.',
      elena: 'La mejor evaluación del grupo: decide bien y lo explica con ejemplos propios.',
    },
    duelos: {
      'ana-bruno': { porque: 'En la prueba, Ana entregó un plan que se puede empezar el lunes: tienda, fecha y responsable. Bruno llegó a buenas ideas sin ordenarlas.', mejor: 'Bruno ha dirigido un área completa y comunica mejor. Si el puesto va a tener equipo a cargo, esa experiencia pesa.', cambiaria: 'Que Bruno explique en la entrevista cómo eligió entre dos urgencias reales.' },
      'bruno-carla': { porque: 'Bruno conoce el proceso de selección de principio a fin. Carla viene de planillas y casi no ha entrevistado.', mejor: 'Carla armó el presupuesto partida por partida; Bruno solo dio un monto global.', cambiaria: 'Que Carla demuestre criterio al evaluar a un candidato en vivo.' },
      'carla-diego': { porque: 'Carla dice qué mediría y con qué datos. Diego propone hacer seguimiento, pero no aclara de qué.', mejor: 'Diego conoce las tiendas y sus campañas; arrancaría con menos explicación.', cambiaria: 'Que Diego aclare las fechas de su último empleo con un documento.' },
      'diego-elena': { porque: 'Diego ya rindió la prueba y Elena no. Por eso va antes, aunque su evaluación sea más baja.', mejor: 'Elena tiene la evaluación más alta de los cinco, con mejores ejemplos propios.', cambiaria: 'La prueba de Elena. Con una nota parecida a la de su evaluación pasaría a los primeros lugares.' },
    },
    prioridades: [
      { necesitas: 'que arranque sin acompañamiento', quien: 'ana', motivo: 'Su plan ya trae el primer mes resuelto, tienda por tienda.' },
      { necesitas: 'que dirija a otras personas', quien: 'bruno', motivo: 'Cuatro años con equipo a cargo y la mejor comunicación, junto con Elena.' },
      { necesitas: 'orden en los costos', quien: 'carla', motivo: 'Nadie más escribió los supuestos detrás de cada monto.' },
      { necesitas: 'que conozca el rubro', quien: 'diego', motivo: 'Dos años en retail y varias campañas encima.' },
    ],
    comunes: COMUNES,
    guia: {
      ana: [
        { pregunta: '¿Cómo llegaste al monto de tu presupuesto?', aclara: 'En la prueba dio un total sin explicar los costos.', buena: 'Reconstruye las partidas y dice qué supuso.' },
        { pregunta: 'Dices que bajaste el tiempo de contratación. ¿De cuántos días a cuántos?', aclara: 'El logro de su CV no trae la cifra de partida.', buena: 'Las dos cifras, el periodo y qué parte hizo Ana.' },
        { pregunta: 'Si solo pudieras hacer la mitad de tu plan, ¿qué quitarías?', aclara: 'Duda en qué dejar para después.', buena: 'Elige rápido y explica el costo de lo que deja fuera.' },
      ],
      bruno: [
        { pregunta: '¿Qué dos tiendas cubrirías primero? Elige ahora.', aclara: 'En la prueba dejó la decisión a gerencia.', buena: 'Nombra dos y da un criterio claro.' },
        { pregunta: '¿Qué hacías tú y qué hacía tu equipo?', aclara: 'Cuánto de sus resultados es trabajo propio.', buena: 'Separa su aporte sin restarle mérito al equipo.' },
      ],
      carla: [
        { pregunta: 'Entrevístame durante cinco minutos para este puesto.', aclara: 'Su CV casi no muestra experiencia entrevistando.', buena: 'Pide ejemplos concretos y repregunta.' },
        { pregunta: '¿Cómo sabrías si la gente que contrataste se va a quedar?', aclara: 'Solo midió el costo, no la permanencia.', buena: 'Propone una señal temprana y cuándo mirarla.' },
      ],
      diego: [
        { pregunta: '¿En qué fecha terminó tu último empleo y qué hiciste después?', aclara: 'Su CV dice marzo y en la evaluación dijo enero.', buena: 'Una fecha clara que se pueda confirmar con un documento.' },
        { pregunta: 'Dame un número que revisarías cada semana.', aclara: 'En la prueba no dijo qué mediría.', buena: 'Un indicador, su meta y qué haría si no se cumple.' },
      ],
      elena: [
        { pregunta: '¿Cuándo puedes rendir la prueba del puesto?', aclara: 'Sin esa nota la comparación queda incompleta.', buena: 'Una fecha concreta esta semana.' },
        { pregunta: 'Vienes de banca. ¿Qué cambiarías para contratar en tiendas?', aclara: 'Su experiencia es de otro rubro.', buena: 'Habla de volumen, turnos y rotación.' },
      ],
    },
  },
  cv: {
    porque: 'Es quien más se acerca al puesto y mejor prueba lo que dice: tres logros con cifra, fecha y alcance. Elena está cerca, con cinco años en selección. Esta vacante solo revisa el CV, así que la entrevista debe confirmar lo que cada uno declara.',
    lineas: {
      bruno: 'Ocho años de experiencia, cuatro con equipo a cargo.',
      elena: 'Cinco años en selección, aunque en banca.',
      diego: 'La formación más específica. Logros sin cifras.',
      ana: 'Buena experiencia en tiendas. Falta una cifra por confirmar.',
      carla: 'Fuerte en planillas, con poca selección.',
    },
    duelos: {
      'bruno-elena': { porque: 'Bruno coordinó el área completa y respalda sus tres logros con cifras. Elena tiene uno por confirmar.', mejor: 'Elena ha dedicado más tiempo solo a selección.', cambiaria: 'Que Elena confirme su tercer logro.' },
      'elena-diego': { porque: 'Elena muestra resultados con cifras; Diego los menciona sin decir cuánto.', mejor: 'Diego conoce el rubro y tiene la formación más específica.', cambiaria: 'Que Diego ponga cifras a lo que logró.' },
      'diego-ana': { porque: 'Diego tiene más años y una carrera más cercana al puesto.', mejor: 'Ana viene de selección masiva para tiendas, justo lo que pide el puesto.', cambiaria: 'Que Ana dé la cifra de partida de su mejor logro.' },
      'ana-carla': { porque: 'Ana ya ha hecho selección; la experiencia de Carla es en planillas.', mejor: 'Carla respalda su mejora con una cifra clara.', cambiaria: 'Que Carla cuente experiencia en selección que no puso en el CV.' },
    },
    prioridades: [
      { necesitas: 'que dirija a otras personas', quien: 'bruno', motivo: 'Nadie más muestra equipo a cargo.' },
      { necesitas: 'experiencia en selección', quien: 'elena', motivo: 'Cinco años dedicados a eso.' },
      { necesitas: 'que conozca las tiendas', quien: 'ana', motivo: 'Tres años en selección masiva para una cadena.' },
    ],
    comunes: COMUNES,
    guia: {
      bruno: [{ pregunta: '¿Qué hacías tú y qué hacía tu equipo?', aclara: 'Cuánto de sus logros es trabajo propio.', buena: 'Separa su aporte sin restarle mérito al equipo.' }],
      elena: [{ pregunta: 'Vienes de banca. ¿Qué cambiarías para contratar en tiendas?', aclara: 'Su experiencia es de otro rubro.', buena: 'Habla de volumen, turnos y rotación.' }],
      diego: [{ pregunta: 'Elige tu mejor logro y ponle un número.', aclara: 'Su CV menciona logros sin cifras.', buena: 'Una cifra, un periodo y cómo se midió.' }],
      ana: [{ pregunta: '¿De cuántos días a cuántos bajaste el tiempo de contratación?', aclara: 'Falta la cifra de partida.', buena: 'Las dos cifras y qué parte hizo Ana.' }],
      carla: [{ pregunta: '¿A cuántas personas has entrevistado?', aclara: 'Su CV no habla de entrevistas.', buena: 'Un número honesto y un ejemplo.' }],
    },
  },
}

/** La vacante con las cuatro etapas que llevan nota. */
TEXTOS.todas = {
  ...TEXTOS.completa,
  porque: 'Ana mantuvo el nivel en todas las etapas: hizo la mejor prueba y, en los días de validación, ya llevaba vacantes por su cuenta. Bruno tiene más trayectoria y entrevista mejor, pero le cuesta moverse sin consultar. Nadie más terminó todas las etapas, y la diferencia entre ambos es corta.',
  lineas: {
    ...TEXTOS.completa.lineas,
    ana: 'Constante en todas las etapas. Le falta explicar los costos.',
    bruno: 'Tiene más experiencia y entrevista mejor que nadie. Consulta demasiado antes de decidir.',
  },
  duelos: {
    ...TEXTOS.completa.duelos,
    'ana-bruno': { porque: 'Ana resolvió sola lo que se movió en la simulación y lo repitió en la validación. Bruno llegó a buenas respuestas, pero más tarde.', mejor: 'Bruno entrevista mejor y se ganó rápido a los jefes de tienda. Si el puesto va a tener equipo a cargo, eso pesa.', cambiaria: 'Que Bruno muestre en la entrevista una decisión difícil que tomó sin consultar.' },
    'bruno-carla': { porque: 'Bruno ya terminó la validación y Carla todavía no. Además entrevista mejor, que es el centro del puesto.', mejor: 'Carla escribió el informe de cierre más ordenado y armó mejor el presupuesto.', cambiaria: 'La validación de Carla.' },
    'carla-diego': { porque: 'Carla ya pasó por la simulación y Diego no. En la prueba, Carla dijo qué mediría y Diego no.', mejor: 'Diego conoce las tiendas y sus campañas; arrancaría con menos explicación.', cambiaria: 'La simulación de Diego, y que aclare las fechas de su último empleo.' },
  },
}

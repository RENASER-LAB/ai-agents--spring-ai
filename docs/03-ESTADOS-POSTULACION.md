# Estados de la postulación

Sistema de selección de personal — Renaser Consulting
Versión 2.0 · 2026-08-15

Este documento define **todos** los estados por los que pasa una postulación y cómo se pasa
de uno a otro. Es la base del backend: ningún estado que no esté aquí puede existir.

> ⚠️ **Esta parte la propusimos nosotros, no Renaser.** Se revisaron los cuatro documentos que
> mandó el cliente y ninguno enumera estados: dan las cinco etapas y sus metas de
> automatización, nada más. Todo lo de este documento —los estados, los motivos de cierre, el
> tope de pruebas adicionales, el cierre por inactividad y el botón de retirarse— es una
> propuesta de ingeniería para poder programarlo. Renaser puede confirmarla o cambiarla.

## El contexto en cuatro líneas

Un candidato postula en el portal de Renaser y atraviesa cinco etapas: se junta su Perfil
Integral —currículum, módulo psicométrico y evaluación, interpretados juntos—, hace una prueba
del puesto cronometrada, asiste a una simulación de trabajo y trabaja un periodo de validación
práctica. Al final, una persona decide.

**Ese es el recorrido completo.** Desde el 25/11/2026 (`V95`) cada vacante elige cuáles de esas
etapas recorre y en qué orden, con el Perfil Integral siempre primero y, desde la `V98`, la
decisión siempre última si la vacante la tiene; la etapa siguiente de cada candidato sale del
recorrido de su vacante. Ver «Cada vacante con sus etapas», más abajo.

El detalle está en [Requisitos funcionales](01-REQUISITOS-FUNCIONALES.md).

---

## La idea que organiza todo

Cada estado responde una sola pregunta: **¿de quién se está esperando algo?**

| Espera a | Qué significa |
|---|---|
| 🔵 **Candidato** | La pelota está en su cancha. El sistema no hace nada |
| ⚙️ **Sistema** | La IA está calificando. Nadie tiene que intervenir |
| 🟡 **Equipo de Talento** | Está frenado esperando a quien lleva el proceso |
| 🟢 **Responsable del área** | Está frenado esperando al responsable del puesto |
| ⬛ **Nadie** | La postulación terminó |

Esto no es teoría: la pantalla de inicio del equipo (ver «Panel de gestión» en los requisitos
funcionales) muestra exactamente todo lo que está en 🟡 y 🟢. Si un estado no dice a quién
espera, no sirve.

**Y una segunda regla, igual de importante:** el estado dice *de quién se espera algo*, y nada
más. Si ya empezó, cuánto tiempo le queda, si asistió a la sesión — eso vive en la tabla de esa
etapa, con su fecha. Antes las dos cosas estaban mezcladas y por eso hacían falta veinticinco
estados. Ahora son dieciocho.

---

## La forma: cinco etapas, cuatro momentos

Cada etapa se recorre con los mismos cuatro momentos, siempre en el mismo orden:

| Momento | Espera a | Qué significa |
|---|---|---|
| `POR_HABILITAR` | 🟡 | Alguien de Renaser tiene que abrir la puerta antes de que el candidato entre |
| `TURNO_CANDIDATO` | 🔵 | Le toca a él |
| `CALIFICANDO` | ⚙️ | La IA está trabajando |
| `POR_CONFIRMAR` | 🟡 🟢 | Le toca a una persona decidir si avanza |

No todas las etapas usan los cuatro:

| Etapa | POR_HABILITAR | TURNO_CANDIDATO | CALIFICANDO | POR_CONFIRMAR |
|---|:--:|:--:|:--:|:--:|
| Perfil Integral | — | ● | ● | ● |
| Prueba del puesto | — | ● | ● | ● |
| Simulación de trabajo | ● | ● | — | ● |
| Validación práctica | ● | ● | — | ● |
| Decisión | — | ● | — | ● |

La simulación y la validación no tienen `CALIFICANDO` porque las califica una persona, nunca la
máquina. La decisión usa `TURNO_CANDIDATO` para un solo caso: cuando sale ámbar y se le pide
evidencia adicional.

**Por qué importa esta forma.** El nombre de cada estado es `ETAPA_MOMENTO`, y la tabla de
estados guarda la etapa y el momento como columnas aparte. Así, «cuál es el siguiente estado»
se **calcula** —el momento siguiente de esta etapa, o el primer momento de la siguiente— en vez
de buscarse en una tabla de transiciones que hay que mantener a mano. Desde la `V95`, «la
siguiente» es la que sigue **en el recorrido de su vacante**, no en el orden del catálogo, y
después de la última no hay siguiente. A la decisión se sigue entrando por «por confirmar».

---

## Los 18 estados

### Entrada

| Estado | Espera a | Qué pasó |
|---|:--:|---|
| `POSTULADA` | ⚙️ | Postuló y subió su currículum. El sistema comprueba los requisitos objetivos indispensables |

Es el único momento en que el sistema puede detener a alguien solo, y únicamente por un
requisito configurado de antemano: una licencia legalmente necesaria, disponibilidad geográfica
indispensable, un requisito técnico que no se aprende a tiempo. Se guarda la regla exacta que
se aplicó. **El currículum no descarta a nadie.**

### Etapa 1 y 2 — Perfil Integral de Preselección

| Estado | Espera a | Qué pasó |
|---|:--:|---|
| `PERFIL_TURNO_CANDIDATO` | 🔵 | Debe ver la ficha real del puesto, aceptar el proceso y responder la evaluación |
| `PERFIL_CALIFICANDO` | ⚙️ | Terminó. La IA puntúa el currículum y las respuestas abiertas, y arma el Perfil Integral |
| `PERFIL_POR_CONFIRMAR` | 🟡 | Ya tiene grupo de prioridad. Una persona confirma si avanza, sola o por lote |

El currículum, el módulo psicométrico y la evaluación son **una sola etapa**, no tres filtros.
Para el candidato es una sola experiencia.

**Desde la `V78` (10/11/2026) la evaluación de esta etapa no tiene fecha propia: se responde
mientras la vacante esté abierta.** Nace sin vencimiento y la vence el cierre de la vacante, a
mano o por su fecha límite (ver «Se cierra la convocatoria»). Hasta entonces vencía a los 14 días
de postular (`dias_plazo_evaluacion`), aunque la vacante siguiera recibiendo gente; ese parámetro
queda solo para el cuestionario técnico CAZATALENTOS. El candidato no ve ninguna fecha.

### Etapa 3 — Prueba del puesto

| Estado | Espera a | Qué pasó |
|---|:--:|---|
| `PRUEBA_TURNO_CANDIDATO` | 🔵 | Está habilitada. Cuando entra y confirma —o, en el cuestionario, cuando la abre—, **el cronómetro corre** |
| `PRUEBA_CALIFICANDO` | ⚙️ | Entregó. La IA califica lo que hizo |
| `PRUEBA_POR_CONFIRMAR` | 🟡 | Una persona confirma si avanza |

⚠️ **Los tres estados sirven a todas las formas de esta etapa**, y por eso el estado no basta para
saber qué se le enseña a nadie: hay que mirar `vacante.instrumento_etapa_tecnica`. Con
`PLANTILLA` rinde la prueba del puesto de siempre; con `CUESTIONARIO_TECNICO`, el cuestionario
que la IA escribió para esa vacante; y desde la `V67` (01/10/2026), con `PRUEBA_PROPIA` —la de
toda vacante nueva—, la prueba que la empresa escribió en el editor. Es el mismo recorrido con
distinto contenido.

En la prueba del editor, `PRUEBA_TURNO_CANDIDATO` también puede ser **«quedó sin completar»**:
el tiempo venció con algo sin responder y el intento se cerró sin entregar. **No es un estado
nuevo**: la postulación sigue ahí hasta que una persona cierre su proceso, y lo que lo distingue
es el intento (`no_completada`). Ver «El cronómetro se agota», más abajo.

Que el cronómetro esté corriendo no es un estado: el intento guarda cuándo empezó y cuándo
vence. Un candidato que aún no ha entrado y otro con el reloj corriendo están en el mismo
estado, y la diferencia la dice el intento.

### Etapa 4 — Simulación de trabajo

| Estado | Espera a | Qué pasó |
|---|:--:|---|
| `SIMULACION_POR_HABILITAR` | 🟡 | Aprobó, pero no hay ninguna sesión con cupo para su vacante. O faltó a la suya |
| `SIMULACION_TURNO_CANDIDATO` | 🔵 | Elige fecha, espera el día y trabaja en la sesión |
| `SIMULACION_POR_CONFIRMAR` | 🟡 | Pasó la sesión. Falta calificarla y hacer la conversación final |

Los tres momentos que antes eran estados —elegir fecha, esperar el día, estar en la sesión— son
ahora uno solo, porque en los tres se está esperando al candidato. Cuál de los tres es se sabe
mirando su inscripción y la fecha de la sesión, y la bandeja del equipo los distingue para
mandar el aviso que toca.

Faltar a la sesión tampoco es un estado: la inscripción guarda que no asistió y la postulación
vuelve a `SIMULACION_POR_HABILITAR`, donde el equipo decide darle otra fecha o cerrarla.

⚠️ **Estos dos estados se mueven solos en las dos direcciones**, y hay que programar el
movimiento: no lo dispara nada que haga el candidato.

| Cuándo | Qué pasa |
|---|---|
| Se publica una sesión, o se amplía su cupo | Todas las postulaciones en `SIMULACION_POR_HABILITAR` que sirvan para esa sesión pasan a `SIMULACION_TURNO_CANDIDATO`, y se les avisa |
| Se llena el cupo de la última sesión disponible | Las que estén en `SIMULACION_TURNO_CANDIDATO` **sin inscripción** vuelven a `SIMULACION_POR_HABILITAR` |
| Se cancela una sesión | Los inscritos vuelven a `SIMULACION_TURNO_CANDIDATO`, o a `SIMULACION_POR_HABILITAR` si ya no queda ninguna |

Es el único punto del recorrido donde el estado de una postulación depende de lo que pase en
**otra tabla**, y no de una acción sobre ella misma. Sin esas tres reglas, un candidato se queda
esperando una sesión que ya existe, o eligiendo una que ya no tiene cupo.

### Etapa 5 — Validación práctica

| Estado | Espera a | Qué pasó |
|---|:--:|---|
| `VALIDACION_POR_HABILITAR` | 🟡 | Falta registrar el tipo de vinculación, el responsable y el visto bueno legal |
| `VALIDACION_TURNO_CANDIDATO` | 🔵 | Está trabajando los días configurados para esa vacante |
| `VALIDACION_POR_CONFIRMAR` | 🟢 | Terminó. Faltan las métricas que no se alimentaron solas |

La duración ya no son siete días fijos: se configura por vacante.

El sistema **no habilita la modalidad de trabajo productivo** hasta que la vacante tenga
registrada la figura contractual. La otra modalidad —una simulación extendida, sin trabajo
productivo— no necesita eso y se puede usar desde el primer día.

Mientras el periodo corre, las métricas que RENASER OS ya conoce —tareas, tiempos, bloqueos,
retrabajo— se alimentan solas. La persona responsable solo completa lo que no se puede observar
con datos.

### Decisión

| Estado | Espera a | Qué pasó |
|---|:--:|---|
| `DECISION_TURNO_CANDIDATO` | 🔵 | Salió **ámbar**. Se le pidió evidencia adicional |
| `DECISION_POR_CONFIRMAR` | 🟢 | Todo evaluado. Falta la decisión final |

### Finales

| Estado | Espera a | Qué pasó |
|---|:--:|---|
| `CONTRATADO` | ⬛ | Se le contrató |
| `NO_CONTINUA` | ⬛ | No sigue en esta vacante |
| `CERRADA` | ⬛ | Terminó sin llegar a una decisión de fondo |

**De un estado final no se sale, con una sola excepción (diciembre de 2026): reabrir a quien no
continúa por un requisito indispensable.** Al postular, quien no marca uno de los requisitos queda
en `NO_CONTINUA` sin que nadie lo mire, y hay gente que sí cumple y se equivoca de casilla. Desde
la ficha del panel, quien puede mover postulaciones de esa vacante pulsa «Reabrir», escribe el
motivo y la postulación sigue **exactamente como si hubiera marcado bien al postular**: vuelve a
`POSTULADA` y entra al Perfil Integral (con evaluación, se le crea la suya y le toca a ella; sin
evaluación, pasa a «por confirmar» y, si la vacante califica sola, se lee su currículum). Su
currículum, sus enlaces y su historial no se tocan. Se le avisa por correo, sin enlaces con token.
Solo vale para ese cierre y con la vacante **publicada**: cualquier otro cierre, o una vacante
cerrada, archivada o eliminada, no se reabre. En el historial queda la línea «Reabierta: motivo»
con quién lo hizo, y en la auditoría `reabrir_postulacion`.

**`CONTRATADO` abre la reseña de la empresa a los 30 días** (`V63`, 28/09/2026). Cuenta la fecha
de la transición a `CONTRATADO` en el historial, llegue por la decisión en verde o por una
transición manual, y también en las contrataciones anteriores a la función. No hay estado nuevo
ni la postulación se mueve: la reseña cuelga de ella y no cambia nada del proceso. Ver
RF-171 a RF-179 en los [requisitos funcionales](01-REQUISITOS-FUNCIONALES.md).

**Desde el 29/09/2026 (`V64`) se contrata también desde el panel**, con «Contratar» en la ficha
del postulante: registra la decisión en verde, por el mismo camino que la API, desde cualquier
estado no final. No hay estado nuevo ni transición nueva. **`CONTRATADO` sigue siendo el final
de la postulación**; dar de alta a esa persona como colaborador es un paso aparte, que crea su
ficha en la gestión de personas y no mueve la postulación (ver la
[ampliación de RR.HH.](AMPLIACION-RRHH.md)).

---

## Por qué solo dos estados finales de cierre

`NO_CONTINUA` y `CERRADA` parecen iguales pero no lo son, y hay que separarlos por dos razones:

**El candidato recibe mensajes distintos.** A quien no pasó se le agradece la participación
(ver «Avisos»). A quien se cerró la postulación por otra causa se le explica eso. Decirle a
alguien que "no pasó la evaluación" cuando en realidad se retiró es un error feo.

**Las métricas necesitan distinguirlos.** El embudo por vacante (ver «Panel de gestión») mide
dónde se cae la gente. Si mezclas al descartado con el que se retiró, el embudo miente.

Cada uno guarda además su **motivo**:

| Estado | Motivos posibles |
|---|---|
| `NO_CONTINUA` | Requisito objetivo no cumplido · Barrera crítica confirmada · Decisión roja · Decisión de una persona · **Pasa a reserva** |
| `CERRADA` | Sin avanzar 60 días (configurable) · Cierre manual · **El candidato se retiró** · Se acabó el plazo de la evaluación (desde la `V78`, la vacante se cerró sin que la terminara) · Pidió borrar sus datos · **Se eliminó la vacante** |

Así son 2 estados con motivo, en vez de 10 estados.

**«Pasa a reserva» es un motivo, no un estado.** Significa que la persona no era la mejor para
*esta* vacante pero interesa para otra. La postulación termina igual; lo que sigue vivo es la
persona, que entra al Radar de Talento si dio su consentimiento para futuros contactos.

---

## El recorrido normal

```
   POSTULADA
      |   falla un requisito objetivo ---> NO_CONTINUA
      v
   PERFIL_TURNO_CANDIDATO
      |   acepta el proceso y responde
      v
   PERFIL_CALIFICANDO
      |   la IA arma el Perfil Integral y asigna grupo
      v
   PERFIL_POR_CONFIRMAR  ----- no priorizado ----> NO_CONTINUA
      |                        (se confirma por lote)
      v
   PRUEBA_TURNO_CANDIDATO   <-- cronometro al entrar
      |
      v
   PRUEBA_CALIFICANDO
      |
      v
   PRUEBA_POR_CONFIRMAR  ---------------------> NO_CONTINUA
      |
      v
   SIMULACION_POR_HABILITAR  <----- falto a la sesion ----+
      |   hay sesion con cupo                             |
      v                                                   |
   SIMULACION_TURNO_CANDIDATO -------------------------- +
      |   asistio y termino
      v
   SIMULACION_POR_CONFIRMAR  ------------------> NO_CONTINUA
      |
      v
   VALIDACION_POR_HABILITAR
      |   figura contractual registrada
      v
   VALIDACION_TURNO_CANDIDATO
      |
      v
   VALIDACION_POR_CONFIRMAR
      |
      v
   DECISION_POR_CONFIRMAR
      |
      +---- verde ------> CONTRATADO
      |
      +---- ambar ------> DECISION_TURNO_CANDIDATO --+
      |                                              |
      |    <-----------------------------------------+
      |
      +---- rojo -------> NO_CONTINUA
      |
      +---- reserva ----> NO_CONTINUA (motivo: pasa a reserva)
```

Desde **cualquier** estado que no sea final se puede llegar a `CERRADA`.

---

## Cada vacante con sus etapas (25/11/2026)

El dibujo de arriba es **el recorrido completo**, el de toda vacante hasta la `V95`. Desde
entonces cada vacante guarda **su recorrido**: la lista ordenada de las etapas que tiene
(`vacante_etapa`).

| Etapa | ¿Se quita o se mueve? | ¿Nace con ella una vacante nueva? |
|---|---|---|
| Perfil Integral | No: va siempre primera | Sí |
| Prueba del puesto | Sí | Sí |
| Simulación de trabajo | Sí | No |
| Validación práctica | Sí | No |
| Decisión | Se quita, pero no se mueve: si está, va siempre última (`V98`) | Sí |

- **El orden tiene dos topes, y los marca el catálogo**: el Perfil Integral abre siempre el
  recorrido (`etapa.fija_primera`) y la Decisión, si la vacante la tiene, lo cierra
  (`etapa.fija_ultima`, desde la `V98`, 04/12/2026). En medio decidiría con notas a medias y las
  etapas siguientes nunca se harían, así que un recorrido con la Decisión en medio se rechaza al
  guardar sin cambiar nada. La Decisión sigue siendo opcional: un recorrido sin ella es válido. Los
  recorridos que ya estaban guardados no se tocaron: ninguno la tenía en medio.
- **Se elige en la configuración de la vacante y lo fija el primer postulante.** Con una
  postulación de cualquier estado, o con la vacante cerrada o archivada, las etapas ya no cambian.
  Las vacantes que ya existían quedaron con las cinco, en el orden de siempre: nadie que estuviera
  en proceso notó el cambio.
- **Los 18 estados no cambian**: cambia qué etapa viene después. En una vacante Perfil Integral →
  Simulación → Prueba → Decisión, tras `PERFIL_POR_CONFIRMAR` viene `SIMULACION_POR_HABILITAR`, y
  tras `SIMULACION_POR_CONFIRMAR`, `PRUEBA_TURNO_CANDIDATO`.
- **A cada etapa se entra por su primer momento**, salvo a la decisión, que se entra por
  `DECISION_POR_CONFIRMAR`.
- **Lo que pasa al entrar a una etapa pasa igual venga de donde venga** —«Avanzar», el pase
  automático, el cierre de la validación o un movimiento a mano—: en la prueba se crea lo que va a
  rendir; en la simulación se mira si ya hay una sesión con cupo para su vacante; en la validación
  se abre el periodo. Moverse dentro de la misma etapa no crea nada.
- **Al cerrar la validación**, la persona pasa a la etapa que le sigue en el recorrido. Si la
  validación es la última, se queda en «Validación · por confirmar». Hasta la `V95` iba siempre a
  la decisión.
- **Después de la última etapa no hay «Avanzar».** Desde el «por confirmar» de la última se
  contrata o se descarta, como siempre. Una vacante sin decisión no tiene semáforo ni evidencia
  adicional, y nadie pasa a `CONTRATADO` sin que una persona lo confirme.
- **No se mueve a nadie a una etapa que su vacante no tiene**, tampoco a mano: se rechaza sin
  mover, sin transición y sin aviso. Así nunca sale el aviso de una etapa que esa persona no va a
  recorrer.
- **Los avisos se siguen eligiendo por el estado al que se entra** —correo, campana, WhatsApp y
  recordatorios—, así que en una vacante sin prueba nunca sale un aviso de prueba.

El portal y el bot de WhatsApp enseñan solo las etapas del recorrido, en su orden, y el panel
pinta las pestañas del ranking y los bloques de la ficha con ellas (ver [Requisitos
funcionales](01-REQUISITOS-FUNCIONALES.md), RF-08b).

### Cómo agregar una etapa

Para quien programe la primera etapa nueva: se escribe una vez y aparece sola como opción, con su
explicación, en las vacantes nuevas y en las que todavía no tienen postulantes. Ni la máquina de
estados ni el pase automático se tocan. En este orden:

1. **El bot del CRM, primero.** En `Renaser/crm`, el código nuevo entra en `CodigoEtapa`
   (`conversation-service/src/renaser_conversacion/dominio/contrato_ex.py`) y se despliega
   **antes** que EX: el bot rechaza un contexto que trae un código que no conoce.
2. **Una migración** registra la etapa en `etapa` —código, nombre, `orden`, su explicación en
   `descripcion`, que es obligatoria (la base rechaza una etapa sin ella), y `en_predeterminado`
   si debe nacer en las vacantes nuevas; `fija_primera` y `fija_ultima` quedan en falso: solo las
   llevan el Perfil Integral y la Decisión, y la base no admite una segunda etapa con
   `fija_ultima`— y sus estados en `estado_postulacion`, con su etapa y su momento. Un estado nuevo
   entra también en este documento: aquí está la lista de los que pueden existir.
3. **En el backend, una pieza que cumpla `DefinicionDeEtapa`** (`postulacion/service/`), como
   componente de Spring: su código; el momento por el que se entra, si no es el primero; si la
   vacante tiene con qué llenarla (`listaParaEntrar`, lo que mira el pase automático); si entrar
   crea algo que no admite duplicados (`bloqueaLaFila`); y lo que pasa al entrar (`alEntrar`) y
   una vez dentro (`trasEntrar`). `RegistroDeEtapas` las reúne por código y **no deja arrancar la
   aplicación** si a una etapa del catálogo le falta la suya, con un mensaje que la nombra. Toda
   entrada a una etapa pasa por `AvanceDelRecorrido`.
4. **Los textos que la nombran en el backend:** su nombre y su explicación para el bot en
   `ProcedimientoPublico` (sin ellos, «Otra etapa del proceso»), y en `EtapaDelInforme` cómo se
   llama lo que el Perfil Integral deja por verificar cuando ella le sigue (sin él, «Por verificar
   en la etapa siguiente»).
5. **En el frontend:** en el portal, su entrada en `ETAPAS` y sus estados en `MOMENTOS`
   (`src/dominio/estados.ts`); en el panel, su pestaña en `ETAPAS_PANEL`
   (`src/panel/vacantes/ranking.ts`) y, si hace falta, cómo se dice en «pasa a …»
   (`etapasDeLaVacante.ts`; sin él, su nombre del catálogo). Una etapa que el portal o el panel no
   conocen no se pinta, en vez de romper la pantalla.
6. **Su peso**, si tiene que contar en la nota final, va en una versión de pesos nueva
   (`peso_etapa`): sin fila en la versión, la etapa no cuenta en la nota global ni la espera.

---

## Las tres reglas que gobiernan las transiciones

### Regla 1 · Nadie se descarta solo, salvo por un requisito objetivo

Lo único que puede cerrar una postulación sin que intervenga una persona es un requisito
objetivo indispensable, configurado antes de publicar la vacante y guardado con la regla exacta
que se aplicó. Como lo que se mira es lo que la persona marcó, ese cierre es el único que el
equipo puede deshacer desde la ficha («Reabrir», ver «Finales»).

Todo lo demás se **ordena**, no se descarta. Cuando la IA termina de calificar una etapa,
coloca a cada candidato en uno de cuatro grupos:

| Grupo | Qué significa |
|---|---|
| **Alta prioridad** | Evidencia consistente. Se revisa primero |
| **Alto potencial con riesgo** | Vale la pena, pero hay una contradicción que mirar |
| **No priorizados** | No destaca frente a los demás. Con su razón explicada |
| **Incompatibilidad objetiva** | Falla algo indispensable del puesto |

El equipo revisa primero los dos primeros grupos. A los no priorizados los puede confirmar **en
bloque**, sin abrir uno por uno, y aun así cada uno conserva su razón individual y su
trazabilidad.

Esto reemplaza a la «zona dudosa» que estos documentos usaban antes. Aquella miraba solo a
quienes caían cerca de una nota mínima; esta ordena a todos. La diferencia práctica es que
nadie se cae sin que quede escrito por qué.

⚠️ **Una posible barrera crítica nunca cierra una postulación sola.** La máquina la detecta y
explica en qué se basa; una persona autorizada la confirma antes de que se convierta en una
decisión negativa.

### Regla 2 · Una persona puede mover una postulación a donde quiera

Cualquier persona con permiso puede cambiar una decisión del sistema, en cualquier dirección.
Eso significa que **todas** las transiciones existen manualmente, incluso las que el sistema
nunca haría solo: devolver a alguien ya descartado, saltarse una etapa, reabrir una postulación
cerrada.

Toda transición manual guarda quién, cuándo, de qué estado a cuál y por qué (ver «Auditoría» en
los no funcionales). El motivo es **obligatorio**.

Entrar a mano en la prueba del puesto o en Validación le prepara a la persona lo que necesita en
esa etapa, igual que «Avanzar». Por eso hay una excepción desde el 05/10/2026: **a la prueba no se
mueve a nadie si la vacante no tiene prueba lista**. Ver «Vuelve a una etapa por la que ya pasó»,
más abajo. Y otra desde la `V95`: **a una etapa que su vacante no tiene no se mueve a nadie**
(ver «Cada vacante con sus etapas», arriba).

### Regla 3 · Los estados en ⚙️ tienen que avanzar solos

`PERFIL_CALIFICANDO` y `PRUEBA_CALIFICANDO` dependen de que la IA responda. Si la IA falla, la
postulación **no se mueve y no se inventa una nota** (ver «Inteligencia artificial» en los no
funcionales).

Por eso:
- Se reintenta automáticamente.
- Si lleva demasiado tiempo ahí, se avisa al equipo.
- Nunca se guarda un cero por un fallo técnico.

⚠️ Sin esta regla, un problema de la IA se convierte en un candidato descartado en silencio.

---

## La vacante que avanza sola (10/09/2026)

Cada vacante tiene un interruptor: **«calificar y avanzar sola»**. Nace apagado, y apagada la
vacante se comporta exactamente como cuenta el resto de este documento.

**Encendido**, las paradas donde nadie tenía nada que decidir dejan de existir, **siempre que la
nota del Perfil Integral llegue a la nota mínima de la vacante** (12/10/2026, V72):

| Cuándo | Qué pasa sin que nadie toque nada |
|---|---|
| Al entregar el banco de preguntas | Queda en `PERFIL_CALIFICANDO` y la IA se encola. **No pasa a la prueba en ese momento** |
| Al postular, si la vacante no lleva banco de preguntas | Si cumple los requisitos, queda en `PERFIL_POR_CONFIRMAR` y se encola la nota del currículum |
| Al terminar la nota del Perfil Integral | Se guardan la nota y el grupo y pasa a `PERFIL_POR_CONFIRMAR`. **Si la nota llega a la mínima**, pasa sola a la etapa que sigue en el recorrido de su vacante (`V95`). Si es la prueba —como en el recorrido con el que nace una vacante y en el completo—, entra a `PRUEBA_TURNO_CANDIDATO`: se le crea lo que va a rendir y le llegan el correo `PRUEBA_DISPONIBLE` y el aviso de la campana. En Perfil Integral → Decisión entra a `DECISION_POR_CONFIRMAR` y no se crea ninguna prueba. Si no llega, se queda en «por confirmar» |
| Al recalcular su nota mientras espera (un ajuste a mano, una recalificación, un cambio de puntos) | Si sigue en «por confirmar» y ahora llega a la mínima, pasa sola, con el mismo correo y la misma campana |
| Al entregar la prueba del puesto | Se califica sola, y queda en `PRUEBA_POR_CONFIRMAR` |

Así, para quien llega a la mínima, **la primera vez que hace falta una persona es para confirmar
la segunda etapa**: con el recorrido completo, para decidir quién va a la simulación, con las
notas de la prueba ya delante.

### La nota mínima (12/10/2026)

- **Se configura por vacante**, en la tuerca, en «Cómo avanza esta vacante»: «Nota mínima para
  pasar el perfil integral», un número entero de 0 a 100, **60 por defecto**. Solo se edita con
  el interruptor encendido; apagado se ve desactivada, y la API la rechaza igual. Queda auditado
  quién la cambió y de cuánto a cuánto.
- **«Llega» es tener esa nota o más**, comparando con sus dos decimales: 59,99 no llega a 60 y
  60,00 sí.
- **Solo cuenta la nota completa**: la que se calcula con el retrato de la IA ya hecho. La nota
  provisional que se escribe al entregar un banco clásico (solo con lo cerrado) nunca da el pase.
- **Sin nota completa, nadie pasa solo**: la IA falló, se agotó el saldo, el CV era ilegible, una
  abierta se quedó sin nota o los pesos no le dan peso a nada que se pueda llenar.
- **Con «Qué buscar en el CV»** (`V80`), el retrato espera también a esa búsqueda, así que la nota
  completa ya lleva lo buscado. Si la búsqueda falla del todo, el retrato se arma igual con los
  criterios generales. **Cambiar las líneas o pulsar «Volver a buscar» no da el pase**: recalcula
  la nota sin mover a nadie, como el cambio de pesos.
- **Quien no llega no se descarta.** Se queda en «Tu perfil está en revisión» y una persona del
  equipo decide si lo pasa con «Avanzar». **Ninguna nota lleva a nadie a «No continúa».** La
  ficha del panel lo explica junto al estado: «Nota 58,20: no llega a la mínima de la vacante
  (60)» o «Sin nota completa: revisa el Perfil Integral».
- **Cambiar la mínima no mueve a nadie que ya espera.** Vale para las notas que terminen desde
  ese momento y para los recálculos. A quienes ya esperaban los mueve el equipo, también en lote.
- **Cambiar la versión de pesos tampoco** (`V74`): recalcula la nota de todos a la vez, pero no es
  uno de los recálculos que dan el pase. Quien con la nota nueva llega a la mínima lo mueve el
  equipo, como al cambiar la mínima.
- **Encender el interruptor con gente esperando tampoco la mueve**: solo pasan solos si después
  termina o se recalcula su nota. Apagarlo hace que nadie pase solo desde entonces.
- **A quien ya está en la prueba no se le toca**, aunque su nota baje después.
- Con el interruptor **apagado**, la mínima no aplica: el equipo confirma a mano y no bloquea
  «Avanzar».

**Con banco de preguntas, el pase espera a que el candidato lo entregue.** Si no esperara, a
quien todavía no ha respondido se le armaría el retrato con el currículum a solas y se le
mandaría a la prueba sin haber contestado nunca su evaluación.

Y hay otros sitios donde el pase **no** se da, aunque la nota llegue. En todos la postulación se
queda esperando a una persona:

- La etapa siguiente es la prueba y la vacante todavía no tiene con qué llenarla. Al montarla
  nadie pasa solo: lo mueve el equipo.
- El Perfil Integral es la última etapa del recorrido (`V95`): no hay a dónde pasar, y se
  contrata o se descarta desde la ficha.
- La vacante está archivada o eliminada.
- La postulación ya salió de «por confirmar»: alguien la movió mientras la IA trabajaba.
- La postulación está cerrada: retirada, no continúa o contratada.
- Algo falló al dar el pase. Lo calificado se guarda igual y no se vuelve a pagar el modelo.

**Dos recálculos seguidos no dan dos pases**: el pase bloquea la fila de la postulación, como
«Avanzar», y solo pasa una vez.

El pase queda escrito en el historial como una transición del sistema, con su motivo: «Pase
automático: nota del Perfil Integral 72,40 (mínima 60)» al terminar la nota, y «Pase automático
tras recalcular: nota 63,10 (mínima 60)» tras un recálculo. Quien abra esa postulación dentro de
seis meses puede saber que no lo movió nadie, y con qué nota.

### La prueba al instante (07/10/2026 – 12/10/2026, retirada)

Del 07/10 al 12/10/2026, con el interruptor puesto, el candidato pasaba a la prueba **en el mismo
momento** de entregar el banco (o de postular sin banco), sin esperar a la IA, porque entonces el
pase no miraba la nota. **Desde la V72 el pase mira la nota, así que esperarla es obligatorio y la
prueba al instante ya no existe:**

- Al entregar, el portal vuelve a su proceso y dice «Evaluación entregada. Te avisaremos por
  correo y en la campana cuando haya novedades.». Ya no lleva a la portada de la prueba.
- Quien ya estaba en la prueba sigue ahí. Quien esperaba en «por confirmar» no se movió al
  desplegar.
- Lo que sí sigue de aquella entrega: la nota **«en camino»** de la ficha y el ranking mientras
  la IA trabaja, y que **dos pestañas que entregan a la vez** no crean dos entregas (la segunda
  recibe un 409 «Esta evaluación ya fue entregada»).

---

## Lo que se mueve sin que intervenga una persona (14/09/2026)

Hay que saber cuáles son, porque **el candidato las lee** antes de aceptar: el texto legal que
firma al crear su cuenta las enumera una por una. Hasta el 14/09 ese texto prometía que ninguna
decisión sobre su candidatura se tomaba automáticamente, y era falso.

| Qué se mueve solo | Cuándo | ¿Se puede apagar? |
|---|---|---|
| La postulación se cierra al postular, porque el candidato declaró que no cumple un requisito indispensable | En el momento de enviarla | No. Es la regla de los requisitos objetivos |
| El proceso se cierra porque la vacante se cerró —a mano o por su fecha— sin que terminara el Perfil Integral (desde la `V78`; antes, a los 14 días de postular), o porque se acabó el plazo de una prueba | Al cerrarse la vacante, o como mucho en la vuelta siguiente del sondeo, que corre cada 60 segundos | **No tiene interruptor** |
| La postulación pasa a la etapa siguiente sin esperar a nadie | Solo con «calificar y avanzar sola» encendido **y si su nota del Perfil Integral llega a la mínima** de la vacante | Sí: el interruptor de la vacante |
| La vacante se cierra sola al llegar su fecha límite, a las 23:59 de Lima del día elegido (`V78`), con el sistema como autor y el motivo «Llegó la fecha de cierre» | El mismo sondeo, cada 60 segundos | Sí, por vacante: con «Permanente» no se cierra sola |

**Solo la tercera depende de una nota, y nunca para descartar** (desde el 12/10/2026). Una nota
baja no cierra nada: quien no llega a la mínima espera a que una persona revise su caso. Por eso
el texto legal sigue diciendo «ninguna nota te contrata ni te descarta por sí sola». En
cualquiera de ellas, el candidato puede escribir y pedir que una persona lo revise.

El texto legal lo dice desde la versión **1.1 de `PLATAFORMA`** (V72), que firman las cuentas
nuevas: «me pasa a la etapa siguiente sin esperar a nadie cuando la empresa configuró su vacante
para avanzar sola y mi nota del Perfil Integral llega a la mínima que fijó; si no llega, no me
descarta: una persona revisa mi caso». Quien firmó la 1.0 sigue ligado a ella y no se le pide
aceptar otra vez. La página pública de privacidad del portal dice lo mismo.

Desde la **`V79` (11/11/2026)** las cuentas nuevas firman la **1.3 de `PLATAFORMA`**, que dice lo
mismo que la página pública: el sistema «cierra mi proceso si la vacante se cierra antes de que
termine mi evaluación, o si se me pasa el plazo que tenía para dar una prueba». Es la 1.2 palabra
por palabra salvo esa frase; quien firmó la 1.2 (que decía «si se me pasa el plazo que tenía para
responder una evaluación o una prueba») sigue ligado a ella y no se le pide aceptar otra vez.
Ninguno de los textos nombra la cuarta fila, el cierre de la vacante por su fecha: lo que le llega
al candidato es su efecto, que es la segunda.

---

## Descartar a alguien desde el panel (11/09/2026)

La Regla 2 dice que una persona con permiso puede mover una postulación a donde quiera. Hasta
hoy eso era cierto por dentro y no por fuera: **el panel podía calificar, mover fechas y
confirmar avances, pero no tenía forma de decir «esta persona no sigue»**. Para descartar a
alguien había que pedírselo a quien supiera llamar al sistema por debajo.

Ahora la ficha del candidato —la que se abre debajo de su fila en el ranking— trae un botón
**«Descartar»**. Lo que pasa al pulsarlo:

| Paso | Qué ocurre |
|---|---|
| El botón se ve | Solo si quien mira puede mover postulaciones: Talento y Dirección. Quien no, no ve nada |
| Sobre alguien ya cerrado | El botón no sale, y en su lugar una línea dice que esa postulación ya terminó su recorrido. De un estado final no se vuelve |
| Al pulsar | Se abre una ventana que pide **una sola cosa: por qué no continúa**, escrito a mano y obligatorio |
| Al confirmar | La postulación pasa a **«no continúa»**, el motivo queda en su historial, y **al candidato le llega el correo de rechazo** |

Tres cosas que conviene tener claras antes de pulsarlo:

- **Sale un correo, y sale al momento.** No es un cambio de estado interno que alguien vaya a
  revisar después: es la carta que le dice a una persona que no sigue. La ventana lo avisa con
  su nombre delante, antes de pedir el motivo, precisamente porque no se puede recoger.
- **El motivo no se lo mandamos al candidato.** El texto que le llega es siempre el mismo. Lo
  que se escribe aquí lo lee el equipo en el historial, y es lo que responde dentro de seis
  meses a «¿por qué se cerró esto?».
- **«No continúa» no es lo mismo que «cerrada».** Descartar dice que la empresa decidió que no
  sigue; cerrar es administrativo —el candidato se retiró, se cerró la convocatoria—. Mezclarlos
  hace mentir al embudo, que es lo que ya advierte este documento más arriba.

### Descartar a varios de una vez

Hacerlo de uno en uno son tantas fichas abiertas como personas. Al marcar filas en la tabla
aparece una barra pegada abajo (desde el 23/09/2026; antes era una mesa al final de la tabla) con
el motivo, **«Avanzar a N personas»** y **«Descartar…»**. Se marca a quien sea, se escribe **un
motivo que vale para todas** y se elige qué hacer con ellas: avanzar o descartar. Solo cuentan
las marcadas que se ven: si un filtro esconde a alguna, la barra lo dice y no la incluye.

**Ese botón no actúa al pulsarlo.** Abre la ventana «Descartar a N personas» con **los nombres
escritos**, uno por uno y
sin recortar. No es ceremonia: el error que de verdad ocurre no es equivocarse de botón, es
llegar ahí con alguien marcado de una pestaña anterior, y una cifra —«descartar a 6»— parece
correcta hasta que se leen los seis nombres.

Va una a una, no todas de golpe. Quien no se pueda descartar —ya cerrado, o fuera de lo que ese
rol alcanza— **no frena a las demás**: sale nombrado al final, con su motivo. Por eso la ventana
promete «hasta N correos» y no «N».

### Descartar sin avisar

En los dos sitios —la ficha y la tanda— hay una casilla **«avisar por correo»**, encendida de
salida. Quitarla descarta **sin que al candidato le llegue nada**.

Existe para un caso concreto: el equipo ya habló con esa persona por teléfono o en la entrevista,
y una carta automática que llega después de esa conversación dice lo mismo pero peor. Callar el
correo es lo amable ahí, y hasta ahora no se podía.

⚠️ **Callar el correo no es callarlo todo.** El estado cambia igual, la transición se guarda
igual y la auditoría se escribe igual. Y **que no se avisó queda escrito**: el historial de esa
postulación lo dice al final del motivo, y la auditoría lo registra aparte. Sin eso, quien abra
esa ficha dentro de seis meses vería «no continúa» con su motivo y daría por hecho que al
candidato se le dijo —y si llama preguntando, nadie en el equipo sabría que nunca se le avisó.

**Sin aviso es sin ninguno** (07/10/2026): ni correo, ni aviso en la campana, ni recordatorios
de ese turno —un recordatorio le contaría lo que el equipo decidió no contarle—.

---

## Cómo se entera el candidato de cada paso (07/10/2026)

**La campana recibe lo mismo que el correo, ni más ni menos.** Cada transición que manda correo
—`PRUEBA_DISPONIBLE` al entrar en la prueba, `POSTULACION_AVANZA` en las demás etapas que esperan
al candidato, y `POSTULACION_NO_CONTINUA`, `POSTULACION_CERRADA` y `RETIRO_CONFIRMADO` al
cerrar— deja también un aviso en la campana del portal, ligado a su proceso: al pulsarlo, abre ese
proceso. El correo y el aviso son independientes: si uno falla, el otro sale y la transición no
se deshace.

Cada transición guarda **cómo se enteró** (`transicion_estado.aviso_al_candidato`): `CORREO`
(correo y campana), `NINGUNO` (movida sin avisar) o `POR_LA_CAMPANA` (solo el aviso propio, como
el cierre por vacante eliminada, que sigue con su aviso único y no se duplica). Las transiciones
anteriores al 07/10/2026 la tienen vacía.

**Desde la `V92` (24/11/2026) el candidato puede apagar el correo o la campana de sus procesos**
en los ajustes de avisos del portal (`preferencia_aviso`). Apagado, ese canal no sale —ni los
avisos de etapa, ni los recordatorios, ni el de «más tiempo»— y la transición ocurre igual; los
correos de la cuenta (crearla, recuperar la clave, el borrado) salen siempre. WhatsApp va con su
propio interruptor, uno para toda la cuenta. Ver [Modelo de datos](05-MODELO-DE-DATOS.md),
«Novedades por WhatsApp».

**«Darle más tiempo» avisa sin transición** (`V89`, 18/11/2026). Quien no completó la prueba del
puesto sigue en `PRUEBA_TURNO_CANDIDATO`; si el equipo le da una fecha nueva con «Avisar»
marcada, le llegan el correo `PRUEBA_MAS_TIEMPO`, el aviso de la campana del mismo tipo y, si
escribió al bot, el de WhatsApp. Como no cambia de estado, no queda en `aviso_al_candidato`: queda
en la auditoría (`dar_mas_tiempo_prueba`). Ver [La prueba del puesto, por
dentro](PRUEBA-DEL-PUESTO.md), «Darle más tiempo a quien no la completó».

### Los recordatorios

Para quien se quedó a medias en dos turnos: **el banco sin entregar** (`PERFIL_TURNO_CANDIDATO`)
y **la prueba del puesto sin empezar** (`PRUEBA_TURNO_CANDIDATO`). Quien ya entregó o empezó no
recibe ninguno, con una excepción desde la `V89`: a quien ya la había empezado y recibió más tiempo
le llega el del plazo con la fecha nueva.

| Recordatorio | Cuándo sale |
|---|---|
| El primero | A las 24 horas de entrar en el turno |
| El del plazo | 24 horas antes de que venza el plazo de la prueba (su fecha propia o la de la vacante). **Desde la `V78` el banco no recibe este**: el Perfil Integral no tiene fecha, y un recordatorio que diga «vence el…» no sale nunca |

- Cada uno sale **por correo y en la campana**, con el enlace al portal, y **una vez por turno**.
  El del plazo, una vez por turno y por fecha: si la fecha se mueve después, puede volver a salir
  para la nueva, una sola vez.
- **Solo de 8:00 a 21:00, hora de Lima.** Lo que tocaba de noche sale a las 8:00.
- **El primero se omite** solo si caería a menos de 12 horas del del plazo, o con el turno ya
  vencido. A 12 horas justas salen los dos.
- **No sale** si ya entregó o empezó, cambió de estado, la postulación se cerró, la vacante se
  archivó o se eliminó, se le movió sin avisar, o la empresa los tiene apagados.
- **Tras «Darle más tiempo»** (`V89`), que no abre turno nuevo: el primero no se repite —si aún no
  había salido, se anota como omitido—, y el del plazo sale una vez con la fecha nueva, también a
  quien ya la había empezado. Si la fecha nueva queda a menos de las horas del recordatorio, se
  anota como omitido: saldría justo detrás del aviso de «más tiempo».
- **Reiniciar el servidor no repite ninguno:** cada uno queda escrito en `recordatorio_enviado`
  —también los omitidos— y la base no deja escribirlo dos veces.
- **Solo cuentan los turnos abiertos con correo después del despliegue.** Los que ya llevaban
  días esperando no recibieron una ráfaga el primer día.

Los revisa el mismo sondeo que cierra los plazos vencidos, cada 60 segundos. Cada empresa tiene
tres parámetros —`recordatorios_activos` (encendido de salida), `recordatorio_horas_tras_el_turno`
y `recordatorio_horas_antes_del_plazo` (24 y 24)— y dos textos de correo editables,
`RECORDATORIO_EVALUACION` y `RECORDATORIO_PRUEBA`.

### Por WhatsApp, si lo encendió (13/10/2026, beta)

Un tercer canal, solo en las vacantes de RENASER y con el parámetro `whatsapp_novedades_activo`
encendido —nace apagado—. Desde la `V92` (24/11/2026) se enciende una vez para toda la cuenta en
los ajustes de avisos del portal, y **desde la `V100` (09/12/2026) siempre con un clic**, sin
escribir antes al bot: el bot le escribe primero para confirmarlo. Hasta entonces, si esa cuenta
nunca había escrito desde su número, tenía que escribir al bot para quedar vinculado (y hasta la
`V92`, el portal le ofrecía «Escribir por WhatsApp» en cada proceso mientras esperaba). Desde que
queda activo:

- **Solo le llegan los «te toca»**: `PRUEBA_DISPONIBLE` al pasar a la prueba y
  `POSTULACION_AVANZA` en los demás turnos que lo esperan. Ni recordatorios, ni cierres, ni
  rechazos, ni movidos «sin avisar». Desde la `V89` también `PRUEBA_MAS_TIEMPO`, cuando el equipo
  le da más tiempo con «Avisar» marcada; ese no cuelga de una transición y sale una vez por prueba
  y fecha nueva. ⚠️ El bot todavía tiene que aprender ese tipo: hasta entonces el aviso se queda en
  la cola sin salir (ver [Estado del proyecto](ESTADO-DEL-PROYECTO.md), «Lo que falta y no es
  código»).
- **Salen en la misma transición que el correo y la campana, y son independientes**: el aviso se
  encola cuando la transición ya se confirmó, en su propia transacción, y un fallo ahí no la
  deshace ni le quita al candidato el correo ni la campana. Lo manda un sondeo con hasta 5
  intentos, y una transición deja como mucho un aviso de cada tipo.
- **Quien se quedó esperando su mensaje antes de la `V100` no recibe nada**: la migración lo
  dejó apagado, sin activarlo de oficio, y le siguen llegando el correo y la campana. Si lo
  enciende, es con un clic como cualquiera.
- **Al llegar a un estado final el vínculo se cierra sin avisar por WhatsApp**, avise o no la
  transición. Si escribe después, el bot le dice que no tiene procesos activos.
- **Desde el 19/10/2026 (`V76`) EX ya guarda el resultado** de quien terminó con el vínculo
  `ACTIVO`, para que el bot lo consulte 30 días, y tiene listo el aviso del resultado y del cierre
  de la convocatoria. Las dos cosas son del [contrato v2](CONTRATO-CONTEXTO-Y-RESULTADOS-POR-WHATSAPP-V2.md),
  que **no está activo**: hasta su C-10 el candidato sigue como dicen los puntos de arriba. Una
  transición movida «sin avisar» nunca autoriza ese aviso.

Lo que el bot le cuenta cuando escribe son las mismas palabras del portal: el título y el texto
de cada estado viven en el servidor (`TextosDelMomento`), y el portal tiene su copia
amarrada a ella por un contrato compartido (`docs/contratos/textos-del-momento.json`) con una
prueba en cada lado. Ver [el contrato con el bot](CONTRATO-NOVEDADES-POR-WHATSAPP.md).

---

## Casos especiales

### El cronómetro se agota

Si vence el tiempo del intento, el sistema **entrega solo** lo que haya y pasa a
`PRUEBA_CALIFICANDO`, marcando que fue por tiempo agotado.

No hay estado de "no terminó a tiempo": entregar tarde no existe, se entrega lo que hay. El
tiempo lo controla el servidor, así que cerrar el navegador no lo detiene (ver «Cronómetros» en
los no funcionales).

El intento guarda su propia fecha de vencimiento, calculada al empezar. Así el barrido que
busca relojes agotados es una consulta directa y no depende de que la plantilla siga igual.

**En la prueba escrita en el editor (`V67`) la regla es otra**: solo se entrega quien lo tiene
todo respondido y los entregables obligatorios subidos, también a mano. Al vencer:

- **Con todo completo**, el sistema la entrega sola, como siempre, y pasa a `PRUEBA_CALIFICANDO`;
  si las cerradas ya la dejan entera —una prueba sin parte calificada—, sigue enseguida a
  `PRUEBA_POR_CONFIRMAR`.
- **Con algo pendiente**, el intento se cierra como **no completada**: no se califica y no gasta
  IA. **La postulación no se mueve**: se queda en `PRUEBA_TURNO_CANDIDATO`, el portal le dice «Tu
  tiempo terminó y la prueba quedó sin completar» sin botón, y el panel la enseña en el ranking
  como «No la completó», solo en «Toda la tanda». «Avanzar» no la mueve (409). Desde su ficha una
  persona **le da más tiempo** —la prueba se reabre con lo que tenía y la fecha nueva como
  suya— o cierra su proceso con el descarte de siempre (`V89`, 18/11/2026; hasta entonces salía en
  una lista aparte y solo se podía cerrar). En el panel pasa lo mismo con quien no abrió la prueba
  antes de su fecha, que el barrido no cierra y se reconoce al leer; lo que le dice el portal a esa
  persona no cambió. Ver [La prueba del puesto, por
  dentro](PRUEBA-DEL-PUESTO.md), «Darle más tiempo a quien no la completó».

### El candidato ya respondió las preguntas antes

**Que dos puestos sean del mismo nivel no basta.** Solo se reutilizan los componentes que
siguen vigentes cuando el puesto nuevo es de la misma familia de trabajo o de una declarada
afín. El núcleo común se reutiliza dentro de su periodo de vigencia; las preguntas propias del
puesto se vuelven a generar.

Cuando hay algo que reutilizar, la postulación entra directo a la parte que le falta responder,
y lo reutilizado queda atado a la versión con que se obtuvo.

Tanto la vigencia de cada componente como qué familias son afines entre sí son configurables y
versionadas.

### Vuelve a una etapa por la que ya pasó (05/10/2026)

Pasa cuando alguien retrocede a una persona —hoy solo por la API o con los scripts: el panel no
tiene botón para eso— y después la vuelve a avanzar. Al entrar en la prueba del puesto o en
Validación, el sistema le prepara lo que necesita: su prueba o su periodo de validación. **Si ya
lo tenía, lo reutiliza tal como estaba**; nunca le crea un segundo.

**Hasta el 05/10/2026, Validación se atascaba.** Al volver a avanzar, el sistema intentaba
crearle otro periodo, la base lo rechazaba y el panel decía «No avanzaron: … (ya existe un
registro con postulacion_id X)». La persona se quedaba en Simulación y cada «Avanzar» fallaba
igual. La prueba del puesto ya reutilizaba su intento desde el 01/09/2026.

**A qué paso de Validación entra.** Con «Avanzar», o movida a mano a «Validación · por
habilitar», entra al paso que corresponde a su periodo. El periodo no se toca: ni lo habilitado,
ni las fechas, ni las métricas.

| Cómo estaba su periodo | A dónde entra | Qué dice el historial |
|---|---|---|
| No tenía | Por habilitar, con un periodo nuevo | El motivo, sin más |
| Por habilitar, habilitado o no | Por habilitar. Lo habilitado se conserva | El motivo, sin más |
| En curso, con días por delante | Turno del candidato. El reloj sigue donde iba y, al vencer, pasa sola a «por confirmar» | «… · su periodo de validación ya estaba en curso» |
| En curso y ya vencido, o sin fecha de fin | Por confirmar: completar métricas y cerrar | «… · su periodo de validación ya había vencido» |
| Terminado | Por confirmar. Sus métricas siguen ahí y, al cerrar, la nota sale de ellas | «… · su periodo de validación ya estaba cerrado» |

La coletilla va detrás del motivo que escribió quien avanzó, como la de «sin avisar al
candidato». Al candidato le llega el aviso del paso donde entró: si es su turno, el de su turno.

**Movida a mano desde otra etapa:**

- **A Validación**, se le crea el periodo «por habilitar» si no lo tenía. Si el destino es «por
  habilitar», manda la tabla de arriba; a «turno del candidato» o «por confirmar», se respeta el
  destino. Desde ahí se puede habilitar, iniciar, completar métricas y cerrar; antes respondían
  «no encontrado», porque no había periodo.
- **A la prueba del puesto**, se le crea o reutiliza su prueba —o su cuestionario técnico—, con
  las mismas reglas que «Avanzar». Si la vacante no tiene prueba lista, se rechaza con el mismo
  mensaje que «Avanzar»: no se mueve, no queda transición y no sale el correo «tu prueba está
  disponible». Antes ese correo salía y el candidato abría una pantalla vacía.
- **Dentro de la misma etapa** no se crea ni se redirige nada.

**Todo o nada.** Si preparar el periodo o la prueba falla, no se guarda nada: ni eso, ni el
cambio de estado, ni el correo. Y si dos personas la mueven a la vez —dos «Avanzar», o un
«Avanzar» y un movimiento manual—, gana la primera; la segunda recibe «Esta postulación acaba de
moverse… vuelve a cargarla» y no escribe nada.

**Lo que no cambia.** Salir de Validación no toca el periodo: uno en curso sigue en curso, pero
el sondeo de los periodos vencidos no la mueve mientras no esté en «turno del candidato». Un
periodo ya iniciado no se reinicia ni se alarga. Quien entró a Validación a mano antes del
05/10/2026 puede seguir sin periodo: se le crea cuando vuelva a entrar.

### La postulación lleva mucho tiempo sin moverse

Hay tres formas de cerrarla sola o a mano:

1. Automática, tras **60 días sin actividad** (configurable).
2. Manual, por alguien del equipo con permiso.
3. **El candidato la retira** desde su portal.

En los tres casos termina en `CERRADA` con su motivo. Y hay una cuarta que sí depende del
candidato: si la vacante se cierra sin que haya terminado el Perfil Integral (desde la `V78`;
antes, si se le acababan los 14 días para completarlo). Ver «Se cierra la convocatoria».

### Se cierra la convocatoria

Cerrar una vacante **detiene las postulaciones nuevas, y la vacante sale del tablón**. A quien
ya entregó el Perfil Integral o está en otra etapa no lo mueve: el equipo decide, candidato por
candidato, si continúa el proceso, lo detiene, o lo manda al Radar de Talento cuando hay
consentimiento válido para futuros contactos. La prueba del puesto conserva su propia fecha
límite.

**Se cierra de dos formas** (`V78`, 10/11/2026), según lo que el equipo eligió en «Cómo se
cierra» al crear la vacante:

| Forma | Quién la cierra |
|---|---|
| **Permanente** (por defecto) | Alguien del equipo, a mano, con su motivo |
| **Fecha límite** | Alguien del equipo, a mano, o **sola**: ese día a las 23:59:59 de Lima, como mucho un minuto después, por el sondeo de vencimientos, con el sistema como autor y el motivo «Llegó la fecha de cierre» en la auditoría |

«Por plazas» ya no existe: la `V78` pasó a Permanente las vacantes que lo tenían, y también las
publicadas cuya fecha ya había pasado, para que no se cerraran solas al desplegar. Una vacante en
borrador no se cierra sola; al publicarla se le exige una fecha que no haya pasado.

**Al cerrarse, por cualquiera de las dos vías, el Perfil Integral sin terminar vence.** En la
misma transacción del cierre:

- cada evaluación del Perfil Integral de esa vacante sin entregar —sin empezar o a medias— pasa a
  `VENCIDA`, con el momento del cierre como su límite. Lo respondido a medias no se califica;
- la postulación que seguía esperándola (`PERFIL_TURNO_CANDIDATO`) pasa a `CERRADA` con
  `PLAZO_VENCIDO`, como transición del sistema, con los avisos de siempre: el correo
  `POSTULACION_CERRADA` y la campana. Con el productor v2 de WhatsApp encendido recibe el
  resultado de su cierre, y no el aviso `CONVOCATORIA_CERRADA` («tu postulación sigue»), que ya
  no sería cierto: ese sale después, solo a quien sigue en carrera;
- si el equipo ya la había movido a otra etapa, o la persona se retiró o quedó fuera, su
  evaluación pasa a `VENCIDA` y la postulación no se toca ni se avisa a nadie.

Repetirlo no hace nada: cerrar una vacante ya cerrada se rechaza, y si el sondeo pasa dos veces
nadie recibe dos avisos. Lo que quedara abierto en una vacante ya cerrada —una postulación que
entró en el mismo instante, o las evaluaciones que seguían abiertas al desplegar la `V78`— lo
vence el sondeo en su vuelta siguiente, con la misma regla y los mismos avisos. Las postulaciones
que ya se habían cerrado por los 14 días de antes no se reabren.

**Quien tenía la evaluación abierta** y guarda, empieza o entrega después del cierre recibe un
409: «La vacante se cerró y esta evaluación ya no se puede responder.». Si su entrega se confirmó
antes que el cierre, vale y su postulación sigue. Reabrir una evaluación —solo por la API del
panel, sin pantalla— la deja abierta sin fecha, hasta que la vacante se cierre; con la vacante
cerrada se rechaza (ver [Las APIs](09-APIS.md), «Postulaciones»).

Hasta la `V78`, cerrar la vacante solo frenaba las postulaciones nuevas: quien estaba
respondiendo conservaba sus 14 días y podía terminar después del cierre. Y en versiones más
antiguas de este documento el cierre arrastraba a todas las postulaciones a la vez; eso no ha
vuelto: solo se cierra a quien seguía esperando el Perfil Integral.

### Se elimina la convocatoria

Eliminar no es cerrar (21/09/2026): es para la vacante que no debió existir, y **sí** cierra a
quien sigue en carrera. Cada una de esas postulaciones pasa a `CERRADA` con el motivo
`VACANTE_ELIMINADA`, como transición **de la persona** que eliminó la vacante y escribió su
motivo, no del sistema. No sale el correo de cierre habitual: el candidato se entera por un aviso
en la campana de su portal que dice que la empresa retiró la vacante y que no tiene que hacer
nada, y su historial no lleva la coletilla «sin avisar al candidato». Las postulaciones que ya
estaban en `CONTRATADO`, `NO_CONTINUA` o `CERRADA` no cambian. Después, el proceso deja de verse
en su portal junto con la vacante. Ver RF-14d en los [requisitos
funcionales](01-REQUISITOS-FUNCIONALES.md).

### El candidato se retira

Desde su portal puede retirar cualquier postulación en curso, con un botón. Pasa a `CERRADA`
con ese motivo y deja de recibir avisos de esa vacante.

Retirarse **no borra sus datos**: sus respuestas y notas se conservan. Para borrarlos hay que
pedirlo aparte (ver «Datos personales» en los no funcionales), que es otra cosa. Y retirar el
consentimiento de futuras oportunidades es una tercera cosa distinta de las dos anteriores.

### Salió ámbar

**Qué es el ámbar.** Es uno de los cinco resultados de la decisión final (ver «La decisión»):

| | Qué significa |
|---|---|
| 🟢 Verde | Evidencia consistente y sin barreras críticas sin resolver. Se contrata |
| 🟡 Ámbar | La persona vale, **pero hay una contradicción o un riesgo** que hay que validar |
| 🔴 Rojo | Hay evidencia confirmada de que falla algo indispensable del puesto |
| ⬜ Sin datos | Falta evidencia. Se pide más, no se asume que falla |
| 🔵 Reserva | No es la mejor para esta vacante, pero interesa para otra |

**Un ejemplo.** Ana saca 86 de 100. En las preguntas dijo que avisa los riesgos temprano. Pero
en la simulación detectó un bloqueo a las 10:41 y lo comunicó a las 10:49: ocho minutos callada.
Su nota es buena, pero **lo que dijo y lo que hizo no coinciden**.

No se la puede descartar por eso, ni contratar sin saber qué pasó. Sale ámbar.

**Qué hace el sistema.** No descarta ni contrata. Pide una evidencia dirigida a esa duda
concreta y la postulación pasa a `DECISION_TURNO_CANDIDATO`. Cuando la entrega, vuelve a
`DECISION_POR_CONFIRMAR` con la evidencia nueva.

**Cuántas veces puede repetirse.** Puede salir ámbar otra vez, y otra. Por eso hay un tope:
**máximo 2 rondas de evidencia adicional**, configurable. Al llegar al tope, el sistema ya no
permite otra y obliga a decidir con lo que hay.

Sin ese tope, una postulación puede quedar dando vueltas para siempre.

### El candidato pide borrar sus datos

Los requisitos no funcionales le dan ese derecho en «Datos personales». La postulación pasa a
`CERRADA` con ese motivo, se borran sus datos personales y sus respuestas de texto libre, pero
**el registro de auditoría se conserva** sin datos que identifiquen a la persona.

Así se cumple la ley sin destruir la trazabilidad de las decisiones que ya se tomaron.

---

## Decisiones tomadas sobre estos casos

Ninguna viene de Renaser. Las cuatro son propuesta nuestra y se pueden cambiar.

| Qué | Decisión |
|---|---|
| Si alguien no va a la simulación | **Lo decide el equipo.** Vuelve a `SIMULACION_POR_HABILITAR` con las dos opciones: otra fecha o cerrar |
| Cuánto tiempo sin avanzar antes de cerrar sola | **Configurable**, con 60 días por defecto |
| Si el candidato puede retirarse solo | **Sí.** Tiene un botón en su portal |
| Cuántas veces puede repetirse el ámbar | **Máximo 2** rondas de evidencia adicional, configurable |

---

## Cómo se guarda esto

**Una postulación tiene un solo estado a la vez.** Nunca dos.

La tabla de estados es un catálogo cerrado que solo cambia con una migración: no hay pantalla
para inventar un estado nuevo. Cada fila guarda su **etapa**, su **momento** y **a quién
espera**, que es lo que permite calcular el siguiente estado y armar la bandeja de trabajo.

Cada cambio de estado se guarda como un registro aparte que nunca se modifica ni se borra (ver
«Auditoría» en los no funcionales), con: postulación, estado anterior, estado nuevo, quién lo
hizo —una persona o el sistema—, cuándo, y por qué.

Eso permite tres cosas que los requisitos piden:
- Reconstruir el recorrido completo de cualquier candidato.
- Calcular cuánto tardó cada etapa, para las métricas de Dirección (ver «Panel de gestión»).
- Medir cuántas horas de trabajo humano se ahorraron y cuánto se tarda en llegar a un finalista
  fuerte.

---

# Documentos relacionados

| Documento | Qué contiene |
|---|---|
| [Qué hace el sistema](00-QUE-HACE-EL-SISTEMA.md) | El sistema entero, sin nada técnico. **Empieza por aquí** |
| [Requisitos funcionales](01-REQUISITOS-FUNCIONALES.md) | Qué hace el sistema, etapa por etapa |
| [Requisitos no funcionales](02-REQUISITOS-NO-FUNCIONALES.md) | Tecnología, seguridad, rendimiento |
| [Roles y permisos](04-ROLES-Y-PERMISOS.md) | Quién puede hacer qué, acción por acción |
| [Modelo de datos](05-MODELO-DE-DATOS.md) | Las tablas por área y por qué existe cada una |
| [Estados, en un dibujo](diagramas/estados-postulacion.html) | La rejilla de cinco etapas por cuatro momentos |
| [Alcance del MVP](08-ALCANCE-DEL-MVP.md) | Qué se construye primero, en qué orden y por qué |

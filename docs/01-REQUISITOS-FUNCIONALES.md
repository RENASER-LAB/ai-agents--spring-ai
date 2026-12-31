# Requisitos funcionales

Sistema de selección de personal — Renaser Consulting
Versión 2.0 · 2026-08-15

> Este documento se lee solo. No hace falta abrir ningún otro para entenderlo.
> Los detalles largos están en documentos aparte y se enlazan donde corresponde.
>
> Los números RF de aquí son de este documento. El documento del cliente tiene su propia
> numeración y **no se corresponden**.

---

## Para qué existe este sistema

Renaser quiere contratar **por evidencia de lo que la persona puede hacer**, no por lo que dice
su currículum. Hoy esa evidencia se junta a mano y tarde: se descubre cómo trabaja alguien
recién cuando ya está contratado.

El sistema adelanta esa evidencia y la ordena. Antes de decidir, Renaser ya vio a la persona
resolver un problema real del puesto, adaptarse a un cambio inesperado y sostener un periodo de
trabajo.

La pregunta que el sistema ayuda a responder es siempre la misma:

> *¿Puedo confiarle a esta persona un resultado, un equipo o una parte de Renaser y encontrarla
> mejor de como se la entregué, sin tener que perseguirla ni descubrir tarde sus problemas?*

Cuatro ideas guían todo el diseño:

**No se selecciona por antigüedad.** Diez años repitiendo el mismo trabajo pesa menos que dos
años con resultados demostrables. El currículum aporta evidencia, no decide.

**El trabajo real manda sobre el examen.** Si alguien saca 95 en la evaluación pero no produce
en la prueba ni en la validación, gana lo que hizo, no lo que respondió.

**La máquina ordena, la persona decide.** La inteligencia artificial procesa a todos, los
prioriza y explica por qué, para que el tiempo de las personas se gaste donde de verdad hace
falta. Ninguna contratación ni ningún rechazo definitivo salen de una máquina.

**Un riesgo no es un descarte.** El sistema tiene que decir si el talento se puede canalizar,
desarrollar o encajar mejor en otro puesto, en vez de limitarse a un sí o un no.

---

## Qué es este sistema

Un sistema que acompaña a un candidato desde que ve una vacante hasta que es contratado, y que
después comprueba si la persona rindió como el sistema predijo.

Tiene **dos caras**, las dos en el frontend `RenaserOsPostulantes`:

| Cara | Quién la usa | Dónde vive |
|---|---|---|
| Portal de Talento | Candidatos y prospectos invitados | Portal público |
| Panel de Talento | Equipo de Talento, responsables de área, Dirección y las empresas cliente | Panel de la empresa |

Desde el 26/08/2026 es una **plataforma**: Renaser es la dueña, cada empresa se registra por
invitación de Renaser, publica sus vacantes y ve solo a sus candidatos (ver «Multiempresa» en
[Las APIs](APIS-MULTIEMPRESA.md)). Se mezclan empresas en dos sitios, y los dos a propósito: el
tablón público de vacantes y, desde el 28/09/2026, las reseñas que la empresa que contrató deja a
esa persona, que leen las demás empresas donde postula (RF-171 a RF-179).

**El equipo entra con correo y contraseña propios**, con cuentas que nacen solo por invitación;
los candidatos tienen su cuenta aparte, y también pueden entrar con un enlace de un solo uso que
les llega por correo. RENASER OS, el otro sistema de Renaser, quedó como **integración futura
dormida**: no emite tokens ni alimenta ningún dato hoy.

---

## Alcance

### Qué entra

| | |
|---|---|
| Solicitud de Talento | Registrar por qué hace falta contratar, antes de que exista la vacante |
| Publicar vacantes | Crear, editar, publicar y cerrar, con tres formas de cierre |
| Portal público | Ver vacantes, crear cuenta, postular, subir currículum |
| Evaluación completa | Las etapas que elige cada vacante: el Perfil Integral siempre primero y, si las tiene, la prueba del puesto, la simulación, la validación práctica y la decisión (RF-08b) |
| Calificación con IA | Currículum, respuestas abiertas y entregables, con explicación |
| Agenda de la simulación | Fechas, cupos, confirmación y asistencia |
| Decisión | Semáforo, barreras críticas, ajustes de una persona |
| Seguimiento | Cómo rindió a los 30, 90 y 180 días |
| Panel y métricas | Embudo, tiempos, aciertos de la predicción |
| Administración | Preguntas, pruebas, pesos, roles, textos de correo |

### Qué no entra en la primera versión

| | Por qué |
|---|---|
| Radar de Talento | Se deja el modelo listo, pero es un producto aparte con su propio buscador |
| Buscar candidatos en bolsas externas | Renaser quiere su propio portal. El Radar admitirá esas fuentes después |
| Detectar si el candidato usó inteligencia artificial | Usarla no está prohibido; se evalúa si entiende lo que produjo |
| Vigilancia por cámara durante las pruebas | No se pide y es invasivo |
| Nómina, contratos, vacaciones | No entraba en la primera versión. Desde el 26/09/2026 se construye en este mismo sistema: ver [la ampliación](AMPLIACION-RRHH.md) |
| Un modelo de IA entrenado desde cero | El valor está en las reglas, los bancos y la evidencia, no en el modelo |
| Una pantalla para que Renaser administre la plataforma | El backend del multiempresa está entero (alta de empresas, aislamiento, tope de IA, suspensión); la pantalla de esa administración no se ha construido y hoy se opera por la API |

### Lo que el sistema nunca hace

- No puntúa edad, sexo, embarazo, raza, religión, discapacidad ni orientación sexual.
- No usa la familia, la pareja ni la salud para predecir el desempeño.
- No diagnostica nada psicológico ni infiere salud a partir de foto, voz o respuestas.
- No descarta a nadie por las preguntas de alineación personal.
- No inventa una nota cuando la inteligencia artificial falla: la deja pendiente.
- No inventa un dato que falta. Distingue hecho, declaración, hipótesis y contradicción.

---

## El recorrido completo

```
  ANTES DE LA VACANTE

  alguien la pide          ------>  SOLICITUD DE TALENTO
  o el sistema la detecta            que resultado falta, que pasa
                                     si no se contrata, que se podria
                                     eliminar o automatizar
                                            |
                                            v
                                       VACANTE

  EL CANDIDATO                       EL SISTEMA

  ve la vacante
  crea su cuenta
  postula y sube CV      ------>    revisa los requisitos objetivos
                                    (lo unico que descarta solo)
        |
        v
  acepta el proceso
  responde la
  evaluacion             ------>    corrige lo cerrado
  (con fecha limite)                la IA califica lo abierto
        |                           arma el PERFIL INTEGRAL
        v                           y ordena a todos en 4 grupos
                                            |
                                    una persona confirma
                                    (uno por uno o por lote)
        |
        v
  hace la prueba
  del puesto             ------>    cronometro corriendo
  (los minutos los                  cambio inesperado en un momento
   pone la empresa)                 que no siempre es el mismo
        |
        v
  asiste a la
  simulacion             ------>    registra lo que se puede observar
  (hasta 2 h)                       conversacion humana al final
        |
        v
  validacion practica    ------>    RENASER OS alimenta lo que sabe
  (dias configurables)              el responsable completa el resto
        |
        v
                                    DECISION
                          verde / ambar / rojo / sin datos / reserva
        |
        v
  contratado             ------>    seguimiento a 30, 90 y 180 dias
                                    ¿acerto la prediccion?
```

**Ese es el recorrido completo, y desde el 25/11/2026 (`V95`) cada vacante arma el suyo** (RF-08b):
el Perfil Integral va siempre primero y las demás etapas se encienden, se apagan y se ordenan en
la configuración de la vacante, con la decisión, si está, siempre la última (`V98`). Una vacante nueva nace con Perfil Integral → Prueba del puesto →
Decisión.

**Los pesos de la nota final** son iguales para los tres niveles de puesto:

| Etapa | Peso | Qué lo compone |
|---|---|---|
| **Perfil Integral de Preselección** | **40%** | Currículum y evidencia 10 · Módulo psicométrico 5 · Evaluación Renaser 25 |
| **Prueba del puesto** | **30%** | El entregable, su explicación y la adaptación al cambio |
| **Simulación de trabajo** | **15%** | Cómo trabaja dentro de un entorno controlado |
| **Validación práctica** | **15%** | Lo que produce en un periodo de trabajo |

El currículum **ya no es una etapa con peso propio**: son 10 de los 40 puntos del Perfil
Integral, que se lee entero y no como tres filtros sueltos.

Cuando una etapa no aplica a un puesto, la vacante apunta a otra versión de pesos aprobada de
antemano. **Nunca se reparten pesos a mano para un candidato concreto.** Desde la `V95`, además,
la vacante puede quitar la etapa de su recorrido: entonces los pesos de su versión se reparten solos
entre las etapas que sí tiene, sin tocar la versión (RF-114).

### Las mismas etapas, con otros nombres

Renaser fijó un vocabulario en español y es el que debe aparecer en la interfaz. En
conversación el cliente todavía usa las palabras viejas.

| Como se dice aquí | Como se decía antes | Qué es |
|---|---|---|
| Perfil Integral de Preselección | Filtro de CV + Evaluación Integral | Etapas 1 y 2, juntas |
| Prueba del puesto | Challenge · Work sample | Etapa 3 |
| **Simulación de trabajo** | **Kickoff** | Etapa 4 |
| **Validación práctica** | **Trial** · Los 7 días | Etapa 5 |
| Evaluador de Estándar | **Bar Raiser** | Quien revisa que la urgencia no baje el nivel |
| Presentación realista del puesto | Realistic Job Preview | Lo que se le enseña antes de evaluarlo |
| Adecuación al puesto | Role Fit | Qué tan compatible es su evidencia con el cargo |

⚠️ **La simulación dura hasta 2 horas; la validación dura días.** Es fácil confundirlas porque
el cliente las menciona juntas. En el recorrido completo van en este orden: primero la sesión de
un solo día, después el periodo de trabajo. Desde la `V95` cada vacante puede cambiar ese orden
(RF-08b), y los números de etapa de esta tabla y de los títulos de abajo son los del recorrido
completo.

---

## Dónde trabaja una persona y dónde trabaja la máquina

Esta es la parte que más se pregunta. Hay tres categorías, y conviene no mezclarlas.

### 1 · La máquina sola, siempre

Nadie interviene en esto:

- Comprobar los requisitos objetivos indispensables al postular
- Puntuar el currículum y extraer sus afirmaciones
- Corregir las preguntas cerradas contra la clave
- Calificar las respuestas escritas con la guía de 0 a 4, y repreguntar cuando son superficiales
- Calificar el entregable de la prueba del puesto
- Detectar contradicciones y respuestas demasiado ideales
- Ordenar a todos los candidatos en grupos de prioridad, con su razón
- Controlar los cronómetros y soltar el cambio inesperado
- Registrar los tiempos durante la simulación
- Redactar las preguntas de la conversación final
- Enviar todos los avisos
- Cerrar postulaciones abandonadas

### 2 · Una persona, siempre

Aquí la inteligencia artificial no decide nunca:

| Qué | Quién |
|---|---|
| Confirmar que un candidato avanza o no avanza | Equipo de Talento |
| Confirmar una barrera crítica | Equipo de Talento o Dirección |
| Calificar la simulación de trabajo | Equipo de Talento o responsable del área |
| La conversación final de unos 15 minutos | Equipo de Talento o responsable del área |
| Completar las métricas de la validación que no se alimentaron solas | Responsable del área |
| **Decidir la contratación** | Responsable del área o Dirección |
| Publicar una versión del banco de preguntas o de los pesos | Dirección |

### 3 · Una persona, solo si hace falta

Estas no pasan siempre. Son excepciones, y son las que aparecen en la pantalla de inicio:

| Cuándo | Qué hace |
|---|---|
| Un candidato queda en **alto potencial con riesgo** | Decide si avanza y qué hay que validar |
| No está de acuerdo con una nota | La ajusta, escribiendo por qué |
| Alguien **falta a la simulación** | Le da otra fecha o cierra su postulación |
| La decisión sale **ámbar** | Pide una evidencia dirigida |
| Se cierra la convocatoria con gente a mitad | Decide uno por uno: seguir, parar o al Radar. Quien seguía sin entregar el Perfil Integral se cierra solo (`V78`) |

### La forma que tiene esto

Con 100 postulantes, en números aproximados:

```
100 postulan
      |   ~8 no cumplen un requisito objetivo -> se cierran solas
 92 pasan al Perfil Integral
      |
      |   la IA califica a los 92 y los ordena:
      |
      |     Alta prioridad ................ 12  -> se revisan uno por uno
      |     Alto potencial con riesgo ......  8  -> se revisan uno por uno
      |     No priorizados ................ 62  -> se confirman en bloque
      |     Incompatibilidad objetiva ..... 10  -> se confirman en bloque
      v
 20 siguen a la prueba del puesto
      |   la IA califica y vuelve a ordenar
      v
 12 llegan a la simulacion    ---> una persona califica 12 y conversa con 12
      v
  3 llegan a la validacion    ---> el jefe completa lo que falte de 3
      v
  3 decisiones                ---> el jefe o Direccion deciden 3
```

Los números son un ejemplo, no una promesa. Pero la forma es la real: **de 100 postulantes, una
persona mira a unos 20 uno por uno y despacha a los otros 72 en dos confirmaciones por lote.**

Esto cumple las metas de automatización que fijó Renaser: 90–95% en la primera etapa, 95–100%
en la segunda, 80–95% en la tercera y 70–90% en la simulación.

**Ningún candidato queda sin procesar.** La diferencia con un filtro es que aquí todos reciben
una calificación y una razón explicable, incluso los que no se priorizan.

---

# 1. Solicitud de Talento

**RF-01** Toda vacante debe colgar de una Solicitud de Talento. No se puede publicar una
vacante suelta.

**RF-02** Una solicitud nace de dos sitios:

| Entrada | Cuándo | Qué hace el sistema |
|---|---|---|
| **La pide una persona** | Dirección, Talento o un responsable autorizado sabe que necesita contratar | Registra la solicitud. No la bloquea por no haber sido «descubierta», pero le exige responder lo mismo |
| **La detecta RENASER OS** | Los datos muestran sobrecarga, retrasos, pérdida de calidad o crecimiento planificado | Analiza si se puede eliminar, simplificar, automatizar o redistribuir. Si queda brecha, recomienda la solicitud |

**RF-03** La solicitud responde como mínimo: qué resultado falta, por qué se necesita la
persona, qué ocurre si no se contrata, cuándo se requiere, y qué parte podría eliminarse,
automatizarse o redistribuirse.

**RF-04** Una solicitud se marca **normal, prioritaria o urgente**. La urgencia cambia
prioridades y plazos internos, pero **no elimina ningún requisito ni la trazabilidad**.

**RF-05** La solicitud define internamente: resultado principal del cargo, entre 3 y 5
resultados esperados, indicadores de desempeño, nivel, familia de trabajo, capacidades
indispensables, capacidades aprendibles, modalidad, horario, compensación cuando corresponda, y
quién es el responsable de contratar.

**RF-06** Cuando la detecta el sistema, se guarda la evidencia que originó la recomendación:
carga, retrasos, indicadores, tareas, capacidad o retrabajo.

**RF-07** Los resultados e indicadores internos **no se publican necesariamente** con cifras
exactas. El responsable decide qué se muestra en la convocatoria pública y qué se revela
durante la preselección.

---

# 2. Vacantes

**RF-08** Cada vacante define: puesto, **nivel**, **familia de trabajo**, descripción,
requisitos, qué prueba se aplica, qué plantilla de evaluación usa y qué versión de pesos rige.

Los tres niveles son:

| Nivel | Qué responde |
|---|---|
| Dirección | Convertir estrategia, personas y recursos en resultados de empresa o unidad |
| Coordinación / Supervisión | Convertir planes en ejecución controlada y elevar el desempeño de personas y procesos |
| Operación / Ejecución | Producir entregables con calidad, velocidad, autonomía y comunicación |

Las siete familias son: Dirección/Negocio, Operaciones/Control, Crecimiento/Ventas,
Tecnología/Producto, Creativo/Experiencia, Talento/Personas y Seguridad crítica.

**RF-08b** **Cada vacante tiene su propio recorrido de etapas** (25/11/2026, `V95`). Hasta esa
fecha toda vacante recorría las mismas cinco, en el mismo orden.

- **El Perfil Integral es fijo y va siempre primero.** La prueba del puesto, la simulación de
  trabajo, la validación práctica y la decisión son opcionales y se pueden reordenar, salvo la
  decisión, que si está va siempre la última (04/12/2026, `V98`): en medio decidiría con notas a
  medias. Cada etapa
  lleva una explicación corta, que Talento lee junto a su nombre al configurar la vacante.
- **Una vacante nueva nace con Perfil Integral → Prueba del puesto → Decisión.** Las que ya
  existían quedaron con las cinco, en el orden de siempre: nadie en proceso notó el cambio.
- **Se elige en la configuración de la vacante, en el bloque «Etapas de esta vacante»**, y cada
  cambio se guarda en el acto. Lo cambia quien elige qué responderá quien postule, con el mismo
  permiso y con auditoría.
- **El primer postulante lo fija.** Con al menos una postulación, de cualquier estado, las etapas
  ya no cambian, y tampoco en una vacante cerrada o archivada.
- **Todo sigue el recorrido de la vacante:** la etapa siguiente de cada candidato, el pase
  automático, lo que exige publicar (RF-73), el reparto de los pesos (RF-114), lo que ve el
  candidato en su portal y por WhatsApp, y en el panel las pestañas del ranking, la ficha, el
  Excel y los informes. Los números de etapa de las secciones 5 a 8 son los del recorrido
  completo; en el portal, cada pantalla lleva el de su posición en el recorrido de su vacante.
- **Una vacante sin decisión** termina en el «por confirmar» de su última etapa: no hay semáforo
  y una persona contrata o descarta desde la ficha. Nadie se contrata sin que una persona lo
  confirme.

**RF-09** Una vacante se cierra de tres formas: **con fecha** de inicio y cierre, **hasta cubrir
un número de plazas**, o **permanente** para alimentar el Radar de Talento.

> **Implementado de otra manera** (10/11/2026, `V78`): son **dos** formas. **Permanente**, la de
> por defecto, la cierra alguien del equipo; **Fecha límite** se cierra sola ese día a las 23:59 de
> Lima, con el sistema como autor. «Hasta cubrir plazas» se retiró y las vacantes que lo tenían
> pasaron a Permanente. Lo decidió el usuario el 20/10/2026, junto con que el Perfil Integral dure
> hasta el cierre (RF-14). Ver [Estados de la postulación](03-ESTADOS-POSTULACION.md), «Se cierra
> la convocatoria».

**RF-10** El nivel y la familia deciden qué preguntas responde el candidato. Los bancos
disponibles son 90 preguntas para Dirección, 60 para Supervisión y 50 para Ejecución, más el
banco de alineación personal.

**RF-11** Al crear la vacante, el responsable elige una plantilla de prueba y una plantilla de
evaluación ya cargadas, y puede crear una variante propia de esa vacante **sin alterar las
plantillas publicadas**.

**RF-12** La vacante pública incluye: puesto, propósito, responsabilidades, capacidades
esperadas, requisitos indispensables, modalidad, horario, ubicación —desde el 25/09/2026, **la
ciudad elegida del mismo catálogo que la del candidato** y, aparte, una zona o referencia
opcional escrita a mano—, cultura de trabajo, y **la
remuneración, que se declara de una de tres formas** (ver «El sueldo, y el trato que lo
acompaña»). Publicarla o no **no es solo una decisión de presentación**: es lo que decide si a
quien postula se le exige declarar cuánto quiere ganar.

**RF-13** La vacante pública **nunca** expone claves de evaluación, pesos, preguntas,
indicadores confidenciales ni puntuaciones mínimas internas.

**RF-14** Cerrar una vacante **detiene las postulaciones nuevas pero no cierra las que están en
marcha**. El equipo decide candidato por candidato: continuar, detener, o mandar al Radar
cuando hay consentimiento válido. **Eliminar** una vacante mal creada es otra acción y sí cierra
a quienes siguen en carrera (RF-14d).

> **Con una excepción desde el 10/11/2026 (`V78`), por decisión del usuario:** el Perfil Integral
> ya no vence a los 14 días de postular, sino cuando la vacante se cierra, a mano o por su fecha
> límite. Al cerrarse, la evaluación sin entregar vence y la postulación que seguía esperándola
> (`PERFIL_TURNO_CANDIDATO`) se cierra con `PLAZO_VENCIDO` y los avisos de siempre. Quien ya
> entregó o está en otra etapa sigue como dice el requisito.

**RF-14b** **Una vacante en borrador o publicada se corrige desde la lista del panel**
(19/09/2026), con el mismo formulario con que se creó. Una cerrada no se edita. La solicitud y el
puesto no se cambian: el puesto decide el nivel y la familia de la evaluación, y para cambiarlo se
crea otra vacante. Si la vacante está publicada y cambió algo que ve quien postula —título,
descripción, propósito, responsabilidades, requisitos, modalidad, horario, ciudad, zona o sueldo—,
cada postulante **en carrera** recibe **un solo aviso en la campana de su portal, sin correo**, con
lo que cambió. En carrera es toda postulación que no esté contratada, cerrada ni en «no
continúa». Lo interno —responsable, forma de cierre y fecha de cierre (las plazas ya no, desde
la `V78`)— se guarda sin avisar a nadie. Cada campo cambiado queda en la auditoría con su valor de antes y el nuevo.
**Guardar sin cambios**, o solo con espacios de más al principio o al final, **no guarda ni
avisa nada**.

**RF-14c** **Una vacante `CERRADA` y sin nadie en carrera se archiva** (21/09/2026): sale de la
lista de todos los días del panel —también de sus búsquedas, filtros y páginas— y se consulta en
«Vacantes archivadas». **Archivar no es un estado nuevo ni una decisión sobre nadie**: la vacante
sigue `CERRADA`, sus postulaciones quedan como estaban, no se libera la solicitud de talento y no
se avisa a ningún candidato, que sigue viendo su proceso igual en el portal. Si queda alguien en
carrera —la misma definición del RF-14b— no se archiva: hay que decidir a esas personas antes, y
archivar **nunca cierra la vacante de rebote**. **Es reversible**: desarchivar la devuelve a la
lista, `CERRADA`, sin reabrir ninguna postulación (RF-14). Una archivada **se lee entera**
—postulantes, etapas, ranking, fichas, historial y descargas, según los permisos de cada quien— y
**no se mueve**: no se edita, no se cambia el sueldo, no se publica, no se reconfigura y no se
mueve ni reabre ninguna postulación. Archivar y desarchivar quedan en la auditoría con persona y
fecha.

**RF-14d** **Una vacante que no debió existir se elimina por borrado lógico** (21/09/2026), esté
en borrador, publicada, cerrada o archivada, sin archivarla antes. Es excepcional: permiso propio
(`eliminar_vacante`), **motivo escrito obligatorio** —vacío o solo espacios no vale— y un modal
que cuenta las consecuencias antes de confirmar; abrirlo, cancelarlo o cerrarlo no cambia nada.
Al confirmar, **en una sola transacción**: cada postulación en carrera —la definición del
RF-14b— pasa a `CERRADA` con el motivo «vacante eliminada», como decisión de una persona y **sin
correo**; la vacante queda marcada como eliminada, con fecha, persona y motivo en la auditoría; y
la solicitud que la respaldaba vuelve a `ABIERTA` para poder respaldar la vacante correcta. Si
algo de eso falla, no se aplica nada. Después, cada postulación cerrada recibe en la campana de su
portal un aviso **sin enlace**: «Se retiró la vacante «{título}»» / «La empresa retiró esta
vacante y tu postulación quedó cerrada. No tienes que hacer nada». Un aviso que falla no deshace
la eliminación, y el panel dice por separado cuántas postulaciones se cerraron y cuántos avisos
salieron de verdad. Las postulaciones ya terminadas no cambian ni reciben aviso. Cerrar por
eliminación libera lo mismo que un cierre manual, incluida una sesión de simulación reservada;
hoy el cierre manual no suelta esa plaza y la eliminación tampoco (ver [Defectos
conocidos](DEFECTOS-CONOCIDOS.md), §11).

**No se borra ninguna fila, pero para el sistema la vacante deja de existir**: consultarla desde
el panel responde 404; no sale en la lista habitual, en Archivadas ni en su contador, en el
tablón, en «Mis procesos», en los rankings, en las exportaciones ni en la selección de vacantes de
las sesiones de simulación; en el portal, su detalle público y sus procesos dicen «Esta vacante ya
no está disponible», y lo mismo su evaluación, su cuestionario técnico, su prueba del puesto y las
fechas de su simulación, también si el candidato las tenía abiertas: lo que empiece, responda,
suba o entregue ahí ya no se guarda; rechaza postulaciones nuevas, y ningún proceso automático
—vencimientos, pase automático, calificación— la procesa. Tampoco se edita, se cambia el sueldo,
se publica, se reconfigura, se archiva ni se desarchiva, ni se escribe nada sobre sus
postulaciones —notas, plazos, currículum, contacto, enlace de acceso, simulación, validación o
decisión—, aunque el formulario se hubiera abierto antes. La ficha de esas postulaciones, su
prueba y su plazo siguen consultables por su id, sin escritura (decisión del 22/09/2026). Los
avisos antiguos de la campana que apuntaban a ella se conservan, sin enlace. Repetir la
eliminación responde 404 sin volver a cerrar, auditar ni avisar. **No se restaura desde el
panel**: solo soporte, directamente en la base. Su título se puede reutilizar, y el borrado de
datos personales sigue alcanzando sus postulaciones. Para conservar un proceso consultable se
archiva (RF-14c); no se elimina.

**RF-15** El sistema permite varias vacantes abiertas a la vez.

**RF-16** Los requisitos objetivos indispensables se configuran por vacante antes de publicarla.
Son lo único que puede detener una postulación sin que intervenga una persona, y se guarda la
regla exacta que se aplicó.

**RF-16a** (diciembre de 2026) Quien puede mover postulaciones de una vacante puede **reabrir** la
de alguien que quedó fuera por no marcar un requisito indispensable, con un motivo obligatorio,
mientras la vacante siga publicada. La postulación sigue como si hubiera cumplido al postular y el
candidato recibe un correo. Ningún otro cierre se reabre.

---

# 3. Radar de Talento

⚠️ **Se modela ahora y se construye después.** Las tablas quedan previstas para que añadirlo no
obligue a rehacer nada, pero no hay pantallas en la primera versión.

**RF-17** Existe un Radar de Talento independiente de las vacantes activas.

**RF-18** El Radar recibe: candidatos de procesos anteriores que aceptaron futuras
oportunidades, referidos, prospectos añadidos a mano y candidatos de convocatorias permanentes.

**RF-19** De cada persona del Radar se guarda: capacidades, evidencia, fuente, familias y roles
compatibles, nivel estimado, disponibilidad e interés, historial de contacto, última evaluación
vigente y su consentimiento para futuros contactos.

**RF-20** Antes de publicar una vacante, el sistema muestra los candidatos del Radar que podrían
encajar, **sin impedir que se publique**.

---

# 4. Portal del candidato

**RF-21** Cualquier persona puede ver las vacantes abiertas sin registrarse. Desde el
25/09/2026 también **buscarlas**: escribir lo que busca, filtrar por ciudad, modalidad, fecha de
publicación y, si hay más de una, empresa, y ordenarlas por relevancia o por las más recientes.

**RF-22** Para postular hay que crear una cuenta. Los candidatos no son usuarios de RENASER OS:
su cuenta vive en este sistema.

Al crearla se pide **dónde vive**, y es obligatorio. Se elige de una lista cerrada —las 196
provincias del Perú, más «Fuera del Perú»—, nunca se escribe a mano: quien contrata filtra la
tanda por ciudad, y «Lima», «lima» y «Lima Cercado» escritos a mano son la misma ciudad y tres
filtros distintos. Se pregunta **una sola vez** y **a quien ya tenía cuenta no se le pide
nunca**: esos se quedan sin ciudad, que es un estado normal —siguen saliendo en la tanda, sin ese
dato—. La lista llega hasta la provincia: el distrito no se pregunta, y hoy tampoco existe en el
catálogo.

Desde el 13/10/2026 se pide también **el celular**, obligatorio: nueve cifras que empiezan por 9,
o el número completo con su prefijo si es de otro país. Es el número desde el que el candidato
puede escribir al bot de WhatsApp de Renaser para saber cómo va su proceso. Se cambia en «Mi
cuenta», y cambiarlo cierra lo que estuviera vinculado al anterior. A quien ya tenía cuenta no se
le exige: se le pide solo si quiere recibir sus novedades por WhatsApp.

**RF-23** El candidato ve en todo momento su etapa actual, qué le falta, la fecha límite cuando
exista y cuánto tiempo le tomará lo siguiente.

**RF-24** Todas las evaluaciones se responden **dentro del portal**. El correo solo avisa que
hay algo pendiente; nunca contiene las preguntas.

**RF-25** El candidato puede postular a varias vacantes. Cada postulación tiene su propio
estado, su propia versión de criterios y su propio proceso.

**RF-26** El portal del candidato está **aislado** de los datos internos y de los demás
candidatos. Nunca sabe cuántos hay ni quiénes son.

## Antes de empezar a evaluarse

**RF-27** Antes de la evaluación, el candidato ve dos cosas: la **Ficha Real del Puesto** y el
documento de **Aceptación del Proceso**.

**RF-28** La Ficha Real del Puesto explica qué se espera del cargo, responsabilidades, forma de
trabajo, nivel de autonomía, modalidad, horario, herramientas, cómo se medirá su trabajo y las
etapas del proceso. Puede dar más detalle que la convocatoria pública.

**RF-29** La aceptación informa como mínimo: etapas, tiempos aproximados, que participan agentes
de inteligencia artificial, tratamiento de datos, uso de sus entregables, confidencialidad,
cuánto tiempo se conservan sus datos y sus derechos de retiro y actualización.

**RF-29b** El texto dice también **quién más ve los datos y que salen del Perú** (14/09/2026):
las empresas a cuyas vacantes postula, cada una con su permiso aparte, y los proveedores que
prestan el servicio por encargo de Renaser —nombrados uno a uno, con lo que recibe cada uno—.
Todos están fuera del país, así que se consiente además el flujo transfronterizo que regula el
artículo 15 de la Ley 29733.

**RF-29c** El texto dice **qué ocurre sin que intervenga una persona** (14/09/2026). Hasta esa
fecha prometía que ninguna decisión se tomaba automáticamente, y **eso era falso**. Ahora dice que
ninguna nota contrata ni descarta por sí sola —quien decide es siempre una persona de la
empresa— y enumera las tres cosas que sí pasan solas. Hasta el 12/10/2026 ninguna dependía de una
nota; **desde la `V72` (texto `PLATAFORMA` 1.1) la tercera sí, y nunca para descartar**:

1. Se cierra la postulación al postular, si el propio candidato declara que no cumple un
   requisito indispensable de la vacante (RF-16).
2. Se cierra el proceso cuando se acaba el plazo que tenía para responder una evaluación o una
   prueba. Lo vigila un sondeo que corre cada 60 segundos y **no tiene interruptor**.
3. Se pasa a la etapa siguiente sin esperar a nadie, en las vacantes que encendieron «calificar
   y avanzar sola», si la nota del Perfil Integral llega a la mínima que fijó la vacante; si no
   llega, una persona revisa el caso (ver [Estados de la postulación](03-ESTADOS-POSTULACION.md),
   «La nota mínima»). Quien firmó la 1.0 sigue ligado a ella.

En cualquiera de las tres, el candidato puede escribir y pedir que una persona lo revise.

**RF-30** **Son tres consentimientos separados, y se firman en dos momentos distintos**
(14/09/2026). Antes eran dos, y el de la cuenta usaba por descuido el texto de una vacante: quien
se registraba aceptaba un papel que hablaba de «esta vacante» cuando todavía no había ninguna, y
si luego postulaba a una vacante de Renaser firmaba dos veces el mismo texto.

| Permiso | Con quién se firma | Cuándo | ¿Obligatorio? |
|---|---|---|---|
| **De la plataforma** | Con Renaser | Al crear la cuenta, marcando una casilla | Sí: sin él no hay cuenta |
| **Del proceso** | Con **la empresa** que publica la vacante | Al postular, uno por postulación | Sí: sin él no hay postulación |
| **De futuros contactos** | Con Renaser | Al crear la cuenta, marcando una casilla | No, y **nunca se da por supuesto** |

Desde el 13/10/2026 hay un cuarto, **opcional y aparte de estos tres**: el de WhatsApp, con
Renaser, que se da al pulsar «Escribir por WhatsApp» mientras se espera, uno por postulación, para
recibir por ahí las novedades de ese proceso. Solo lo ofrecen las vacantes de Renaser mientras
dure la beta. Desde el 24/11/2026 (`V92`) se da **una sola vez para toda la cuenta**, al encender
WhatsApp en los ajustes de avisos del portal, y vale para todos sus procesos, los de hoy y los que
vengan.

**El contenido pesado vive en el de la plataforma**: la cuenta, el perfil, la inteligencia
artificial, las empresas de fuera que tratan los datos, la salida de datos del país, el plazo de
conservación y los derechos. El del proceso dice lo único que es de cada empresa —que **ella**
decide sobre esa postulación— y por eso es corto: repetir lo técnico empresa por empresa es lo
que hacía firmar dos veces lo mismo.

**RF-30b** **El texto del proceso es uno solo para todas las empresas** (14/09/2026), con un
hueco donde va el nombre de quien publica la vacante, que se pone al leerlo. Antes había uno por
empresa y lo único que cambiaba eran las tres palabras de su razón social: corregir una coma
obligaba a republicar empresa por empresa, y una empresa nueva no podía recibir candidatos hasta
publicar el suyo, cosa que nadie hacía bien —publicaban la copia de Renaser, que ni las
nombraba—.

Los tres textos son de la plataforma, que es quien los mantiene. **Ninguna empresa puede publicar
ninguno**, dar de alta una empresa no le copia ninguno, y **publicar una vacante ya no exige
tener texto propio**. Con todo, lo que se firma sigue siendo un permiso **con esa empresa**: el
texto lleva su nombre y queda amarrado a esa postulación.

**RF-30c** **Se guarda el texto tal como lo leyó la persona** (14/09/2026), con el nombre de la
empresa ya puesto, y no solo a qué versión apunta. Con el hueco, dos candidatos de dos empresas
firman la misma versión y han leído cosas distintas, y lo que sostiene la prueba ante la
autoridad es lo que leyó cada uno. Por lo mismo, **con qué empresa se firmó lo dicen la
postulación y ese texto**, nunca de quién es la versión firmada.

**RF-31** El registro de aceptación guarda: usuario autenticado, nombre registrado, versión del
texto aceptado, fecha y hora, dirección desde donde se aceptó, identificador de sesión y huella
del documento. La evidencia se puede exportar.

**RF-32** La aceptación electrónica **no sustituye** las obligaciones legales que correspondan
si la validación práctica implica trabajo real. Los textos legales y la forma exacta de firma
los aprueba el responsable legal antes de producción.

⚠️ **Sigue sin cumplirse, y es lo que falta.** Los textos cargados el 14/09/2026 **no están
aprobados por ningún abogado**. Lo que cambió es que ya no les falta información.

Y con ellos van tres cosas más que esperan ese mismo visto bueno:

1. **La forma de firma del permiso de la vacante cambió** (15/09/2026). En la pantalla de
   postular ya no hay casilla: encima del botón se dice quién va a recibir la candidatura y se
   enlaza el texto entero, y enviarla es el acto. Se pasa de «consentimiento expreso por casilla»
   a «consentimiento por acto inequívoco», que son dos figuras distintas y las dos defendibles.
   **La constancia no se retiró**: la firma se sigue guardando con el texto, la fecha y la
   dirección, y el sistema sigue exigiendo el dato.
2. **Quien creó su cuenta antes del 14/09 nunca firmó el texto nuevo.** No se tocan las
   aceptaciones ya hechas, que es precisamente lo que las hace valer, y no existe ningún
   mecanismo de re-aceptación: esa gente sigue amparada por un texto que no nombra a los
   proveedores ni dice que sus datos salen del país. Qué hacer con ellos es una decisión de
   producto sin tomar.
3. **La explicación junto a la casilla del registro se acortó a una línea** (15/09/2026, decisión
   de producto). Antes nombraba ahí mismo la inteligencia artificial y los proveedores de fuera
   del Perú, que es la primera capa del aviso por capas. Al quitarla, **todo el peso informativo
   recae en el enlace a la política de privacidad**: si ese enlace se rompe o el documento se
   recorta, el consentimiento deja de estar informado aunque la casilla siga ahí.

Ver [BORRADOR-CONSENTIMIENTO-v1.1.md](BORRADOR-CONSENTIMIENTO-v1.1.md).

## Conservación de datos

**RF-33** El periodo de conservación se configura según la política aprobada. **No se escribe un
número de meses en el código.**

**RF-34** Al vencer el periodo, el sistema ejecuta la política definida: eliminar, anonimizar o
pedir que renueve el consentimiento.

⚠️ **Lo que hoy hace de verdad es más estrecho que RF-34, y el texto legal lo dice así**
(14/09/2026). De las tres acciones previstas solo ocurre una —**eliminar**— y solo sobre el
perfil: un barrido nocturno borra el perfil de quien lleve 24 meses sin postular y sin tocarlo.
**La persona, el usuario, las postulaciones y lo que respondió en ellas se conservan mientras
haya cuenta**, porque sostienen decisiones ya tomadas. Y el plazo que manda es **el más largo de
todas las organizaciones**, no el de cada una: el perfil es de la persona y es transversal, así
que ante dos plazos distintos gana el más conservador. No es «se borra todo a los 24 meses», y
la documentación no debe resumirlo así.

**RF-35** El candidato puede retirar el consentimiento de futuras oportunidades sin que eso
afecte a los registros que haya obligación de conservar.

---

# 5. Etapas 1 y 2 — Perfil Integral de Preselección (40%)

El currículum, el módulo psicométrico y la evaluación **no son tres filtros aislados**. Para
todos los que cumplen los requisitos objetivos se genera un Perfil Integral que se lee entero.

| Componente | Peso | Estado |
|---|---|---|
| Currículum y evidencia | 10% | Operativo |
| Módulo psicométrico propio | 5% | Experimental y versionado |
| Evaluación Renaser: banco por nivel y familia, más alineación personal | 25% | Operativo |
| **Total** | **40%** | Se interpreta en conjunto |

**RF-36** El reparto interno 10 / 5 / 25 es configurable por versión y **solo cambia creando una
versión nueva aprobada**. Nunca cambia hacia atrás.

**RF-37** Mientras el módulo psicométrico no exista, su 5% se reparte entre los otros dos. El
día que exista, se conecta sin rehacer nada.

**RF-38** Mientras el módulo psicométrico no esté calibrado **no puede frenar a nadie por sí
solo** ni ser la única razón para no avanzar.

**RF-39** El sistema debe admitir en el futuro instrumentos psicométricos externos sin cambiar
el flujo ni el modelo de datos.

## El currículum

**RF-40** El candidato sube su currículum y puede agregar portafolio, repositorio, productos,
publicaciones u otras evidencias.

**RF-41** Antes de que la IA lea el currículum, el sistema **oculta foto, edad, sexo, estado
civil** y cualquier otro dato marcado como no utilizable para puntuar. Se guarda cuál de las dos
versiones se envió, para poder demostrar que la regla se cumplió.

> **La edad se tapa; los años de experiencia, no** (decisión del 16/11/2026, construida el
> 17/11/2026). Toda cifra seguida de «años» se tapa, salvo una lista corta de formas que son años
> de trabajo, en la misma línea: «de experiencia», «de trayectoria» o «de servicio» justo detrás,
> que se ven siempre; y, si delante no hay una señal de edad, «durante» o «más de» delante, o
> detrás «de labor», «en el cargo», «en el puesto», «en el área», «en el rubro», «en el sector»,
> «en» y un área de una lista fija, «como» y un cargo de una lista fija, o un gerundio de trabajo
> de una lista fija. Una señal de edad delante tapa siempre: «Tengo», «Cumplo» o «Edad» —con
> cualquier signo, «aprox.» o «más de» en medio—, una palabra y «de» («Alumna de 20 años»), un
> nombre y una coma («Juan Pérez, 34 años») o la cifra sola en su línea. Ante la duda, se tapa.
>
> **Limitación conocida**, aceptada el mismo día: pasan «Juan Pérez, más de 30 años», «Tengo poco
> más de 30 años», «Mujer de unos 34 años» o «de casi 34 años», un nombre seguido de «-», «·» o «|»,
> «más de 30 años» sola en su línea, «con 34 años», una «ñ» escrita con la tilde suelta y «34
> añosEn». Como segunda capa, cada llamada a la IA le pide ignorar la edad, el sexo, el estado
> civil, los hijos y la nacionalidad, con una regla fija que la instrucción editable no puede
> quitar. Y un texto de la IA que trae la marca `[DATO NO UTILIZABLE]` no se enseña en el panel ni
> en los informes. El detalle, en [Calificación con IA](CALIFICACION-CON-IA.md), «La edad se tapa;
> los años de experiencia, no», y en [Defectos conocidos](DEFECTOS-CONOCIDOS.md), n.º 21.

**RF-42** El equipo sí ve el currículum completo cuando lo abre.

**RF-43** La IA lo puntúa sobre 100 con ocho criterios, cuyo peso cambia según el nivel:

| Criterio | Dirección | Coordinación / Supervisión | Operación / Ejecución |
|---|---|---|---|
| Resultados demostrables | 25 | 20 | 20 |
| Complejidad y alcance | 15 | 10 | 5 |
| Sistemas o procesos creados | 15 | 15 | 10 |
| Desarrollo de personas | 15 | 15 | 0 |
| Velocidad de aprendizaje | 10 | 10 | 15 |
| Iniciativa o creación | 5 | 10 | 10 |
| Habilidades del puesto | 5 | 10 | 25 |
| Calidad de la evidencia | 10 | 10 | 15 |

Ese puntaje es **interno, explicable y versionado**, y aporta 10 de los 40 puntos del Perfil
Integral.

**RF-43b** **Cada vacante puede buscar además lo suyo en el CV** (13/11/2026): al crearla o
editarla, el equipo escribe en «Qué buscar en el CV» hasta seis cosas concretas, y la IA dice de
cada persona si **lo tiene**, con la frase del CV que lo prueba, si **lo menciona** sin detalle o
si **no aparece**. Lo buscado entra **dentro** de la nota del CV con el peso que fija la versión de
pesos de la vacante (25 % por defecto, de 0 a 50); el peso del CV en el Perfil Integral no cambia.
Las líneas son **privadas**: el candidato no las ve nunca. No se puede buscar nada que no sirva
para elegir a nadie —la edad, el sexo, el estado civil, los hijos, la salud, la religión o el
origen—, aunque sí los documentos que pide la ley para el puesto. Cambiar las líneas con
candidatos dentro vuelve a buscar en todos los CV, tras confirmarlo, sin mover a nadie de etapa.

**RF-44** La antigüedad no da puntos por sí sola.

**RF-45** Cada afirmación del currículum se clasifica en una de cuatro: **demostrada**,
**declarada sin verificar**, **contradicha** o **falta información**. «No verificado» nunca
equivale a mentira: es algo que hay que repreguntar.

**RF-46** El currículum **no descarta a nadie**. Todos los que pasan los requisitos objetivos
llegan al Perfil Integral.

## El banco no es el examen

**RF-47** Los bancos son repositorios de preguntas, **no cuestionarios que se apliquen enteros**.

**RF-48** Cada vacante genera su propia versión de evaluación, con preguntas elegidas por nivel,
familia de trabajo, capacidades críticas, la plantilla de esa vacante y preguntas de
verificación sacadas del currículum cuando haga falta.

**RF-48b** **Cada vacante elige de dónde salen sus preguntas** (30/09/2026): «Preguntas propias de
esta vacante», «El banco de la empresa para su nivel» o «Sin evaluación». Las propias las escribe
la empresa en el panel, para esa vacante, agrupadas en criterios con nombre que suman 100 puntos;
puede copiarlas de otra vacante suya o pedir a la IA que proponga lo que falta, y nada de lo que
propone entra sin que una persona lo agregue. **Toda vacante nueva nace con las propias**, también
en RENASER; el banco del nivel se elige a mano y solo se ofrece si la empresa tiene uno **suyo**
publicado para ese nivel: el de RENASER ya no se presta a las vacantes nuevas de otras empresas,
y las que ya lo rendían lo conservan. Con preguntas propias, la vacante no se publica hasta
tenerlas publicadas. **Desde la primera postulación no cambian ni el origen ni la versión**
(RF-138); lo único que se toca con gente dentro son los puntos —se recalcula a todos al
instante— y las instrucciones para la IA —se vuelve a calificar a todos—.

**RF-49** La duración objetivo es: **40–50 minutos** en Dirección, **35–45** en Coordinación y
**25–35** en Ejecución. Si la configuración pasa de 60 minutos, el sistema **avisa antes de
publicarla**.

**RF-50** Quien crea la convocatoria fija **hasta cuándo se puede empezar y hasta cuándo se
puede terminar** la evaluación.

**RF-51** Las preguntas y sus opciones se muestran en orden aleatorio dentro de los límites de
la plantilla, distinto para cada candidato, y el sistema guarda ese orden para poder reproducir
el examen exacto.

**RF-52** Cada respuesta se guarda al momento. Si se corta la conexión, retoma donde quedó.

**RF-52b** **Lo escrito queda a salvo en el mismo momento en que se escribe** (16/09/2026), y
sale hacia el servidor poco después. Hasta esa fecha se ponía a salvo con retraso, y entre la
última tecla y ese momento cabía un clic en «Siguiente»: cuando llegaba el turno de guardar, la
pantalla ya estaba en otra pregunta y ese texto se descartaba sin dejar rastro —ni se mandaba,
ni se reintentaba, ni figuraba como pendiente—, así que el candidato llegaba al final con
«9 de 18 respondidas» y sin forma de saber cuál faltaba. Tres cosas más, que valen para las tres
pantallas donde alguien escribe —la evaluación, el cuestionario técnico y la prueba del puesto—:

- **Cerrar la pestaña ya no cuesta una respuesta.** Lo que aún no ha llegado al servidor queda
  anotado en el propio navegador y sale solo al volver a abrir el examen, así que apagar el
  portátil o que el móvil mate la página en segundo plano no borra nada. Lo anotado **caduca a
  las 24 horas**: reaparecer con una respuesta de anteayer sería peor que perderla. Se reintenta
  solo, esperando cada vez un poco más, y se deja de insistir cuando el servidor contesta algo
  que no se arregla esperando.
- **Cómo va el guardado se dice en una línea debajo del recuadro**, y solo ahí: «Guardando…»,
  «Respuesta guardada», «Sin responder», «Sin terminar», y «No se pudo guardar» cuando de verdad
  no se pudo. Ninguna mueve nada de sitio. Desaparecieron los dos avisos rojos que había: el que
  contaba cuántas respuestas quedaban sin guardar —una avería nuestra contada a quien no puede
  hacer nada con ella, y que además descuadraba la pantalla al aparecer— y el que le decía «hay
  que escribir una respuesta» a quien estaba escribiendo una.
- **Entregar manda lo que quede y espera.** Antes el botón se bloqueaba mientras algo no hubiera
  llegado, y había que esperar a que un aviso desapareciera solo. Ahora se intenta en el
  momento; si no lo consigue, la entrega se para y lo dice ahí mismo, no antes.

**RF-52c** **Vaciar el recuadro es dejar la pregunta sin responder, no un error** (16/09/2026), y
la respuesta se borra de verdad. Hasta esa fecha se rechazaba, y el rechazo dejaba **el texto
anterior guardado**: la pantalla decía «vacía», el sistema la contaba como respondida, y no había
forma de cuadrar las dos cifras. Vale para las tres pantallas donde alguien escribe. En la
evaluación y en el cuestionario técnico **nada se pierde en silencio**, porque entregar se sigue
rechazando mientras falte una respuesta: una borrada sin querer se ve antes de entregar, no
después. En la prueba del puesto el sistema no exige las preguntas —solo los entregables
obligatorios—, así que ahí **se avisa en vez de impedir**: antes de confirmar la entrega se dice
cuántas preguntas van en blanco, y se puede entregar igual, porque en una prueba cuyo peso está
en el entregable dejar una sin responder puede ser una decisión y no un descuido.

> ⚠️ **Con una excepción: las preguntas que se responden con varias piezas a la vez** —ordenar
> una secuencia, rellenar los campos de un caso, marcar una matriz— **no se borran al vaciarlas**.
> Ahí una respuesta a medio armar no se distingue de una que se está reordenando, y lo que
> comprueba su forma existe justamente para que algo mal armado no acabe convertido en una nota.
> Hoy no se nota, porque la pantalla ni siquiera manda una de esas a medias.

**RF-53** El candidato **nunca** ve claves, puntajes por opción, nombres internos de dimensiones
ni la lógica de cálculo.

> **Y en la prueba del puesto, antes de empezar, tampoco ve su contenido** (decisión del usuario
> del 10/10/2026). Hasta pulsar «Empezar» no le llegan las preguntas ni sus opciones, el caso, los
> materiales, la consigna en PDF ni el detalle de los entregables: el caso se lee dentro del reloj.
> Sí sabe el tiempo, la fecha límite, cuántas preguntas son, las herramientas permitidas y qué
> archivos habrá que entregar. El correo de la prueba tampoco lleva el enunciado. Vale para la
> prueba del editor y para la de plantilla; el detalle, en [Prueba del puesto](PRUEBA-DEL-PUESTO.md),
> «Nada antes del reloj».

## Tipos de pregunta

**RF-54** Hay cinco tipos y cada uno se corrige distinto:

| Tipo | Cómo se corrige | ¿Suma nota? |
|---|---|---|
| Elección forzada de estilo | No hay respuesta correcta; dibuja un perfil de tradeoffs | **No.** No puede ser filtro |
| Situación con opciones | Contra una clave versionada, de 0 a 4 | Sí |
| Caso real conductual | La IA con rúbrica de 0 a 4, y puede repreguntar por evidencia | Sí |
| Microcaso | Rúbrica por dimensiones | Sí |
| Consistencia | Compara respuestas relacionadas | Genera alertas, no descarta |

**RF-55** Las respuestas abiertas se califican de 0 a 4 con esta guía:

| Puntos | Cuándo |
|---|---|
| 0 | No da un caso, responde en abstracto o evade |
| 1 | Cuenta un caso pero fue pasivo, sin contribución propia clara |
| 2 | Hubo acción clara, pero poca medición, evidencia o aprendizaje |
| 3 | Actuó por iniciativa, con criterio y resultado verificable |
| 4 | Anticipó, priorizó, comunicó, actuó, midió y convirtió el aprendizaje en sistema |

**RF-55b** **Las preguntas propias de una vacante se califican en puntos** (30/09/2026). Hay
cuatro tipos: abierta, opción única, opción múltiple y escala. Cada pregunta vale los puntos que le
dio la empresa. **Las cerradas las puntúa el sistema** (RF-147): la opción única y la escala, con
los puntos de lo elegido; la múltiple, con la suma de lo marcado, sin bajar de 0 ni pasar de lo que
vale. **Las abiertas las califica la IA**, entre 0 y sus puntos, con la guía de calificación de la
vacante y lo que debe tener una buena respuesta, citando siempre la parte en que se basa (RF-56);
una en blanco vale 0. La nota de cada criterio es la suma de sus preguntas y la de la evaluación,
la de sus criterios, sobre 100, y **solo existe cuando todas las preguntas con puntos tienen
nota**. Quien tiene el permiso ajusta a mano una abierta —o la pone si la IA no pudo— con motivo,
y eso no mueve a nadie de etapa. La ficha enseña cada criterio con su nota y de dónde sale.

**RF-56** Cada calificación automática guarda: rúbrica usada, evidencia citada de la propia
respuesta, puntaje, explicación, nivel de confianza, qué agente la hizo y con qué versión.

**RF-57** Si una respuesta es superficial, el agente puede **repreguntar de forma limitada** para
obtener número, contexto, acción propia, herramienta, resultado y aprendizaje. No puede
convertir cada pregunta en una entrevista interminable.

**RF-58** Para Dirección y Coordinación, la evaluación incluye obligatoriamente evidencia sobre
control de personas y actividad, supervisión diferenciada y comunicación preventiva.

## Alineación personal

Mide comportamientos de trabajo, no vida privada ni salud.

**RF-59** Son tres bloques:

| Bloque | Qué busca | Qué nunca puede ser |
|---|---|---|
| Relación con el dinero y el trabajo | Cómo decide frente a incentivos, recursos y largo plazo | Preguntas sobre patrimonio o juicios morales por querer ganar dinero |
| Madurez relacional en el trabajo | Cómo entra al conflicto, recibe correcciones, repara y pone límites | Evaluación de pareja, familia o estado civil |
| Autogobierno y sostenibilidad | Disciplina, gestión de carga, avisar antes de fallar | Diagnóstico de salud, apariencia, peso o enfermedades |

**RF-60** **No hace falta aplicar las 36 preguntas a todo el mundo.** La plantilla elige las que
correspondan al nivel y al rol, dejando suficientes para poder comprobar consistencia.

**RF-61** El resultado es un semáforo por bloque.

**RF-62** **Un rojo no descarta a nadie.** Genera hipótesis y preguntas de validación para la
conversación final.

## Alertas

**RF-63** El sistema detecta cuando alguien se contradice entre dos preguntas que miden lo mismo
desde ángulos distintos, y cuando siempre elige la respuesta más ideal sin reconocer ningún
límite.

**RF-64** Las alertas **no descartan a nadie**. Quedan visibles en la ficha y se convierten en
preguntas para la conversación final.

## Lo que sale de aquí

**RF-65** El resultado **no es solo una nota**. Es un Perfil de Talento con, como mínimo:
adecuación al puesto, potencial, alto rendimiento, principales fortalezas, riesgos, talentos
canalizables, evidencia que falta y **confianza de la evidencia**.

**RF-66** Los riesgos se distinguen por tipo y **no se mezclan**: riesgo crítico, riesgo
desarrollable, preferencia o estilo, y falta de evidencia.

**RF-67** Cuando hay fortalezas claras pero mala adecuación a esta vacante, el sistema puede
sugerir un encaje mejor en otro puesto o familia. **La sugerencia no mueve la postulación** sin
que una persona lo haga.

**RF-68** La IA ordena a todos los candidatos en cuatro grupos: **alta prioridad**, **alto
potencial con riesgo**, **no priorizados** e **incompatibilidad objetiva**.

**RF-69** Los no priorizados tienen una razón explicable y su evidencia. Una persona autorizada
puede confirmarlos **por lote**, sin abrir uno por uno, y cada uno conserva su razón individual.

**RF-69b** **Cada etapa calificada tiene un informe corto que se puede leer y descargar**
(16/11/2026): uno del currículum, uno de la evaluación y uno de la prueba del puesto. Cada uno
lleva la nota una sola vez, qué se evaluó, en qué es fuerte, qué debilidades tiene y qué queda
**por verificar** en la etapa siguiente —en el último, en la entrevista—, con las preguntas y
respuestas aparte. Desde la `V95` lo que deja el Perfil Integral se nombra por la etapa que le
sigue en el recorrido de la vacante («Por verificar en la simulación de trabajo», «… en la
decisión»), o por la entrevista si no le sigue ninguna; y sin prueba del puesto en el recorrido no
hay informe de la prueba. Nada se recorta. Se leen en el panel y se bajan en PDF, de una persona o de
toda la vacante, con el mismo permiso que la pantalla que enseña esos datos, y nunca llevan la
pretensión salarial, el celular, la foto, la edad, el sexo, el estado civil ni el contenido de un
entregable. Sus textos los redacta la IA solo con lo ya calificado, **sin cambiar ninguna nota**.

## Reutilizar lo ya respondido

**RF-70** **Que dos puestos sean del mismo nivel no basta** para reutilizar una evaluación
completa.

**RF-71** Solo se reutilizan los componentes vigentes cuando el puesto nuevo es de la misma
familia o de una declarada afín. El núcleo común se reutiliza dentro de su vigencia; las
preguntas propias del puesto se vuelven a generar.

**RF-72** La vigencia de cada componente y qué familias son afines entre sí son configurables y
versionadas.

---

# 6. Etapa 3 — Prueba del puesto (30%)

Es **obligatoria en toda vacante que la tenga en su recorrido**. Un portafolio no sustituye
demostrar la capacidad con un problema nuevo.

> **Cambiado el 25/11/2026 (`V95`):** aquí decía «obligatoria para todo puesto», y publicar una
> vacante exigía siempre tener lista su prueba. Desde que cada vacante elige sus etapas (RF-08b),
> publicar solo la exige si la vacante tiene la prueba del puesto en su recorrido; una vacante
> Perfil Integral → Decisión se publica sin prueba, y a sus candidatos nunca les llega un aviso de
> prueba.

**RF-73** Toda prueba tiene cuatro momentos: **comprende**, **produce**, **explica**, **se
adapta**.

**RF-74** La plantilla define duración, materiales, entregables, herramientas permitidas,
preguntas previas, preguntas posteriores, cambio inesperado, rúbrica y método de verificación.

**RF-75** El cronómetro arranca cuando el candidato confirma que empieza, y **no se detiene**,
salvo reglas de accesibilidad aprobadas.

**RF-76** La duración es **configurable**, y quien la fija es la empresa dueña de la prueba. Se
declara en la plantilla, y **la vacante puede decir otra** para su etapa técnica: entonces manda
la de la vacante. Lo único que el sistema impone es un **piso de 5 minutos**.

> ⚠️ **Aquí decía «de 60 a 120 minutos», y ese rango se retiró el 31/08/2026.** Lo decidió
> Renaser: manda el tiempo que ponga la empresa, no un rango que el sistema imponga. Hasta ese
> día, publicar una versión de plantilla con 45 o con 180 minutos se rechazaba, y esa validación
> ya no existe.
>
> **Por qué queda un piso, y por qué son cinco.** Desde que los minutos de la vacante rigen
> también la prueba del puesto, cualquier prueba puede volverse cronometrada — y un uno ahí es
> una prueba que el barrido de vencidos entrega sola sesenta segundos después de que el
> candidato la abra, con la pantalla todavía cargando. Cinco es el mismo número en los dos
> sitios que lo comprueban: publicar la versión, y fijar los minutos de la vacante.
>
> **Lo que el rango sostenía sin que nadie lo dijera:** que el cambio inesperado del RF-77
> siempre cupiera dentro del reloj. Ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md).

**RF-77** El cambio inesperado tiene **una o varias variantes**, y el momento en que aparece se
sortea dentro de un rango configurable. **No se fija «a la mitad»**, para que no se aprenda el
patrón.

> ⚠️ **Hoy nada comprueba que ese rango quepa dentro de la prueba**, ni en la base ni en el
> código, y con pocos minutos el cambio no se revela nunca. Está abierto y descrito en
> [Defectos conocidos](DEFECTOS-CONOCIDOS.md).
>
> **La prueba que cada vacante nueva escribe en su editor (01/10/2026, `V67`) no tiene cambio
> inesperado**, por decisión del usuario: ni variantes ni minutos extra. Las plantillas que lo
> tenían lo conservan. Ver [La prueba del puesto, por dentro](PRUEBA-DEL-PUESTO.md).

**RF-78** El sistema arranca con once plantillas cargadas: Dirección de unidad, Coordinación de
Operaciones, Talento y Recursos Humanos, Crecimiento y Marketing, Compra de Medios, Desarrollo
de Software, Producto y Experiencia de Usuario, Diseño Gráfico, Edición de Video, Ventas, y
Seguimiento y Experiencia del Cliente.

> ⚠️ **Este requisito sigue vigente y hoy NO se cumple así.** Nadie decidió lo contrario: es que
> **ninguna migración inserta ni una sola plantilla de prueba**. Una base recién creada arranca
> con la tabla vacía, y las pruebas que existen se han cargado **por la API, con los guiones de
> `scripts/`** (`cargar-prueba-administrador.py` es el que hay en el repositorio). Los documentos
> del modelo decían durante meses que estaban «sembradas»; no lo estaban.
>
> Que se carguen por guion en vez de por migración no es un descuido a medias: **el contenido de
> una prueba lo escribe Renaser y todavía no está escrito**, así que sembrar once plantillas
> vacías con sus nombres habría dejado once cáscaras que nadie puede rendir. Lo que falta para
> cumplir este requisito de verdad es el contenido, no el `INSERT` — y es la misma decisión
> pendiente que describe [Alcance del MVP](08-ALCANCE-DEL-MVP.md).

**RF-79** Las pruebas se configuran desde el sistema. **No están escritas en el código.**

**RF-80** El candidato entrega subiendo archivos o pegando enlaces. El sistema guarda versiones,
marcas de tiempo y las evidencias relevantes.

**RF-81** Hay pruebas cuyo enunciado simula un horario propio —*"son las 9:00, organiza hasta las
18:00"*—. La pantalla debe **separar visualmente** la hora del caso del tiempo real que le
queda:

```
  TIEMPO RESTANTE  01:12:44        <- reloj real, arriba y destacado
  ----------------------------------
  En el caso son las 9:00 y debes    <- parte del enunciado
  organizar la jornada hasta las 18:00
```

## Las preguntas de la prueba

**RF-82** **Antes de producir**, el candidato responde como mínimo: qué problema entiende, quién
recibe el resultado, qué significa que funcione, qué información falta y qué supuestos hará.

**RF-83** **Después de producir**, la plantilla selecciona entre **8 y 10 preguntas universales**
y entre **3 y 5 específicas del puesto**. No son 17 fijas para todos.

Las universales disponibles son:

| Pregunta | Qué revela |
|---|---|
| ¿Por qué elegiste este enfoque? | Criterio |
| ¿Qué alternativas consideraste y cuál descartaste? | Tradeoffs |
| ¿Qué herramientas e inteligencia artificial usaste y para qué? | Multiplicación de capacidad |
| ¿Qué parte verificaste personalmente? | Comprensión y calidad |
| ¿Cuánto tiempo usaste en comprender, ejecutar y revisar? | Gestión del tiempo |
| ¿Dónde puede fallar tu solución? | Sentido crítico |
| ¿Cómo medirías si realmente funciona? | Orientación a resultado |
| ¿Qué cambiarías con una hora adicional? | Priorización |
| ¿Qué aprendiste durante la prueba? | Aprendizaje |
| ¿Qué parte podrías convertir en sistema o automatización? | Sistematización |

**RF-84** El sistema **no usa detectores de inteligencia artificial**. Usarla no está prohibido:
se evalúa si la persona entiende y verifica lo que produjo. Eso vale 5 puntos.

## Puntuación de la prueba

**RF-85** La rúbrica base reparte 100 puntos:

| Qué se mide | Puntos |
|---|---|
| Resultado producido | 25 |
| Calidad | 15 |
| Comprensión del problema | 10 |
| Velocidad y manejo del tiempo | 10 |
| Criterio en las decisiones | 10 |
| Capacidad de explicar lo hecho | 10 |
| Uso inteligente y verificado de IA y herramientas | 5 |
| Orientación a resultados medibles | 5 |
| Adaptación al cambio | 5 |
| Aprendizaje | 5 |

**RF-86** Cada puesto puede tener su propia rúbrica, que también suma 100 y queda versionada.

**RF-87** **Cada criterio declara cómo se verifica**: lo mide el sistema, lo califica un agente,
o lo revisa una persona. No se asume que la IA puede observar todo con igual fiabilidad.

Por ejemplo: el tiempo lo mide el sistema; las pruebas automáticas de un código las corre el
sistema cuando existen; la argumentación la califica un agente; el criterio visual lo califica
un agente y lo revisa una persona en los finalistas.

**RF-88** Una persona puede ajustar cualquier nota que puso un agente. Debe justificar el cambio
y queda auditoría completa.

**RF-89** Mientras la rúbrica está en borrador, el sistema **avisa** si el reparto no suma 100
pero **deja guardar**: el cliente puede estar a mitad de un ajuste. Al **publicar** la versión,
sumar 100 es obligatorio y el sistema no deja continuar si no cuadra.
*Por qué las dos reglas:* trabajar es incómodo si cada guardado exige que cuadre, pero una
rúbrica publicada que no suma 100 califica mal a todo el que la rinda.

**RF-90** Los cambios en una prueba **no afectan a quien ya la rindió**. Cada entrega queda
atada a la versión con la que se hizo.

---

# 7. Etapa 4 — Simulación de trabajo (15%)

El candidato **todavía está siendo evaluado**. La inducción ocurre solo después de contratar.

**RF-91** El equipo crea las sesiones que necesite, con fecha, hora, modalidad, sede o enlace,
cupo y responsables. **No hay que publicar exactamente dos fechas.**

**RF-92** La sesión puede ser grupal o individual. Arranca en grupal, y es configurable.

**RF-93** Cada sesión indica **para qué vacantes sirve**: una, varias o todas.

**RF-94** El candidato ve solo las sesiones de su vacante que tengan cupo, y elige una. Si no hay
ninguna, su postulación aparece en la bandeja del equipo como pendiente de programar.

**RF-95** Cuando una sesión llena su cupo deja de ofrecerse. El equipo puede ampliar el cupo o
publicar otra fecha. Si se cancela, a los inscritos se les avisa y vuelven a elegir.

**RF-96** La simulación dura **hasta 120 minutos** e incluye tiempo para la conversación final.
El reparto es configurable; la plantilla inicial recomendada es:

| Momento | Minutos |
|---|---|
| Contexto | 0–10 |
| Preguntas | 10–20 |
| Ejecución | 20–80 |
| Cambio inesperado | 80–100 |
| Entrega | 100–105 |
| Conversación | 105–120 |

**RF-97** El sistema registra **solo eventos observables**: cuándo aparece un bloqueo, cuándo el
candidato lo abre, cuándo pregunta, cuándo comunica un riesgo, la primera evidencia, la entrega
y la autocrítica.

**RF-98** **No se registra «el momento en que detectó mentalmente un bloqueo»**, salvo que el
candidato lo declare con una acción que quede registrada.

**RF-99** Cada simulación define una **matriz de información crítica**: qué preguntas debería
hacer un candidato fuerte, qué datos son opcionales y cuáles hay que descubrir. Así se puede
evaluar la calidad de sus preguntas sin adivinar lo que no preguntó.

**RF-100** La simulación se califica sobre 100: comprensión del resultado 10, calidad de las
preguntas 10, velocidad de arranque 10, priorización 10, ejecución 15, calidad 15, autonomía 10,
comunicación preventiva 10, uso de recursos e IA 5, evidencia y aprendizaje 5.

**RF-101** Antes de la conversación final, un agente genera **de 3 a 5 preguntas
personalizadas** a partir de las contradicciones entre currículum, evaluación, prueba y
simulación.

Ejemplo: *"En tu evaluación dijiste que avisas los riesgos temprano. Aquí detectaste el bloqueo
a las 10:41 y lo informaste a las 10:49. ¿Qué pasó?"*

**RF-102** La conversación dura unos **15 minutos** y se centra en dudas críticas,
contradicciones y riesgos. **No se vuelve a preguntar lo que ya está demostrado.**

**RF-103** El responsable registra respuesta breve, si el riesgo quedó resuelto o no, y una
observación final. **No hace falta un módulo de entrevista aparte.**

**RF-104** El sistema registra quién asistió y quién no.

---

# 8. Etapa 5 — Validación práctica (15%)

**RF-105** Es el último paso de evidencia antes de la decisión final, cuando el puesto lo
requiera.

**RF-106** Tiene dos modalidades:

| Modalidad | Qué necesita |
|---|---|
| Simulación extendida, sin trabajo productivo | Nada especial. Se puede usar desde el primer día |
| Trabajo real y productivo | La figura contractual aprobada por Renaser |

**RF-107** El sistema **no habilita la modalidad productiva** hasta que la vacante tenga
registrado el tipo de vinculación, el responsable y la confirmación legal.

**RF-108** La duración arranca en siete días pero **es configurable por vacante**, porque no
todos los cargos necesitan el mismo periodo.

**RF-109** Se miden nueve métricas:

| Métrica | Peso |
|---|---|
| Resultado logrado | 25% |
| Calidad al primer intento | 15% |
| Velocidad | 10% |
| Confiabilidad | 10% |
| Autonomía | 10% |
| Comunicación preventiva | 10% |
| Aprendizaje entre iteraciones | 10% |
| Servicio | 5% |
| Aporte al sistema | 5% |

**RF-110** Siempre que RENASER OS ya tenga el dato —tareas, tiempos, evidencias, bloqueos,
retrabajo, cumplimiento— la métrica **se alimenta sola**. La persona responsable solo completa
lo que no se puede observar.

**RF-111** De cada dato se ve **de dónde salió**: automático de RENASER OS, calificación del
responsable, agente, u otra evidencia.

**RF-112** Si la evaluación predijo alto pero el trabajo observado es bajo de forma consistente,
**manda el trabajo observado**, y el sistema muestra esa contradicción explícitamente.

---

# 9. La decisión

No es un promedio ciego, pero tampoco un semáforo sin lógica. Combina puntuación, barreras,
cantidad de evidencia y juicio humano.

**RF-113** El sistema calcula una Puntuación Global con los pesos de la versión que rija esa
vacante.

**RF-114** Si una etapa no aplica legítimamente, la vacante debe tener una **versión de pesos
aprobada antes de que empiecen los candidatos**. Nunca se redistribuyen pesos a mano por
persona.

> **Completado el 25/11/2026 (`V95`):** una vacante también puede quitar de su recorrido la etapa
> que no aplica (RF-08b), y entonces **los pesos se reparten solos, sin tocar la versión**: el
> peso de cada etapa del recorrido es su peso en la versión dividido entre la suma de los de las
> etapas del recorrido, por 100, con dos decimales, y la última que pesa absorbe el redondeo para
> que el total dé 100,00. Las etapas sin peso en la versión —la decisión— no cuentan. Con la v4
> (40 / 30 / 15 / 15) y Perfil Integral → Prueba → Decisión: 57,14 y 42,86. La Puntuación Global
> del RF-113 usa esos pesos, y solo espera las notas de las etapas del recorrido que pesan: antes,
> una vacante en la que nadie pasaba por simulación ni validación se quedaba siempre sin
> propuesta. Con las cinco etapas el resultado es el de siempre. La configuración de la vacante
> lo enseña en «Cómo pesa en esta vacante».

**RF-115** Además del puntaje, cada vacante define sus **barreras críticas**: capacidades que
hay que demostrar y que **ningún promedio alto puede tapar**.

| Nivel | Ejemplos de barreras críticas |
|---|---|
| Dirección | Falta grave de integridad · No sabe priorizar · Ausencia de control · Incapacidad de decidir · Sin evidencia de liderazgo cuando el cargo lo exige |
| Coordinación / Supervisión | No sabe hacer seguimiento · Comunica tarde de forma persistente · Trata igual a todos · Trabaja sin sistema ni control |
| Operación / Ejecución | Prueba claramente insuficiente · Repite errores tras la corrección · Esconde bloqueos · Calidad incompatible con el resultado esencial |

**RF-116** Un agente puede detectar una posible barrera crítica y explicar su evidencia, pero
**una persona autorizada la confirma** antes de que se convierta en una decisión negativa.

**RF-117** El resultado es uno de cinco:

| Resultado | Qué significa | Qué se hace |
|---|---|---|
| **Verde** | Evidencia consistente y suficiente, sin barreras sin resolver | Avanza o se contrata |
| **Ámbar** | Hay potencial, pero una contradicción o un riesgo pide validación dirigida | Se pide evidencia adicional |
| **Rojo** | Evidencia confirmada de incompatibilidad con una barrera crítica | No avanza en ese puesto |
| **Sin datos** | No hay evidencia suficiente | Se pide más, no se asume que falla |
| **Reserva** | No es la mejor para esta vacante, pero tiene talento relevante | Pasa al Radar, con consentimiento |

**RF-118** El informe final muestra por separado: puntuación global, adecuación al puesto,
potencial, alto rendimiento, fortalezas, riesgos, talento canalizable, barreras críticas,
confianza de la evidencia, sugerencias de desarrollo y posibles roles alternativos.

**RF-119** La persona autorizada decide: contratar, no contratar para este puesto, pasar a
reserva, pedir una evidencia adicional o considerar otro puesto. Toda decisión guarda quién,
cuándo y por qué.

**RF-120** Existe el **Evaluador de Estándar**: alguien ajeno al área que revisa el expediente
para que la urgencia no baje el nivel de contratación. Su poder de aprobar o bloquear es
**configurable**; en la primera versión emite una recomendación registrada.

**RF-121** Cualquier persona con permiso puede cambiar una decisión del sistema, en cualquier
dirección. Debe justificarlo y queda registrado.

---

# 10. Después de contratar

**RF-122** A los **30, 90 y 180 días** el sistema registra el desempeño real y lo compara con la
evidencia de selección.

**RF-123** Los datos se leen de RENASER OS cuando existan: objetivos, tareas, evidencias, plazos,
retrabajo, bloqueos, clientes y resultados.

**RF-124** Cada contratado tiene un módulo de desempeño con resultado esperado, porcentaje
logrado, calidad, velocidad, confiabilidad, autonomía, comunicación preventiva, aprendizaje,
servicio y aporte al sistema.

**RF-125** Cuando hay una desviación relevante se activa un diagnóstico breve: qué resultado
debía producir, qué logró, cuál fue el principal obstáculo, si la causa fue claridad, capacidad,
habilidad, proceso, dependencia, decisión o algo externo, qué acción tomó y qué cambiará.

**RF-126** Las preguntas de desempeño son **cortas y de diagnóstico**, no una encuesta larga.

**RF-127** El sistema analiza qué preguntas, pruebas y pesos se relacionan con buen o mal
desempeño posterior, pero **no cambia las reglas activas solo**. Cualquier recalibración crea
una versión nueva aprobada.

---

# 11. Panel de gestión

**RF-128** La pantalla principal muestra primero **lo que espera acción humana**: solicitudes
urgentes, candidatos ámbar, barreras críticas por confirmar, pruebas y simulaciones pendientes,
sesiones sin programar y decisiones finales pendientes.

**RF-129** Debajo, las vacantes con cuánta gente hay en cada etapa y cuántos días llevan sin
avanzar.

**La tanda de una vacante se ordena, se filtra y se descarga.** El panel enseña a los candidatos
de una etapa ordenados de más apto a menos, y de cada uno dice también **dónde vive**, que es por
lo que más se recorta una tanda cuando el puesto es presencial. La **pretensión salarial** aparece
en esa misma lista, pero pide **dos llaves**: el permiso de verla —hoy, Dirección— **y** que esa
vacante publique lo que paga (ver «El sueldo, y el trato que lo acompaña»). Faltando cualquiera de
las dos, la casilla va vacía, **y la pantalla dice cuál de los tres motivos es**: el permiso, que
la vacante no mostraba sueldo, o que esa persona no declaró ninguna. Confundirlos cambia una
decisión de contratación, y solo el último habla del candidato.

Esa lista, tal como quedó después de ordenarla y filtrarla, **se lleva a una hoja de cálculo**.
El archivo respeta el orden que se estaba viendo, trae una hoja de resumen —una fila por
candidato— y otra de detalle —una línea por criterio, con la explicación de cada nota—, y al pie
dice con qué filtro se sacó, cuándo y cuántos candidatos son. Se descarga de las dos etapas que
tienen algo que volcar —la preselección y la prueba del puesto—, y es lo que se manda a quien no
entra al sistema; nunca sale de ahí una pregunta ni una respuesta de ninguna prueba.

**RF-130** La ficha del candidato tiene un resumen arriba y secciones desplegables por etapa.
**No hay que recorrer varias pantallas** para reconstruir su historia.

| Sección | Qué muestra |
|---|---|
| Identidad y proceso | Puesto, etapa, origen, fechas, y lo que pidió ganar al postular (con las dos llaves; si no hay nada, dice por qué) |
| Perfil Integral | El 40%, dimensiones, potencial, adecuación, alineación (⚠️ los semáforos de alineación todavía no los calcula nadie: esa sección sale vacía) |
| Prueba del puesto | Puntaje, entregables, tiempos, explicación, cambio |
| Simulación | Eventos, puntaje, preguntas humanas y respuestas |
| Validación práctica | Métricas y de dónde salió cada una |
| Riesgos | Crítico, desarrollable o falta de evidencia, con su respaldo |
| Talento canalizable | Fortalezas aprovechables aquí o en otro rol |
| Decisión | Estado, responsable, motivo y auditoría |

**RF-131** Dirección ve al menos siete métricas:

1. Tiempo hasta tener un finalista fuerte
2. Horas humanas por contratación
3. Tasa de avance por etapa y dónde se cae más
4. Calidad de la contratación a 30, 90 y 180 días
5. Precisión entre lo que predijo el sistema y el desempeño real
6. Principales razones de caída
7. Efectividad de las preguntas y pruebas por familia

⚠️ **«Porcentaje de decisiones tomadas por IA» no es un indicador de éxito** y no debe aparecer
como tal. La automatización se mide por horas ahorradas y calidad de contratación.

---

# 12. Avisos

**RF-132** El sistema avisa cuando: se recibe la postulación, hay una acción pendiente, se
habilita una evaluación o prueba, se acerca un vencimiento, se habilitan fechas de simulación,
cambia de etapa, se pide evidencia, y termina el proceso.

**RF-133** El aviso **nunca contiene preguntas, claves ni el contenido de las pruebas**. Lleva
al portal seguro.

**RF-134** El candidato no recibe puntuaciones internas ni razones técnicas detalladas. El
mensaje de no continuidad es breve, respetuoso y consistente.

**RF-135** Si dio consentimiento para futuras oportunidades, el mensaje puede decir que su
perfil queda disponible para convocatorias compatibles. **Si no lo dio, no se afirma.**

**RF-136** Todo aviso enviado queda registrado con plantilla y versión, destinatario, fecha,
canal y estado de entrega.

---

# 13. Administración y versiones

**RF-137** Preguntas, claves, dimensiones, pesos, plantillas de evaluación, pruebas, rúbricas,
barreras críticas y reglas de decisión viven **en datos, no en el código**.

**RF-138** **Una versión publicada es inmutable.** Modificarla crea un borrador nuevo. Los
candidatos ya iniciados quedan ligados a la versión original.

**RF-139** Las notas históricas **no se recalculan** con reglas nuevas. Se debe poder reproducir
una decisión tal como existía en su momento.

**RF-140** Los roles son configurables. Arrancan cinco: Candidato, Equipo de Talento, Responsable
del Área, Dirección y Administrador. Un rol es un conjunto de permisos guardado en base de
datos, no algo fijo en el código.

Quién puede hacer qué está definido acción por acción en
[Roles y permisos](04-ROLES-Y-PERMISOS.md).

**RF-141** **La identidad del equipo y los permisos son de este sistema.** El equipo entra con
correo y contraseña propios; las cuentas nacen solo por invitación y un candidato con su
contraseña correcta recibe el mismo rechazo que un correo inexistente. Los permisos se definen
aquí porque son acciones que solo existen aquí («publicar una versión del banco»). RENASER OS
quedó como integración futura: su identificador se conserva como columna suelta y ningún flujo
lo usa hoy.

**RF-142** Hay cosas que **nunca** son configurables, porque si aparecen como casilla alguien las
marcará algún día: que un candidato vea a otros candidatos, que las claves lleguen al portal,
que se borre la auditoría, que se salte el consentimiento, o que la máquina contrate sin una
persona.

**RF-143** Toda acción relevante deja auditoría: quién, cuándo, qué entidad, valor anterior y
nuevo, razón, y la versión de la regla o el modelo cuando corresponda.

---

# 14. Los agentes de inteligencia artificial

El sistema **no depende de un proveedor**. El conocimiento está en las reglas, los bancos, las
rúbricas, las instrucciones versionadas y la evidencia de Renaser, no en el modelo que hay
debajo.

**RF-144** Hay nueve agentes:

| Agente | De qué se encarga |
|---|---|
| Necesidad de Talento | Analiza capacidad, eliminación, automatización, redistribución y brecha |
| Cazatalentos | Relaciona el Radar con las necesidades y vacantes |
| Evidencia de Currículum | Extrae resultados, afirmaciones, evidencia, huecos y preguntas de validación |
| Evaluador | Procesa respuestas abiertas, repregunta dentro de límites y aplica rúbricas versionadas |
| Potencial y Riesgo | Integra el perfil e identifica fortalezas, riesgos, talento canalizable y roles alternativos |
| Prueba del Puesto | Analiza entregables y su defensa con la rúbrica, usando los verificadores objetivos que existan |
| Simulación | Analiza eventos, tiempos y comportamiento observable |
| Desempeño | Compara la selección con el desempeño a 30, 90 y 180 días |
| Aprendizaje | Propone qué preguntas y pesos parecen útiles. **Nunca cambia una regla por sí solo** |

**RF-145** Todo agente se ejecuta a través de una interfaz abstracta de proveedor y modelo.
Cambiar de modelo **no obliga a reescribir el flujo**.

**RF-146** Cada ejecución guarda como mínimo: organización, qué agente fue, **versión del
agente**, objetivo, entradas y evidencias, modelo y proveedor usados, versión del modelo,
versión de las instrucciones o la rúbrica, la salida completa, **el nivel de confianza** y la
fecha.

**RF-147** Las preguntas cerradas y las reglas determinísticas se calculan **por código**, nunca
por un modelo generativo.

**RF-148** El modelo generativo **no puede** modificar pesos, claves, barreras ni versiones
activas.

**RF-149** El modelo **no inventa datos que faltan**. Distingue hecho, declaración, hipótesis,
contradicción y falta de información.

**RF-150** Una nota sin explicación no se guarda. Si la IA falla, la calificación queda pendiente
y se reintenta: **nunca se guarda un cero por un problema técnico**.

---

# 15. Preparado para clientes de consultoría

**RF-151** Todas las entidades principales llevan **organización**: vacantes, candidatos,
evaluaciones, pruebas, decisiones, plantillas, consentimiento, agentes y métricas.

**RF-152** La primera versión puede bloquear la interfaz a Renaser, pero **el modelo de datos no
asume una sola empresa**.

**RF-153** Los bancos de Renaser son una **biblioteca global propietaria**. Cada organización
puede tener sus propias plantillas y criterios **sin modificar el original**.

**RF-154** El aislamiento de datos por organización es una **regla de seguridad desde la primera
versión**, no una función que se añade después.

**RF-155** El ranking de la prueba del puesto enseña, en una columna, el **ponderado de lo que el
candidato lleva rendido**: el Perfil Integral —currículum y banco de preguntas— y la prueba,
reescalados **sobre la suma de sus pesos**. Existe porque hasta que las cuatro etapas terminan no
hay ninguna cifra que compare la tanda, y el equipo decide a quién seguir mucho antes de eso. **No
es la Puntuación Global**: no se guarda, no se compara con los umbrales del semáforo y no mueve a
nadie de estado. Si falta cualquiera de las dos notas, no hay cifra —media cuenta no es una
cuenta—. Va también al Excel del ranking de esa pestaña, como **«Nota Combinada /100»**, con las
dos notas que la componen en sus propias columnas. Desde el 17/11/2026 **ordena además el visor de
informes y el `.zip` de la vacante**: arriba quienes tienen las tres notas, de mayor a menor por
este ponderado, y debajo los demás en el orden del ranking; la cifra la ve ahí quien puede ver las
tres notas. Desde la `V101`, en las vacantes donde alguien ya tiene nota de Simulación o de
Validación va primero quien tiene más etapas calificadas. Ver [Las APIs](09-APIS.md), «Los informes
por etapa».

---

# 16. El sueldo, y el trato que lo acompaña

Hasta el 14/09/2026 la vacante decía el dinero en un texto libre donde cabía «S/ 3500», «a
convenir» o nada, y el candidato decía el suyo en su perfil, opcional y sin mirar ninguna vacante
concreta. Las dos mitades del mismo dato vivían separadas y ninguna comprometía a nadie. El
detalle largo está en [El sueldo, de los dos lados](EL-SUELDO-DE-LOS-DOS-LADOS.md).

**RF-156** La vacante declara su remuneración de **una de tres formas**: no publicarla, un **monto
fijo**, o un **rango** de mínimo a máximo. Con moneda, y solo dos: soles o dólares. Una lista
abierta admitiría «soles», «S/.», «PEN» y cuatro grafías más del mismo dinero, y comparar dos
vacantes dejaría de ser posible sin un diccionario de sinónimos. El texto libre de compensación
queda **retirado**: dos sitios donde decir el sueldo son dos sitios donde contradecirse.

**RF-157** **El trato es simétrico.** Si la vacante publica lo que paga, quien postula está
**obligado** a declarar cuánto quiere ganar; si no lo publica, no se le exige nada y lo que mande
se ignora. Pedirle su cifra a alguien mientras la empresa esconde la suya es el desequilibrio que
esto viene a romper.

Lo que declara es **un monto único, no una banda**: es lo único que se puede poner de frente
contra el presupuesto de la vacante y contestar «entra o no entra». Rango contra rango contesta
«se solapan», que no sirve para decidir.

**RF-158** **Publicar el sueldo, o no publicarlo, se decide antes de publicar la vacante**, y una
vez publicada ya no cambia **en ninguna de las dos direcciones**. Esconderlo después es quedarse
lo cobrado y retirar lo pagado: cuarenta pretensiones obligatorias recogidas y el sueldo oculto al
día siguiente, en dos clics. Y encenderlo después parte la tanda en dos —los de antes sin cifra,
los de después con ella— que ninguna pantalla puede comparar de frente.

Lo que **sí** se cambia en una vacante publicada es el **monto**: subirlo, bajarlo, o cerrar un
rango en una cifra fija. Moverse entre fijo y rango entra ahí, porque las dos formas publican, y
cerrar el rango cuando ya se sabe el número es de los cambios más frecuentes. Si de verdad hace
falta cambiar la decisión, la salida es **cerrar la vacante y abrir otra**, y la pantalla lo dice
con esas palabras en lugar de dejar una opción gris sin explicación — un control bloqueado y mudo
se lee como que la pantalla está rota, no como una regla.

**RF-159** **Cambiar el monto de una vacante publicada le avisa a cada candidato que sigue en
carrera**, en la campana de su portal. **No se manda correo** desde el 19/09/2026: la campana
espera a que la persona entre, y el correo se pierde. A quien ya no continúa no se le avisa: la
noticia no le afecta. El cambio **exige motivo escrito**, que queda en la auditoría y no en el
aviso. Se cambia desde la tarjeta del sueldo del detalle o desde el formulario de la vacante
(RF-14b); si el mismo guardado cambia el sueldo y otros datos que ve el candidato, sale **un solo
aviso** con todo. **Guardar lo mismo que ya había no cuenta como cambio** y no avisa a nadie.

**RF-160** **Nada de esto va hacia atrás.** Encender o apagar la remuneración no vuelve a pedirle
la pretensión a quien ya postuló, porque no hay forma de hacerlo: el trato se juzga con las reglas
que había el día que cada uno envió su candidatura. Donde falte la cifra, la pantalla **dice cuál
de los motivos es** —la postulación es anterior, la vacante no publicaba su sueldo, o quien mira
no tiene permiso— y no deja un hueco, que se lee siempre como el único de los tres que acusa al
candidato.

**RF-161** **El perfil propone y la postulación decide.** El perfil de la persona guarda su banda
de expectativa; al postular, el formulario se prellena con el **centro** de esa banda —quien puso
«3000 a 4000» no está diciendo que quiera 3000— y ella confirma o corrige. Lo que declare **vuelve
a su perfil solo si lo tenía vacío**: propone, nunca pisa.

**RF-162** **La reciprocidad rige también en el panel.** Una vacante que no publica su sueldo **no
ve ninguna pretensión** —ni la declarada al postular ni la del perfil—, tenga o no tenga el
permiso quien mire. Son **dos llaves**: el permiso, y que esta vacante publique lo que paga. El
perfil de la persona es de la plataforma y no de ninguna empresa, así que sin la segunda llave una
empresa podía leer la cifra que esa persona declaró ante otra, la que sí puso su presupuesto sobre
la mesa (ver «Candidatos» en los roles y permisos).

**RF-163** **Los sueldos van en cifras enteras**, entre **100** y **1 000 000**. Sin céntimos a
propósito: nadie negocia los centavos de un sueldo mensual, y admitirlos es no poder distinguir
tres soles y medio de un 3500 mal tecleado. El suelo no es el sueldo mínimo legal porque la cifra
también viaja en dólares: lo que se para es el error de magnitud, no la oferta modesta.

**RF-164** **El portal tiene una campana**: lo que pasó mientras el candidato no estaba le espera
dentro, con su marca de leído. **Complementa al correo, no lo sustituye** — el correo cae en
promociones, se marca leído sin abrir, o llega a una dirección que el cargador de currículums
inventó y que nadie mira. **Lo que cambia en una vacante es la excepción**: desde el 19/09/2026
se cuenta **solo** por la campana (RF-14b y RF-159), igual que lo de las reseñas (RF-178). Hoy
tiene catorce tipos de aviso —de la vacante, el cambio de sueldo hecho desde su tarjeta, la vacante
corregida y la vacante eliminada; los cuatro de las reseñas; desde el 07/10/2026 (`V70`), los
cinco cambios de etapa que mandan correo, con el mismo código que el correo y ligados a su
proceso, y los dos recordatorios del banco sin entregar y de la prueba sin empezar— y está hecha
para los que vengan. Una transición movida «sin avisar» no deja aviso. El aviso
se marca leído **al pulsarlo**, o todos a la vez con el botón de la cabecera: abrir la campana no
es haber leído nada.

---

# 17. Reseñas de empresas a quien contrataron

Desde el 28/09/2026 (`V63`). La empresa que contrató a alguien por EX le deja su opinión, y esa
persona reúne una reputación que se puede creer, porque solo opina quien de verdad la contrató.
**Rompe a propósito una regla del multiempresa** —entre empresas viajaba solo el perfil, nunca
nada de un proceso—: lo decidió el usuario el 28/09/2026, y la excepción está escrita en el
[diseño del candidato ante varias empresas](superpowers/specs/2026-08-25-el-candidato-ante-varias-empresas-design.md).

**RF-171** **Una reseña por contratación**: de 1 a 5 estrellas enteras (Muy mala, Mala,
Aceptable, Buena, Excelente) y una opinión obligatoria de 30 a 1000 caracteres, sin contar los
espacios de los extremos. Solo sobre una postulación **`CONTRATADO` de la propia empresa**, y
**desde que se cumplen 30 días** de su paso a `CONTRATADO` en el historial, llegue por la
decisión en verde o por la transición manual. Las contrataciones anteriores a esta función
cuentan igual. Quien contrató dos veces a la misma persona deja dos reseñas. **La firma la
empresa**, no quien la escribe: esa persona queda guardada solo para la auditoría. Desde el
29/09/2026 se contrata también con «Contratar» en la ficha del panel, que registra la misma
decisión en verde.

**RF-172** La empresa puede **editarla o borrarla durante 30 días desde la primera
publicación**; editarla la marca «Editada» y no alarga el plazo. Borrarla deja la contratación
libre para otra reseña, con un plazo nuevo. Pasados los 30 días queda fija.

**RF-173** **La persona reseñada no acepta ni rechaza reseñas, pero puede responder a cada
una**: una sola respuesta por reseña, de 30 a 500 caracteres, que puede editar o borrar durante
30 días. Si la empresa edita una reseña ya respondida, se le avisa y **su plazo vuelve a empezar
desde esa edición**, para que pueda ajustar lo que dijo. No hay hilo: la empresa no contesta a
la respuesta. La respuesta va con su reseña: si la empresa la borra, se borra con ella; si la
plataforma la oculta, deja de verse con ella.

**RF-174** **Las demás empresas leen las reseñas cuando esa persona postula a sus vacantes**:
el promedio y los textos, con el nombre de la empresa autora y la respuesta debajo, en la ficha
del postulante y en una columna «Reseñas» de la tabla que **arranca apagada**. Se comparten
desde el primer día; el texto de consentimiento que las mencione lo prepara el usuario aparte.

**RF-175** **Las reseñas no puntúan.** No entran en ninguna nota, ni en el orden del ranking, ni
en el pase automático, ni en el Excel, ni en lo que lee la IA. Se leen, y nada más.

**RF-176** **El promedio es el de las reseñas visibles**, con un decimal y coma —«4,5»— y
**siempre con cuántas son**: con una sola se lee «★ 5,0 · 1 reseña». No hay un mínimo para
enseñarlo.

**RF-177** **Reportar y moderar.** La persona puede reportar una reseña suya, y la empresa
autora la respuesta a su reseña, con motivo (ofensiva, datos personales o de salud,
discriminatoria, falsa u otro, que exige explicarlo). Una vez cada una, y otra más solo si la
plataforma la mantuvo y después se editó. Mientras se revisa, lo reportado
**sigue visible y contando**: reportar no sirve para esconder a voluntad. Decide **solo el
Administrador de la plataforma**: mantener u ocultar, siempre con una nota. **Ocultar es
definitivo** y no se apela.

**RF-178** **Los avisos van solo por la campana** (RF-164), sin correo: la reseña nueva, la
edición de una reseña ya respondida, el reporte resuelto y la respuesta ocultada. La empresa no
recibe aviso de las respuestas, porque el panel no tiene campana: la ve al abrir la ficha.

**RF-179** Las reseñas, las respuestas y los reportes de la persona **entran en la descarga de
sus datos**, y el borrado de datos los borra de verdad. La auditoría conserva que existieron,
pero nunca su texto.

---

# Qué cambia sin programar

Renaser ajusta seguido sus criterios. Todo lo de esta lista se cambia desde una pantalla, sin
tocar código y sin volver a publicar el sistema:

| Qué | Quién |
|---|---|
| Las preguntas: texto, opciones, puntajes | Talento prepara · Dirección publica |
| Las pruebas: enunciado, duración, variantes del cambio, puntos | Talento prepara · Dirección publica |
| Los pesos de cada etapa y el reparto interno del Perfil Integral | Dirección |
| Las etapas de cada vacante y su orden, hasta su primer postulante (RF-08b) | Talento |
| Las barreras críticas de cada vacante | Talento |
| Los requisitos objetivos de cada vacante | Talento |
| Qué buscar en el CV de cada vacante | Talento |
| Las plantillas de evaluación por nivel y familia | Talento |
| Qué familias son afines y cuánto dura la vigencia de cada componente | Dirección |
| El reparto de tiempos de la simulación | Talento |
| La duración de la validación práctica | Talento |
| Los textos de los correos | Talento |
| La remuneración de una vacante: el monto o el rango, con motivo | Talento |
| Las instrucciones que recibe la inteligencia artificial | Dirección |
| Los roles y sus permisos | Dirección |
| El periodo de conservación de datos y qué se hace al vencer | Dirección |
| Cuántos días sin avanzar antes de cerrar una postulación | Dirección |
| Cuántas veces puede repetirse el ámbar | Dirección |
| Si el Evaluador de Estándar puede bloquear | Dirección |

**Cambiar algo no altera lo ya evaluado.** Cada candidato queda atado a la versión con la que se
le evaluó, así que su nota nunca cambia sola después de habérsela comunicado.

---

# Documentos relacionados

Este documento se lee solo. Estos otros existen para el detalle largo:

| Documento | Qué contiene |
|---|---|
| [Qué hace el sistema](00-QUE-HACE-EL-SISTEMA.md) | El sistema entero, sin nada técnico. **Empieza por aquí** |
| [Requisitos no funcionales](02-REQUISITOS-NO-FUNCIONALES.md) | Tecnología, seguridad, rendimiento, datos personales |
| [Estados de la postulación](03-ESTADOS-POSTULACION.md) | Los 18 estados y cómo se pasa de uno a otro |
| [Roles y permisos](04-ROLES-Y-PERMISOS.md) | Quién puede hacer qué, acción por acción |
| [Modelo de datos](05-MODELO-DE-DATOS.md) | Las tablas por área y por qué existe cada una |
| [Etapas y pesos](diagramas/embudo-seleccion.html) | Los cien puntos repartidos, en un dibujo |

Los documentos originales de Renaser están en `docs/insumos/`. El vigente es
**nuevo_doc_requisitos_funcionales**, que se declara definitivo y reemplaza a los anteriores.
`Banco_Maestro_Preguntas` sigue vigente solo para las preguntas. Qué cambió respecto de la
versión anterior está en
[Qué cambia con el documento nuevo](insumos/CAMBIOS-DEL-DOCUMENTO-NUEVO.md).

---

# Pendiente de Renaser

| Qué falta | Bloquea |
|---|---|
| Definir la figura contractual de la validación práctica productiva | Solo esa modalidad. La otra se puede usar ya |
| Aprobar los textos legales de consentimiento y conservación | Bloquea producción, no el desarrollo |
| Fijar el periodo de conservación de datos | No bloquea: es configuración, arranca con un valor y se ajusta |
| Decidir si el módulo psicométrico propio se construye | No bloquea: su 5% se reparte mientras tanto |
| Confirmar el catálogo de puestos y sus nombres definitivos | No bloquea: hay once plantillas nombradas |
| Enumerar qué preguntas se comparan entre sí para detectar contradicciones | No bloquea: la tabla arranca vacía |
| Confirmar la máquina de estados, que es propuesta nuestra | No bloquea: está construida y es coherente |

**Ninguno frena el desarrollo.** El sistema arranca con valores razonables y Renaser los ajusta
desde la pantalla cuando lo tenga claro. Esa es la razón de hacerlos editables: el cliente
todavía no tiene la respuesta, y probablemente la cambie más de una vez.

---

# Documentos relacionados

| Documento | Qué contiene |
|---|---|
| [Qué hace el sistema](00-QUE-HACE-EL-SISTEMA.md) | El sistema entero, sin nada técnico. **Empieza por aquí** |
| [Requisitos no funcionales](02-REQUISITOS-NO-FUNCIONALES.md) | Tecnología, seguridad, rendimiento |
| [Estados de la postulación](03-ESTADOS-POSTULACION.md) | Los 18 estados y cómo se pasa de uno a otro |
| [Roles y permisos](04-ROLES-Y-PERMISOS.md) | Quién puede hacer qué, acción por acción |
| [Modelo de datos](05-MODELO-DE-DATOS.md) | Las tablas por área y por qué existe cada una |
| [Alcance del MVP](08-ALCANCE-DEL-MVP.md) | Qué se construye primero, en qué orden y por qué |

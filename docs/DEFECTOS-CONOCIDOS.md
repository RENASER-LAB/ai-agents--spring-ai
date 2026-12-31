# Defectos conocidos

**Lo que está roto, se sabe, y sigue abierto.** No es un historial: en cuanto algo se arregla,
sale de aquí y su explicación se va al documento que corresponda. Si algo está en esta lista es
porque hoy, tal como está desplegado, puede pasarle a alguien.

Cada entrada dice tres cosas: **qué le pasa a una persona de verdad**, **por qué pasa** y **qué
haría falta para arreglarlo**. Sin lo tercero, una lista así solo sirve para preocupar.

> **Por qué existe este documento.** Los defectos que se conocen y no se escriben se vuelven a
> descubrir cada pocos meses, normalmente con un candidato dentro. Lo que **ya está arreglado**
> no vive aquí: vive en el documento de su tema, en `CLAUDE.MD` o en el javadoc de su clase.

**Los números no se corren ni se reutilizan.** Otros documentos citan las entradas por su número,
así que la que se cierra deja su hueco.

Última revisión: **31/12/2026**.

---

## 2 · El enlace del enunciado caduca, y puede quedar imposible de renovar

**Qué le pasa a alguien.** Al candidato le llega el correo de la prueba y **el enlace al
enunciado no abre**. No hay enunciado, no hay prueba.

> ⚠️ **Desde el 10/10/2026 los correos nuevos ya no llevan ese enlace**: `{{enlacePrueba}}` va
> siempre vacía, porque el caso se lee dentro del reloj (ver [Prueba del puesto](PRUEBA-DEL-PUESTO.md),
> «Nada antes del reloj»). Lo de abajo sigue valiendo para lo que guarda `url_consigna` y para
> los correos que ya salieron. Esos tienen además el problema contrario: **los enviados antes del
> 03/10/2026 llevan el enlace largo, que todavía abre el PDF sin empezar la prueba**.
>
> **Desde la `V74` (16/10/2026) solo queda en las plantillas.** El editor de la prueba guarda el
> archivo y ya no fabrica ningún enlace, `version_banco.url_consigna` se vació y el portal abre el
> adjunto con uno fresco. Lo de abajo vale para `version_plantilla_prueba.url_consigna`, que la
> `V74` no tocó porque allí no hay archivo. Y el caso de la copia ya no se da: el copiador de
> instrumentos no copia pruebas.

**Por qué pasa.** El enunciado se sube al almacén y **el enlace se firma en ese momento, para 180
días**, y se guarda ya firmado en `version_plantilla_prueba.url_consigna`. El correo no vuelve a
firmar nada: pega lo que hay guardado. Así que la cuenta atrás empieza el día que alguien sube el
archivo, no el día que se invita a nadie. Una convocatoria que recluta más de seis meses —o una
plantilla preparada con mucha antelación— manda un enlace muerto.

**El caso feo, y está comprobado en el código.** Subir el enunciado **solo se permite mientras la
versión está en `BORRADOR`**. Y `CopiadorDeInstrumentosImpl`, cuando una empresa se lleva una
copia de una prueba de la plataforma, copia `urlConsigna` **tal cual** —con la caducidad ya
corriendo del original— y construye la versión nueva con `estado("PUBLICADA")`. Las dos cosas
juntas dan el caso sin salida: esa empresa recibe un enlace que va a morir y **ninguna forma de
volver a subir el archivo**, porque su versión nunca pasa por borrador. La única salida es crear
una versión nueva entera y rehacerla.

**Por qué son 180 días y no cinco minutos.** El enlace corriente de descarga dura cinco minutos a
propósito, porque un currículum que circule por un chat es el dato de una persona. El enunciado
no es el dato de nadie —es el examen que reciben todos los candidatos de esa vacante— y antes se
repartía como un enlace de Drive abierto que no caducaba nunca. Lo de hoy es menos público que
aquello, no más. **El número no es el problema.**

**Qué haría falta.** Guardar el **`archivo_id`** en vez de la URL, y firmar el enlace **al mandar
el correo**. Entonces no caduca nunca porque se emite fresco cada vez, y de paso la copia entre
empresas hereda un archivo y no una cuenta atrás.

---

## 3 · El cambio inesperado puede no aparecer nunca

**Qué le pasa a alguien.** Un candidato rinde la prueba, **nunca ve el cambio inesperado**, y se
le califica igual por cómo se adaptó a él. La instrucción del agente que califica dice que cómo
se reaccionó al cambio forma parte de lo que se mide.

**Por qué pasa.** La versión de la plantilla guarda un rango —«entre el minuto 30 y el 50»— y al
empezar se sortea uno concreto. **Ese sorteo no mira cuánto dura de verdad la prueba.** Si la
vacante fijó 10 minutos para su etapa técnica, el reloj cierra en el 10, el barrido entrega sola
la prueba, y el minuto 30 no llega nunca.

**Qué lo sostenía antes.** El rango de 60 a 120 minutos que se exigía al publicar: con esa
horquilla, un cambio sorteado entre el 30 y el 50 siempre cabía. **Ese rango se retiró el
31/08/2026** —decisión de Renaser— y con él se fue la garantía, sin que nadie se diera cuenta de
que la sostenía.

⚠️ **Y no había red debajo.** El diccionario de datos afirmaba que los minutos del cambio «tienen
que caber dentro de `duracion_minutos`». **Esa restricción no existe** —ni CHECK en ninguna
migración, ni comprobación en el código— y nunca existió. Corregido en el documento el
01/09/2026.

**A quién afecta hoy: a nadie.** Medido el 01/09/2026 contra la base: **una sola versión publicada
tiene cambio configurado, y ningún candidato la ha rendido nunca.** Es un dato de ese día, no algo
que se pueda volver a deducir del código: si alguien configura una prueba corta con cambio, deja
de ser cierto.

**Qué haría falta.** Decidir primero cuál de las dos: rechazar al publicar un rango que no quepa
en la duración —que devuelve el problema a quien escribe la prueba, pero no ve los minutos que
pondrá la vacante— o acotar el sorteo a la duración efectiva al empezar el intento, que es donde
por fin se sabe el número de verdad. Lo segundo parece mejor y hay que confirmarlo con Renaser:
cambia dónde aparece el cambio respecto de lo que la plantilla pidió.

**Está escrito en un test**, saltado a propósito: el método `elCambioInesperadoCabeDentroDelReloj`
de `RelojDeLaEtapaTecnicaQaTest`. ⚠️ **La clase entera no está saltada** —los otros dos casos
pasan y son la red de los dos defectos hermanos que sí se arreglaron—: es ese método y solo ese.
Cuando se decida qué hacer, se le quita el `@Disabled` y tiene que pasar.

---

## 4 · La subida del enunciado no se ha probado contra un almacén de verdad

**Qué no se sabe.** Que el archivo se sirva. Está probado que se sube, que la URL se guarda en la
versión y que se audita; **no** que el enlace, puesto en un navegador, devuelva el PDF.

**Por qué.** En local y en los tests el almacén es un doble en memoria que reparte direcciones
`memoria://…`. Firman, se guardan y todo queda verde sin que ningún byte salga a ninguna parte.
El almacén de verdad es Supabase, y el camino de firmar para 180 días —que es nuevo, no el de
cinco minutos de siempre— no lo ha recorrido nunca un archivo real.

**Qué haría falta.** Subir un enunciado contra el entorno de Pruebas, abrir el enlace en un
navegador y comprobar que descarga. Diez minutos. Mientras no se haga, **no invitar a una tanda
con un enunciado subido por el panel** sin abrirlo antes uno mismo.

---

## 5 · Un JSON mal escrito contra la API devuelve 500 en vez de 400

**Qué le pasa a alguien.** Quien consume la API —hoy el frontend, mañana quien integre— manda un
cuerpo con una coma de más, una llave sin cerrar o un número donde iba un texto, y recibe **un 500
sin explicación**. El error dice «fallo del servidor» cuando lo que pasa es que el mensaje venía
mal escrito, así que quien lo recibe busca la avería en el sitio equivocado. Y en el registro del
servidor esos fallos se mezclan con los que sí son averías de verdad.

**Por qué pasa.** `ManejadorErrores` enumera las excepciones del proyecto para traducirlas a un
código y un mensaje, pero **no cubre las que lanza Spring MVC antes de llegar a ningún controlador**
—`HttpMessageNotReadableException` la primera—. Nadie las atrapa, así que salen por el camino por
defecto, que es el 500.

**Es deuda anterior a esta rama**, y es **la causa conocida de casi todos los fallos del fuzzing**
de la API: el barrido manda cuerpos deformes a propósito y cuenta 500 donde debería contar 400.
Comprobado a mano el **15/09/2026**, y visto otra vez el **09/10/2026** en el guardado de «Acerca
de ti» del perfil (`PUT /api/v1/portal/perfil`): un valor de tipo equivocado en el cuerpo
responde 500.

**Lo que ya se cerró** (13/10/2026). Un **parámetro obligatorio que falta** en la dirección
(`MissingServletRequestParameterException`) responde ya 400 con su nombre —por ejemplo `GET
/panel/agentes-ia/instrucciones` sin `agenteCodigo`—. Y la puerta de las integraciones
(`/api/v1/integraciones/whatsapp/…`) atrapa su propio cuerpo ilegible: ahí un JSON mal escrito es
`400 VALIDACION`. En el resto de la API el cuerpo ilegible sigue saliendo como 500, y **el método
equivocado también**: QA lo vio el 13/10/2026 en `GET /portal/cuenta/telefono` (la ruta solo
admite `PUT`), en `GET /panel/postulaciones/{id}/transiciones`, y en la puerta del bot con un
método equivocado o una barra final (`POST /vinculos/`). El bot usa `POST` y las rutas exactas,
y para él un 5xx es reintentable, así que no le afecta. Visto otra vez por QA el **18/11/2026** en
los dos guardados de «Perfil de la empresa» (`PUT /panel/organizacion/presentacion` y
`PUT /panel/organizacion/presentacion/brochure`): un cuerpo que no es JSON responde 500. El panel
siempre manda JSON, así que no le pasa a nadie que use la pantalla.

**Qué haría falta.** Añadir a `ManejadorErrores` los `@ExceptionHandler` de las excepciones de
Spring MVC que faltan —cuerpo ilegible, tipo que no convierte, método no permitido— con
el mismo formato de error que ya usa el resto. Es un archivo y ningún cambio de contrato: lo que
cambia es el número que se devuelve, de 500 a 400. Conviene hacerlo antes de volver a medir el
fuzzing, porque hasta entonces su cifra no dice casi nada.

---

## 6 · La suite de extremo a extremo sale con 19 fallos de fondo — resuelto el 25/09/2026

Se conserva el número para que no se reutilice. Las pruebas del ranking ahora ponen su
escenario en el navegador en vez de esperarlo de la base, `scripts/sembrar-escenario-e2e.py` se
retiró, y la suite corre en verde, sin fallos de fondo (294 pasan, 0 fallan y 8 se saltan, las de
IA real). El detalle está en el documento de clasificación del frontend,
`~/Documentos/RenaserOsPostulantes/docs/SUITE-E2E-CLASIFICACION-2026-09-25.md`.

---

## 7 · Cinco puntos del Perfil Integral están reservados a algo que nadie calcula

**Qué le pasa a alguien.** Quien abra el reparto de pesos de la **versión inicial** ve que el
Perfil Integral vale 40 y que dentro de ese 40 el **psicométrico se lleva 5**. Es mentira: el
módulo psicométrico no existe, nadie pone esa nota y **ninguna cuenta del sistema lee ese peso**.
Quien configure los pesos creyendo que ahí se mide algo —o quien le explique el reparto al
cliente leyendo la tabla— está contando con una medición que no ocurre.

**Por qué pasa.** La nota del Perfil Integral se arma con **dos cosas y solo dos**: el currículum
y la evaluación, cada una por su peso y divididas entre lo que suman esas dos. El psicométrico ni
entra en la suma ni aparece en el divisor, así que esos cinco puntos **no le bajan la nota a
nadie**: simplemente se ignoran. Lo que sí sigue vivo es el componente: la base lo acepta como
valor válido de la columna, el endpoint de pesos lo admite y la comprobación de publicar exige
que los componentes sumen lo mismo que pesa la etapa —con el psicométrico dentro de esa suma—.
Una versión que le dé peso pasa todas las puertas y no la calcula nadie. De la tercera versión de
pesos en adelante las migraciones lo dejaron en **0** y repartieron sus puntos entre el currículum
y la evaluación —que es lo que dicen los documentos—, pero **la versión inicial sembrada sigue
con 10 / 5 / 25**.

**Qué haría falta.** Decidir una de dos, y no las dos a medias: que la versión inicial deje el
psicométrico en 0 como las demás —una migración de datos, sin tocar el esquema—, o que publicar
una versión que le dé peso a un componente que nadie calcula **avise o se niegue**, en vez de
aceptarlo en silencio. Mientras tanto, al leer un reparto de pesos hay que mirar el número del
psicométrico: si no es 0, esos puntos no están midiendo nada.

⚠️ **Esto no es parte del formato nuevo del Excel del ranking** (16/09/2026) ni se tocó con él;
se anota aquí porque salió al verificar los pesos que esa hoja combina.

---

## 8 · La lectura de currículums depende de un nombre que el proveedor ya retiró

**Qué le pasa a alguien.** Depende de cómo caiga el día que el proveedor toque ese nombre, y los
dos finales están comprobados en la configuración:

- **Si lo reenruta**, nadie ve un error: leer cada currículum pasa a tardar varias veces más
  —medido el 17/09/2026, cuatro—, así que quien acaba de cargar una tanda la ve arrastrarse sin
  ninguna explicación en pantalla.
- **Si lo retira de verdad**, la lectura del currículum muere tras los tres intentos y el mensaje
  del registro **no señala la causa**: no casa con ninguna de las conocidas —saldo, clave, exceso
  de llamadas—, así que quien lo mire buscará en el sitio equivocado.

**Por qué pasa.** Al leer un currículum no se quiere que el modelo piense antes de contestar: se
quiere ordenar la tanda rápido. Ese nombre retirado es **hoy la única forma de pedirlo callado**,
porque la forma nueva es un parámetro que la versión de Spring AI del proyecto no expone. Es deuda
tomada a sabiendas, no un descuido.

**Qué haría falta.** Que Spring AI deje apagar el pensamiento por su cuenta; entonces el alias
sobra y el nombre se cambia en una línea. Hasta ese día, lo único que se puede hacer es mirar de
vez en cuando qué nombres sigue sirviendo el proveedor. El contexto entero está en
[El modelo cambió de nombre](EL-MODELO-CAMBIO-DE-NOMBRE.md).

---

## 9 · El gasto de IA que se muestra no es el importe de la factura

**Qué le pasa a alguien.** Quien mire cuánto lleva gastado una empresa **está viendo una
aproximación**, no la factura, y no hay nada en pantalla que lo diga. Se queda corta en lo que se
haya llamado de madrugada —el proveedor cobra el doble en esa franja— y se pasa en lo que el
proveedor haya reconocido de una consulta repetida, que cuesta cincuenta veces menos. La tabla de
precios **no distingue ninguna de las dos cosas**.

**Por qué pasa.** Hay que elegir un número por modelo, y se eligió el de fuera de punta, que es la
franja donde ocurre casi todo el trabajo real: en horario de oficina peruano la punta ni siquiera
ha empezado. Elegir el caro habría significado equivocarse el doble en el 100% del tráfico para
cubrir una minoría, y el coste de equivocarse por ahí es peor que el del importe: es lo
de abajo.

**Y hay un freno que no avisa.** Cuando una empresa cruza su tope, los trabajos nuevos se quedan
esperando, **no sale ningún correo** y el candidato ve su proceso «en curso», indistinguible de
uno que avanza; no se destraba hasta que alguien sube el tope o empieza el mes. Eso es
independiente del precio, pero es lo que convierte un error de cálculo en una postulación
congelada en silencio. **Hoy no le pasa a nadie porque ninguna empresa tiene tope puesto.**

**Qué haría falta.** Para el importe: cuadrar contra una factura real y registrar entonces la
tarifa buena —una nueva, nunca editando la vieja, o se reescribiría el pasado—. Para el freno: que
avise a alguien, que hoy no lo hace. Y si algún día se programan tandas de madrugada, decidir si
la tabla aprende a distinguir la franja horaria antes de que el desvío importe.

---

## 10 · La diferencia entre «no la terminó» y «falta calificarla» no llega a todas partes

**Qué le pasa a alguien.** Desde el 18/09/2026 la pestaña «Prueba del puesto» separa la prueba que
el candidato no terminó de la que entregó y espera nota. **En dos sitios no.** Quien lleva una
vacante que rinde el **cuestionario técnico** sigue viendo el texto de siempre en todas las filas
sin nota, también en las de quien ya entregó, y no tiene desde el ranking manera de saber cuál es
cuál. Y quien descarga el Excel lee «rúbrica incompleta» en la columna de la nota técnica en
cualquier fila sin nota —desde la `V89`, 18/11/2026, salvo la de quien no completó la prueba, que
va en blanco—, aunque la pantalla desde la que lo bajó distinga «Pendiente de calificación», «En
curso» y «Sin empezar»: la hoja se reenvía y se lee lejos del panel, que es donde más falta hace la
explicación.

**Por qué pasa.** La distinción sale de `intento_prueba`, y el cuestionario técnico no escribe
ahí: se rinde y se califica pregunta a pregunta sobre `Evaluacion`. Esas filas salen con el valor
neutro y conservan el texto anterior. En el volcado, `estadoPrueba` solo se mira para dejar en
blanco a quien no la completó: para cualquier otra ausencia la celda tiene un solo texto.

**No es una regresión, es el alcance que se decidió.** Antes de esa fecha la diferencia no se veía
en ninguno de los dos sitios. Se escribe aquí para que no se vuelva a descubrir con una tanda
delante.

**Qué haría falta.** Para el cuestionario: sacar del examen técnico lo mismo que hoy dice el
intento —si hubo entrega, si la hizo la persona o el reloj, si sigue abierta— y traducirlo a los
mismos valores. Para el Excel: escribir en la celda el texto que ya usa la tabla, ahora que
`estadoPrueba` llega al volcado. Antes de eso conviene decidir si la hoja debe decir exactamente lo mismo que la
pantalla, porque hoy el cliente no espera que difieran.

---

## 11 · Cerrar una postulación no suelta su plaza en la sesión de simulación

**Qué le pasa a alguien.** Quien ya eligió fecha para la simulación ocupa una plaza del cupo de
esa sesión. Si su postulación se cierra a mano —o porque se eliminó su vacante (RF-14d)—, la
plaza **sigue ocupada**: la sesión puede figurar llena y otro candidato —de la misma vacante o de
otra que comparta la sesión— se queda esperando fecha sin que haga falta.

**Por qué pasa.** El cupo cuenta las inscripciones con `es_vigente = true`
(`SesionSimulacionRepository.disponiblesPara`), y solo dos caminos las marcan como no vigentes:
cancelar la sesión y marcar que la persona no asistió. `MaquinaEstados` no toca inscripciones al
cerrar. La eliminación de vacantes reutiliza ese mismo cierre y tiene, a propósito, exactamente
la misma paridad: el RF-14d pide que libere lo mismo que un cierre manual, incluida esta plaza, y
hoy ninguno de los dos la libera. QA lo registró como limitación previa al aprobar la entrega del
21/09/2026.

**Qué haría falta.** Al cerrar una postulación, marcar no vigente su inscripción y recalcular la
disponibilidad de la sesión, como ya hace la cancelación. Antes, decidir si vale para cualquier
cierre o solo para los que decide una persona, y si a quien esperaba fecha se le avisa.

---

## 12 · Crear cuenta o aceptar una invitación con una contraseña muy larga da un error en inglés

**Qué le pasa a alguien.** Quien crea su cuenta en el portal, o acepta la invitación al panel,
con una contraseña muy larga —o no tan larga, pero con muchas tildes, «ñ» o emojis— recibe un
error bajo el campo que dice, en inglés, «password cannot be more than 72 bytes». No entiende
qué pasó ni cuánto tiene que acortarla.

**Por qué pasa.** BCrypt, con el que se guardan las contraseñas, acepta como mucho 72 bytes, y
una tilde o una «ñ» ocupan dos y un emoji cuatro. Las pantallas de contraseña nueva por enlace
(22/09/2026) lo comprueban antes con `@CabeEnBcrypt` y dan un motivo en español; crear la
cuenta (`POST /portal/cuentas`) y aceptar la invitación (`POST /panel/auth/invitacion`) no
llevan esa validación, y el texto de Spring Security llega tal cual. QA lo registró como fuera
del alcance de esa entrega.

**Qué haría falta.** Poner `@CabeEnBcrypt` en la contraseña de esos dos cuerpos, y en el
frontend la misma comprobación que ya usan las pantallas de contraseña nueva, con el mismo
mensaje: «La contraseña es demasiado larga. Usa como máximo 72 caracteres; las letras con
tilde, la ñ y los emojis cuentan por más de uno.».

---

## 13 · Un texto de consentimiento puede decir «S.A.C..»

**Qué le pasa a alguien.** En un texto de consentimiento donde el nombre de la empresa cierra
la frase, cuando esa empresa es la plataforma se lee «RENASER CONSULTING S.A.C..», con el punto
repetido. No cambia lo que se acepta, pero es un texto legal y se nota.

**Por qué pasa.** El nombre de la plataforma ya acaba en punto («RENASER CONSULTING S.A.C.»,
desde la `V54`), y el texto pone el punto de la frase justo después. Los dos correos de la
contraseña olvidada (`V61`) se escribieron para que ninguna frase termine en el nombre; los
consentimientos de la `V54` no. QA lo vio el 22/09/2026 y quedó fuera de esa entrega.

**Qué haría falta.** Localizar las frases que terminan en el nombre de la empresa y
reescribirlas en una versión nueva del texto —los textos publicados no se editan—, o que quien
compone el texto no añada un punto si el nombre ya acaba en uno. Lo primero pasa por el
abogado que tiene que firmar los textos.

---

## 14 · La ficha le dice a Dirección que no puede ver la pretensión, cuando es la vacante la que no publica sueldo

**Qué le pasa a alguien.** Alguien de Dirección, que sí tiene permiso para ver lo que pide cada
candidato, abre la ficha de una fila del ranking en una vacante que no publica su sueldo. En vez
de «esta vacante no publica su remuneración, así que no se le pidió», lee «Tu rol no puede ver la
pretensión salarial: solo Dirección la ve…». Se le dice que le falta un permiso que tiene.

**Por qué pasa.** La ficha (`GET /panel/postulaciones/{id}`) junta en una sola condición dos
cosas distintas: tener `ver_pretension` y que la vacante enseñe lo que paga. Cuando falla la
segunda, el motivo que se elige es el de la primera, y la frase sobre la vacante no llega a
salir nunca. Viene de antes; QA lo vio el 23/09/2026 al revisar los filtros del ranking y quedó
fuera de esa entrega. El panel «Filtros» sí dice lo correcto en su ayuda de Pretensión.

**Qué haría falta.** Mirar el permiso y la vacante por separado al elegir el motivo: sin
permiso, la frase del rol; con permiso y vacante que no publica sueldo, la de la vacante. Las
reglas del sueldo están en [El sueldo, de los dos lados](EL-SUELDO-DE-LOS-DOS-LADOS.md).

---

## 15 · En una vacante que cambió de prueba con gente dentro, la tabla y el Excel no cuentan lo mismo

**Qué le pasa a alguien.** En la vacante 13, quien enciende «Ver los criterios en la tabla» en la
pestaña «Prueba del puesto» ve, detrás de los 7 criterios de la prueba de Administrador, las 4
columnas de la prueba demo —«Criterio de priorización», «Qué deja fuera», «Claridad» y «Reacción
al cambio»—, vacías para casi todos. El Excel de esa pestaña, desde el 26/09/2026, ya solo trae
las 7 de Administrador: pantalla y hoja tienen columnas distintas. Y en la hoja quedan dos
límites aceptados:

- quien rindió la demo y tiene nota de etapa sigue mostrando esa cifra, que es de otra prueba,
  en «Nota Examen Técnico» y «Nota Combinada», al lado de quienes rindieron la vigente. En las
  20 filas descargadas el 24/09 no hay ninguna nota en los criterios de la demo; del resto de la
  tanda no se sabe;
- un criterio de la demo con el mismo nombre, código y techo que uno de Administrador llenaría
  la celda de este. En la vacante 13 no pasa: ninguno coincide.

**Por qué pasa.** La vacante tenía puesta la demo y se cambió a la de Administrador cuando al
menos dos candidatos ya la habían abierto. Cada uno queda atado a la versión con la que abrió su
prueba (RF-90). La tabla arma sus columnas juntando las rúbricas de todas las filas; la hoja las
saca de la prueba vigente de la vacante, y las notas de la demo van en su «Justificación
detallada». Las celdas se emparejan por nombre, código y techo desde el 16/09. No aparecerán
casos nuevos: desde el 27/08 una vacante con postulantes no puede cambiar de prueba.

**No es un olvido, es el alcance que se decidió** el 25/09/2026 para mantener mínimo el arreglo
del Excel: la tabla, marcar a quien rindió otra prueba y su nota combinada o su lugar en el orden
quedaron fuera. Ninguna nota se pierde ni se recalcula.

**Qué haría falta.** Que la tabla del panel saque también las columnas de la prueba vigente, y
decidir qué se hace con quien rindió la anterior: marcarlo, apartar su nota del orden o dejarlo
como está. Es otra spec.

---

## 16 · Dos personas que corrigen el mismo dato de una vacante a la vez pueden dejar una auditoría con el «antes» equivocado

**Qué le pasa a alguien.** Dos personas del equipo cambian a la vez el mismo dato de una vacante
desde el lápiz, la tarjeta del sueldo o la fecha límite de su prueba —por ejemplo, las dos tocan
el título—. Gana el último guardado, como siempre, pero su línea de auditoría puede decir «de X a
Y» con una X que ya no era la que había: la del primero, que confirmó en medio.

**Por qué pasa.** Desde la `V72` (12/10/2026) las escrituras de la configuración de la vacante
—publicar, plantillas, aplicación de la evaluación, interruptor del pase, nota mínima, pesos,
instrumento, origen de las preguntas, cerrar y el cierre de la prueba, entre otras— bloquean su fila y van de
una en una, así que cada una audita desde lo que dejó la anterior. Editar con el lápiz, el sueldo
y la fecha límite no bloquean: solo escriben las columnas que cambiaron (`@DynamicUpdate` en
`Vacante`), lo que impide que pisen un dato que no tocaban, pero no ordena dos cambios del mismo
dato. Se dejó así en esa entrega.

**Qué haría falta.** Que esas tres rutas lean la vacante con el mismo bloqueo que las demás
(`VacanteRepository.bloquear`).

---

## 17 · Muchas notas a mano a la vez dejan al backend sin conexiones, y el pase automático se pierde

**Qué le pasa a alguien.** En una vacante con «calificar y avanzar sola», el equipo pone a la vez
muchas notas del Perfil Integral —24 a 36 peticiones en paralelo—. Durante unos 30 segundos el
backend se queda sin conexiones a la base: parte de esas notas, y cualquier otra petición que
llegue en ese rato —el tablón público del portal incluido—, responden **500** a los 30 segundos. Y
a quien con su nota nueva llegaba a la mínima **el pase automático no lo mueve**: se queda en «por
confirmar» y lo tiene que pasar el equipo. Las notas que respondieron 200 quedan guardadas.

**Por qué pasa.** Viene de main, del pase automático de la `V72` (PR #120), no del cambio de
pesos. Al confirmarse una nota recalculada, `PaseAutomaticoTrasCalificar` corre con la conexión de
esa transacción todavía atada al hilo, y `PaseAutomatico` abre otra (`REQUIRES_NEW`) para mover a
la persona. Cada petición retiene una conexión y pide la segunda: con el pool lleno, todas esperan
una que nadie suelta hasta que vence la espera. El registro lo dice con «Connection is not
available, request timed out» y «PASE_AUTOMATICO: la postulación N se queda esperando a una
persona».

**Cuándo aparece.** Medido por QA el 16/10/2026 contra el clon del harness, con 10 conexiones y 30
segundos de espera, sin ningún interbloqueo en la base: sin cambios de pesos, nunca con 9 a 12
notas a la vez y siempre con 24 a 36. Con cambios de pesos reales al mismo tiempo apareció ya con
12 notas sobre la misma persona (2 de 5 rondas), porque mientras el cambio corre cada nota espera
al cerrojo de los pesos con su conexión tomada. El perfil `pruebas` pone 12 conexiones y 10
segundos de espera, y con ese tamaño no se midió.

**Qué haría falta.** Que el pase no retenga una conexión mientras pide otra —soltar la de la nota
antes de mover a la persona, por ejemplo encolando el pase— y repetir la medición. Subir el pool
solo mueve el umbral. Es otra spec.

---

## 18 · Dos escrituras del mismo dato de una postulación a la vez: gana la última, con lo que leyó

**Qué le pasa a alguien.** Dos caminos que no son un cambio de pesos escriben a la vez la misma
columna de la misma postulación —por ejemplo, dos que rehacen el grupo de prioridad de la misma
persona— y el que confirma el último deja su valor, calculado con lo que leyó antes de que el
otro confirmara. Ningún caso de la QA lo produjo: se sabe por cómo está construido.

**Por qué pasa.** Lo que se arregló con el cambio de pesos (`V74`) ordena lo que choca con ese
cambio: quien escribe una nota toma el cerrojo compartido de la vacante (`FOR SHARE`) y espera al
cambio, o el cambio lo espera a él, y después relee la postulación. Pero dos cerrojos compartidos
no se esperan entre sí, y `@DynamicUpdate` en `Postulacion` solo impide pisar columnas que el otro
no tocaba. Dos escrituras del mismo dato siguen sin orden, como en la vacante con el defecto 16. Se
dejó así en esa entrega. Las reglas, en [Reglas del código](REGLAS-DEL-CODIGO.md).

**Qué haría falta.** Ordenar las escrituras de la misma postulación —bloquear su fila al
escribirla, o comprobar al guardar que nadie la cambió en medio— en los caminos que escriben el
grupo o el estado, y medir antes cuánto frena eso las notas en paralelo, que hoy no se esperan.

---

## 19 · La nota de la IA que cierra la prueba del editor no se ha probado con un cambio de pesos a mitad

**Qué no se sabe.** Que la nota que pone la IA a la prueba del editor, si llega mientras alguien
cambia los pesos de la vacante, salga con la versión nueva y no pise nada. Los demás caminos que
escriben una nota con un cambio a mitad —el ajuste a mano, las entregas de la prueba y de la
evaluación, el barrido de vencidas, el avance y el descarte del equipo— los cubren las pruebas de
integración de carrera (`FlujoPesosConCandidatosIT`, `MientrasCambianLosPesosIT` y
`NotasQueSeCierranConCambioDePesosIT`) o los reprodujo QA en vivo. Este no.

**Por qué.** La IA va apagada en el preview del harness, así que QA no pudo ejercitarla, y no hay
prueba de integración que la cruce con un cambio. Lo que sí se revisó en el código:
`PuentePruebaIaImpl.guardarNotasPruebaPropia` abre su propia transacción, toma el cerrojo de los
pesos (`CierreDeLaPruebaPropia.esperarAlCambioDePesos`) antes de tocar ninguna nota y cierra por
`cierre.recalcular`, el mismo camino que la nota a mano que sí se probó; no escribe el grupo, y
con `@DynamicUpdate` su paso a «por confirmar» solo escribe el estado y `movido_en`.

**Qué haría falta.** Una prueba de integración con el agente simulado que entregue la nota de la
IA mientras otra sesión retiene un cambio de pesos, como las de `MientrasCambianLosPesosIT`. O
comprobarlo a mano con un backend local con la cola y la IA encendidas.

---

## 20 · «Qué buscar en el CV» deja pasar las formas de pedir algo prohibido que no conoce

**Qué le pasa a alguien.** Quien crea una vacante escribe en «Qué buscar en el CV» algo que no
sirve para elegir a nadie, pero con una forma que la lista no tiene, y se guarda: la IA lo busca
en cada CV y entra en la nota. Se conocen tres: «Madres de familia» (en plural; «Madre de familia»
sí se bloquea), «Entre 18 y 35» (una edad sin «años» ni «menor» o «mayor») y «Testigo de Jehová»
(una religión que no está en la lista).

**Por qué pasa.** Es lo decidido: el filtro es una lista cerrada (decisión de alcance del
13/11/2026). Bloquea los ejemplos de la spec y los casos que probó QA, y deja fuera cualquier otra
forma de decirlo. Lo que no cambia: la instrucción del agente le prohíbe deducir esos datos del
nombre, las fechas, los lugares o la foto, y el CV le llega recortado como siempre. Las reglas, en
[Calificación con IA](CALIFICACION-CON-IA.md), «Qué buscar en el CV».

**Qué haría falta.** Añadir cada forma nueva a las dos listas —`ReglasQueBuscarEnElCv` en el
backend y `reglasQueBuscar.ts` en el panel— con su caso en las pruebas de las dos. Las líneas
escritas se pueden revisar en `linea_busqueda_cv`.

---

## 21 · El recorte del CV deja pasar algunas formas de escribir la edad

**Qué le pasa a alguien.** Un candidato escribe su edad de una forma que el recorte no reconoce, y
la cifra llega a la IA, que es un tercero. Se conocen estas: «Juan Pérez, más de 30 años», «Tengo
poco más de 30 años», «Mujer de unos 34 años» o «de casi 34 años», un nombre seguido de «-», «·» o
«|» en vez de coma, «más de 30 años» sola en su línea, «con 34 años», una «ñ» escrita como «n» más
una tilde suelta —como sale de algunos PDF— y «34 añosEn», con la palabra siguiente pegada.

**Por qué pasa.** Es lo decidido el 16/11/2026, al dejar de tapar los años de experiencia: toda
«N años» se tapa salvo una lista corta de formas de trabajo, y unas pocas señales de edad tapan
siempre. Esas formas no son señal o caen en la lista de lo que se deja ver. Lo que no cambia: cada
llamada lleva una regla fija que le pide al modelo ignorar la edad, el sexo, el estado civil, los
hijos y la nacionalidad, y ninguna edición de la instrucción la quita. Las reglas, en [Calificación
con IA](CALIFICACION-CON-IA.md), «La edad se tapa; los años de experiencia, no».

**Qué haría falta.** Añadir cada forma nueva a `ReglaDeLaEdad`, con su caso en la batería de
pruebas del anonimizador, cuidando de no volver a tapar «N años de experiencia». Lo que de verdad
salió hacia la IA se puede revisar en `cv.texto_anonimizado` y en `ejecucion_ia.envio`.

---

## 22 · Borrar los datos de una persona no vacía el teléfono que la IA leyó de su CV

**Qué le pasa a alguien.** Quien pidió borrar sus datos conserva su número en `dato_cv.telefono`,
el que la IA sacó del currículum. El visor de informes no lo enseña —de una persona anonimizada no
sale ningún celular—, pero el dato sigue en la base.

**Por qué pasa.** El borrado vacía el celular de la cuenta (`persona.telefono`) y no toca la ficha
que la IA sacó del CV. Se vio el 16/11/2026, al poner el celular en el visor, y quedó fuera de esa
spec.

**Qué haría falta.** Que el borrado vacíe también `dato_cv.telefono` —y revisar si el resto de
esa ficha, como el nombre y el correo, corre la misma suerte—, con una prueba que lo compruebe.

---

## 23 · El informe general no reconoce todas las formas de preguntar por el sueldo

> El 23, el 24 y el 25 son del informe general de la vacante (`V101`), **construido y todavía sin
> desplegar**: le pasarán a alguien cuando se empiece a usar.

**Qué le pasa a alguien.** Una vacante pregunta con sus propias palabras cuánto quiere ganar la
persona, y el sistema no se da cuenta de que habla del sueldo. Entonces la respuesta puede salir en
la comparación, ir a la IA y quedar en el PDF, que se reenvía. La cifra que la persona declara al
postular no tiene este problema: esa nunca va a la IA ni a un PDF.

**Por qué pasa.** El sistema decide si una pregunta o una respuesta hablan del sueldo **por sus
palabras** (`LoQuePideGanar`), y hay maneras de decirlo que no conoce. Se decidió el 31/12/2026 no
alargar más esa lista: siempre quedaría una forma fuera.

**Qué haría falta.** Que quien escribe la pregunta pueda marcarla como «habla del sueldo», y que el
informe mire la marca y no las palabras. Va en una spec aparte. Mientras tanto, si una vacante
pregunta por el sueldo en una pregunta abierta, revisar el PDF antes de mandarlo.

---

## 24 · Un enlace de LinkedIn o GitHub puede llevar el celular al PDF del informe general

**Qué le pasa a alguien.** Quien usa su celular como nombre de usuario en LinkedIn o en GitHub lo ve
salir en el PDF, dentro de la dirección del enlace, aunque el informe promete que ahí no va.

**Por qué pasa.** Esas páginas ponen números largos en sus direcciones, y muchos parecen un celular
sin serlo. Para no quitar enlaces buenos, en linkedin.com, github.com, google.com, vimeo.com y
behance.net un número de nueve cifras no se toma por un celular (`DireccionConContacto`). En las demás
direcciones, y en todo el texto, sí se tapa.

**Qué haría falta.** Comparar el número de la dirección con el celular de esa misma persona, y quitar
el enlace solo si coinciden.

---

## 25 · La IA puede dejar pasar una frase indirecta en el informe general

**Qué le pasa a alguien.** Un texto del informe general le recomienda contratar a una persona, la
pone por delante de quien va antes o insinúa algo de su vida privada **sin decirlo a las claras**, y
quien decide lo lee como si fuera un dato. También pasa al revés: se tira un texto correcto y en su
lugar sale la frase hecha con los datos.

**Por qué pasa.** Cada texto pasa dos filtros, las reglas del sistema y una segunda llamada a la IA, y
ninguno entiende todas las formas de decir algo. Se aceptó el 31/12/2026: el orden y las notas los
calcula el sistema y no dependen de esos textos, y el informe dice que la decisión la toma una
persona. Las reglas, en [Calificación con IA](CALIFICACION-CON-IA.md), «El informe general de la
vacante».

**Qué haría falta.** Probarlo con la IA de verdad antes de usarlo en casos reales, como pide el
[Estado del proyecto](ESTADO-DEL-PROYECTO.md), y corregir su instrucción desde el panel con las
frases que se cuelen. Lo que la IA contestó se puede revisar en `ejecucion_ia`.

---

## Documentos relacionados

- [El modelo cambió de nombre](EL-MODELO-CAMBIO-DE-NOMBRE.md) — de dónde salen el 8 y el 9
- [La prueba del puesto, por dentro](PRUEBA-DEL-PUESTO.md) — de dónde sale el 10: qué dice la
  pestaña cuando no hay nota, y con qué se decide
- [Requisitos funcionales](01-REQUISITOS-FUNCIONALES.md) — el rango de duración retirado está en
  RF-76 y el cambio inesperado en RF-77
- [Modelo de datos](05-MODELO-DE-DATOS.md) — qué impide la base y qué no
- [Diccionario de datos](07-DICCIONARIO-DE-DATOS.md) — las columnas que salen aquí, una por una
- [Comprobaciones automáticas](COMPROBACIONES-AUTOMATICAS.md) — qué se comprueba solo
- [Trabajar en local](TRABAJAR-EN-LOCAL.md) — cómo se corren las pruebas de extremo a extremo, y
  las dos trampas que hacen que mientan

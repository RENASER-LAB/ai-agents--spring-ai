# Las APIs del sistema

Sistema de selección de personal — Renaser Consulting
Versión 1.9 · 2026-09-06 · Cubre **las cinco etapas del embudo**: postulación, Perfil Integral,
prueba del puesto, simulación de trabajo, validación práctica y decisión final. Desde la `V95`
(25/11/2026) cada vacante recorre solo las suyas, en su orden: ver «Las etapas de la vacante», en
«Vacantes»

Este documento explica las APIs para quien las va a consumir: el panel de la empresa y el
portal del candidato, las dos caras del frontend `RenaserOsPostulantes`. **La referencia viva es Swagger**, en `http://localhost:8081/swagger-ui.html`
cuando la aplicación corre en local: ahí están los cuerpos exactos, se prueban las llamadas y
siempre está al día porque se genera del código. **Es el 8081, no el 8080** — el perfil `local`
mueve la aplicación de puerto porque el 8080 suele estar ocupado por Adminer, que responde 200 a
todo y hace que un frontend mal apuntado parezca que funciona. Este documento cuenta lo que Swagger no cuenta: cómo entrar,
qué puerta usar y las reglas que no se ven en un esquema.

---

## Las puertas

Todo vive bajo `/api/v1/` —salvo la consulta v2 del bot, bajo `/api/v2/` (`V76`)—, en dos zonas
con reglas distintas, y desde el 13/10/2026 (`V73`) una tercera que no es para personas:

| Puerta | Quién la usa | Cómo se identifica |
|---|---|---|
| `/api/v1/portal/**` | El candidato | Token propio, de crear cuenta y entrar con correo y contraseña |
| `/api/v1/panel/**` | El equipo de cada empresa, Renaser incluida | Token de equipo, con correo y contraseña. Las cuentas nacen **solo por invitación**: el panel no tiene registro público |
| `/api/v1/integraciones/**` y, desde la `V76`, `/api/v2/integraciones/**` | Otro sistema: el bot de WhatsApp del CRM y, desde la `V97`, el script de Drive (`/api/v1/integraciones/drive/**`) | **Sin token**: solo la firma HMAC del bot, o la del script de Drive con su propio secreto en su ruta. Ver «La puerta de las integraciones» |

El token va en cada llamada, en la cabecera `Authorization: Bearer <token>`.

Un token de candidato **no abre** el panel, ni al revés, y ninguno de los dos abre
`/integraciones`. Y dentro del panel, cada acción exige su
permiso: quien no lo tiene recibe un **403 con explicación**, no un error opaco. Además el
permiso tiene **alcance**: el responsable de un área solo ve las postulaciones de sus vacantes,
aunque llame al mismo endpoint que Talento.

Los tres alcances se comportan igual en todos los endpoints del panel que cuelgan de **una
postulación o de una vacante concreta**, porque **lo decide un solo sitio**
(`AlcanceSobreLaVacante`): con `TODO` se ve todo lo de la empresa; con `SUS_VACANTES`, solo lo
de las vacantes que esa persona dirige, y lo demás responde **404** y no 403 —un 403
confirmaría que ese `{id}` existe—; y con **`PROPIO` no se alcanza ninguna fila**: las listas
salen vacías y cualquier `{id}` es 404. `PROPIO` es el alcance del portal, donde sí hay algo
que sea de quien mira; en el panel quien mira nunca es el candidato de la fila. Ningún rol lo
tiene sembrado así en un permiso que se acote por vacante —el único `PROPIO` que la V9 le da a
un rol de panel es `crear_solicitud`, que ni siquiera mira su alcance—, pero desde la V40 se
pone con un solo `PUT`, así que los endpoints lo contemplan.

Dos familias tienen su propia regla y se explican donde toca: la **solicitud de talento**, cuyo
dueño es alguien del equipo y no una vacante, y las **sesiones de simulación**, que sirven a
varias vacantes a la vez —así que «es tuya» no se pregunta de la misma forma, y el conteo de
inscritos tiene además un cuarto caso: quien no tiene `ver_inscritos_simulacion`—.

## Cómo entrar

**El candidato:** `POST /portal/cuentas` para crear la cuenta (exige aceptar el tratamiento de
datos **con Renaser** —no el de ninguna vacante, que se firma al postular— y decir en qué ciudad
vive; el consentimiento de futuros contactos es aparte y opcional), y
`POST /portal/auth/login` con correo y contraseña. Si no cuadran, responde **401** con el mismo
texto tanto si el correo no existe como si la contraseña es otra: decir cuál de las dos falló le
regalaría a un atacante la lista de correos registrados. Tras varios intentos fallidos seguidos (configurable, arranca
en 5), la entrada se bloquea unos minutos y responde **429** con la cabecera `Retry-After` y el
campo `segundosDeEspera`, para que la pantalla pueda decir cuánto falta en vez de adivinarlo.

**El candidato con un enlace de acceso:** `POST /portal/auth/acceso` canjea el **enlace de
acceso**, sin contraseña. Es la puerta para quien fue cargado desde una carpeta de currículums y
nunca creó una cuenta. **Desde el 15/10/2026 solo lo genera el equipo**, con
`POST /panel/postulaciones/{id}/enlace-acceso`, y lo hace llegar a mano: los correos automáticos
(avisos de etapa, recordatorios) llevan la dirección del proceso, que pide la contraseña. Hasta
entonces cada aviso creaba uno (V26).

**El equipo:** `POST /panel/auth/login` con correo y contraseña. Solo entran cuentas de
equipo: un candidato con su contraseña correcta recibe el mismo 401 que un correo que no
existe — la contraseña del portal no abre el panel. El bloqueo por intentos es el mismo que
el del candidato. RENASER OS quedó dormido: cuando se retome será añadir un proveedor de
identidad, no rehacer este login.

**La cuenta de equipo nace por invitación.** Un administrador invita
(`POST /panel/usuarios/invitaciones`) y el invitado abre el enlace del correo y canjea el
token en `POST /panel/auth/invitacion`, poniendo su nombre y su contraseña — mínimo doce
caracteres, porque una cuenta de panel ve los datos de muchas personas. El token es de un
solo uso y caduca (parámetro `dias_invitacion`, 7 por defecto); una invitación vencida,
revocada o ya canjeada responde siempre el mismo 401.

**Quien olvidó su contraseña pide un enlace por correo** (22/09/2026, `V61`). Son dos pasos, y
cada puerta tiene los suyos, sin token:

1. `POST /portal/auth/recuperacion` o `POST /panel/auth/recuperacion` con `{correo}`. Responde
   **202 vacío siempre**: exista o no la cuenta, esté desactivada, sea de la otra puerta o se
   haya pasado el tope. Así nadie puede usarla para averiguar qué correos están registrados.
   El trabajo se hace **después de responder**, así que tampoco tarda distinto (decisión
   aprobada: en vez de imitar el señuelo de tiempo del login, se responde al instante y el
   correo sale en diferido). Si la cuenta existe, está activa y su correo es real, se anula el
   enlace anterior, se crea uno nuevo que vale 60 minutos (`minutos_vida_recuperacion`) y sale
   el correo. En el panel, un correo con cuenta en varias empresas recibe **un enlace por
   cada cuenta**, y cada correo dice de qué empresa es.
2. `POST /portal/auth/restablecer` o `POST /panel/auth/restablecer` con `{token, contrasena}`.
   **204** si cambió. **No abre sesión**: la persona vuelve a entrar con la nueva. Un enlace
   que no existe, venció, ya se usó, fue reemplazado por otro o es de la otra puerta responde
   **el mismo 401**, «Este enlace ya no sirve. Pide uno nuevo.». Una contraseña que no cumple
   la regla —8 caracteres en el portal, 12 en el panel, sin espacios al principio ni al final,
   como mucho 72 bytes— o que es **igual a la actual** responde **400 con el error en el
   campo**, y el enlace sigue sirviendo. Al cambiarla se levanta el bloqueo por intentos
   fallidos de ese correo.

Los topes (decisión aprobada): **3 enlaces por cuenta y hora** y **30 solicitudes por IP y
hora**; pasado cualquiera de los dos, la respuesta es la misma y no sale nada. ⚠️ El de la IP
se cuenta **en la memoria del servidor**: se reinicia cada vez que arranca. Las dos acciones
quedan en la auditoría como acciones del sistema (`solicitar_recuperacion_clave`,
`restablecer_clave`, sobre la entidad `usuario`), nunca con el token.

⚠️ **El tope de 72 bytes** es el límite de BCrypt, y se cuenta en bytes: una tilde o una «ñ»
ocupan dos y un emoji cuatro. El mensaje es «La contraseña es demasiado larga. Usa como máximo
72 caracteres; las letras con tilde, la ñ y los emojis cuentan por más de uno.». Crear la
cuenta y aceptar la invitación **todavía no lo comprueban**: ver
[Defectos conocidos](DEFECTOS-CONOCIDOS.md).

**Quién no puede usarlo:** las cuentas cargadas desde una carpeta de currículums tienen un
correo inventado (`…@cv-convocatoria.local`) al que no llega nada. Siguen entrando con el
enlace de acceso o escribiendo a `talento@renaser.pe`, como antes. Y **sin correo de verdad
no funciona para nadie**: ver «Lo que conviene saber antes de consumirlas», al final.

**El login de desarrollo** (`POST /panel/auth/dev-login`) sigue existiendo para local y para
las pruebas, y está **apagado por defecto** (`app.seguridad.dev-login-activo: false`): solo
`application-local.yaml` y las pruebas de integración lo encienden.

## Los errores hablan claro

Todos los errores salen en el mismo formato (RFC 7807): un `title`, un `status` y un `detail`
en lenguaje normal.

| Código | Qué significa |
|---|---|
| 400 | La petición incumple una regla: «toda transición manual exige un motivo escrito». También cuando falta un parámetro obligatorio de la dirección, con su nombre: «Falta el parámetro «agenteCodigo» en la dirección.» (hasta el 13/10/2026 eso salía como 500) |
| 401 | Falta el token, venció, el correo y la contraseña no cuadran al entrar, o el enlace para elegir una contraseña nueva ya no sirve |
| 403 | El token vale, pero ese permiso no lo tienes |
| 404 | No existe, **o no te toca verlo**: el alcance también responde 404 |
| 409 | El estado actual no lo permite: «ya postulaste a esta vacante» |
| 413 | El archivo pasa de 10 MB |
| 429 | Demasiados intentos de entrar seguidos. Trae `Retry-After` con los segundos que faltan |

---

## El portal del candidato (`/api/v1/portal`)

| Método y ruta | Qué hace | Quién |
|---|---|---|
| GET `/vacantes` | Las vacantes publicadas **de todas las empresas activas**, cada una con el nombre de la suya. Las de una empresa suspendida no salen. Cada una trae su `remuneracion`. **Desde el 25/09 (`V62`) trae además `publicadaEn`** —puede venir vacía en una vieja— **y `ciudad`**: `{codigo, nombre, departamento}` del catálogo, o nula si la vacante no la tiene. `ubicacion` sigue viajando y ahora es la zona o referencia. **Desde la `V85` trae `codigoEmpresa`, `empresa` y `videoPuesto`**: el código del perfil público, lo que la empresa cuenta de sí misma —nulo si no llenó nada— y el video propio del puesto (ver «El perfil de la empresa», en el panel) | Cualquiera, sin token |
| GET `/vacantes/{id}` | El detalle público, con los requisitos indispensables, la `remuneracion`, `publicadaEn` y `ciudad`, y desde la `V85` `codigoEmpresa`, `empresa` y `videoPuesto` | Cualquiera |
| GET `/empresas/{codigo}` | **El perfil público de una empresa** (`V85`): nombre, ciudad, sector, tamaño, año de fundación, sedes, «Quiénes somos», propósito, video, beneficios, web, redes, las direcciones del logo y la portada, y sus vacantes publicadas y abiertas con los campos del tablón. **Desde la `V86` trae además `mision` y `vision`** —nulas si están vacías— **y `brochure`**: la dirección de su brochure en PDF, o nula si le falta «Quiénes somos». El código va en minúsculas. Empresa inactiva o código que no existe, 404 | Cualquiera, sin token |
| GET `/empresas/{codigo}/imagenes/{logo\|portada}` | El logo o la portada, leídos del almacén, con **caché pública de un día**. Sin imagen, empresa inactiva u otro nombre, 404 | Cualquiera, sin token |
| GET `/empresas/{codigo}/brochure` | **El brochure de la empresa en PDF A4** (`V86`), el mismo que se descarga desde el panel: armado con lo guardado, en su plantilla y su color, con `Content-Disposition: inline; filename="Brochure - {empresa}.pdf"` y **sin caché pública** (`no-store`), para que cada descarga refleje el perfil del momento. Empresa que no existe, suspendida o sin «Quiénes somos», 404 (ver «El perfil de la empresa», en el panel) | Cualquiera, sin token |
| GET `/vacantes/{id}/consentimiento` | El texto que se firma al postular a esa vacante, **ya compuesto con el nombre de la empresa** que la publica, más ese nombre aparte. Es **un solo texto para todas las empresas**, con un hueco donde va el nombre: ninguna tiene el suyo. Lo pide la pantalla de postular y también la política de privacidad cuando se llega a ella desde una vacante | Cualquiera |
| GET `/consentimientos/textos` | Los **tres** textos vigentes de la plataforma: `PLATAFORMA` (el obligatorio de crear la cuenta), `PROCESO` (el de postular) y `FUTUROS_CONTACTOS` (el opcional). **Desde el 14/09 son tres y no dos**, y `PLATAFORMA` ocupa el sitio que tenía `PROCESO` en el registro. El de `PROCESO` sale compuesto con «la empresa que publica la vacante», porque aquí no hay ninguna concreta: **el hueco no cruza la frontera del backend**. Lo lee la política de privacidad pública, que los enseña enteros | Cualquiera |
| GET `/catalogos/ubigeo` | Dónde se puede decir que uno vive: las **196 provincias** del Perú y «Fuera del Perú», cada una con su departamento, ordenadas por departamento y nombre. Es `{codigo, nombre, departamento}`, y el departamento viene vacío solo en `EXT` | Cualquiera, sin token |
| POST `/cuentas` | Crear la cuenta y registrar los consentimientos. Desde el 31/08 pide además **la ciudad** (`ciudadUbigeo`), obligatoria: un código que el catálogo no ofrezca es un 400. **Desde el 14/09 la casilla obligatoria se llama `aceptaPlataforma`** y no `aceptaProceso`: es un cambio de contrato, y el portal salió con él. **Desde el 13/10/2026 (`V73`) pide `telefono`, obligatorio**: nueve cifras que empiezan por 9 (Perú) o el número completo con su prefijo; se guarda en E.164 (`+51987654321`) y, si falta o no vale, 400 «Escribe un celular de 9 cifras que empiece por 9, o el número completo con su prefijo». Un cliente que cree cuentas sin él deja de poder hacerlo | Cualquiera |
| POST `/auth/login` | Entrar; devuelve el token | Cualquiera |
| POST `/auth/recuperacion` | Pedir el enlace para elegir una contraseña nueva. **202 vacío siempre**, exista o no la cuenta (22/09). Ver «Cómo entrar» | Cualquiera, sin token |
| POST `/auth/restablecer` | Elegir la contraseña nueva con el token del enlace. 204 sin sesión; el mismo 401 para cualquier enlace que no sirva; 400 con el error en el campo | Cualquiera, sin token |
| GET `/auth/sesion` | Cómo se llama quien tiene el token. El portal entra una vez y guarda el token; en la segunda visita nadie le había dicho el nombre (06/09). Desde la `V73` trae también `telefono`, el celular de la cuenta en E.164, vacío en las cuentas anteriores: es lo que «Mi cuenta» enseña | Candidato |
| PUT `/cuenta/telefono` | Cambiar el celular desde «Mi cuenta» (`V73`), con la misma regla que el alta. Devuelve `{telefono, paraMostrar}` («+51 987 654 321»). **Cambiarlo cierra lo vinculado a WhatsApp con el número anterior** —vínculos activos y anuncios pendientes— y se lo cuenta al bot con el motivo `CAMBIO_CELULAR`, y **apaga el interruptor de WhatsApp** de la cuenta (`V92`). **409 `TELEFONO_EN_USO`** si el número ya es de otra cuenta (`V92`; también en `POST /cuentas`) | Candidato |
| POST `/postulaciones` | Postular: CV (PDF o Word, máx. 10 MB; **desde el 06/09 opcional si el perfil ya tiene uno**: sin adjuntar se usa el del perfil, copiado a la empresa de la vacante, y adjuntando otro ese vale solo para esa vacante y el del perfil no cambia), enlaces, el resultado del que se siente orgulloso, la confirmación de los requisitos y `aceptaTratamiento` (obligatorio): la aceptación queda firmada con IP y navegador, a nombre de esa postulación, y **con el texto tal como se le enseñó**, con el nombre de la empresa dentro. **Desde el 15/09 el portal ya no pinta una casilla para esto** —enviar la candidatura es el acto—, pero el dato se sigue exigiendo para cortarle el paso a quien llame a la API por su cuenta. **Lleva además `pretensionMonto` y `pretensionMoneda`**: obligatorios si la vacante publica lo que paga —faltando, 400—, e ignorados si no. **En una vacante sin banco con pase automático**, quien cumple los requisitos queda en `PERFIL_POR_CONFIRMAR` y se encola la nota del CV; al terminar, pasa sola a la prueba si la nota llega a la mínima de la vacante. Del 07/10 al 12/10/2026 (`V70`) salía de aquí ya en `PRUEBA_TURNO_CANDIDATO`; la `V72` lo retiró | Candidato |
| GET `/postulaciones` | Sus postulaciones, con la empresa de cada una, estado, días sin cambio, **qué rendirá en la etapa técnica** (`instrumentoEtapaTecnica`: `PLANTILLA`, `CUESTIONARIO_TECNICO` o, desde la `V67`, `PRUEBA_PROPIA`, la prueba escrita en el editor), lo que paga la vacante hoy (`remuneracion`, con su `actualizadaEn`), lo que él pidió aquí (`miPretension`) y cuántos avisos de ese proceso sigue sin ver (`avisosSinLeer`). **Desde la `V67` trae `pruebaSinCompletar`**: su prueba del editor venció con algo sin responder o sin un entregable obligatorio y se cerró sin entregar. La postulación sigue en `PRUEBA_TURNO_CANDIDATO` hasta que el equipo cierre su proceso, así que el estado solo no lo dice. Es un booleano y nada más: ni puntos ni criterios (RF-53). **Desde la `V73` trae `whatsapp`**: `{disponible, estado, numero}`, la tarjeta de WhatsApp de ese proceso (ver «Las novedades por WhatsApp», abajo), que el portal ya no pinta desde la `V92`: WhatsApp se ajusta para toda la cuenta en `/notificaciones`. **Desde la `V95` trae `etapas`**: el recorrido de su vacante, `[{codigo, nombre}]` en su orden. El portal pinta un tramo por etapa, decide cumplida, en curso o pendiente por la posición en esa lista y numera con ella los rótulos «Etapa N» | Candidato |
| GET `/postulaciones/{uuid}` | El detalle de una suya, con el historial completo y, desde la `V95`, las mismas `etapas` dentro de su `resumen`. Es lo que pide cada pantalla de etapa para saber su número: mientras no llega, el rótulo sale sin número | Candidato |
| POST `/postulaciones/{uuid}/retiro` | Retirarla. **No borra sus datos**: eso se pide aparte | Candidato |
| GET · PATCH `/notificaciones` | Los ajustes de avisos (`V92`), que el portal abre con la tuerca de la campana. GET: `{whatsapp: {disponible, estado, numero, comprobado, porBaja, bajaEn, cambioDeNumero, chatDeDudas}, correo: {activo, destino}, portal: {activo}, mensaje: {mostrar, situacion}, guiaVista}`; `guiaVista` (`V93`) dice si ya dio por vista la guía de la primera vez en «Mis procesos»; `estado` es `SIN_NUMERO`, `APAGADO` o `ACTIVO` (hasta el 09/12/2026 también `ESPERANDO` y `NO_LLEGO`, del camino por mensaje, que ya no existe: un vínculo `PENDIENTE` no cambia el estado), y `situacion`, `PRIMERA_VEZ`, `TRAS_BAJA` o `CAMBIO_DE_NUMERO`. `numero` va entero («+51 987 654 321»), también con WhatsApp encendido, porque es al que le llegan los avisos; `comprobado` ya no cambia cómo se activa. **`chatDeDudas`** (09/12/2026) es el chat del bot (`wa.me`) con «Hola, tengo una duda sobre mi postulación» ya escrito, el de «¿Tienes dudas?»: solo viene en `ACTIVO`, nulo en los demás. PATCH `{correo?, portal?}` enciende o apaga los correos y la campana de sus procesos (los de la cuenta salen siempre) y devuelve lo mismo que el GET | Candidato, sobre las suyas |
| POST · DELETE `/notificaciones/whatsapp` | Encender o apagar WhatsApp para todos sus procesos (`V92`). El POST firma `WHATSAPP_CUENTA` (una vez por persona y versión) y devuelve `{resultado, confirmacionEnviada, notificaciones}`. **Desde el 09/12/2026 `resultado` es siempre `ACTIVADO`, con un clic, haya escrito o no alguna vez desde ese número**: el bot vincula sus procesos vivos con `/v1/ex/vinculaciones` y levanta su BAJA; sin procesos vivos no se llama al bot ni se manda nada, y queda encendido para los que vengan. `confirmacionEnviada` es lo que dijo el bot —`true` solo si en esa llamada le mandó `avisos_activados`, como mucho una cada 24 h por número—, y sin procesos vivos, `false`. Ya no devuelve `enlace` ni existe `POR_MENSAJE` (antes, con el número sin comprobar, anunciaba el número y daba el chat `wa.me`). **409 con `codigo`** `SIN_CELULAR` o `NO_DISPONIBLE`; **503 `NO_SE_PUDO_ACTIVAR`** si el bot falla, no contesta o responde `404 SIN_CONVERSACION`, sin cambiar nada. El DELETE cierra todos sus vínculos con `DEJAR_DE_RECIBIR` | Candidato, sobre las suyas |
| POST `/notificaciones/mensaje-visto` | El mensaje flotante que invita a activar WhatsApp se pintó: cuenta una vez más (sale como mucho dos, y vuelve a salir solo tras otra postulación). 204 (`V92`). **El portal no lo usa**: la invitación a activar WhatsApp es el paso 3 de la guía (abajo); el endpoint y `mensaje` en el GET se mantienen | Candidato |
| POST `/notificaciones/guia-vista` | La guía de los avisos (tres pasos sobre la campana, la primera vez que entra en «Mis procesos» con alguna postulación) se dio por vista: saltarla, «Ahora no», «Activar WhatsApp», «Entendido» o Esc (hasta el 09/12/2026, también «Abrir WhatsApp» mientras se esperaba su mensaje). 204 (`V93`). **Idempotente**: la segunda vez no cambia la fecha. Se guarda en el servidor para que en otro dispositivo no se repita | Candidato |
| POST · DELETE `/postulaciones/{uuid}/whatsapp` | «Escribir por WhatsApp» y «Dejar de recibir» (`V73`). **Sin uso en el portal desde la `V92`**: se mantienen una versión por compatibilidad. El POST guarda su consentimiento `WHATSAPP`, anuncia al bot el celular de la cuenta para esa postulación y devuelve `{enlace, whatsapp}`: el enlace `wa.me` con el mensaje ya escrito y cómo queda la tarjeta. **409 con `codigo`** si no se puede: `NO_DISPONIBLE` (no es de RENASER o la beta está apagada), `PROCESO_TERMINADO`, `SIN_CELULAR` (el portal pide el número y repite) o `SUPRIMIDO` (el número escribió BAJA). El DELETE cierra el vínculo, se lo cuenta al bot y devuelve la tarjeta | Candidato, sobre las suyas; la ajena es 404 |
| GET `/avisos` | La campana (`V56`): sus avisos con los nuevos arriba, y cuántos le quedan sin ver (`{sinLeer, avisos}`). **Sin permiso propio**: todo candidato con sesión tiene campana, y el servicio filtra por el usuario del token | Candidato |
| POST `/avisos/lectura` | Marcar leídos todos los suyos. Devuelve `{marcados}` | Candidato |
| POST `/avisos/{id}/lectura` | Marcar leído uno | Candidato |
| GET `/resenas` | Sus reseñas de empresas visibles (`V63`), las más recientes arriba, con el `resumen` —promedio, cantidad y las cinco barras de 5★ a 1★—, su respuesta y lo que puede hacer con cada una (`puedeResponder`, `puedeReportar`, `reportadaEnRevision`). Su respuesta ocultada también viaja, con la nota, para enseñarla atenuada | Candidato, sobre las suyas |
| POST `/resenas/{id}/reporte` | Reportar una reseña suya: `motivo` (`OFENSIVA`, `DATOS_PERSONALES`, `DISCRIMINATORIA`, `FALSA`, `OTRO`) y `comentario`, obligatorio con `OTRO` y de hasta 500. 204. La reseña sigue visible y contando mientras se revisa; **409** si ya está reportada o si la plataforma ya la mantuvo y no se editó después | Candidato, sobre las suyas |
| POST · PUT · DELETE `/resenas/{id}/respuesta` | Responder (201), editar y borrar su respuesta (204): de 30 a 500 caracteres, una por reseña. **409** fuera de plazo, con una segunda respuesta o con la suya ocultada; **404** si la reseña ya no está —la empresa la borró o la plataforma la ocultó— | Candidato, sobre las suyas |
| POST `/consentimientos/futuros/retiro` | Retirar el consentimiento de futuros contactos | Candidato |
| POST `/solicitudes-borrado` | Pedir el borrado de sus datos | Candidato |
| GET `/evaluacion/{uuid}` | Su evaluación: las preguntas en **su** orden y lo que lleva respondido. Desde la `V66` puede ser la de las **preguntas propias de la vacante**, con cuatro tipos: `ABIERTA` (se responde con `texto`), `OPCION_UNICA` y `ESCALA` (con `opcionId`; los niveles de la escala llegan ya en su orden) y `OPCION_MULTIPLE` (con `detalle.marcadas`, al menos una). **Desde la `V78` el `venceEn` del Perfil Integral va vacío mientras está abierta**: dura hasta que la vacante se cierra, y el portal no enseña ningún plazo | Candidato |
| POST `/evaluacion/{uuid}/inicio` | Empezar. La primera vez elige qué preguntas le tocan. Con la vacante cerrada (`V78`), empezar, guardar y entregar responden **409** «La vacante se cerró y esta evaluación ya no se puede responder.» (ver [Estados de la postulación](03-ESTADOS-POSTULACION.md), «Se cierra la convocatoria») | Candidato |
| PUT `/evaluacion/{uuid}/respuestas/{preguntaId}` | Guardar una respuesta. **Mandarla vacía la borra** (16/09/2026): esa pregunta se queda sin responder, y eso no es un error. Vacante cerrada, 409 (ver `inicio`) | Candidato |
| POST `/evaluacion/{uuid}/entrega` | Entregar. Ya no se cambia, y pasa a calificarse. **Entregar no pasa a nadie a la prueba** (`V72`): con pase automático, la postulación queda calificándose y pasa sola a la prueba cuando la IA termina la nota del Perfil Integral, si llega a la mínima de la vacante. Del 07/10 al 12/10/2026 (`V70`) el pase corría al confirmarse la entrega, sin esperar a la nota. **Dos entregas a la vez**: la segunda espera a la primera y responde **409** «Esta evaluación ya fue entregada». Vacante cerrada, 409 (ver `inicio`); si la entrega se confirmó antes que el cierre, vale | Candidato |
| GET `/cuestionario-tecnico/{uuid}` | Su cuestionario técnico, cuando la vacante rinde ese instrumento: las preguntas **sin la PRESENCIAL** y sin la guía de calificación | Candidato |
| POST `/cuestionario-tecnico/{uuid}/inicio` | Empezar. Aquí arranca el reloj, si la vacante fijó minutos | Candidato |
| PUT `/cuestionario-tecnico/{uuid}/respuestas/{preguntaId}` | Guardar una respuesta. Solo texto: aquí no se suben archivos. **Mandarla vacía la borra**, igual que en la evaluación | Candidato |
| POST `/cuestionario-tecnico/{uuid}/entrega` | Entregar. Pasa a `PRUEBA_CALIFICANDO` y lo califica el agente EVALUADOR_TECNICO. Dos entregas a la vez: la segunda responde **409** «Esta evaluación ya fue entregada» (`V70`) | Candidato |

**El candidato es de la plataforma.** Una sola cuenta, y con ella postula a la vacante de
cualquier empresa: su postulación nace en la empresa de la vacante, que es la que la ve en su
panel. El tablón de vacantes mezcla empresas a propósito, y desde el 28/09/2026 también las
reseñas, que se cuentan en el párrafo siguiente y en «Postulaciones», en el panel.

**Las reseñas de empresas son de la persona reseñada** (`V63`, RF-171 a RF-179). `/resenas` no
lleva `@PreAuthorize`, como el resto del perfil: decide que la reseña sea suya, y la ajena es 404.
Los avisos de la campana que generan —reseña nueva, reseña respondida que la empresa editó,
reporte resuelto y respuesta ocultada— llegan sin postulación ni vacante, y el portal los lleva
por su tipo a `/perfil#resenas`. El resumen de la cabecera viaja además con `GET /perfil`, y la
descarga de datos las lleva enteras: ver «El perfil del candidato».

**La ciudad se pregunta una sola vez, y es la única del alta.** `ciudadUbigeo` es el único campo
nuevo del formulario de registro, y **a quien ya tiene cuenta no se le pide nunca**: los que se
registraron antes se quedan sin ciudad, que es un estado normal y que el panel sabe pintar. Por
eso el catálogo es la única ruta de `/catalogos` que responde sin token —el desplegable tiene que
cargar antes de que exista la cuenta—, y el permiso se abrió con esa ruta exacta y no con un
comodín, para no destapar de paso los otros dos catálogos.

**La vacante también tiene ciudad, y sale del mismo catálogo** (25/09/2026, `V62`). Es lo que
deja al portal filtrar por ciudad: «Lima» y «LIMA» escritas a mano eran dos filtros. `ciudad`
es una provincia o «Fuera del Perú» (`EXT`, con el departamento vacío). **Buscar, filtrar y
ordenar lo hace el portal**, en el navegador y sobre la lista entera: `GET /vacantes` no tiene
parámetros de búsqueda.

**La evaluación es de quien la responde.** Todo entra por el código de la postulación, no por
el id de la evaluación, y una que no es suya responde 404 — un 403 ya confirmaría que existe.

**Lo que nunca sale al portal:** el puntaje de cada opción, la lógica interna de la pregunta y
el código de dimensión que mide. En las preguntas propias de una vacante (`V66`), tampoco sus
puntos, sus criterios ni «qué debe tener una buena respuesta». No es que se filtren al
serializar: los contratos no tienen ese campo. Si la clave llega al navegador, el banco entero
queda inutilizado.

**La regla que importa al postular:** el formulario pregunta por cada requisito indispensable de
la vacante y el candidato confirma cuáles cumple. Cualquier requisito activo no confirmado cierra
la postulación en el acto (`NO_CONTINUA`), con la regla exacta escrita en su historial. Es el
**único** descarte automático de todo el sistema.

**El sueldo se pide solo si la vacante enseña el suyo.** Es un trato simétrico y va en el mismo
campo de la vacante: publicar lo que paga obliga a quien postula a declarar cuánto quiere ganar
—`pretensionMonto` y `pretensionMoneda`, o 400—, y esconderlo lo libera, tanto que lo que mande
se ignora. La cifra es **entera**, entre 100 y 1 000 000, en `PEN` o `USD`; sin decimales, porque
con ellos no hay forma de distinguir «3,50» de un 3500 mal tecleado. Una vacante que no lo
publica devuelve `remuneracion.tipo: "OCULTA"` y **no un hueco**: el portal tiene que poder
decirlo en voz alta, porque un hueco se lee como un fallo de carga. El detalle está en
[El sueldo, de los dos lados](EL-SUELDO-DE-LOS-DOS-LADOS.md).

**La campana es del usuario, no de la postulación.** `GET /avisos` no acepta filtros ni ids de
nadie más: son los del token. El punto se apaga al pulsar cada aviso o todos de una vez, **no al
abrir la campana**: enterarse de que hay algo no es lo mismo que haberlo leído, y apagarlo al
abrir apagaba también el punto de cada fila de «Mis procesos» sin que nadie hubiera leído nada.

**Desde la `V70` la campana trae los cambios de etapa y los recordatorios.** Cada transición que
manda correo deja un aviso con el mismo código que el correo —`PRUEBA_DISPONIBLE`,
`POSTULACION_AVANZA`, `POSTULACION_NO_CONTINUA`, `POSTULACION_CERRADA`, `RETIRO_CONFIRMADO`—, y
los recordatorios dejan `RECORDATORIO_EVALUACION` o `RECORDATORIO_PRUEBA`. Desde la `V89`, que el
equipo le dé más tiempo para la prueba deja `PRUEBA_MAS_TIEMPO`, sin transición de por medio.
Todos llegan con postulación y vacante, así que cuentan en `avisosSinLeer` de su proceso y llevan
a él. Una transición «sin avisar» no deja ninguno. No hay endpoint nuevo: es el mismo `GET /avisos`.

**La contratación se comunica en el portal.** Al confirmar una transición a `CONTRATADO`
con aviso, se registra el canal `POR_LA_CAMPANA`. Tras confirmar la transacción,
si el postulante tiene activos los avisos del portal, `GET /avisos` incluye
`CONTRATACION_CONFIRMADA` con el título «¡Te contrataron! · nombre del puesto»,
`postulacionUuid` para abrir el resultado y `leidoEn` inicialmente nulo.
Este aviso no genera otro correo. Las contrataciones anteriores conservan su historial.

**Una vacante eliminada (`V60`) no existe para el portal.** No sale en `GET /vacantes`; su
detalle y su `/consentimiento` responden 404, igual que `POST /postulaciones` sobre ella —también
si el formulario se abrió antes, porque la vacante se bloquea en modo compartido mientras dura la
postulación y una eliminación simultánea no deja ninguna a medias—. Sus procesos salen de
`GET /postulaciones` y `GET /postulaciones/{uuid}` responde 404, sea cual sea el estado en que
quedaron; el portal lo traduce a «Esta vacante ya no está disponible». En `GET /avisos` los avisos
anteriores de esa vacante se conservan pero llegan **sin enlace** —vacíos el de la postulación y
el de la vacante—, y el nuevo `VACANTE_ELIMINADA` nace así.

**Lo mismo en todas las puertas que entran por el código de la postulación** (22/09/2026):
`/postulaciones/{uuid}/retiro`; `/evaluacion/{uuid}` y `/cuestionario-tecnico/{uuid}` —ver,
`/inicio`, `/respuestas` y `/entrega`—; `/prueba/{uuid}` —ver, `/inicio`, responder, subir
entregables y `/entrega`—, y `/simulacion/{uuid}` —las fechas, inscribirse y la suya—. Sobre una
vacante eliminada responden **404 como postulación inexistente** («Postulación» por su código, el
mismo texto que una ajena), antes de mirar si hay examen, así que ni el reloj arranca ni se guarda
nada. Es una sola pregunta, `VacanteEliminada.exigirQueSuProcesoSigaExistiendo`, porque el enlace
de cualquiera de ellas sigue en el correo, el historial del navegador y los avisos viejos.
⚠️ **Un 404 de esas pantallas no basta para decir «vacante retirada»**: en la simulación también
es «todavía no elegiste fecha» y en la prueba, «todavía no te toca». El portal lo confirma
pidiendo `GET /postulaciones/{uuid}`: si ese también responde 404, la vacante ya no está.

**Las novedades por WhatsApp** (`V73`, 13/10/2026, beta). Mientras espera, el candidato puede
pedir que el bot de RENASER le cuente cómo va su proceso; **él escribe primero** y el bot lo
reconoce solo por el número. ⚠️ **Desde la `V92` (24/11/2026) el portal ya no usa esta tarjeta
por proceso**: WhatsApp se enciende una vez para toda la cuenta con `/notificaciones/whatsapp`
—desde el 09/12/2026, siempre con un clic, sin escribir primero—. Las cuatro primeras viñetas describen el
`whatsapp` de `GET /postulaciones` y `/postulaciones/{uuid}/whatsapp`, que se mantienen una
versión por compatibilidad; la última vale igual con el ajuste por cuenta:

- **Cuándo hay tarjeta.** `whatsapp.disponible` es verdadero solo si la vacante es de la
  plataforma, el parámetro `whatsapp_novedades_activo` de la plataforma está encendido, hay bot
  detrás (`WHATSAPP_MODO` no es `apagado`) y el proceso no terminó. Si no, `estado` y `numero`
  llegan vacíos. **El parámetro nace apagado** y se enciende el día que el número del bot atienda
  desde el servicio de conversación del CRM. Que al candidato le toque algo no lo mira el backend:
  el portal no pinta la tarjeta fuera de la espera.
- **Sus estados**: `SIN_CELULAR` (cuenta anterior sin celular), `SIN_VINCULAR` (nunca pulsó, el
  anuncio caducó o cambió de celular), `PENDIENTE` (pulsó y aún no escribió), `ACTIVO` (ya
  escribió), `REVOCADO` (dejó de recibir; se le vuelve a ofrecer) y `SUPRIMIDO` (escribió BAJA).
  `numero` va completo cuando es el de su cuenta («+51 987 654 321») y enmascarado en `ACTIVO`
  («+51 9•• ••• 321»).
- **El enlace** es `https://wa.me/51928439930?text=…` (el número sale de `WHATSAPP_NUMERO_BOT`)
  con «Hola, soy {nombre} {apellidos}. Quiero saber cómo va mi postulación a {vacante}.», la
  vacante cortada a 60 caracteres. Puede cambiar o borrar el mensaje: lo único que cuenta es el
  número desde el que escribe.
- **El anuncio dura 24 horas.** Volver a pulsar lo renueva sobre el mismo vínculo; si el bot no
  responde, se reintenta solo. El consentimiento se firma una vez por postulación y versión del
  texto, con IP y navegador.
- **Qué le llega por WhatsApp**: solo los «te toca» —`PRUEBA_DISPONIBLE` y `POSTULACION_AVANZA`;
  desde la `V89`, también `PRUEBA_MAS_TIEMPO` cuando el equipo le da más tiempo para la prueba—, y
  solo si ya escribió. Ni recordatorios, ni cierres, ni movidos «sin avisar». Salen en la misma
  transición que el correo y la campana —el de más tiempo, al guardar la fecha nueva—, encolados y
  sin poder deshacerla. Ver
  [Estados de la postulación](03-ESTADOS-POSTULACION.md), «Cómo se entera el candidato de cada
  paso». Desde el 19/10/2026 su texto va en bloques con negritas y termina con el enlace fijo a
  «Mis procesos», sin token ([el formato](CONTRATO-NOVEDADES-POR-WHATSAPP.md)). El resultado final
  y el cierre de la convocatoria solo llegarán con el contrato v2, que no está activo.

### Guardar lo que el candidato escribe (16/09/2026)

Las tres pantallas donde alguien escribe —la evaluación del Perfil Integral, el cuestionario
técnico y la prueba del puesto— guardan desde hoy con la misma regla, y las diferencias que
quedan se dicen aquí abajo. Lo que ve el candidato está en
[Requisitos funcionales](01-REQUISITOS-FUNCIONALES.md), RF-52b y RF-52c; esto es lo que necesita
saber quien llama a los tres endpoints.

**Mandar una respuesta vacía la borra.** Antes se rechazaba con un 400 y el rechazo dejaba
**el texto anterior guardado**, así que la pantalla decía «vacía», el servidor la contaba como
respondida y no había forma de cuadrar las dos cifras. Ahora el vacío significa lo que parece:
esa pregunta se queda sin responder.

En la evaluación y en el cuestionario técnico eso no puede perderse en silencio, porque
**entregar se sigue rechazando mientras falte alguna respuesta**: una borrada sin querer se ve
antes de entregar, no después. ⚠️ **En la prueba del puesto el servidor no tiene esa red**: su
entrega comprueba los entregables obligatorios, nunca que estén todas las preguntas contestadas.
Ahí lo que protege al candidato es la pantalla, que antes de entregar le dice cuántas van en
blanco —y le deja entregar igual, porque en una prueba donde lo que se evalúa es el entregable
dejar una pregunta sin responder puede ser a propósito—. Y mientras responde, la línea de estado
la llama «Sin responder».

⚠️ **Los seis formatos del banco v3 son la excepción: en ellos vaciar no borra.** Son los que se
responden con varias piezas a la vez, y ahí una respuesta a medio armar no se distingue de una
que se está reordenando; la comprobación de forma existe justamente para que algo mal armado no
acabe convertido en una nota. Hoy no se nota, porque el portal ni siquiera manda una de esas a
medias — pero quien llame a la API por su cuenta sí verá la diferencia.

**Dos guardados de la misma pregunta a la vez chocan**, porque una pregunta tiene una sola
respuesta. El portal no manda el segundo hasta que vuelve el primero. En la evaluación y en el
cuestionario técnico el servidor cubre además las dos carreras que quedan —que otra petición
escriba primero, y que otra **borre** la fila justo mientras se guarda, que es nueva desde que
el vacío borra—: ninguna de las dos le sale al candidato como error.

⚠️ **Dos pestañas del mismo examen tardan hasta medio minuto en enterarse la una de la otra.**
Cada una se pone al día cuando vuelve a mirar, y si el candidato escribe nada más volver a una
pestaña esa noticia puede tardar dos vueltas: antes de guardar lo suyo se descarta cualquier
consulta que venga en camino, que es lo que impide que una foto anterior pise una respuesta
recién confirmada. **No se pierde nada** —lo confirmado manda—, pero explica por qué una pestaña
puede enseñar una versión más vieja que la otra durante unos segundos.

## El panel del equipo (`/api/v1/panel`)

### La sesión del panel (`V64`, 29/09/2026)

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/sesion` | Quién entró: `usuarioId`, `nombre`, `correo`, `organizacionId`, `empresa` y `permisos` —cada uno con su `codigo` y su `alcance`—. **Solo sirve para pintar el menú lateral**: no abre nada, y la API sigue respondiendo 403 y 404 como antes | cualquier cuenta del equipo |

⚠️ **No sustituye a los booleanos `puedeX` de cada respuesta.** Dice qué permisos hay y con qué
alcance, no a qué vacantes llega un `SUS_VACANTES`: por eso la ficha, el ranking y la lista de
vacantes siguen diciendo, fila a fila, qué se puede hacer.

### Solicitudes de Talento — Talento prepara, Dirección aprueba

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| POST `/solicitudes` | Registrar una solicitud, con sus 3 a 5 resultados esperados y el análisis de capacidad (obligatorio) | `crear_solicitud` |
| GET `/solicitudes` · `/{id}` | Verlas, según el alcance de quien mira | `ver_solicitudes` |
| POST `/solicitudes/{id}/aprobacion` | Aprobar: queda ABIERTA y ya admite vacante | `aprobar_solicitud` |
| POST `/solicitudes/{id}/rechazo` | Rechazar, con motivo | `aprobar_solicitud` |

⚠️ **La solicitud es el único sitio del panel donde `PROPIO` sí alcanza algo**, y por eso su
alcance no lo resuelve el guardián de las vacantes: aquí «lo suyo» son las solicitudes que esa
persona pidió, y el vínculo es `solicitud_talento.responsable_usuario_id`. Con `ver_solicitudes`
en cualquier alcance que no sea `TODO` —`SUS_VACANTES` es lo que siembra la V9 al responsable
del área— se ven solo las propias, y una ajena responde 404.

### Vacantes

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET/POST `/puestos` | El catálogo de puestos. **Desde la `V64` el GET trae solo los activos**: un cargo desactivado en Configuración deja de ofrecerse en solicitudes y vacantes nuevas. Con `?todos=true` trae también los desactivados, para nombrar el puesto que una vacante ya tenía, no para elegirlo. Renombrar y desactivar van por `/cargos` (ver «Gestión de personas») | `ver_vacantes` / `crear_vacante` |
| GET `/vacantes?archivadas=` · `/{id}` | Todas las vacantes. Desde el 19/09 cada una trae **el texto entero de la convocatoria** (descripción, propósito, responsabilidades, requisitos, modalidad, horario, ubicación, plazas y fechas), **`postulantesEnCarrera`** —cuántas postulaciones no están contratadas, cerradas ni en «no continúa»— y **`puedeEditar`**: si quien pregunta tiene `editar_vacante`, su alcance llega a esa vacante y no está cerrada. Es lo que usa el lápiz de la lista; `GET /sesion` (`V64`) dice qué permisos hay, no a qué vacantes llega su alcance. Desde el 21/09 la lista tiene **dos caras y el corte lo hace el servidor**: sin parámetro devuelve solo las **no archivadas** —por eso una archivada no reaparece al buscar, filtrar por estado ni paginar—, y con `archivadas=true` solo las archivadas, de la más reciente a la más antigua. Cada fila suma **`archivadaEn`** (cuándo se archivó, vacío si no lo está), **`puedeArchivar`** —`cerrar_vacante`, alcance, `CERRADA` y sin archivar; **no mira quién sigue en carrera**, a propósito: el icono aparece para que el modal pueda explicar por qué no se puede— y **`puedeDesarchivar`**. Desde la `V60` **ninguna de las dos caras trae eliminadas**, y cada fila suma **`puedeEliminar`**: `eliminar_vacante` y alcance, en cualquier estado, archivada incluida. Desde la `V72` cada una suma **`notaMinima`** y **`puedeConfigurarElPase`** (ver `PUT /vacantes/{id}/nota-minima`). Desde la `V62` cada una trae **`ciudad`** (`{codigo, nombre}`, o vacía). Desde la `V66` cada fila dice **de dónde salen sus preguntas**: `origenPreguntas` (`NIVEL` o `VACANTE`; con `aplicaEvaluacion` apagado sigue diciendo el último origen, y lo que rige es «Sin evaluación»), **`bancoDelNivelPropio`** —si su empresa tiene un banco **propio** publicado para el nivel del puesto—, **`bancoPrestado`** —si rinde el banco de RENASER prestado, cosa que solo le pasa a una vacante de antes de la `V66`— y **`estadoPreguntasPropias`**: `SIN_PREGUNTAS`, `BORRADOR` o `PUBLICADAS` (una publicada manda sobre el borrador), vacío si no rinde preguntas propias. ⚠️ **Ese último solo viaja en la lista**, que lo resuelve de una vez para todas las filas; el detalle lo lee del editor. Desde la `V80` cada fila trae también **`queBuscarEnElCv`**: las líneas vigentes de «Qué buscar en el CV», en su orden, vacía si la vacante no busca nada (ver «Qué buscar en el CV», bajo esta tabla). **Desde la `V95` cada fila trae `etapas`** —su recorrido, `[{codigo, nombre, descripcion, fija}]` en su orden, resuelto de una vez para toda la lista— y **`etapasEditables`** (ver «Las etapas de la vacante», bajo esta tabla) | `ver_vacantes` |
| GET `/vacantes/archivadas/conteo` | `{archivadas}`: el número del botón «Archivadas (N)» de la cabecera, contado en el servidor sobre el mismo universo que la lista —sin las eliminadas—. **Va con el permiso de lectura y no con el de archivar**: consultar lo guardado es leer | `ver_vacantes` |
| POST `/vacantes` | Crear en borrador. **Exige una solicitud aprobada**. Acepta `ciudadUbigeo` (`V62`), opcional; ver «La ciudad de la vacante» bajo esta tabla. **Desde la `V66` nace con preguntas propias** (`origenPreguntas = VACANTE`), también en RENASER y en cualquier empresa con banco propio: el banco por nivel se elige después, a mano, con `/origen-preguntas`. **Desde la `V67` nace además con `instrumentoEtapaTecnica = PRUEBA_PROPIA`**: su prueba técnica se escribe en el editor (ver «La prueba técnica escrita en el editor», más abajo), también en RENASER. Las plantillas y el cuestionario CAZATALENTOS ya no se le ofrecen. **Desde la `V80` acepta `queBuscarEnElCv`**, opcional: lo que la IA buscará en cada CV (ver «Qué buscar en el CV», bajo esta tabla). **Desde la `V95` nace con el recorrido predeterminado**, Perfil Integral → Prueba del puesto → Decisión; se cambia después con `PUT /vacantes/{id}/etapas` | `crear_vacante` |
| PUT `/vacantes/{id}` | **Corregir una vacante que no esté cerrada** (RF-14b). El cuerpo es el formulario del alta entero, **ciudad y sueldo incluidos** (`remuneracion` completa) y, si el sueldo cambia, `motivoRemuneracion`, obligatorio en una publicada. Compara campo a campo sin contar los espacios de los extremos y devuelve **`{huboCambios, postulantesAvisados}`**. Sin cambios no guarda, no audita y no avisa: reenviar la misma edición es inofensivo. Con cambios, audita `editar_vacante` con el valor anterior y el nuevo de cada campo, y el motivo del sueldo. Si la vacante está publicada y cambió algo que ve el candidato, deja **un solo aviso `VACANTE_ACTUALIZADA` en la campana** de cada postulación en carrera, **sin correo**; lo interno (responsable, forma de cierre, fecha de cierre) no avisa. Lo que el formulario no enseña no se toca: **la fecha de apertura nunca cambia al editar**; las plazas ya no se leen (`V78`) y solo se vacían si cambia la forma de cierre; la fecha de cierre se escribe con «Fecha límite», a las 23:59:59 de Lima del día que llega —el mismo día no cuenta como cambio—, y se vacía al pasar a Permanente (ver «Cómo se cierra la vacante», bajo esta tabla). Los textos se guardan recortados y lo vacío como nulo. Todo valida antes de escribir: un sueldo incoherente, sin motivo o que oculte uno ya publicado no deja nada guardado. Un aviso que falla no deshace el cambio ni frena a los demás. **Respeta el alcance del rol**: fuera de él, 404 (por ejemplo, con `SUS_VACANTES` y una vacante que dirige otro). Cerrada, o cerrada a mitad de la edición, **409** sin cambios; **archivada, o archivada a mitad de la edición, 409** también, y se mira antes que el estado. **Desde la `V80` acepta `queBuscarEnElCv` y `confirmarNuevaBusqueda`**, y la respuesta suma **`cvsABuscar`**: a cuántas personas se mandó volver a buscar. Si falta `queBuscarEnElCv`, las líneas no cambian; no cuentan como cambio visible ni avisan a nadie (ver «Qué buscar en el CV», bajo esta tabla) | `editar_vacante` |
| GET `/vacantes/{id}/que-buscar-en-el-cv` | **Lo que el formulario de edición mira antes de guardar las líneas** (`V80`): `{lineas, cvsParaVolverABuscar}`, las vigentes y a cuántas personas habría que volver a buscar si cambian —cuyo CV ya se calificó o se está calificando, o que ya tienen una búsqueda hecha, en curso o fallida—, sin contar las de «CV sin texto». Con 0, el panel guarda sin preguntar. No escribe nada. Fuera del alcance del rol, 404 | `editar_vacante` |
| GET/POST `/vacantes/{id}/requisitos` · DELETE `/{requisitoId}` | Los requisitos indispensables. No se borran: se desactivan | `definir_requisitos_objetivos` |
| POST `/vacantes/{id}/plantilla-evaluacion` | Qué evaluación responderá quien postule. **Hace falta antes de publicar** | `elegir_plantilla_evaluacion` |
| POST `/vacantes/{id}/plantilla-prueba` | Qué prueba del puesto rendirá quien llegue a esa etapa. **Hace falta antes de publicar** en las vacantes con `PLANTILLA`. **Desde la `V74`, solo una versión de la propia empresa**: las de RENASER ya no se asignan a otra (404); una vacante de antes que ya tenía una la conserva y la sigue rindiendo por su id. ⚠️ **Sobre una vacante `PRUEBA_PROPIA` (`V67`) la pasa a `PLANTILLA`**, siempre que nadie haya empezado a rendir: es la puerta deliberada para los guiones de RENASER que crean una vacante y le ponen su plantilla. Con alguien ya dentro, 409. El panel no la ofrece a las vacantes nuevas. **Los guiones llaman a esta ruta antes que a `/instrumento-tecnico`**: al revés, `/instrumento-tecnico` responde 400 sobre una vacante recién creada | `elegir_plantilla_prueba` |
| POST `/vacantes/{id}/aplicacion-evaluacion` | Encender o apagar la evaluación del banco en esta vacante. Apagada, quien postule cae directo en la bandeja del equipo y su única evaluación es la prueba; publicar deja de exigir plantilla de evaluación. **Es el interruptor de antes de la `V66` y sigue sirviendo**, con una regla más: **antes de la primera postulación**, si la vacante rendía el banco del nivel sin tenerlo propio —el prestado de RENASER—, moverlo la pasa a preguntas propias (`VACANTE`), suelta su versión de banco fija (`V74`) y el préstamo no vuelve. **Con postulantes, el origen no se toca**: apaga y enciende como siempre, y al encender rinde el mismo banco con el que ya se midió a su gente | `elegir_plantilla_evaluacion` |
| POST `/vacantes/{id}/origen-preguntas` | **Qué responderá quien postule** (`V66`): `{origen}` = `SIN_EVALUACION`, `NIVEL` (el banco **propio** de la empresa para el nivel del puesto) o `VACANTE` (sus preguntas propias). Mueve a la vez `aplicaEvaluacion` y `origenPreguntas`, y audita `elegir_origen_preguntas`. Pedir el que ya tiene no hace nada. **`NIVEL` sin banco propio publicado para ese nivel es un 400**: el de RENASER no se presta a las vacantes nuevas de otras empresas. Dejar el banco prestado —por cualquiera de las otras dos— lo quita para siempre, con su versión fija (`V74`). **Con postulantes, cambiar el origen es un 409**: todos sus candidatos se miden con la misma vara. Cerrada, 409. En una vacante ya publicada, elegir `VACANTE` exige que sus preguntas propias estén publicadas, y elegir `NIVEL`, que haya evaluación publicada para ese nivel: si no, 409 y no cambia nada | `elegir_plantilla_evaluacion` |
| GET `/vacantes/{id}/version-pesos/cambio?versionPesosId=` | **Lo que pasaría al cambiar la versión de pesos** (`V74`), para la confirmación del panel. No escribe nada. Devuelve `{versionAnteriorId, etiquetaAnterior, versionNuevaId, etiquetaNueva, personasConNota, cambia, etapas, perfilIntegral}`: cuántas personas tienen alguna nota de etapa o retrato —las que se recalcularían; con 0 el panel guarda sin preguntar—, `cambia` falso si es la que ya tiene (y entonces `personasConNota` va en 0), y dos listas de `{codigo, nombre, antes, despues}`: el peso de cada etapa en la nota final, en el orden del proceso y sin la de decisión —**desde la `V95`, solo las etapas del recorrido de la vacante**, con el peso de cada versión tal cual, sin repartir: lo repartido lo enseña `pesosEnEstaVacante` del detalle—, y el reparto del Perfil Integral (`CV`, `EVALUACION` y, solo si alguna de las dos versiones le da peso, `PSICOMETRICO`). Vacío donde esa versión no trae el peso. La versión pedida tiene que ser de la empresa o de la plataforma que le presta los pesos, y publicada: si no, 404 o 409. Una vacante eliminada, 404. **Desde la `V80` trae además `queBuscarEnElCv`**, `{codigo, nombre, antes, despues}` con el peso de «Qué buscar en el CV» dentro de la nota del CV, en %, **solo si la vacante tiene líneas**; si no, nulo y el panel no pinta la fila. Dos versiones que solo difieren en ese número cuentan como cambio y recalculan a todos | `publicar_version_pesos` |
| POST `/vacantes/{id}/version-pesos` | Qué versión de pesos (publicada) rige la decisión de esta vacante. Cuerpo `{versionPesosId}`. **Desde la `V74` también con candidatos dentro**: en la misma transacción pone la versión y **recalcula a todos los que tienen alguna nota** —currículum, evaluación con el banco `CRITERIOS`, Perfil Integral, simulación, validación y grupo de prioridad; la prueba técnica no cambia de valor y solo pasa a decir la versión nueva—, **sin IA, sin mover a nadie de etapa y sin el pase automático** (`V72`). La fila de `decision` de quien ya fue decidido no se toca. Devuelve **`{versionPesosId, personasRecalculadas}`**. Si algo falla a mitad no se guarda nada. La misma versión que ya tiene devuelve `personasRecalculadas: 0` sin recalcular ni auditar; con otra, audita `asignar_version_pesos` con las dos versiones y cuántas personas se recalcularon. Dos cambios a la vez van de uno en uno. **Cerrada, archivada o eliminada, 409**; una versión en borrador, 409; una de otra empresa, 404. El porqué, en [Una vacante, una versión](DECISION-UNA-VACANTE-UNA-VERSION.md) | `publicar_version_pesos` |
| POST `/vacantes/{id}/cierre-prueba` | Fijar cuándo cierra la prueba de esta vacante, para todos. **Mueve también los intentos ya abiertos**, salvo los de quien tenga fecha propia. Con `cierraEn` vacío se quita y se vuelven a contar los días de la plantilla. **Una plantilla CRONOMETRADA también admite fecha** (desde el 22/09/2026): el reloj y la fecha conviven y al empezar rige el que caiga antes, así que la fecha es lo que impide abrir el examen después de que cerrara la convocatoria. Sigue rechazando una fecha ya pasada, una vacante cerrada y una vacante sin prueba del puesto. **Una vacante `PRUEBA_PROPIA` también admite fecha, publicada o no** (`V68`), aunque su sitio es `PUT …/prueba-propia/fecha-limite`, que pide el motivo solo cuando hace falta: las dos rutas mueven los intentos con la misma regla | `elegir_plantilla_prueba` |
| GET/PUT `/vacantes/{id}/ficha` | **Desde la `V67` el panel no la ofrece a las vacantes nuevas**, y con ella desaparece la sugerencia de pesos; sigue para las vacantes que rinden el cuestionario técnico. La ficha del método CAZATALENTOS: las 10 preguntas al dueño, guardable a medias (BORRADOR). El tamaño (MICRO/MEDIA/GRANDE) se deriva de la gente en la empresa y la respuesta sugiere la `version_pesos` que toca; COMPLETA es lo que permite generar el cuestionario. Los riesgos van en orden de velocidad de daño y no admiten huecos | `ver_vacantes` / `editar_vacante` |
| GET `/vacantes/{id}/cuestionario-tecnico` | El cuestionario de la vacante: el borrador si hay, si no la publicada, con el estado de la generación (SIN_PEDIR·EN_CURSO·FALLIDA·LISTA) y si quedó desactualizado respecto a la ficha | `ver_vacantes` |
| POST `/vacantes/{id}/cuestionario-tecnico/generacion` | Pedir al agente REDACTOR el borrador (202). Exige la ficha COMPLETA; con una generación viva o la IA apagada responde `encolada=false`. Cuenta contra el tope mensual de IA | `editar_vacante` |
| PUT `/vacantes/{id}/cuestionario-tecnico/preguntas/{preguntaId}` | Corregir una pregunta del borrador con las palabras del dueño (enunciado y guía C3/C4/señal) | `editar_vacante` |
| GET `/vacantes/{id}` | La vacante con su configuración: qué evaluación y qué prueba tiene, sus pesos, y **qué instrumento y cuántos minutos** rigen su etapa técnica. Trae además **el plazo que rige hoy en su prueba**: `pruebaCierraEn`, la `modalidadPrueba` efectiva (con minutos propios de la vacante, cualquier prueba es CRONOMETRADA), `minutosPruebaVigentes`, `diasPruebaVigentes` y cuántos exámenes abiertos movería un cambio de fecha (`intentosAbiertosSinPlazoPropio`) y cuántos no (`intentosAbiertosConPlazoPropio`). ⚠️ **Esos cinco solo viajan aquí, no en la lista**: resolverlos cuesta dos consultas por vacante y la lista es la pantalla que más se abre; ahí llegan vacíos y el panel los lee como «sin dato». `pruebaCierraEn` sí viaja en las dos. **En una vacante `PRUEBA_PROPIA` (`V67`) la modalidad, los minutos y los días salen de su prueba publicada**, que lleva su tiempo dentro; sin publicar llegan vacíos. Trae además lo mismo que cada fila de la lista: el texto de la convocatoria, `postulantesEnCarrera`, `puedeEditar`, `puedeConfigurarElPase` (V72), `archivadaEn`, `puedeArchivar`, `puedeDesarchivar` y `puedeEliminar`, y desde la `V66` `origenPreguntas`, `bancoDelNivelPropio` y `bancoPrestado` —no `estadoPreguntasPropias`, que el detalle lee del editor—, desde la `V80` `queBuscarEnElCv` y desde la `V95` `etapas` y `etapasEditables`. **Desde la `V95`, solo aquí y no en la lista** (ahí llega vacío), **`pesosEnEstaVacante`**: la tabla «Cómo pesa en esta vacante», `[{codigo, nombre, enLaVersion, enEstaVacante}]`, primero las etapas del recorrido con peso, en su orden, y después las de la versión que la vacante no tiene, con `enEstaVacante` vacío (el panel pinta «—»). **Desde la `V74`, solo aquí y no en la lista**, lo que una vacante de antes de una empresa cliente conserva de RENASER, porque el banco y las pruebas de RENASER ya no se le listan: **`bancoFijo`** (`{id, etiqueta, minutosObjetivo}`, la versión del banco fijada en la vacante, que es la que rinden sus candidatos nuevos) y **`pruebaPrestada`** (`{versionId, plantillaPruebaId, nombre, version}`, la prueba de RENASER que ya tenía asignada y conserva por su id). Los dos vacíos en el resto. **Una archivada se consulta por aquí igual que cualquier otra**: es lo que sostiene su detalle de solo lectura. **Una eliminada responde 404** | `ver_vacantes` |
| POST `/vacantes/{id}/calificacion-automatica` | Encender o apagar el recorrido automático. Encendido, quien postule se califica solo y, **si su nota del Perfil Integral llega a la nota mínima de la vacante** (V72), pasa a la etapa que le sigue en el recorrido de la vacante sin que nadie confirme nada —la prueba del puesto con el predeterminado; desde la `V95`, la que toque, y si el Perfil Integral es la última, no mueve a nadie—; quien no llega se queda en «por confirmar» y decide una persona (nunca se descarta por nota). El pase espera la nota completa: desde la `V72` ya no hay prueba al instante al entregar el banco ni al postular sin banco. Quitarlo después no saca a nadie de la prueba. **Apagado de fábrica**: en automático cada postulante gasta una llamada al modelo desde que postula | `elegir_plantilla_evaluacion` |
| PUT `/vacantes/{id}/nota-minima` | La nota mínima del Perfil Integral para pasar sola a la etapa siguiente (V72; la prueba con el predeterminado, y desde la `V95` la que siga al Perfil en el recorrido; la descripción de Swagger todavía dice «a la prueba del puesto»). Cuerpo `{"notaMinima": 70}`: un entero de 0 a 100 (60 por defecto); con decimales o fuera de rango, 400. Solo con el recorrido automático encendido y con la vacante ni cerrada ni archivada (si no, 409); si el apagado del interruptor se guarda a la vez y llega antes, la mínima también recibe 409, sin auditar. Cada escritura de la configuración de la vacante bloquea su fila y guarda solo las columnas que cambió, así que la mínima y el interruptor tocados en el mismo gesto no se pisan. Mismo alcance y misma auditoría (`fijar_nota_minima`, de cuánto a cuánto) que el interruptor. **No mueve a nadie que ya espera**: vale para las notas que terminen desde ahora y para los recálculos. La vacante del panel la devuelve en `notaMinima`, y en **`puedeConfigurarElPase`** dice si quien pregunta pasa la puerta de este endpoint y del interruptor: tiene `elegir_plantilla_evaluacion` y la vacante no está cerrada ni archivada. **No es `puedeEditar`**: RESPONSABLE_AREA no edita la vacante y sí fija la mínima. Y no mira el alcance, porque estos dos endpoints tampoco; la tuerca desactiva la mínima cuando es falso | `elegir_plantilla_evaluacion` |
| PUT `/vacantes/{id}/etapas` | **El recorrido de la vacante** (`V95`): sus etapas, en orden. Cuerpo `{"etapas": ["PERFIL_INTEGRAL", "SIMULACION", "PRUEBA_PUESTO", "DECISION"]}`. Tiene que empezar por `PERFIL_INTEGRAL`, sin repetidas y con códigos del catálogo; vacío, sin el Perfil primero, con una repetida o con un código que no existe, **400** con lo que falla. **Desde la `V98`, si lleva `DECISION` tiene que terminar en ella**: con la Decisión en medio, **400** «El recorrido tiene que terminar en Decisión: va siempre última.», sin cambiar nada. La regla sale de la marca `fija_ultima` del catálogo, no del código. El Perfil Integral solo, o cualquier recorrido sin Decisión, es válido. Con al menos una postulación, de cualquier estado, **409** «Esta vacante ya tiene postulantes: sus etapas quedaron fijas desde el primero…»; cerrada, archivada o eliminada, **409**; de otra empresa, 404. Cuando sí se puede cambiar, pedir el que ya tiene no escribe ni audita nada. Bloquea la fila de la vacante, como el resto de la tuerca, así que dos cambios seguidos se aplican en orden. Audita `cambiar_etapas_vacante` con el recorrido de antes y el de después. No responde cuerpo: el panel relee la vacante | `elegir_plantilla_evaluacion` |
| POST `/vacantes/{id}/instrumento-tecnico` | Qué se rinde en la etapa técnica de esta vacante —`PLANTILLA` (la prueba del puesto) o `CUESTIONARIO_TECNICO` (el cuestionario CAZATALENTOS)— y en cuántos minutos. **Uno de los dos, nunca los dos**: publicar exige tener listo el que se eligió. **Se frena en cuanto alguien EMPEZÓ su etapa técnica**, no al recibir la primera postulación: postular no es rendir, y quien no ha abierto nada no tiene nada que moverle debajo. Minutos vacíos = los del instrumento; si se ponen, **al menos 5**, rigen los DOS instrumentos y se leen al empezar el examen, así que corregirlos alcanza a todo el que aún no lo haya abierto. ⚠️ **Desde la `V67` no entra ni sale de `PRUEBA_PROPIA`**: pasar una vacante nueva a `PLANTILLA` o a `CUESTIONARIO_TECNICO`, o una de antes a `PRUEBA_PROPIA`, es **400**. Entre `PLANTILLA` y `CUESTIONARIO_TECNICO` sigue como siempre. Con `PRUEBA_PROPIA` los minutos se ignoran: la prueba lleva su tiempo dentro. La única salida de una vacante nueva hacia una plantilla es `/plantilla-prueba` | `elegir_plantilla_prueba` |
| POST `/vacantes/{id}/cuestionario-tecnico/publicacion` | Publicar el borrador: el acto humano que vuelve real el cuestionario. Re-pasa la aduana entera (cantidades del nivel, presencial donde toca, guía completa, temas prohibidos) y archiva la publicada anterior **de esta vacante** — los bancos por nivel ni se miran | `editar_vacante` |
| GET `/vacantes/{id}/plantillas-correo` | Qué avisos manda esta vacante con texto propio. Vacío = los de siempre | `ver_vacantes` |
| POST `/vacantes/{id}/plantillas-correo` · DELETE `/{avisoCodigo}` | Hacer que esta vacante mande otro texto en lugar del aviso que le tocaba, y devolverlo al de siempre. **Una plantilla es una por organización**: sin esto, cambiar el texto de una convocatoria se lo cambia a todas. Un texto retirado —hoy `REMUNERACION_ACTUALIZADA`— no se admite ni como aviso ni como sustituto: **400** | `editar_textos_correo` |
| GET/POST `/vacantes/{id}/barreras-criticas` | Las capacidades que ningún promedio alto compensa | `definir_barreras_criticas` |
| POST `/vacantes/{id}/remuneracion` | Cambiar **solo** lo que paga la vacante, desde la tarjeta del sueldo del detalle, con **motivo obligatorio**. Si está publicada, deja un aviso `REMUNERACION_ACTUALIZADA` **en la campana** de cada postulación en carrera; **desde el 19/09 no manda correo**. Quien cambia el sueldo desde el formulario lo hace por el `PUT` de la vacante, y entonces sale un solo aviso con todo lo que cambió: nunca dos avisos por un guardado. Guardar lo mismo que ya había no cuenta como cambio y no avisa a nadie. Devuelve `{antes, ahora, candidatosAvisados}`, que cuenta los avisos que de verdad se publicaron. **En una vacante publicada no se puede cambiar la decisión de publicar el sueldo o no** (409); el monto sí, y moverse entre fija y rango también. Respeta el alcance del rol, igual que el `PUT`: fuera de él, 404 | `editar_vacante` |
| POST `/vacantes/{id}/publicacion` | Publicar: aparece en el portal. **Con preguntas propias (`V66`), exige tenerlas publicadas**: si no, 409 con «Publícalas en «Escribir las preguntas» antes de publicar la vacante». **Con `PRUEBA_PROPIA` (`V67`), exige su prueba técnica publicada**: si no, 409 con «Antes de publicar la vacante hay que publicar su prueba técnica: ármala en «Armar la prueba»». **Desde la `V95` la prueba —de cualquier instrumento— solo se exige si la vacante tiene `PRUEBA_PUESTO` en su recorrido** (RF-73): una vacante Perfil Integral → Decisión se publica sin prueba. **Con «Fecha límite» (`V78`), exige que su día no haya pasado**: si no, 409 «Esa fecha ya pasó: elige un día a partir de hoy.» | `publicar_vacante` |
| POST `/vacantes/{id}/cierre` | Cerrar: frena postulaciones nuevas y la saca del tablón. **Desde la `V78` vence el Perfil Integral sin entregar y cierra con `PLAZO_VENCIDO` a quien seguía esperándolo**, con el correo y la campana de siempre; a quien está en otra etapa no lo mueve. Lo mismo hace el cierre por fecha (ver «Cómo se cierra la vacante», bajo esta tabla) | `cerrar_vacante` |
| POST `/vacantes/{id}/archivo` | **Archivar** (21/09): la vacante sale de la lista habitual y se consulta en «Archivadas». Exige que esté **`CERRADA`** —no la cierra de rebote: si no lo está, **409** diciendo en qué estado está— y que **no quede nadie en carrera**: si quedan, 409 con cuántos son. **Las dos condiciones se vuelven a mirar aquí** aunque el panel ya las enseñara en su modal, y la marca se escribe con un `UPDATE` condicional, así que un doble clic no deja dos archivos ni dos filas de auditoría. No cierra postulaciones, no libera la solicitud y no avisa a nadie. Archivar una ya archivada: 409 sin efectos. Fuera del alcance del rol, 404 | `cerrar_vacante` |
| DELETE `/vacantes/{id}/archivo` | **Desarchivar**: vuelve a la lista habitual, sigue `CERRADA` y **no reabre ninguna postulación**; el candidato ve su proceso igual antes y después. Lo que se borra es la marca de archivo, no la vacante —eliminarla es el `DELETE` de abajo—. Sobre una que no está archivada, 409 | `cerrar_vacante` |
| DELETE `/vacantes/{id}` | **Eliminar por borrado lógico** (21/09, RF-14d), en cualquier estado y también archivada. Cuerpo **`{motivo}`**, obligatorio: vacío o solo espacios, **400**. En una sola transacción marca `eliminada_en` con un `UPDATE` condicional, cierra cada postulación en carrera —`CERRADA`, motivo `VACANTE_ELIMINADA`, transición de persona y **sin correo**—, devuelve a `ABIERTA` la solicitud que la respaldaba si seguía en `CON_VACANTE` y audita `eliminar_vacante` con el motivo; si algo falla, no queda nada. Después deja a cada cerrada un aviso **`VACANTE_ELIMINADA` sin enlace** en la campana. Devuelve **`{postulacionesCerradas, postulantesAvisados}`**, que se cuentan por separado: un aviso que falla no deshace la eliminación, y el panel no dice que se avisó a quien no se avisó. Las postulaciones ya terminadas no cambian. Sin el permiso, **403**; fuera del alcance del rol, **404**; repetirla sobre una ya eliminada —o perder la carrera con otra eliminación simultánea—, **404** sin volver a cerrar, auditar ni avisar. No hay endpoint para restaurar | `eliminar_vacante` |

**La ciudad de la vacante** (25/09/2026, `V62`). El alta (`POST`) y la edición (`PUT`) aceptan
`ciudadUbigeo`: una provincia del catálogo o `EXT`. Un código que el catálogo no ofrece —un
departamento, un distrito, uno inventado— responde **400 «Esa ciudad no está en el catálogo»** y
no guarda nada. Sin ciudad se acepta: **exigirla es cosa del formulario del panel, no de la
API**, igual que la modalidad. Al editar, el código que ya estaba guardado se acepta aunque el
catálogo lo haya retirado después, para que corregir el horario no obligue a cambiar la ciudad.
Si la vacante está publicada, cambiar la ciudad avisa como cualquier dato que ve el candidato
(«Ciudad: — → Arequipa»), y el texto libre de siempre, `ubicacion`, se nombra en el aviso como
**«Zona o referencia»**. En la auditoría los campos siguen llamándose `ciudadUbigeo` y
`ubicacion`.

**Cómo se cierra la vacante** (10/11/2026, `V78`). El alta y la edición aceptan dos `tipoCierre`:
`PERMANENTE` —la cierra alguien del equipo con `/cierre`— y `FECHA`, que pide `cierraEn` y además
se cierra sola (también admite `/cierre` antes de su día). Sin día
responde **400 «Elige el día en que cierra la vacante.»**; un día anterior a hoy en Lima, **400
«Esa fecha ya pasó: elige un día a partir de hoy.»** (hoy vale); cualquier otra forma, `PLAZAS`
incluida, **400 «Elige cómo se cierra la vacante: Permanente o Fecha límite.»**. Nada se guarda si
falla. **El servidor pone la hora**: toma el día de Lima del instante recibido y guarda las
23:59:59 de Lima de ese día; la medianoche UTC exacta —como mandaba el día el panel antes— se lee
como ese día UTC. `plazas` sigue en el contrato y ya no se lee. El sondeo de vencimientos cierra
cada vacante publicada cuya fecha llegó como mucho un minuto después, con el sistema como autor y
el motivo «Llegó la fecha de cierre» en la auditoría `cerrar_vacante`, y hace lo mismo que
`/cierre`: vence el Perfil Integral sin entregar y cierra a quien seguía esperándolo. Una en
borrador no se cierra sola. Las reglas, en [Estados de la postulación](03-ESTADOS-POSTULACION.md),
«Se cierra la convocatoria».

**El video del puesto** (16/11/2026, `V85`). El alta y la edición aceptan `videoPresentacion`,
opcional: un enlace de YouTube o de Vimeo con las mismas reglas que el de la empresa (ver «El perfil
de la empresa», más abajo). Si no vale, **400** con el mensaje y no se guarda nada. Vacío, el portal
enseña el de la empresa. En la edición, si falta en el cuerpo, se queda el que había. Cambiarlo con
la vacante publicada se audita en `editar_vacante` como «Video del puesto» y **no avisa a nadie**.
La vacante del panel lo devuelve en `videoPresentacion`.

**Qué buscar en el CV** (13/11/2026, `V80`). El alta y la edición aceptan `queBuscarEnElCv`, una
lista de textos: hasta seis cosas concretas que la IA buscará en cada CV de la vacante. Cómo se
buscan y cómo entran en la nota, en [Calificación con IA](CALIFICACION-CON-IA.md), «Qué buscar en
el CV». **Son privadas**: no viajan al portal, a «Mis procesos», al contexto de WhatsApp, a los
correos, a la campana ni a los agentes que escriben lo que ve el candidato.

- Las vacías no cuentan, se recortan los espacios de los extremos, una repetida —sin distinguir
  mayúsculas ni espacios— cuenta una vez y se guardan las seis primeras.
- Una línea de más de 200 caracteres, o que pida algo que no sirve para elegir a nadie, responde
  **400** y no se guarda nada; en el segundo caso, con «No se puede buscar: la edad, el sexo, el
  estado civil, los hijos, la salud, la religión o el origen no sirven para elegir a nadie.». El
  panel aplica la misma regla mientras se escribe. Qué bloquea y qué no —es una lista cerrada—, en
  [Calificación con IA](CALIFICACION-CON-IA.md).
- Al editar, si falta el campo no cambia nada, y una lista vacía las quita. **No son un cambio
  visible**: no avisan a nadie y no mueven `contexto_actualizado_en` (`V77`).
- **Cambiarlas cuando ya hay CV calificados pide `confirmarNuevaBusqueda: true`**; sin él, **409**
  «Hay N personas con el CV calificado: confirma antes de cambiar «Qué buscar en el CV»…». Con él,
  en una sola operación y con la vacante bloqueada —el mismo cerrojo que el cambio de pesos—:
  archiva las líneas y lo encontrado con ellas, deja las nuevas con la versión siguiente,
  recalcula sin lo buscado la nota del CV de quien ya la tenía, sin mover a nadie de etapa, y
  vuelve a buscar en el CV de cada una, también si su postulación ya terminó. Quitar todas también
  pide confirmación y no vuelve a buscar nada. Queda en la auditoría como
  `editar_que_buscar_en_el_cv`, con las líneas de antes y de después y cuántas personas se
  mandaron a buscar.

**Las etapas de la vacante** (25/11/2026, `V95`). Cada vacante tiene su recorrido: el Perfil
Integral, fijo y primero, y las etapas que encienda, en el orden que elija, salvo la Decisión, que
si está va siempre la última (`V98`, 04/12/2026). Las reglas, en
[Estados de la postulación](03-ESTADOS-POSTULACION.md), «Cada vacante con sus etapas».

- **Lo que viaja.** La lista y el detalle traen `etapas`,
  `[{codigo, nombre, descripcion, fija, fijaUltima}]` en el orden del recorrido —`descripcion` es
  la explicación de la ⓘ, `fija` marca el Perfil Integral y `fijaUltima` (`V98`) la Decisión—, y
  `etapasEditables`: falso en cuanto la vacante tiene una postulación de cualquier
  estado, que es «Fijo desde el primer postulante». **No mira el permiso ni si está cerrada**: eso
  lo dice `puedeConfigurarElPase`, la misma puerta del PUT. Las etapas que la vacante no tiene, con
  su explicación, salen de `GET /catalogos`.
- **Lo que cambia con el recorrido.** La etapa siguiente de `confirmacion-avance`, del pase
  automático y del cierre de la validación; lo que exige `/publicacion`; la nota global de
  `/semaforo`; el Excel y los informes, que solo existen para las etapas que la vacante tiene; y lo
  que ven el portal (`etapas` de cada postulación) y el bot (`procedimiento` del contexto v2).
- **Lo que no cambia.** Los 18 estados, el historial, las notas, la versión de pesos —se reparte al
  calcular, sin escribirla— y los avisos, que se siguen eligiendo por el estado al que se entra.
  El ranking por `?etapa=` responde igual para cualquier etapa: qué pestañas se pintan lo decide
  el panel con `etapas`.

⚠️ **Una vacante archivada se lee entera y no se toca.** El detalle, el ranking, las fichas, el
historial y las descargas siguen contestando con los permisos de siempre; **toda entrada que
escriba responde 409** —`PUT /vacantes/{id}`, `/remuneracion`, `/publicacion`, `/cierre`, los
requisitos, los instrumentos técnicos, los pesos, las etapas (`V95`), el cierre de la prueba, las plantillas de
correo, la ficha y su cuestionario, `/calificar-tanda`, las barreras y las transiciones de sus
postulaciones—, sin efectos y sin dejar auditoría. La regla está escrita **una sola vez**
(`VacanteArchivada`) porque son quince entradas y la que se olvide no daría ninguna señal: el
panel es un cliente más del API, y el formulario que alguien dejó abierto antes de que otro la
archivara sigue sabiendo la URL del `PUT`.

⚠️ **Una vacante eliminada no existe para el API, y eso es un 404, no un 409.** Archivada está
ahí y no se mueve; eliminada no está (`V60`). Toda entrada del panel sobre ella —leer el detalle,
el ranking, las fichas, la exportación, o escribir: editar, sueldo, publicar, cerrar, archivar,
desarchivar, reconfigurar, mover sus postulaciones— responde **404** con el mismo texto que un id
que nunca existió. También sale de la selección de vacantes de una sesión de simulación, y el
pase automático, los vencimientos y la calificación no la procesan. El guardián es la búsqueda
por id, que ya filtra `eliminada_en IS NULL`, y `VacanteEliminada` para los caminos que llegan
desde una postulación.

⚠️ **Sobre las postulaciones de una eliminada, el panel lee pero no escribe** (22/09/2026). Toda
escritura que llega por una de ellas responde **404 «Vacante»**, aunque la pantalla se hubiera
abierto antes: el plazo de la prueba de esa persona, la nota de un criterio y la de la etapa,
calificar la prueba con IA, recalificar el Perfil Integral, cribar y reemplazar el currículum,
reabrir la evaluación, corregir el contacto, generar un enlace de acceso, poner y ponderar las
notas de la simulación, marcar eventos y asistencia, decidir sobre un ausente, registrar,
responder y generar las preguntas de la conversación final, la validación —habilitar, iniciar,
completar una métrica y cerrar— y la decisión —decidir, registrar una barrera y pedir evidencia—.
Se comprueba después de resolver la postulación y su alcance, con
`AlcanceSobreLaVacante.exigirQueSuVacanteSigaExistiendo`, y no dentro de `laPostulacionVisible`
a propósito: **las lecturas por id siguen en 200, por decisión del producto** —la ficha, el
historial, la prueba (respuestas, entregables y notas) y su plazo—, aunque ninguna lista del
panel lleve ya a ellas.

### Las preguntas propias de la vacante (`V66`, 30/09/2026)

Una vacante puede tener **sus propias preguntas del Perfil Integral** en lugar del banco por
nivel: la empresa las escribe desde el panel, agrupadas en criterios con nombre que suman 100
puntos. Qué vacante las rinde lo decide `POST /vacantes/{id}/origen-preguntas`, en la tabla de
arriba. Todo lo demás cuelga de `/vacantes/{vacanteId}/preguntas-propias` (abreviado `…`), con
los permisos y el alcance de la vacante.

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `…` | El editor entero: `borrador` y `publicada` —cada una con sus criterios, sus preguntas, el balance ya cuadrado y los `avisos` que frenan la publicación—, `resumen` (`SIN_PREGUNTAS`, `BORRADOR` o `PUBLICADAS`, con puntos, criterios y preguntas), `recalificacion` (cuántos rindieron, cuántos tienen nota de la IA, cuántos están al día, en curso o pendientes, y por qué se detuvieron), `hayPostulantes` y **`puedeEditar`**, porque el panel no sabe sus permisos; también es falso con la vacante cerrada o archivada. **Cada escritura de abajo devuelve este mismo editor**, y el panel lo pinta tal cual | `ver_vacantes` |
| POST · PUT · DELETE `…/borrador` | Abrir el borrador (vacío, o copia de la publicada si nadie ha postulado); guardar la guía de calificación (hasta 2000 caracteres) y los minutos estimados (1 a 600); descartarlo entero | `editar_vacante` |
| POST `…/criterios` · PUT · DELETE `…/criterios/{id}` · POST `…/criterios/{id}/movimiento` | Agregar, renombrar, quitar y subir o bajar (`ARRIBA` / `ABAJO`) un criterio: nombre (hasta 120) y «qué evalúa» (hasta 1000). **Sus puntos no se escriben**: son la suma de sus preguntas. Quitarlo deja sus preguntas sin criterio hasta moverlas | `editar_vacante` |
| POST `…/preguntas` · PUT · DELETE `…/preguntas/{id}` · POST `…/preguntas/{id}/movimiento` | Agregar, cambiar —su criterio incluido—, quitar y ordenar una pregunta: `tipo`, `enunciado`, `puntos` **enteros de 0 a 100**, `criterioId`, «qué debe tener una buena respuesta» (`queDebeTener`, en las abiertas) y sus `opciones` con sus puntos. Sin ningún criterio en el borrador, la primera pregunta crea «General». Lo que no puede guardarse nunca —un enunciado vacío, una cerrada con una sola opción, puntos con decimales— es 400 al guardar | `editar_vacante` |
| POST `…/publicacion` | Publicar el borrador. **Si falta algo, 400 con la lista entera en `faltas`** —la suma no da 100, una pregunta sin criterio, una cerrada en la que ninguna opción da el máximo…— para arreglarlo de una pasada. Publicar archiva la versión anterior; **con postulantes y otra versión ya publicada, 409** | `editar_vacante` |
| PUT `…/publicada/instrucciones` | Corregir **con candidatos dentro** la guía, el «qué evalúa» de cada criterio y el «qué debe tener» de cada abierta. Sube el número de la guía y **vuelve a calificar con IA las abiertas de quien ya tenía nota**, sin moverlo de etapa. Con la IA apagada, la empresa suspendida o su tope del mes agotado, **409 y no se guarda nada**: guardarlo sin recalificar dejaría a unos medidos con una guía y a otros con otra. Devuelve `{personas, motivo}` | `editar_vacante` |
| POST `…/publicada/recalificacion` | Reintentar la recalificación de quien se quedó con la guía anterior. Si la IA no se puede usar, no encola a nadie y devuelve `personas: 0` con el `motivo` | `editar_vacante` |
| PUT `…/publicada/puntos` | Cambiar los puntos de preguntas, opciones y niveles de la versión publicada. **Recalcula a todos al instante, sin IA y sin mover a nadie de etapa**: las cerradas se cuentan con los puntos nuevos y cada abierta ya calificada se escala a su máximo nuevo (12 de 20 pasa a 9 de 15), también la ajustada a mano, que conserva su motivo. Si el total no queda en 100, 400 con `faltas`: la suma dice lo que suma lo escrito, o no se da si algo de lo que suma no es entero —entonces queda solo la falta de ese campo—, como en la prueba (07/10/2026). Devuelve `{personas}` | `editar_vacante` |
| GET `…/copiables?buscar=&nivel=` · GET `…/copiables/{vacanteOrigenId}` · POST `…/copia` | «Copiar de otra vacante»: las de la misma empresa con preguntas propias publicadas —activas, cerradas y archivadas, no las eliminadas—, la vista previa de una en lectura, y la copia de sus criterios y preguntas en un borrador de esta, **que reemplaza al que hubiera**. La de otra empresa es 404. **Desde el 13/11/2026, copiar en una vacante que no responde preguntas propias** (sin evaluación, o con `origen_preguntas` en `NIVEL`) **es 409** y no se crea nada: antes dejaba un borrador que nadie rendía | los GET, `ver_vacantes`; la copia, `editar_vacante` |
| POST · GET `…/recomendaciones` · POST `…/recomendaciones/{propuestaId}/agregados` | «Recomendaciones por IA»: pedir al agente `RECOMENDADOR` criterios y preguntas que **completen el borrador hasta 100** —con una `indicacion` opcional de hasta 1000 caracteres—, sondear cómo va (`SIN_PEDIR`, `EN_CURSO`, `LISTA`, `FALLIDA` o `DETENIDA`, con la propuesta cuando está lista) y agregar lo elegido: criterios enteros o preguntas sueltas. **Nada se reemplaza ni se agrega solo.** Pedirla contesta **202** si quedó en la cola y **200 con `encolada: false` y el `mensaje`** si la IA está apagada o sin cupo; con el borrador ya en 100, 409. Cuenta contra el tope mensual de IA | el GET, `ver_vacantes`; lo demás, `editar_vacante` |
| PUT `/postulaciones/{postulacionId}/evaluacion/respuestas/{respuestaId}/nota` | Ajustar la nota de una abierta de las preguntas propias, **o ponerla si la IA no pudo**: `{puntaje, motivo}`, entre 0 y los puntos de la pregunta, con hasta dos decimales, y **motivo obligatorio**. La nota que había puesto la IA se guarda aparte y se sigue viendo. Recalcula la nota del banco, la del Perfil Integral y el grupo de prioridad **sin IA y sin mover de etapa**. Una cerrada, una de 0 puntos o una en blanco son 400 | `ajustar_nota` |
| GET `/banco-preguntas/propio` | `{propio}`: si la empresa tiene banco por nivel propio —la plataforma, o una empresa que se lo copió antes de la `V66`— | `ver_banco_preguntas` |

⚠️ **«Sin mover de etapa» tiene una excepción desde la `V72`: el pase automático.** Ajustar una
abierta, recalificar y cambiar los puntos recalculan la nota del Perfil Integral; al confirmarse,
quien espera en `PERFIL_POR_CONFIRMAR` en una vacante con el recorrido automático encendido pasa
sola a la prueba si ahora llega a la mínima, con su correo y su campana, y el historial dice «Pase
automático tras recalcular». A quien ya está en la prueba no se le toca.

**Los cuatro tipos y cómo se puntúan.** `ABIERTA` la califica la IA, entre 0 y sus puntos;
`OPCION_UNICA` y `ESCALA` valen los puntos de lo elegido; `OPCION_MULTIPLE` suma lo marcado —una
opción puede restar—, sin bajar de 0 ni pasar de los puntos de la pregunta. Sin responder, 0, y una
abierta en blanco no se manda a la IA. La nota de un criterio es la suma de sus preguntas, y la del
banco la de sus criterios, sobre 100. **Solo existe cuando todas las preguntas con puntos tienen
nota**: un criterio con una abierta sin calificar queda pendiente, no con una nota parcial. El
recorrido entero está en [Calificación con IA](CALIFICACION-CON-IA.md).

**Desde la primera postulación, la vara no se mueve.** No se publica otra versión, no se copia
encima ni se cambia de dónde salen las preguntas: 409. Con gente dentro solo cambian los puntos y
las instrucciones de la IA, y los dos alcanzan a todos a la vez. ⚠️ **Mientras corre una
recalificación, ninguno de los dos**: 409 hasta que termine.

**Los avisos de que la IA no está disponible los escribe el servidor enteros** —«La IA está
apagada en este sistema…», «La empresa está suspendida…», «La IA no tiene saldo…»— y el panel los
pinta tal cual, sin traducir ningún código.

### La prueba técnica escrita en el editor (`V67`, 01/10/2026)

Toda vacante nueva rinde en su etapa técnica **la prueba que se escribe en el mismo editor de las
preguntas propias** (`instrumentoEtapaTecnica = PRUEBA_PROPIA`), con lo que le falta a una
prueba: el caso, el tiempo, los entregables y la fecha límite. **Desde la `V68` el caso es
opcional y no hay «cuestionario»**: una sola prueba, haya o no entregables. Sustituye a las
plantillas y al cuestionario CAZATALENTOS en las vacantes nuevas, también en las de RENASER; las de
antes siguen con su instrumento. Cuelga de `/vacantes/{vacanteId}/prueba-propia` (abreviado `…`),
y **cada escritura devuelve el mismo editor** que el de las preguntas propias, con el caso, el
tiempo, los entregables con su alcance, la parte calificada de cada criterio y, en `fechaLimite`,
la fecha límite (`cierraEn`) y si cambiarla pide motivo (`pideMotivo`).

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `…` | El editor entero: `borrador` y `publicada`, con su balance, sus `avisos`, cómo va la recalificación y `puedeEditar` | `ver_vacantes` |
| POST · PUT · DELETE `…/borrador` | Abrir el borrador (vacío, o copia de la publicada **si nadie empezó a rendirla**); guardar la guía de la IA, **el caso** —enunciado hasta 10 000 caracteres, materiales y herramientas— y **el tiempo**: `CRONOMETRADA` con minutos (al menos 5) o `PLAZO_ABIERTO` sin días, que es «Sin cronómetro» y dura hasta la fecha límite (`V68`). **Sin cambio inesperado**; descartarlo entero | `editar_vacante` |
| POST · DELETE `…/borrador/consigna` | Adjuntar el enunciado en PDF o Word (otro formato, 400) y quitarlo. **Desde la `V74` se guarda el archivo y nada más**: no se firma ni se guarda ningún enlace, y «copiar de otra vacante» copia el archivo. El panel lo abre con un enlace fresco, y el portal también, después de «Empezar»; si el almacén no sabe firmar (el de disco, en local), el portal enseña el nombre sin enlace | `editar_vacante` |
| POST `…/criterios` · PUT · DELETE `…/criterios/{id}` · POST `…/criterios/{id}/movimiento` | Como en las preguntas propias, más `puntos` —**lo que vale el criterio entero**, cerradas incluidas, entero de 0 a 100 (`V69`, antes `puntosCalificados`)— y `calificador` (`IA` o `PERSONA`). Su parte calificada es ese total menos sus cerradas, y el total se mantiene si cambian. **Lo que mira no se escribe** (`V68`): el editor lo devuelve en `entregables`, deducido del alcance | `editar_vacante` |
| POST `…/preguntas` · PUT · DELETE `…/preguntas/{id}` · POST `…/preguntas/{id}/movimiento` | Los cuatro tipos. **Las abiertas no llevan puntos**: la IA o una persona califican el criterio entero | `editar_vacante` |
| POST `…/entregables` · PUT · DELETE `…/entregables/{id}` · POST `…/entregables/{id}/movimiento` | Nombre, qué debe contener (lo lee el candidato), formato (`ARCHIVO`, `ENLACE` o `CUALQUIERA`), si es obligatorio y «qué debe tener una buena entrega» (hasta 1000; lo leen la IA y quien califica, nunca el portal). **Su alcance** (`V68`): `preguntaId` para el archivo de una pregunta (como mucho uno por pregunta) o, si no, general, con `todaLaPrueba` o la lista `cubre` de ids de preguntas. `obligatorio` omitido o nulo vale sí; `todaLaPrueba` omitido o nulo vale no, y un general sin nada que cubrir sale como falta. El editor devuelve `alcance` (`PREGUNTA`, `TODA_LA_PRUEBA` o `PREGUNTAS`; nulo en los de antes de la `V68`), `preguntaId`, `cubre` y los `criterios` que lo miran. Quitar una pregunta quita su archivo | `editar_vacante` |
| PUT `…/fecha-limite` | `{cierraEn, motivo}`: la fecha límite para dar la prueba, que es la de la vacante (`prueba_cierra_en`, `V68`). **Se puede poner antes de publicar.** Vacía o pasada, 400. Mueve los intentos abiertos sin plazo propio: a quien ya abrió una cronometrada le vence lo que llegue antes, su inicio más los minutos o la nueva fecha; a los demás, la nueva fecha. Se audita, y con la prueba publicada y alguien ya en la etapa técnica exige `motivo` (si no, 400). Una vacante que no rinde `PRUEBA_PROPIA`, 409: la suya va por `/cierre-prueba` | `editar_vacante` |
| POST `…/publicacion` | Publicar. **400 con la lista entera en `faltas`**: que sume exactamente 100; toda pregunta en un criterio y ningún criterio vacío; una parte calificada mayor que 0 con calificador y algo que mirar (una abierta o un entregable; si no, el aviso dice cuántos puntos nadie puede calificar, 07/10/2026); un criterio con abiertas con parte calificada; unas cerradas que no pasen de lo que vale su criterio; todo entregable mirado por al menos un criterio con parte calificada mayor que 0 («nadie lo califica») y todo general cubriendo algo; ningún criterio de IA que mire solo enlaces sin abiertas; el tiempo (los minutos, si es cronometrada) y **la fecha límite, futura** (`V68`). **Ya no exige el enunciado ni los días.** **Hasta la primera rendición** archiva la publicada anterior; **desde que alguien empieza a rendir, 409** | `editar_vacante` |
| PUT `…/publicada/instrucciones` · POST `…/publicada/recalificacion` | Corregir la guía, el «qué evalúa» y el «qué debe tener» de abiertas y entregables **con candidatos dentro**, y reintentar. Sube el número de la guía y **recalifica solo los criterios de IA**, todo o nada por persona; los ajustados a mano no se tocan. Sin saldo, IA apagada o empresa suspendida, 409 y no se guarda nada | `editar_vacante` |
| PUT `…/publicada/puntos` | Cambiar los puntos de cerradas, opciones, niveles y criterios: cada criterio en `criterios` va con `{id, puntos}`, **lo que vale entero** (`V69`, antes `puntosCalificados`). Lo que no se dice se mantiene: un criterio con parte calificada sigue valiendo lo mismo y su parte se ajusta a sus cerradas nuevas; uno solo de cerradas vale lo que sumen. Una parte calificada no se da ni se quita aquí. El total sigue en 100 —si no, el 400 dice la suma de lo escrito, o ninguna si algo lleva decimales—, las cerradas se recalculan y **la parte calificada ya puesta —IA, persona o ajuste— se escala en proporción** (12 de 20 pasa a 9 de 15), sin IA y sin mover a nadie de etapa | `editar_vacante` |
| GET `…/copiables` · GET `…/copiables/{vacanteOrigenId}` · POST `…/copia` | Copiar de otra vacante de la empresa con prueba propia publicada (activas, cerradas y archivadas), con caso, adjunto, tiempo, materiales, herramientas y entregables con su alcance (`V68`); **la fecha límite no se copia**, y la vista previa enseña el alcance de cada entregable. La de otra empresa, 404. **Desde el 13/11/2026, copiar en una vacante que no rinde `PRUEBA_PROPIA`** (una plantilla o el cuestionario técnico) **es 409** y no se crea nada | los GET, `ver_vacantes`; la copia, `editar_vacante` |
| POST · GET `…/recomendaciones` · POST `…/recomendaciones/{propuestaId}/agregados` | El `RECOMENDADOR` propone un caso opcional, entregables con su alcance (de una pregunta, o generales que cubren toda la prueba o unas preguntas) y criterios con lo que valen y su calificador, hasta 100. **Nunca propone «Mira»** (`V68`), y a un criterio del borrador le respeta su total (`V69`). **No choca con la recomendación del banco de la misma vacante**: cada una lleva su propósito. Un criterio de IA que solo mira enlaces o un entregable que no califica nadie invalidan la propuesta, y dos intentos así la dejan fallida | el GET, `ver_vacantes`; lo demás, `editar_vacante` |
| GET `/postulaciones/{id}/prueba-propia` | La prueba de un candidato criterio por criterio: de dónde sale cada nota («Sistema 8/10 + IA 16/20»), sus cerradas con la opción marcada, sus abiertas, sus entregables —cada uno con su `preguntaId` (`V68`) para enseñar el archivo de una pregunta junto a su respuesta; nulo en los generales—, la explicación de la IA y quién ajustó, cuándo y por qué. Arriba, la nota de la etapa o `loQueFalta`. El contenido de los entregables viaja solo con `descargar_entregables` | `abrir_ficha_candidato` |
| PUT `/postulaciones/{id}/prueba-propia/criterios/{criterioId}/nota` | Ajustar la parte calificada de un criterio, **o ponerla** si es de persona o la IA no pudo: `{puntaje, motivo}`, de 0 a su parte calificada y motivo obligatorio. **La parte automática no se ajusta.** La nota de la IA queda a la vista y la IA no vuelve a tocarla. Recalcula sin IA; si con eso la rúbrica queda entera, escribe la nota de la etapa y pasa a `PRUEBA_POR_CONFIRMAR` | `ajustar_nota` |

**Cómo se califica.** Las cerradas, el sistema, al entregar. La parte calificada de los criterios de
IA, el agente `PRUEBA_PUESTO`, que recibe por criterio su máximo de parte calificada, sus abiertas y
los entregables que mira, además del caso, **los minutos efectivos** y los datos de la vacante de
las preguntas propias; se encola sola con «Calificar y avanzar sola» encendido, y si no, con
`POST /postulaciones/{id}/prueba/calificacion-ia`. La red trabaja **por id de criterio**: descarta
criterios desconocidos, de persona o sin explicación, acota a la parte calificada y nunca pisa un
ajuste. **Nota del criterio = parte automática + parte calificada**; uno con parte calificada sin
nota está pendiente. La nota de la etapa solo existe con todos enteros, y al completarse —por la IA
o por una persona— pasa a «por confirmar». El detalle, en
[La prueba del puesto, por dentro](PRUEBA-DEL-PUESTO.md).

**La vara se congela en la primera rendición, no en la primera postulación**: hasta que alguien
abra la prueba se puede publicar otra versión. Después, solo cambian los puntos y las instrucciones
de la IA, que alcanzan a todos a la vez.

**Quien no la completó ya no se lee aparte** (`V89`, 18/11/2026): `GET …/no-completaron` se
retiró. Esas personas salen en el ranking de `PRUEBA_PUESTO` con `estadoPrueba = NO_COMPLETADA` y
lo que les faltó en `detallePrueba.queFalto`, y se les da más tiempo con
`POST /postulaciones/{id}/prueba/mas-tiempo` (ver «La prueba del puesto (hito 3)», más abajo).

### «Pruebas»: el índice de lo escrito en el editor (13/11/2026)

La pantalla «Pruebas» del panel reúne las preguntas propias y las pruebas del puesto que la
empresa escribió en sus vacantes, publicadas o en borrador, sin depender de una vacante destino.
**Es de solo lectura**: la copia va por el `POST …/copia` de cada editor, de las dos tablas de
arriba, y editar se hace en la vacante. Cuelga de `/pruebas`, y `tipo` elige el editor:
`PERFIL_INTEGRAL` o `PRUEBA_PUESTO` (otro valor, 400). Sin migración y sin permisos nuevos.

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/pruebas?tipo=&buscar=&nivel=&estado=&situacion=` | Una fila por vacante: `titulo`; `sede` —«San Isidro, Lima», «Arequipa» o «Remoto», solo para distinguir dos vacantes con el mismo título; no se busca por ella—; `nivel` del puesto (nulo sin puesto o sin nivel); `situacion` (`SIN_PUBLICAR`, `PUBLICADA`, `CERRADA` o `ARCHIVADA`); `estado` (`PUBLICADA` si hay una publicada, que es la que se enseña, o `BORRADOR`); `laRindeAlguien`; `hayBorradorAbierto` (hay publicada y además borrador, sin decir si cambió); `criterios` y `preguntas`; solo en la prueba, `entregables` —todos, los de pregunta y los generales—, `modalidad` y `minutos`, o `dias` en las de antes de la `V68`; `publicadaEn` (nula si nunca se publicó) y `puedeUsarEnOtra` (con `editar_vacante` y una publicada). **La fecha límite no viaja**. Orden: las publicadas, la más reciente arriba; al final, los borradores nunca publicados, por título. `buscar` mira **solo el título**, sin tildes ni mayúsculas; `nivel`, `estado` (`BORRADOR`, `PUBLICADA` o `EN_USO`, que es «La rinde alguien») y `situacion` admiten varios valores separados por coma: dentro de un filtro basta uno, entre filtros hacen falta todos, y un valor desconocido no casa con nada | `ver_vacantes`, con su alcance |
| GET `/pruebas/{vacanteId}?tipo=` | La vista previa: la versión publicada o, si no hay, el borrador, con el `VersionDePreguntas` de siempre y **sin `avisos`**, que son del editor. La de otra empresa, fuera del alcance, eliminada, sin nada escrito o de una vacante que no usa ese editor: 404 | `ver_vacantes`, con su alcance |
| GET `/pruebas/destinos?tipo=&excluir=` | Las vacantes que pueden recibir una copia: de la empresa, ni cerradas, ni archivadas, ni eliminadas, que usan el editor para eso y al alcance de **`editar_vacante`**, que es el que exige la copia. Cada una con `sede`, `nivel`, `situacion`, `tieneBorrador` (la copia lo reemplazaría entero) y `puedeRecibir`; donde ya la rinde alguien y hay una publicada, `false` con su `motivo`: «Ya tiene postulantes: sus preguntas no se reemplazan» o «Ya la rinden candidatos: su prueba no se reemplaza». Primero las que pueden, las más nuevas arriba. `excluir`, opcional, quita la vacante de origen | `editar_vacante`, con su alcance |

**Qué cuenta como escrito en el editor.** Una versión con `vacante_id` y `proposito`
`PERFIL_INTEGRAL` o `PRUEBA_PUESTO` —la publicada vigente o el borrador; las archivadas no—, en
una vacante que **usa ese editor**: `aplica_evaluacion` y `origen_preguntas = VACANTE` para las
preguntas, `instrumento_etapa_tecnica = PRUEBA_PROPIA` para la prueba. Es el mismo criterio que el
de los destinos y el del 409 de la copia. Así no salen las vacantes del sistema antiguo —banco por
nivel, `PLANTILLA` o `CUESTIONARIO_TECNICO`— ni la versión que se quedó en una vacante que ya no
la usa. **«La rinde alguien» es la vara del editor**: en las preguntas, la vacante tiene
postulantes; en la prueba, alguien ya abrió la suya.

⚠️ **Este índice aplica el alcance y «Copiar de otra vacante» no.** `…/copiables`, dentro de cada
editor, corta solo por empresa: a un rol con `ver_vacantes` en `SUS_VACANTES` le enseña todas las
vacantes de la empresa, y sigue ofreciendo las versiones que quedaron en vacantes que ya no las
usan. Se deja así por decisión del 12/10/2026; solo importa si alguien configura ese alcance.

### Postulaciones

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| PATCH `/postulaciones/{id}/contacto` | Corregir el correo o el teléfono de una ficha cuando el currículum los traía mal escritos (V27). Queda auditado | `corregir_contacto_candidato` |
| POST `/postulaciones/{id}/reapertura-evaluacion` | Volver a abrir la evaluación de quien no llegó a entregarla, para darle otra oportunidad, con motivo obligatorio. **Desde la `V78` sin días**: queda abierta sin fecha hasta que la vacante se cierre; el pedido es solo `{motivo}` y la respuesta, `{postulacionId, estado, venceEn}` con `venceEn` vacío, sin `diasDePlazo`. Con la vacante cerrada, **409** «La vacante está cerrada: su evaluación ya no se puede reabrir». No tiene pantalla en el panel | `mover_postulacion` |
| POST `/postulaciones/{id}/reapertura` | **Reabrir** a quien quedó en «no continúa» por no marcar un requisito indispensable al postular (diciembre de 2026). Pedido `{motivo}` obligatorio; respuesta `{id, estado, estadoNombre}` con el estado al que entró (`PERFIL_TURNO_CANDIDATO` o `PERFIL_POR_CONFIRMAR`). Sigue como si hubiera cumplido al postular y se le avisa por correo. **409** si se cerró por otro motivo, si no está cerrada, si otra petición la acaba de reabrir, o si la vacante está archivada o ya no está publicada; **404** fuera de la empresa o del alcance, o con la vacante eliminada. La ficha trae `puedeReabrir` para pintar el botón | `mover_postulacion` |
| POST `/postulaciones/{id}/enlace-acceso` | Generar un enlace de acceso nuevo para ese candidato (entra sin contraseña; ver «Cómo entrar»). **Desde el 22/09/2026 respeta la empresa y el alcance** de `mover_postulacion`: antes buscaba la postulación solo por su id, de cualquier empresa. Fuera de la empresa o del alcance, y sobre una vacante eliminada, **404** | `mover_postulacion` |
| GET `/bandeja?espera_a=` | La bandeja: todo lo que espera a `CANDIDATO`, `SISTEMA`, `TALENTO` o `AREA` | `ver_candidatos` |
| GET `/vacantes/{id}/embudo` | Cuántas postulaciones hay en cada estado | `ver_embudo` |
| GET `/vacantes/{id}/ranking?etapa=` | La tanda ordenada de más apto a menos, con las ocho notas del currículum de cada uno. **Incluye a quien todavía no tiene nota**. Sin `etapa` ordena por la del Perfil Integral; con ella, por la nota de esa etapa. Cada fila trae además **dónde vive** (`ciudad`, ya escrito «Departamento — Provincia», y `ciudadCodigo`), **su pretensión salarial**, que pide **dos llaves** —`ver_pretension` y que esta vacante publique lo que paga—, y el **`ponderado`** de lo ya rendido (ver la nota de abajo). Desde el 23/09/2026 cada fila, en todas las etapas, trae también **`postuladoEn`**: cuándo se postuló (`postulacion.creado_en`, tal cual). Es lo que deja al panel filtrar por fecha sin pedir nada más; **puede venir nulo** en registros antiguos y no se le inventa fecha. La respuesta trae además **`puedeMoverPostulacion`**, por lo mismo que la ficha: es el único modo que tiene el panel de saber si ofrecer el descarte en lote, porque `GET /sesion` (`V64`) no dice a qué vacantes llega el alcance. Con `etapa=PRUEBA_PUESTO` cada fila trae además **`estadoPrueba`** —desde la `V89`, `CALIFICADA`, `PENDIENTE_CALIFICACION`, `NO_COMPLETADA`, `EN_CURSO`, `SIN_EMPEZAR` o `NO_APLICA`; antes había un `INCOMPLETA` que ya no existe—, que es lo que deja distinguir una entrega que espera calificación de una prueba que no se completó y de una que se sigue haciendo, y **`detallePrueba`** (`V89`): `{abiertaEn, entregadaEn, venceEn, queFalto}`, lo que la celda dice al pasar el ratón; en las otras etapas los dos viajan vacíos. **Desde el 28/09/2026 (`V63`) la respuesta trae `puedeVerResenas`** —`ver_resenas_candidato` con alcance sobre esta vacante— **y cada fila, en las cinco etapas, `resenas`**: `{promedio, cantidad}` de las reseñas de empresas visibles de esa persona, cargado en bloque para toda la tanda. Viene nulo sin el permiso —el dato no viaja— y nulo también sin reseñas. **No ordena nada en el servidor ni pesa en ninguna nota**, y el Excel no lo lleva. **Desde la `V67`**: cada nota de criterio de la prueba del editor y de las preguntas propias trae **`clave`** (`prueba:<id>` o `banco:<id>`), que es lo que agrupa columnas —dos «Comunicación» de dos vacantes no se juntan—, y **`estado`** (`CALIFICADO`, `PENDIENTE` o `EN_BLANCO`, este último de persona y sin nota); en los criterios de siempre las dos van nulas. En `PERFIL_INTEGRAL`, una vacante con preguntas propias trae además **las notas de los criterios de su banco**, calculadas en bloque. Cada fila trae **`recalificando`** mientras se la recalifica con la guía nueva. **Desde la `V89` quien no completó la prueba sí sale en `PRUEBA_PUESTO`**, con `estadoPrueba = NO_COMPLETADA` y sin nota; que solo se vea en «Toda la tanda» lo decide el panel. **Desde la `V80`, en las cinco etapas**, la respuesta trae `queBuscarEnElCv` (las líneas vigentes; vacía si la vacante no busca nada), `pesoQueBuscarEnElCv` (cuánto pesa lo buscado dentro de la nota del CV, en %) y `puedeVolverABuscar` (`ajustar_nota`); y cada fila, **`busqueda`**: `{estado, tiene, menciona, total, notaLoBuscado, notaCriteriosGenerales, lineas}`, con `estado` = `PENDIENTE`, `BUSCANDO`, `TERMINADA`, `SIN_TEXTO` o `FALLIDA`, y una línea `{orden, texto, estado, frase, nota, pregunta}` por cada vigente. Nula si la vacante no busca nada. **La frase, la nota y la pregunta solo viajan con `abrir_ficha_candidato`.** Con la búsqueda terminada, la nota del currículum de la fila ya lleva lo buscado dentro. El orden «Por lo buscado» lo hace el panel: el servidor ordena como siempre | `ver_embudo` |
| POST `/vacantes/{id}/ranking/excel` | La tanda seleccionada, en un `.xlsx` de **una sola hoja, llamada «Datos»**, que se descarga como adjunto. Se le pasan `etapa`, los `postulacionIds` **ya ordenados por quien llama** y `filtroDescrito`, la frase que se pintó encima de la tabla. Solo hay columnas para `PERFIL_INTEGRAL` y `PRUEBA_PUESTO`; otra etapa es un 400, y desde la `V95` también una que la vacante no tiene en su recorrido —sin prueba, no hay hoja de la prueba—. **Cada criterio de la rúbrica es una columna** —en `PRUEBA_PUESTO`, los de la prueba que la vacante tiene puesta hoy (26/09/2026)— y las explicaciones viajan juntas en la última. **Desde la `V67` los criterios de la prueba del editor y del banco de preguntas propias se emparejan por id** (la `clave` del ranking), no por nombre: un criterio pendiente dice «pendiente» y uno de persona sin nota queda en blanco. En `PERFIL_INTEGRAL` lleva también las columnas del banco de la vacante. **En `PRUEBA_PUESTO`, desde la `V89`, salen también quienes no completaron la prueba**, con la nota técnica en blanco, y el pie ya no las cuenta como postulaciones ajenas a la vacante. ⚠️ La columna «CV» lleva un **enlace firmado que abre el currículum sin pedir sesión** durante unas horas; pide además `descargar_entregables` y, sin ese permiso, va solo el nombre del archivo. **Desde la `V80`, si la vacante busca algo en el CV**, lleva la columna «Qué buscar en el CV» después de «Teléfono» —«3 de 4», «Pendiente», «CV sin texto» o «No se pudo buscar»— y una línea en el pie que la explica | `ver_embudo` |
| GET `/postulaciones/{id}` · `/historial` | La ficha completa y el recorrido. La ficha trae además **`puedeMoverPostulacion`**: si quien pregunta tiene `mover_postulacion`. No es un dato del candidato sino una facultad de quien mira —igual que `puedeVerPretension` en el ranking— y existe porque el login solo devuelve token e id, así que el panel no tiene otra forma de saber si pintar el botón de descartar. ⚠️ Dice si el permiso **está**, no hasta dónde llega su alcance: quien pueda abrir fichas de todos y mover solo las suyas verá el botón y recibirá un **404** al pulsarlo. Desde el 14/09 trae también **lo que esa persona pidió ganar al postular aquí**, con las dos llaves de siempre, y cuando no hay nada **dice cuál de los tres motivos es**. ⚠️ Con un fallo abierto: a quien sí tiene el permiso, en una vacante que no publica su sueldo, le dice que su rol no puede verla (ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md), el 14). **Desde la `V64` trae además cuatro pistas para contratar y dar de alta**: `puedeContratar` —la decisión en verde: `decidir_contratacion` la primera vez o `cambiar_decision` si ya hubo una, los dos con alcance sobre la vacante y con `ver_semaforo_decision`, y la postulación sin terminar, en cualquier etapa—; `colaboradorId`, la ficha de colaborador que salió de esta contratación, solo para quien puede verla; `puedeDarDeAlta` (`CONTRATADO` sin ficha y `editar_colaboradores`); y `puedeVerColaborador`. El botón «Contratar» llama a `POST /postulaciones/{id}/decision` con `VERDE`, que lo vuelve a comprobar todo. **Desde la `V72` trae `porQueEsperaElPase`**: cuando espera en `PERFIL_POR_CONFIRMAR` en una vacante con el recorrido automático encendido y la razón es su nota, «Nota 58,20: no llega a la mínima de la vacante (60)» o «Sin nota completa: revisa el Perfil Integral»; vacío en cualquier otro caso, también mientras la IA trabaja | `abrir_ficha_candidato` |
| POST `/postulaciones/{id}/transiciones` | Mover a cualquier estado. **El motivo es obligatorio, sin excepción**. Es también lo que usan **«Descartar»** de la ficha del panel y **«Descartar…»** de la barra que aparece al marcar filas en la tabla: mandan `NO_CONTINUA` y el servicio rellena solo `motivoCierre = DECISION_PERSONA` (para `CERRADA` sería `CIERRE_MANUAL`). ⚠️ Hacia un estado final **esto avisa al candidato por correo** — `NO_CONTINUA` dispara la plantilla `POSTULACION_NO_CONTINUA` en la misma transacción—, y el motivo escrito **no viaja en ese correo**: queda en el historial y la auditoría. **`avisar: false` calla ese correo y solo eso**: el estado cambia, la transición se guarda y la auditoría se escribe igual. Nulo o ausente = avisar, que es lo de siempre. ⚠️ Que no se avisó **queda escrito en los dos sitios donde alguien lo va a buscar**: el motivo guardado termina en « · sin avisar al candidato» —es lo único de la transición que pinta el historial de la ficha— y la auditoría lleva `avisoAlCandidato: NO_ENVIADO`. Sin eso, un descarte silencioso y uno normal se leen igual seis meses después, y si el candidato llama preguntando nadie sabría que nunca se le dijo. **Desde el 05/10/2026, entrar desde otra etapa en la prueba o en Validación prepara lo de esa etapa, como «Avanzar»**: a la prueba, crea o reutiliza la prueba o el cuestionario técnico, y sin prueba lista responde **409** con el mismo mensaje que «Avanzar», sin mover a nadie, sin transición y sin correo; a Validación, crea el periodo «por habilitar» o reutiliza el que había sin tocarlo, y solo con destino `VALIDACION_POR_HABILITAR` la persona entra al paso que toca a su periodo, con una coletilla en el motivo. Dentro de la misma etapa no crea nada. Al entrar así, **409** también si otra petición la acaba de mover. Ver «Vuelve a una etapa por la que ya pasó» en [Estados de la postulación](03-ESTADOS-POSTULACION.md). **Desde la `V95`, a una etapa que la vacante no tiene en su recorrido, 409** «Esta vacante no tiene la etapa «…» en su recorrido…», sin mover, sin transición y sin aviso; entrar desde otra etapa a «Simulación · por habilitar» mira también, como «Avanzar», si ya hay una sesión con cupo | `mover_postulacion` |
| POST `/postulaciones/{id}/confirmacion-avance` | Confirmar que avanza: el sistema calcula el estado siguiente, **desde la `V95` con el recorrido de su vacante**: tras el último momento de una etapa, el primero de la que le sigue en el recorrido (la decisión, por «por confirmar»). Desde el «por confirmar» de la última etapa no hay a dónde avanzar: **409**, y se contrata o se descarta. **Desde la `V89`, a quien no completó la prueba del puesto —se le acabó el tiempo con huecos o se le pasó la fecha sin abrirla— responde 409** «No completó la prueba: dale más tiempo desde su ficha o descarta su proceso», sin mover nada. Al pasar a la prueba crea o reutiliza lo que la vacante rinde (sin prueba lista, **409**). **Al pasar a Validación reutiliza el periodo que ya tuviera, sin tocarlo** (05/10/2026; antes chocaba con «ya existe un registro con postulacion_id X»), y la persona entra al paso que toca a ese periodo —por habilitar, turno del candidato o por confirmar—, con la coletilla «· su periodo de validación ya estaba en curso», «… ya había vencido» o «… ya estaba cerrado» detrás del motivo. Al entrar en esas dos etapas, **409** «acaba de moverse» si otra petición la movió a la vez, sin escribir nada | `confirmar_avance` |
| GET `/postulaciones/{id}/resenas` | Las reseñas de empresas de la persona de esta postulación (`V63`): `resumen` y `resenas` —las visibles de **todas** las empresas, también la propia, con el nombre de la autora, el puesto y la respuesta debajo— solo con `ver_resenas_candidato`; sin él no viajan ni los nombres de los campos. Y `miResena`, el bloque de la empresa autora en uno de cinco estados (`AUN_NO_TOCA`, `SE_PUEDE_ESCRIBIR`, `EDITABLE`, `FIJA`, `OCULTADA`), solo con `resenar_contratado` y la postulación en `CONTRATADO`. `puedeVerResenas` y `puedeResenar` dicen qué pintar | `ver_resenas_candidato` o `resenar_contratado` |
| POST · PUT · DELETE `/postulaciones/{id}/resena` | Publicar (201), editar y borrar la reseña de esta contratación: `estrellas` enteras de 1 a 5 —un 4,5 es 400, no un 4— y `texto` de 30 a 1000 caracteres. Publicar exige `CONTRATADO` y 30 días desde esa transición; editar y borrar, estar dentro de los 30 días de la primera publicación. **409** antes de tiempo, fuera de plazo, con la reseña ocultada, o si otra persona de la empresa ya publicó. Editar una reseña ya respondida avisa a la persona y le devuelve 30 días para ajustar su respuesta; borrarla se lleva la respuesta y cierra como `RETIRADA` lo pendiente de revisar. Devuelven el bloque actualizado | `resenar_contratado` |
| POST `/postulaciones/{id}/resena/respuesta/reporte` | Reportar la respuesta de la persona a la reseña de esta empresa, con `motivo` y `comentario` como en el portal. Una vez; otra más si la plataforma la mantuvo y la persona la editó después. Otra empresa no puede: para ella esa contratación no existe | `resenar_contratado` |
| GET `/postulaciones/{id}/perfil-integral` | El retrato de la IA: notas del currículum, hallazgos y avisos. Cada nota lleva su explicación, **su confianza —de 0 a 100, la misma escala del puntaje, no de 0 a 1—** y el **motivo del ajuste**, que solo tiene valor cuando esa nota la corrigió una persona | `ver_perfil_integral` |
| GET `/postulaciones/{id}/evaluacion` | El desglose del banco: cada respuesta abierta con su nota, la explicación y la evidencia que citó la IA, el promedio de lo cerrado y los semáforos de alineación. En un banco CAZATALENTOS cada respuesta trae además **qué pilar alimenta** (`pilar`, `pilarCodigo`) y **las cuatro señales** que el agente marcó (`senales`), y el desglose entero trae los `patrones` del cuestionario. **Sin evaluación asignada devuelve vacíos, no 404**. ⚠️ `senales` en nulo significa que **ese banco no las medía**, no que ninguna se cumpliera. ⚠️ `alineacion` sale vacía siempre: nadie escribe esa tabla todavía. **Desde la `V66`, con preguntas propias trae `porPuntos`**: el `total`, si está `completo` —solo entonces hay nota del banco—, **`puedeAjustar`** (`ajustar_nota` sobre esta postulación, porque el panel no sabe sus permisos), cómo va una recalificación (`EN_CURSO`, `PENDIENTE` o nada, con su motivo) y cada criterio con su nota y de dónde sale —lo del sistema y lo de la IA, cada uno sobre su máximo—; un criterio con alguna abierta sin calificar va `pendiente` y sin nota. Cada pregunta lleva lo que respondió o marcó, lo que sacó y, en las abiertas, la explicación, la cita y, si una persona la ajustó, la nota que puso la IA, quién, cuándo y por qué. En los demás bancos `porPuntos` va nulo | `ver_respuestas_evaluacion` |
| POST `/vacantes/{id}/calificar-tanda` | Calificar de una vez a todos los de la tanda a los que les falta la nota. Se salta a quien ya la tiene y a quien está cerrado —retirado, no continúa o contratado—, y a quien ya salió del Perfil Integral, que podría estar rindiendo la prueba con el reloj corriendo. **Desde el 08/12/2026 se salta también a quien tiene sin entregar una evaluación de preguntas propias o del banco CAZATALENTOS**: sigue en su turno, sin nota y sin aviso, y el `mensaje` dice cuántos siguen respondiendo y cuántos tienen la evaluación vencida sin entregar (sin un «no había nadie sin calificar» si los hay). Con el banco sin método, su currículum se sigue cribando como siempre. **No devuelve notas: encola**, y tarda alrededor de minuto y medio por cada diez currículums. Sustituye a `criba-rapida` y `criba-fina` desde la V53 | `ajustar_nota` |
| POST `/postulaciones/{id}/criba-cv` | Que la IA lea **solo el currículum** y arme el retrato con eso. Es lo que se pide con una tanda recién llegada. **Desde el 08/12/2026 responde 409** si tiene sin entregar una evaluación de preguntas propias o del banco CAZATALENTOS («Está respondiendo su evaluación: se calificará al entregarla», o que venció sin entregarse): ni se encola ni sale de su turno. Con el banco sin método, o sin evaluación, sigue como siempre. A quien ya salió del Perfil Integral se le califica, pero no se le devuelve a «calificando» | `ajustar_nota` |
| POST `/postulaciones/{id}/busqueda-cv` | **«Volver a buscar»** (`V80`): encola otra vez solo la búsqueda de «Qué buscar en el CV» de esta persona, por su carril aparte, que al llegar recalcula su nota del CV sin moverla de etapa. Devuelve `{estado, mensaje}`: `ENCOLADA`, o `SIN_CAMBIOS` si ya se está buscando. Queda en la auditoría como `volver_a_buscar_en_el_cv`. Con la vacante cerrada o archivada, o sin líneas, **409**; fuera del alcance, 404 | `ajustar_nota` |
| POST `/postulaciones/{id}/calificacion-perfil-integral` | Calificar con todo: currículum y evaluación. Exige evaluación entregada | `ajustar_nota` |
| POST `/postulaciones/{id}/cv` | Reemplazar el currículum desde el panel | `ajustar_nota` |
| GET `/archivos/{id}/descarga` | Bajar un archivo por su id —el CV, o un entregable de la prueba—. **Los bytes pasan por el backend**: es el camino que funciona en todos los entornos, y el único en local | `descargar_entregables` |
| GET `/archivos/{id}/enlace` | Un **enlace firmado** para bajarlo del bucket sin pasar por el backend, con su caducidad. ⚠️ **En local devuelve una url `memoria://` que ningún navegador abre**, y responde 200: quien lo llame tiene que mirar el esquema de la url, no esperar un error, y caer a `/descarga` | `descargar_entregables` |

> **Hay un ranking por etapa, y es el mismo endpoint.** `?etapa=PERFIL_INTEGRAL` —que equivale
> a no pasarlo—, `PRUEBA_PUESTO`, `SIMULACION`, `VALIDACION` o `DECISION` cambia **solo la nota con la que se ordena**: las ocho notas del
> currículum de cada fila siguen siendo las del Perfil Integral, porque son de esa etapa siempre.
> Sin el parámetro se comporta exactamente como antes: ordena por la nota de la preselección.
> Una etapa que no esté en el catálogo es un 400.
> Quien no tiene nota en la etapa pedida sale al final, sin heredar la de otra.
>
> Sigue sin haber un ranking **general** que mezcle las cuatro etapas en una sola nota. La
> Puntuación Global está calculada —sale en `/postulaciones/{id}/semaforo`—, pero nunca como lista
> ordenada. Está apuntado como decisión 6 en [Alcance del MVP](08-ALCANCE-DEL-MVP.md), con lo que
> habría que decidir antes de montarlo.
>
> **Lo que sí mezcla dos etapas es `ponderado`**, que cada fila trae desde el RF-155. Son el
> Perfil Integral y la prueba del puesto —lo único que ha ocurrido a esas alturas del embudo—
> reescalados sobre la suma de SUS pesos, no sobre 100: con el reparto de la v4 son 70 puntos
> que se estiran a 100, y en una vacante que siga en la v3 el divisor es otro. Los pesos salen
> de la versión de **la vacante**, nunca de un 70 escrito en el código.
>
> El objeto trae cuatro cifras: `sobre100` y el desglose `cv`, `perfil` y `prueba`, que son las
> tres que hay detrás de la cifra —enseñan de dónde sale, no permiten recalcularla: los pesos no
> viajan en la respuesta—. `sobre100` viene **vacío mientras falte cualquiera
> de las dos notas de etapa** —reescalar sobre una sola devuelve esa misma nota, con pinta de ser
> comparable con la de quien sí rindió las dos—, y también si la versión de pesos no trae alguna
> de las dos etapas.
>
> **No hay nota del banco de preguntas suelta, y no es un olvido.** Esa nota no se guarda en
> ninguna parte: lo guardado es su mezcla con el currículum, en `nota_etapa`. Despejarla restando
> da un número falso en dos casos reales —quien no tiene evaluación asignada, cuyo Perfil Integral
> **es** su nota de currículum, y las vacantes que califica `CalificacionCriterios`, que escriben
> ahí un índice de pilares que no es CV + banco—. Por eso el desglose enseña el Perfil Integral
> entero, que sí es exacto.
>
> ⚠️ **No es la Puntuación Global y no la sustituye.** No se persiste, no se compara con los
> umbrales del semáforo y no mueve a nadie de estado: es una vista de lo que ya está calculado.

> **`estadoPrueba`: en qué punto está esa prueba** (18/09/2026; cinco valores desde la `V89`,
> 18/11/2026). Viaja en cada fila **solo con `?etapa=PRUEBA_PUESTO`**; en las demás etapas llega
> nulo, porque ahí la columna Nota no habla de la prueba. Con esta prioridad: `CALIFICADA` si hay
> nota de la etapa —**un cero es una nota**, así que lo que decide es que exista, no que sea mayor
> que cero—; si no la hay, `NO_COMPLETADA` cuando se le acabó el tiempo con algo sin responder o
> sin subir (`no_completada`) o se le pasó la fecha sin abrirla; `PENDIENTE_CALIFICACION` cuando se
> entregó —a mano, o sola al vencer con todo respondido; en la de plantilla, también la que se
> entregó sola— y su rúbrica todavía no ha dejado nota; `EN_CURSO` si la abrió y sigue con tiempo;
> y `SIN_EMPEZAR` si la tiene sin abrir, con plazo vigente o sin fecha. `NO_APLICA` es que no hay
> intento del que hablar. **`INCOMPLETA` ya no existe**: juntaba a quien no la completó con quien
> aún no la había empezado o la estaba haciendo, y se renombró para que ningún lector viejo lo
> confunda.
>
> **Se calcula al leer y no se guarda.** Ni columna ni estado nuevo: sale de `NotaEtapa`, de
> `IntentoPrueba` y de la hora tal como estén en ese momento, sobre la **misma consulta de
> intentos** que ya arma las columnas de la rúbrica —ninguna consulta de más—. Consultar o
> descargar el ranking no escribe nada, y volver a abrirlo después de una entrega, de una
> calificación o de que se le pase la fecha da el valor nuevo. La regla vive en un solo sitio, el
> enum `EstadoPruebaDelPuesto`.
>
> ⚠️ **No son los estados de la postulación ni se pintan tal cual**: son el insumo con el que el
> panel escribe «No la completó», «Pendiente de calificación», «En curso» o «Sin empezar», y con el
> que decide que quien no la completó salga solo en «Toda la tanda». Con `NO_APLICA` la celda
> conserva el texto de siempre, y ahí caen también **las vacantes que rinden el cuestionario
> técnico**, que no usan `intento_prueba`. Ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md).
>
> ⚠️ **Si la consulta de los intentos falla, el ranking no falla.** Las filas, el orden y el conteo
> son los mismos; esas filas salen con `NO_APLICA` y el caso queda escrito en el registro.

> **Quién ordena y quién filtra el Excel: el cliente.** El volcado no filtra ni reordena nada. Le
> llegan los `postulacionIds` en el orden en que se quieren las filas y los escribe en ese orden,
> porque la tanda del ranking viene ordenada por grupo de prioridad y nota —otro orden, también
> válido, y no el que la persona estaba mirando—. Se piden por POST y no por GET porque ochenta
> ids y la frase del filtro no caben en una URL. **No escribe nada**: lo único que crea es el
> archivo.
>
> Los ids que no son de esa vacante **se descartan y se dicen al pie de la hoja**, con su número
> y su lista; si ninguno de los pedidos es de la vacante, es un 400. La hoja **«Datos»** —la
> única— lleva **una fila por candidato**, con el puesto que ocupa en el ranking y no la posición
> en el archivo; no hay hoja de respuestas. El archivo baja como adjunto y se llama
> `ranking-{etapa}-vacante-{id}-{fecha}.xlsx`, con la fecha dentro porque estas hojas se guardan.
>
> **Las columnas, en el orden de la plantilla que pidió el cliente** (16/09/2026). En la pestaña
> de la prueba del puesto: `#`, Candidato, Correo, CV, Teléfono, `Nota Examen Técnico /100`,
> `Nota Perfil Integral /100`, **una columna por cada criterio de la rúbrica** —rotulada
> `Nombre (pts /N)`, con el techo de ese criterio—, `Nota Combinada /100`, `Justificación
> resumida` y `Justificación detallada`. En la pestaña del Perfil Integral son **las mismas menos
> la nota técnica y la combinada**: a esas alturas del embudo la prueba todavía no existe para
> nadie, y esas dos columnas saldrían huecas para casi toda la tanda; ahí las columnas de criterio
> son las del currículum, que son las notas que esa etapa produce.
>
> **De dónde salen las columnas de criterio.** Nunca del recorte pedido, y cada pestaña a su
> manera:
>
> - **Prueba del puesto** (desde el 26/09/2026): de la **rúbrica que la vacante tiene puesta
>   hoy**, en su orden y con su rótulo de hoy. Salen siempre, aunque nadie tenga nota todavía y
>   aunque el filtro deje fuera a todos los que la tienen. Quien rindió una prueba anterior —cada
>   uno queda atado a la versión con la que abrió la suya (RF-90)— sale con esas celdas en blanco,
>   y **sus notas siguen enteras en «Justificación detallada»**, criterio a criterio. Sin prueba
>   puesta, o con el cuestionario técnico, no hay columnas de criterio. Si la rúbrica vigente no se
>   puede leer, el archivo sale igual sin esas columnas y el fallo queda en el registro: la descarga
>   no falla por eso. Se lee con el mismo permiso y el mismo alcance que el ranking, y no escribe
>   nada.
> - **Perfil Integral**: de **la tanda entera**, igual que la tabla. Así el mismo ranking
>   descargado con dos ordenaciones distintas sale con las mismas columnas y en el mismo sitio.
>
> ⚠️ **En la prueba del puesto la hoja y la tabla pueden no tener las mismas columnas de
> criterio.** La tabla del panel sigue juntando las rúbricas de sus filas, así que en una vacante
> que cambió de prueba con gente dentro enseña también las de la anterior, y la hoja no. Es lo
> decidido; ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md), el 15.
>
> **La fila de cabeceras se abre con la altura justa para leerla entera** (26/09/2026), en los dos
> Excel. La altura va escrita en el archivo —no se deja a Excel o LibreOffice, que la abrían con
> una sola línea—, y se calcula con los rótulos de ese archivo y los anchos de siempre: una rúbrica
> de nombres cortos da una cabecera baja, y una de nombres largos, una más alta. Tiene un tope de 8
> líneas; un rótulo más largo se lee entero al seleccionar su celda. Los anchos de columna no
> cambian y la cabecera sigue fija al bajar.
>
> ⚠️ **Dos columnas nunca llevan el mismo rótulo encima**, y hace falta decirlo porque es fácil
> que coincidan: una rúbrica puede tener «Comunicación» oral y «Comunicación» escrita.
> Cuando dos columnas coincidirían en su rótulo, **todas las que coincidan llevan su código entre
> corchetes** —«Comunicación [COM_ORAL] (pts /20)»—, y si ni con el código se distinguen, un
> ordinal. Lo que decide si una nota va a una columna son las tres cosas juntas: el nombre,
> el código y el techo. ⚠️ Las tres hacen falta: **el código de un criterio solo es único dentro de
> una versión de plantilla**, así que el mismo «C2» puede ser dos criterios distintos en dos
> versiones, y sin el nombre una nota acabaría leyéndose bajo el criterio equivocado. Aun así, un
> criterio de una prueba anterior que coincida en las tres cosas con uno de la vigente llenaría su
> celda. Es una limitación aceptada: en la vacante 13 no pasa.
>
> **De dónde sale cada justificación.** «Justificación resumida» es el resumen que la IA escribió
> del candidato. «Justificación detallada» son las explicaciones de cada criterio unidas en una
> sola celda —una detrás de otra, cada una con su puntaje y su techo—, y cuando una persona
> corrigió una nota, **el motivo de ese ajuste va pegado a su criterio** y no en una columna
> aparte, porque solo significa algo junto a la nota que corrigió. Eso es lo que hacía falta de
> la vieja hoja «Detalle», que ponía una línea por criterio y por candidato: con cada criterio
> convertido en columna, esa hoja se quedaba sin nada propio que contar.
>
> ⚠️ **La columna «CV» lleva un enlace firmado, y ese enlace abre el currículum sin pedir sesión
> ni permiso.** Vale durante el plazo que fije `app.archivos.supabase.horas-enlace-volcado` —ocho
> horas de fábrica— y **cualquiera que reciba el archivo dentro de ese plazo puede abrir esos
> currículums**, aunque no tenga cuenta. La propia hoja lo avisa en su pie, con el plazo que de
> verdad queda. Escribirlo pide `descargar_entregables`, el mismo permiso que la descarga de
> siempre; sin él la columna va con el nombre del archivo y nada más, y el pie lo dice. El texto
> de la celda es siempre el nombre del archivo y nunca la URL: doscientos caracteres de firma no
> se leen, y el nombre sigue sirviendo para dar con el currículum cuando el enlace ya caducó. Un
> currículum que no se pudo firmar —porque el archivo ya no está en el almacén, o porque la firma
> falló— deja su fila con el nombre y **se cuenta al pie**: una firma que falla no puede dejar sin
> archivo a la tanda entera. Los detalles del plazo, y por qué no son los cinco minutos del panel,
> están en [Los currículums dejan de vivir en el backend](ARCHIVOS-EN-BUCKET.md).
>
> **Lo que la hoja ya no trae, y la tabla sí.** Pretensión, Veredicto, Estado, Ciudad y las cifras
> del retrato de la IA (adecuación, potencial, riesgos, alertas, fortalezas) **no van al archivo**:
> la plantilla que mandó el cliente es más corta y se siguió. Siguen en la tabla del panel, que es
> donde se trabaja. Por eso la frase del pie ya no explica por qué salió vacía una columna de
> pretensión o de ciudad —explicar una columna que no está desorienta más que callar—, mientras
> que el ranking sí sigue devolviendo `puedeVerPretension` en su cabecera **para la tabla**: sin
> ese booleano, la pantalla tendría que nombrar las posibilidades sin afirmar ninguna. ⚠️ Ese
> booleano es el permiso a secas, no la conjunción con lo que publica la vacante: son motivos
> distintos para una casilla vacía. Sin `ver_pretension`, o con una vacante que esconde su sueldo,
> el dato ni se consulta.
>
> ⚠️ **La hoja apenas distingue por qué falta una nota, y la tabla sí.** `filtroDescrito` se
> escribe tal cual en el pie, así que desde el 18/09/2026 dice «Pendiente» donde decía «Por
> revisar» —lo manda el panel, aquí no se redacta—. Desde la `V89` quien no completó la prueba va
> con la nota técnica **en blanco**: no le falta calificar una rúbrica, le faltó entregar. Las
> demás notas técnicas que faltan siguen diciendo **«rúbrica incompleta»**, sea una entrega sin
> calificar o una prueba en curso o sin empezar. Quien necesite saber cuál es tiene que mirar la
> pestaña.
>
> **Por qué los rótulos de las notas no son los de la plantilla del cliente.** Dos diferencias, y
> las dos deliberadas. La plantilla llamaba «Nota CV /100» a la nota del Perfil Integral: eso es
> cierto en Administrador y Asistente Administrativo, donde el perfil lo llena el currículum
> porque tienen el banco apagado, pero **en una vacante con banco esa misma cifra es la de la
> prueba RENASER**, así que rotularla «CV» diría de dónde sale un número que sale de otro sitio;
> la hoja la llama «Nota Perfil Integral /100» y el pie lo explica en una línea. Y la plantilla
> traía «Nota Combinada /40» en la cabecera con `=0.55*F+0.45*G` en las celdas, que da una cifra
> **sobre 100** —y una hoja de «Metodología» que hablaba de un 30 % y un 12 %, que no son esos
> pesos—: de las tres versiones se siguió la fórmula, que es la única que coincide con los pesos
> de etapa de esas vacantes (45 el Perfil Integral y 55 la prueba del puesto, desde las
> migraciones `V49` y `V50`).

> **El desglose enseña de dónde sale cada 0–4, y no lo recalcula.** Desde el 02/09
> `/postulaciones/{id}/evaluacion` devuelve, de lo que ya estaba guardado desde que se calificó,
> tres cosas más. Ninguna es otra pasada de IA: son consultas sobre las columnas que la `V41`
> creó justo para esto, y **ninguna nota se mueve**.
>
> **El pilar de cada respuesta abierta** (`pilar`, el nombre para leer —«Iniciativa (pilar)»—, y
> `pilarCodigo`, `PIL_INICIATIVA`). Sin él las abiertas son una lista plana y no se puede
> contestar «¿cuáles de estas sostienen Iniciativa?». Sale de `pregunta_dimension` **filtrando
> por el prefijo `PIL_`**, que es el mismo filtro con el que `CalificacionCriterios` agrupa al
> ponderar, y tiene que ser el mismo: una pregunta puede colgar además de alguna de las 22
> dimensiones del catálogo viejo, y agrupar por una de esas diría que la respuesta sostiene algo
> que **no mueve ninguna nota**. Vienen vacíos si la pregunta no cuelga de ningún pilar. Si una
> pregunta tuviera dos pilares se queda con uno, a propósito —agrupar es repartir cada respuesta
> en un sitio—; el banco de hoy no produce ese caso.
>
> **Las cuatro señales** (`senales`: `episodio`, `autoria`, `dato`, `incomodidad`, más
> `cumpleSenalCero`). El agente declara qué vio; **el número lo pone el código**, no la
> aritmética del modelo. ⚠️ Y no es la suma de las cuatro: `episodio` es una puerta y hay un
> tope, como explica el aviso de más abajo. Enseñar el número sin ellas deja «3 de 4»
> sin decir cuál faltó, que es justo lo que hay que poder discutir con la persona en la
> conversación. Van en un objeto propio y no en cuatro campos sueltos para que **el nulo sea uno
> solo**: o el banco las medía —y están las cuatro— o no las medía y no hay ninguna; cuatro
> booleanos sueltos admitirían tres puestas y una vacía, que no significa nada.
>
> ⚠️ **`senales` en nulo no es «no cumplió ninguna»: es «este banco no las medía».** Solo el
> banco CAZATALENTOS puntúa así; las notas de los bancos anteriores las tienen vacías y no se
> inventan. Quien pinte cuatro casillas desmarcadas ahí convierte cada evaluación antigua en un
> cero de cuatro que nadie le puso.
>
> ⚠️ **Un `0` con señales marcadas tampoco es un fallo.** El puntaje no es la suma a secas: es 0
> si `cumpleSenalCero`, y 0 también si falta `episodio` aunque las otras tres estén, porque sin un
> episodio concreto no hay nada que puntuar. Y una pregunta que declare tope lo recorta: la regla
> dura de R11 —«sin ninguna cifra, el máximo de esta pregunta es 2»— sale de la propia pregunta,
> no de un `if` por código. Por eso la señal de cero viaja junto a las cuatro: **es lo que explica
> un cero que de otro modo parecería un error de cálculo.**
>
> **Los patrones del cuestionario completo** (`patrones`, con `codigo`, `titulo`, `descripcion`,
> `deCuantas` y `total`). Son dos, y solo se ven mirando el cuestionario entero, no una respuesta:
> `SIN_INCOMODIDAD` —ninguna respuesta marcó la cuarta señal— y `SOLO_NOSOTROS` —**más de la
> mitad** no distinguen qué hizo él de lo que hizo su equipo—. El corte es el del documento de la
> clienta, y no «la mitad o más»: con el corte flojo, un cuestionario partido por la mitad levanta
> la bandera, y una bandera que salta en la mitad de los candidatos deja de señalar nada. La frase de cada uno **dice de cuántas sale**,
> porque con pocas respuestas el patrón salta fácil y quien lo lee tiene que poder juzgarlo.
> **No descartan a nadie**: son dos preguntas para la conversación final, igual que las alertas.
>
> Solo se cuentan las respuestas que traen señales. Mezclar las que no las tienen daría «nunca se
> incomodó» en cualquier evaluación de un banco anterior, que no midió nada de esto.
>
> ⚠️ **`patrones` vacía se lee de dos maneras y está bien.** Habiendo respuestas abiertas, puede
> ser que el banco no midiera las señales, o que las midiera y no saltara ninguno. La lista sola no
> lo distingue, y no hace falta que lo haga: **el bloque `senales` de cada respuesta ya dice cuál
> de los dos casos es**. Lo que no se puede es leer la lista vacía como «no se encontró nada» sin
> mirar antes las respuestas — y si `abiertas` también viene vacía, no hay nada que leer: o no hay
> evaluación asignada, o ninguna de sus preguntas era puntuable.

### Los informes por etapa (`V84`, 16/11/2026)

Tres informes por persona —el del currículum, el de la evaluación y el de la prueba del puesto—,
que el panel enseña en su visor y deja bajar en PDF. **Todo es de solo lectura y se arma en el
momento** con lo que ya está guardado: no se guarda ningún PDF ni ningún `.zip`, y pedir dos veces
da el mismo informe salvo la hora de generación, que va escrita en la cabecera. **El JSON del visor
y el PDF salen del mismo armado** (`informe/service/ArmadoDelInforme`), así que dicen lo mismo.
Están en Swagger bajo «Panel · Informes por etapa».

**Desde la `V95` el de la prueba solo existe si la vacante tiene la prueba del puesto en su
recorrido.** Sin ella no sale en `/informes`, ni en los `.zip` ni en su «LEEME», y pedirlo es
**404**: no es que falte, es que no hay. La lista del visor pone arriba, entonces, a quien tiene
la nota del Perfil Integral, de mayor a menor —a igual nota, por la del CV—, y debajo a los demás
en el orden del ranking.

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/postulaciones/{id}/informes` | Qué informes de esta postulación puede ver quien pregunta y si ya se pueden bajar: `{postulacionId, informes: [{etapa, disponible, motivo, nota}]}`, con `etapa` = `CV`, `EVALUACION` o `PRUEBA`. Uno no disponible trae su motivo: «Todavía no tiene calificación», «La IA está calificando» o «La calificación falló». **Una etapa que quien pregunta no puede ver no sale** | El de cada etapa (ver abajo); sin ninguno de los tres, 403 |
| GET `/postulaciones/{id}/informes/{etapa}` | El informe de una etapa (`cv`, `evaluacion` o `prueba`) para el visor, con los mismos datos que el PDF. Mientras no haya nada que enseñar, **409** con el motivo; una etapa que no existe, 400 | El de esa etapa |
| GET `/postulaciones/{id}/informes/{etapa}/pdf` | El mismo informe en PDF A4, como adjunto: «Informe CV - Nombre Apellido - Vacante.pdf», «Informe evaluación - …» o «Informe prueba - …» | El de esa etapa |
| GET `/postulaciones/{id}/informes/zip` | Los informes disponibles de la persona en un `.zip`: «1 - Informe del CV.pdf», «2 - Informe de la evaluación.pdf» y «3 - Informe de la prueba del puesto.pdf». Si falta alguno, dentro va «LEEME - informes que faltan.txt» con cuál y por qué, también los que quien pregunta no puede ver. Sin ninguno, 409 | Cualquiera de los tres |
| GET `/vacantes/{id}/informes` | La lista del visor: los postulantes de la vacante **ordenados por nota combinada** (ver abajo), cada uno con `puesto` —su lugar en esta lista, de 1 en adelante, no el del ranking—, `candidato`, `grupo`, sus tres notas —`notaCv`, `notaEvaluacion` y `notaPrueba`, nulas en las etapas que quien pregunta no puede ver— y `celular` (ver abajo); y `etapas`, las que sí puede ver | `ver_embudo` y uno de los tres |
| GET `/vacantes/{id}/informes/zip` | Los de toda la vacante en un `.zip`: **una carpeta por postulante visible**, numerada en el mismo orden que el visor —«01 - Nombre Apellido»; dos homónimos quedan «01 - Ana» y «02 - Ana»—, con sus informes disponibles —vacía si todavía no tiene ninguno— y «LEEME - informes que faltan.txt» con cada informe que falta y su motivo. Quien no se ve con esos permisos no entra. **Puede tardar** en una vacante grande: arma todos los PDF en la misma petición | `ver_embudo` y uno de los tres |

**El orden del visor y del `.zip` (17/11/2026).** Arriba, quienes tienen **las tres notas** —CV,
evaluación y prueba del puesto ya calificada—, de mayor a menor por el **ponderado de lo ya
rendido** del RF-155; a igual ponderado, por la nota de la prueba, luego por la de la evaluación y
luego por el ranking. Debajo, los demás, en el orden del ranking de siempre. Una prueba empezada y
sin calificar no cuenta como tercera nota, y una vacante sin pesos de etapa no tiene ponderado: su
lista queda en el orden del ranking. **El orden no depende de los permisos de quien mira**: se
calcula con las tres notas aunque alguna le salga nula. La cifra viaja en `ponderado`, y solo para
quien puede ver las tres notas. El ranking de las pestañas y su Excel no cambian.

⚠️ **Ese orden cambia cuando alguien de la vacante ya tiene nota de Simulación o de Validación
(`V101`)**, y es el mismo que usa el informe general, más abajo. Entonces va primero **quien tiene
más etapas calificadas**; a igual número, la nota ponderada más alta; a igual ponderada, la nota de
la etapa más avanzada, luego la de la anterior y, al final, la del CV. Solo cuentan las etapas que
pesan en la vacante, y el peso de las que a alguien le faltan se reparte entre las que tiene. La
lista lo dice en `masAllaDeLaPrueba`. En las vacantes donde nadie llegó a esas etapas, queda como
estaba.

**El celular del visor (17/11/2026).** `celular` trae `{texto, llamar, whatsapp}`: el de la cuenta
de la persona o, si no tiene, el que la IA leyó de su CV. Un celular peruano de 9 cifras que
empieza por 9 se escribe «987 654 321», con `llamar` = `tel:+51987654321` y `whatsapp` =
`https://wa.me/51987654321`; cualquier otro número va tal cual, para llamar y sin WhatsApp. Es nulo
si no hay ninguno **o si la persona está anonimizada**: quien pidió borrar sus datos no deja un
número a un clic, aunque el que leyó la IA siga guardado (ver [Defectos
conocidos](DEFECTOS-CONOCIDOS.md), n.º 22). Lo ve quien puede abrir el visor, igual que el enlace al
currículum, que ya lleva el número dentro. **Nunca va en un informe ni en un PDF.**

**El permiso lo decide la etapa**, y es el de la pantalla que enseña esos datos: el informe del CV
pide `ver_perfil_integral`; el de la evaluación, `ver_respuestas_evaluacion`; y el de la prueba,
`abrir_ficha_candidato`. Sin el de esa etapa, **403**; una postulación de otra empresa o fuera del
alcance, **404**, y no se arma nada. En la lista del visor y en los `.zip`, cada postulante y cada
etapa respetan además su propio permiso.

**Lo que lleva cada informe.** Una cabecera con la empresa, la vacante, el nombre, la etapa y la
fecha y hora de generación, sin el estado de la postulación; la nota de la etapa una sola vez; «Qué
se evaluó», cada criterio con su barra; los bloques del resumen; el porqué de cada nota; y, en la
evaluación y la prueba, el anexo con las preguntas y respuestas. Lo pendiente pasa de un informe al
siguiente: «Por verificar en la evaluación» en el del CV, «Por verificar en la prueba del puesto» en
el de la evaluación y «Por verificar en la entrevista», el único que habla de la entrevista, en el
de la prueba. **Desde la `V95` lo que deja el Perfil Integral se nombra por la etapa que le sigue
en el recorrido de la vacante**: en el de la evaluación —y en el del CV de una vacante sin
evaluación— dice «Por verificar en la prueba del puesto», «… en la simulación de trabajo», «… en la
validación práctica» o «… en la decisión», y si el Perfil Integral es la última etapa, «Por
verificar en la entrevista». Una etapa nueva sin nombre propio sale como «Por verificar en la etapa
siguiente». ⚠️ El seguimiento de pendientes (`V94`) sigue mirando esos pendientes en el informe de
la prueba, si la vacante lo tiene: en Perfil → Simulación → Prueba, la evaluación dice «… en la
simulación de trabajo» y lo que quedó se repasa en el informe de la prueba, porque la simulación no
tiene informe. El de la prueba es **el de la prueba que rindió esa persona**, no la que la vacante
tenga puesta hoy. En el de la evaluación, «Lo que pidió el CV» lista cada duda que el CV mandó
verificar; cómo quedó tras la evaluación y tras la prueba lo dice el seguimiento de pendientes
(`V94`, ver «Lo que quedó por verificar, seguido de una etapa a la siguiente», más abajo), y sin él
el informe no inventa estados. Una nota ajustada a mano lleva «ajustada a mano» y su motivo; una que
falta sale como «—» o «pendiente», nunca como 0.

⚠️ **Nada se recorta, ni en el PDF ni en el visor** (decisión del 16/11/2026). Bajo cada barra va
la línea del redactor del informe o, sin ella, **la explicación completa de la IA**, no su primera
frase; y los bloques llevan todos sus puntos, sin «y N más». Un informe ocupa las hojas que
necesite, también el del CV, que suele ir en una o dos. «Qué se evaluó» y cada bloque del resumen
empiezan siempre en la primera hoja: si no caben enteros, la primera hoja guarda el título y el
primer punto de cada uno y el resto sigue en la siguiente, en el mismo orden y con «(sigue)». Ningún
punto, criterio ni pregunta se parte entre dos hojas, salvo uno más largo que una hoja entera.

**Nunca lleva** la pretensión salarial, el celular, la foto, la edad, el sexo, el estado civil ni
el contenido de un entregable, del que va solo el nombre. De la persona van el nombre y el correo.
**La única excepción es la del seguimiento de pendientes** (`V94`, decisión del 27/11/2026): cuando
una duda se aclara o se contradice con un entregable de la prueba, el detalle de ese punto —en «Lo
que aclaró la prueba» o en «Del CV» con «Empeoró»— lleva la cita literal en que se basa, como
«Entregable «nombre»: «cita». Explicación.». El resto del contenido de los entregables sigue sin
viajar. ⚠️ **Limitación conocida**: esa cita va con el permiso del informe de la prueba, así que la
ve quien tenga `abrir_ficha_candidato` aunque no tenga `descargar_entregables`.
Desde el 17/11/2026, **un texto de la IA con la marca `[DATO NO UTILIZABLE]` no sale**: ni las
afirmaciones del CV ni los hallazgos que la traen; una justificación, el perfil o el resumen con la
marca se ocultan y la nota sigue. Ver [Calificación con IA](CALIFICACION-CON-IA.md), «Un texto de
la IA con `[DATO NO UTILIZABLE]` no se enseña».

**Los entregables se abren desde el informe de la prueba (17/11/2026)**, solo para quien tiene
`descargar_entregables`. Cada entregable entregado trae dos campos: `archivoId`, si es un archivo
—el panel lo abre en una pestaña nueva con el enlace firmado de siempre, `/archivos/{id}/enlace`—,
y `url`, lo que lo abre en el PDF: el enlace firmado de 8 horas del archivo, el mismo trato que el
del currículum, o la dirección que pegó el candidato si es de tipo enlace (solo `http` y `https`).
Sin ese permiso, o si no se entregó, los dos vienen nulos y se ve como antes, sin enlace, también
en el PDF que esa persona baje.

⚠️ **El bloque «Enlaces» puede abrir el currículum sin sesión durante 8 horas.** Con
`descargar_entregables`, cada informe lleva «Currículum (PDF)» con el **mismo enlace firmado que la
columna «CV» del Excel del ranking** —el plazo es `app.archivos.supabase.horas-enlace-volcado`—, y
el PDF lo avisa en letra pequeña —con «8 horas» escrito, aunque se cambie ese plazo—. Sin ese
permiso, o si la firma falla, el bloque solo trae las redes de la persona: las de su perfil o de
su CV, solo `http` y `https` y como mucho cuatro. Ver [Los currículums dejan de vivir en el
backend](ARCHIVOS-EN-BUCKET.md).

**Los textos del redactor llegan después y no se esperan.** El informe pone, donde ya están
escritos, los textos del agente `REDACTOR_INFORME` —el resumen de la etapa, una línea por criterio y
una «lo que demostró» por respuesta—, y donde faltan o no pasaron la comprobación, las explicaciones
completas de la IA. Si al abrir un informe (el JSON, el PDF o un `.zip`) le faltan textos, los pide
en ese momento y responde igual, sin esperar: el JSON trae `textosEnCamino: true` mientras el
redactor escribe, y el panel vuelve a pedirlo. Cuándo corre y qué comprueba, en [Calificación con
IA](CALIFICACION-CON-IA.md), «El redactor del informe».

⚠️ **Pedir el `.zip` de la vacante puede gastar IA.** Encola al redactor para cada persona y etapa
a la que le falten textos —una llamada por cada una, con el tope mensual de siempre—, aunque el
`.zip` sale en ese momento con las explicaciones completas donde falten. Desde la `V94` encola
también el seguimiento de pendientes de cada persona y etapa a la que le falte.

**Lo que quedó por verificar, seguido de una etapa a la siguiente (`V94`).** No hay endpoint nuevo
ni cambia la forma del JSON: cambian la etiqueta y el detalle de puntos que ya existían, y aparece
un bloque más, que el PDF y el visor pintan como cualquier otro. Lo escribe el agente
`SEGUIMIENTO_PENDIENTES`, que no califica: ninguna nota, grupo ni etapa cambia. Con su seguimiento
vigente para los datos de hoy:

- **En el informe de la evaluación**:
  - «Lo que pidió el CV» (`PIDIO_EL_CV`) lleva cada duda con su estado como etiqueta —«Resuelto»,
    «Sigue pendiente» o «Empeoró»— en lugar de «Por contrastar». El detalle de «Resuelto» y
    «Empeoró» es «Pregunta 3: «cita». Explicación.»; el de «Sigue pendiente», la pregunta de
    validación;
  - «Por verificar en la prueba del puesto» (`PENDIENTE`) suma delante de lo de la evaluación,
    con origen `CV` y su estado como etiqueta, primero las dudas que empeoraron —detalle: la cita
    y la pregunta de validación— y después las pendientes —la pregunta de validación—. Las
    resueltas no pasan.
- **En el informe de la prueba**:
  - «Por verificar en la entrevista» (`PENDIENTE`): el grupo «Del CV» lleva solo lo que sigue
    abierto tras la prueba, con «Empeoró» o «Sigue pendiente» en lugar de «Declarada» o «Sin
    información», y el grupo «De la evaluación» pierde lo que la prueba aclaró; lo demás conserva
    su etiqueta («Falta evidencia», «Demasiado ideal», «Patrón»…). Lo resuelto en la evaluación no
    se repite: está en el informe de la evaluación;
  - justo antes va el bloque nuevo **«Lo que aclaró la prueba»** (`ACLARO_LA_PRUEBA`, tono
    `BIEN`), solo si la prueba aclaró algo, del CV o de la evaluación: el texto de la duda y,
    debajo, «Pregunta 2: «cita». Explicación.», o «Entregable «nombre»: …» si se basa en un
    entregable. Una cita que viene de la evaluación dice «En la evaluación, pregunta 7: «cita».»,
    porque el anexo de la prueba tiene otras preguntas.

**Sin seguimiento vigente** —todavía no llegó, falló o cambiaron los datos— el informe sale como
antes: «Por contrastar» en la evaluación, «Declarada» o «Sin información» en la prueba y ninguna
duda del CV en «Por verificar en la prueba del puesto». Nunca enseña estados viejos. Si al abrir el
informe de la evaluación o el de la prueba (el JSON, el PDF o un `.zip`) le falta el seguimiento y
hay dudas, lo pide en ese momento: así se rellena a quien se calificó antes de la `V94`, y nunca en
lote. Mientras viene en camino no se pide al redactor, y el JSON trae `textosEnCamino: true`. Para
verlo basta el permiso del informe donde sale: no hay permiso nuevo. Cómo se decide cada estado y
qué se comprueba, en [Calificación con IA](CALIFICACION-CON-IA.md), «El seguimiento de pendientes».

⚠️ **En el informe del CV, lo de «Qué buscar en el CV» va con el permiso del informe.** El bloque
lleva, por cada línea de la vacante, «Lo tiene», «Lo menciona» o «No aparece» con la frase del CV o
la pregunta para la entrevista, y basta `ver_perfil_integral`; en el ranking, la frase y la pregunta
piden `abrir_ficha_candidato`. Con los roles sembrados no cambia nada, porque los mismos roles
tienen los dos permisos; un rol a medida con solo el primero las leería en el informe. Esas líneas
**no se le mandan al redactor**: de los agentes, solo `BUSQUEDA_CV` las ve.

### El informe general de la vacante (`V101`)

Compara en una sola página a **los 5 primeros de la vacante**, o a las personas que se elijan, de 2
a 5. La comparación la arma el sistema con las notas y respuestas que ya hay; los textos que la
explican los escribe la IA, y **solo cuando alguien pulsa el botón**. No pone notas, no cambia el
orden y no dice a quién contratar. Está en Swagger bajo «Panel · Informe general».

| Método y ruta | Qué hace |
|---|---|
| GET `/vacantes/{id}/informe-general/entrada` | Lo que necesita el botón: `{puedeVerlo, calificados}`. Basta `ver_embudo`; a quien le falta alguno de los cuatro permisos le llega `false` y 0 |
| GET `/vacantes/{id}/informe-general?personas=11,12` | La comparación de hoy, con los textos si ya se escribieron y con lo que cambió desde entonces. Sin `personas`, los 5 primeros. **No usa la IA ni guarda nada.** Una persona que no está entre los calificados, o menos de 2 o más de 5: 400. Con menos de dos calificados en la vacante: 409 |
| POST `/vacantes/{id}/informe-general` | Pide los textos. El cuerpo, opcional, es `{personas: [11, 12]}`. **No espera**: responde con `estado: ESCRIBIENDO` y el panel vuelve a preguntar. Con las mismas personas y los mismos datos devuelve los textos que ya hay, sin gastar; si en la vacante ya se está escribiendo uno, aunque sea de otras personas, devuelve ese. Con la IA apagada, la empresa suspendida o sin cupo, 409 con el motivo |
| GET `/vacantes/{id}/informe-general/pdf?contenido=completo` | El PDF, armado en el momento: `completo` (por defecto) o `comparacion`; otro valor, 400. Admite `personas`. Sin textos escritos, 409. Se llama «Informe general - Vacante - 2026-12-31.pdf» |

**Los permisos.** No hay ninguno nuevo. Para ver la página, generar o bajar el PDF hacen falta **los
cuatro** que ya protegen esos datos: `ver_embudo`, `ver_perfil_integral`, `ver_respuestas_evaluacion`
y `abrir_ficha_candidato`. Sin alguno, 403; una vacante ajena o fuera del alcance, 404.

**Quiénes entran.** Quien tiene alguna nota y sigue en el proceso: no entran los que están en
`NO_CONTINUA` o `CERRADA`, y un contratado sí. El orden es el del visor de informes, y cada persona
conserva **su lugar real** aunque se la elija a mano: la séptima sale como 7.ª.

**Qué se compara.** Las notas de cada etapa del recorrido, la experiencia, lo más fuerte y lo más
riesgoso, los requisitos que no cumple, los criterios —arriba, donde más se diferencian— y hasta tres
preguntas abiertas que respondieron todos los que llegaron a esa etapa. Dos criterios van en la misma
fila solo si son el mismo y de la misma versión; si no, se dice «Otra versión». Una nota que falta
es «Aún sin nota», nunca un 0, y entre dos personas a 3 puntos o menos se dice que casi empatan.

**Si algo cambia después de escribir**, `cambios` lo dice en frases —otra nota, otro orden, otros
pesos, alguien que ya no continúa— y los textos siguen siendo los de antes hasta que alguien vuelva a
generar. Nada se reescribe solo.

**Los estados.** `SIN_GENERAR`, `ESCRIBIENDO`, `GENERADO` y `ERROR`, este con su `motivo`. Si la IA
falla, la comparación con datos sigue saliendo entera y se puede volver a pedir.

**Los dos PDF.** Son A4 y se recorren con enlaces: un índice en la primera hoja, una barra arriba en
las demás, marcadores a un lado y enlaces en los nombres y las notas.

- **`comparacion`**: las hojas de la comparación, apaisadas.
- **`completo`**: lo mismo y, detrás, un capítulo por persona con su resumen y los informes de sus
  etapas, con preguntas y respuestas. Como el visor, le pide al redactor los textos por etapa que
  falten, y eso **puede gastar IA**.

Las dos llevan la fecha, «Desactualizado» si algo cambió y la frase «Este informe compara y explica.
La decisión la toma una persona.».

⚠️ **Qué no sale en estos PDF.** El celular y el correo se tapan en todo el texto —`[celular]`,
`[correo]`—, y un enlace que los lleve en su dirección no se pone. La pretensión declarada tampoco
sale: en la página la ve solo quien ya podía verla en el ranking, y en el completo, donde alguien
respondió cuánto pide ganar, va «Lo que pide ganar no se muestra en este archivo.». El enlace de 8
horas al currículum sigue igual, con `descargar_entregables`. **Los informes por etapa sueltos y el
visor no cambian**: ahí esas respuestas siguen saliendo. Lo que ese filtro no alcanza está en
[Defectos conocidos](DEFECTOS-CONOCIDOS.md), n.º 23 y 24.

Quién escribe los textos y cómo se comprueban, en [Calificación con IA](CALIFICACION-CON-IA.md), «El
informe general de la vacante».

### La prueba del puesto (hito 3)

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| POST `/plantillas-prueba` · `/{id}/versiones` | Crear la plantilla y una versión en borrador | `editar_plantillas_prueba` |
| GET `/plantillas-prueba/{id}/versiones` | Las versiones de esa plantilla, de la más nueva a la más vieja. Vienen todas, borradores incluidos: el estado dice cuál se puede usar | `elegir_plantilla_prueba` |
| PUT `/plantillas-prueba/versiones/{id}` · POST `…/{id}/consigna` · PUT y DELETE sobre `/entregables/{id}`, `/rubrica/{id}`, `/variantes/{id}` · DELETE `…/preguntas/{id}` · PUT `…/orden` | **Componer un borrador**: corregir, quitar y reordenar cada pieza, y subir el ENUNCIADO como PDF o Word. **Solo en `BORRADOR`**; sobre una versión publicada responden 409 y la salida a un error sigue siendo una versión nueva | `editar_plantillas_prueba` |
| GET `/plantillas-prueba/preguntas` (con `tipo` o sin él) · POST `/plantillas-prueba/preguntas` · POST `/plantillas-prueba/versiones/{id}/preguntas` | **El catálogo de preguntas**: listarlo, crear una pregunta y elegirla para una versión. **Solo la plataforma** desde el 05/10/2026: a cualquier otra empresa le responde **404**, como a un recurso ajeno, sin devolver ningún texto ni escribir nada. El orden es permiso (403) → empresa (404) → cuerpo (400), así que a otra empresa un cuerpo mal escrito también le da 404. Ver [Prueba del puesto](PRUEBA-DEL-PUESTO.md), «El catálogo de preguntas es solo de la plataforma» | `elegir_plantilla_prueba` para listar; `editar_plantillas_prueba` para crear y elegir |
| POST `/plantillas-prueba/versiones/{id}/publicacion` | Publicar: exige 8-10 preguntas universales, 3-5 específicas, y la rúbrica sumando 100. **Una versión sin entregables es un cuestionario**: la cuota no rige y basta con una pregunta. La duración, si es cronometrada, **al menos 5 minutos y sin techo** (el rango 60-120 se retiró el 31/08/2026) | `editar_plantillas_prueba` |
| POST `/postulaciones/{id}/prueba/plazo` | Fijarle a ESE candidato su fecha de cierre, normalmente para darle más horas. **Queda marcada como suya**: mover después la fecha de la vacante no se la toca. Antes de empezar, la fecha puesta manda sobre el cálculo por días y sobre los minutos: al empezar, el reloj llega hasta ella. **Desde la `V89`, con la vacante archivada, 409** «La vacante está archivada: desarchívala para cambiarle el plazo» | `mover_postulacion` |
| POST `/postulaciones/{id}/prueba/mas-tiempo` | **«Darle más tiempo»** (`V89`, 18/11/2026) a quien no completó la prueba: se le acabó el tiempo con algo sin responder o sin subir, o se le pasó la fecha sin abrirla. Pedido `{venceEn, motivo, avisar}`: `venceEn` futura y sin tope (si no, 400 «Esa fecha ya pasó…»), `motivo` obligatorio, y `avisar` nulo o ausente es avisar. La prueba vuelve a estar abierta con sus respuestas y archivos —`EN_CURSO` si la había abierto, `SIN_EMPEZAR` si no—, la fecha queda como suya y se audita como `dar_mas_tiempo_prueba` con la anterior, la nueva y el motivo. A quien nunca la abrió, al empezar le corren los minutos con esa fecha como tope. Responde `{postulacionId, venceEn, estadoPrueba, avisadoPor}`, con `avisadoPor` = «correo», «campana» y, con vínculo activo, «WhatsApp» (vacío sin avisar); los avisos salen después de guardar y un fallo suyo no deshace nada. **409** con la vacante archivada («La vacante está archivada: desarchívala para darle más tiempo»), el proceso cerrado o si la prueba ya no está sin completar —un segundo envío no repite los avisos—; **con la vacante cerrada sí se puede**. Eliminada o fuera del alcance, 404. Ver [La prueba del puesto, por dentro](PRUEBA-DEL-PUESTO.md), «Darle más tiempo a quien no la completó» | `mover_postulacion` |
| GET `/postulaciones/{id}/prueba/plazo` | **Qué plazo rige hoy para esa persona**, para poder enseñarlo antes de tocarlo: `venceEn`, de dónde sale (`origen`: `VACANTE`, `RELOJ` o `PROPIO`), `iniciadoEn`, `entregadoEn` y el `instrumento` de la vacante. **No contesta 404 cuando no hay prueba**: quien todavía no llegó a la etapa y la vacante que rinde el cuestionario técnico —que no usa `intento_prueba`— salen con `existeIntento: false`, y el instrumento distingue los dos casos. `venceEn` vacío es «se le calculará al abrirla», no un error. **Desde la `V89`** trae `sinCompletar` si no la completó —`{seAcaboEn, sinAbrir, queFalto, puedeMover, bloqueo}`, con `bloqueo` = «Vacante archivada», «Proceso cerrado» o nulo— y `masTiempo` —`{dadoEn, dadoPor, motivo}`, la última vez que se le dio, mientras la prueba siga abierta—; nulos en cualquier otro caso. Pide el permiso de **leer** la ficha: quien no puede mover el plazo igual lo ve | `abrir_ficha_candidato` |
| GET `/postulaciones/{id}/prueba/respuestas` | Lo que contestó, pregunta a pregunta. Las preguntas son **las de la versión que él vio**, en su orden, no las del catálogo de hoy: una versión publicada después puede llevar otras | `abrir_ficha_candidato` |
| GET `/postulaciones/{id}/prueba/entregables` | **Lo que subió**: los archivos y los enlaces que la prueba pedía, entregados o no —que falte un obligatorio es lo que hay que ver antes de poner una nota—. De cada uno, **la última versión**: pudo entregarlo tres veces. ⚠️ El `enlace` y el `archivoId` **viajan solo con `descargar_entregables`**; sin él se dice qué entregó y cuándo, y `porQueNoSeVe` explica el hueco. Con cuestionario técnico devuelve **lista vacía, no 404** | `abrir_ficha_candidato` |
| GET `/postulaciones/{id}/prueba/notas` | La rúbrica entera, **en su orden**, con lo que lleva puesto cada criterio: puntaje, explicación y **de quién viene la nota**, si de la IA o de una persona. Lo que aún no tiene nota sale en nulo. Desde el 03/09/2026 **leer pide el permiso de abrir la ficha, no el de corregir**: Responsable de Área veía la nota en el embudo y recibía 403 al abrir su desglose | `abrir_ficha_candidato` |
| POST `/postulaciones/{id}/prueba/criterios/{criterioId}/nota` | Poner la nota de un criterio, con explicación obligatoria | `ajustar_nota` |
| POST `/postulaciones/{id}/prueba/calificacion-ia` | Pedirle al agente `PRUEBA_PUESTO` los criterios que la rúbrica le reserva. Tarda decenas de segundos y **no pisa ningún ajuste hecho a mano**. Al acabar, si la rúbrica quedó entera **deja también la nota de la etapa** | `ajustar_nota` |
| POST `/postulaciones/{id}/prueba/calificacion` | Ponderar las notas ya puestas. Exige que estén todos los criterios. **Escribe**: deja la nota guardada, no es una consulta. Desde el 28/08 **ya no es el único camino**: si el agente deja la rúbrica entera, la nota sale sola y esta llamada solo la reescribe con lo mismo. Sigue haciendo falta cuando los últimos criterios los pone una persona | `ajustar_nota` |

**El portal del candidato es `/api/v1/portal/prueba/{codigo}`**: ver, iniciar (arranca el
reloj), responder, subir entregables y entregar. Mismas reglas que la evaluación: nada de
lo interno viaja, y una prueba ajena responde 404. **También al guardar**: desde el 16/09/2026
mandar una respuesta vacía la borra en vez de rebotar con un 400 —ver
[Guardar lo que el candidato escribe](#guardar-lo-que-el-candidato-escribe-16092026)—, que aquí
importaba el doble porque el error salía en mitad de una prueba cronometrada.

**La prueba escrita en el editor (`V67`) va por las mismas rutas**, con `delEditor: true`.
`cuestionario` sigue llegando verdadero cuando no tiene entregables, pero desde la `V68` el portal
no lo usa: es una sola prueba. **Desde la `V68` trae `fechaLimite`** —la de la vacante, o la de la
persona si se la dieron a mano; nula si no hay— y cada entregable su `preguntaId`: el archivo de
esa pregunta, que se sube dentro de ella; nulo en los generales, que van al final. Nunca viaja qué
criterio mira cada uno. Sus preguntas llegan en los cuatro tipos, con
las opciones (id, texto y orden) **sin puntos, claves, criterios ni calificadores** (RF-53), y su
posición, que es como se nombra lo que falta. Se responde con `texto` (abierta), `opcionId`
(opción única y escala) o `marcadas` (opción múltiple); vacío, se borra. **Entregar exige todas
las preguntas respondidas y los entregables obligatorios**: si no, 400 con «Para entregar te
falta responder 2 preguntas (la 3 y la 7)…» y la lista en `faltas`, aunque se llame a la API
directamente. Un texto en blanco no cuenta. **Al vencer**, con todo completo se entrega sola; con
algo pendiente el intento queda `NO_COMPLETADA` en `estadoIntento`: no se califica, no gasta IA
y la postulación no cambia de etapa sola; en el ranking sale como «No la completó». Escribir sobre
él responde 409 con «Tu tiempo terminó y la prueba quedó sin completar». **Si el equipo le da más
tiempo** (`V89`), vuelve a `EN_CURSO` con lo que había respondido y subido —o a `PENDIENTE` si no
la había abierto—, `venceEn` y `fechaLimite` dicen la fecha nueva y se puede seguir y entregar. En el panel,
`POST /postulaciones/{id}/prueba/calificacion-ia` también sirve para esta prueba (pide los
criterios de IA que sigan pendientes; con la prueba sin completar, 409). `…/prueba/criterios/{criterioId}/nota`
responde 400 y manda a `/prueba-propia`, que es donde se ajusta. `…/prueba/calificacion` solo
vuelve a contar la nota —aquí sale sola— y responde 409 mientras falte algún criterio.
`…/prueba/notas` y `…/prueba/respuestas` vienen vacíos: el desglose está en `/prueba-propia`.

**Antes de empezar no viaja nada que dé ventaja** (decisión del usuario del 10/10/2026), en la
prueba del editor y en la de plantilla. El caso se lee dentro del reloj, así que mientras el
intento no tenga `iniciadoEn`, `GET /prueba/{codigo}` responde sin preguntas (`preguntas` vacía),
sin `enunciado`, sin `materiales`, sin `consigna`, sin `cambioTexto` y con cada entregable **sin
su `detalle`**. Sí viajan el estado, la modalidad y los minutos, `venceEn`, `fechaLimite` o
`plazoDias`, **`totalPreguntas`** —cuántas son, aunque la lista llegue vacía—, las herramientas
permitidas y los entregables con su nombre, si son obligatorios, su formato, `preguntaId` y
**`posicionDeLaPregunta`**, el número de la pregunta en la que se sube («en la pregunta 4»), que
hace falta aparte porque las preguntas no llegan. Lo demás llega en la respuesta de
`POST /prueba/{codigo}/inicio` y en las lecturas posteriores. Es una sola regla al pintar
(`ServicioPruebaImpl`, `empezada(intento)`; `DtosPrueba.MiPrueba.antesDeEmpezar()` y
`EntregableRequeridoCandidato.sinDetalle()`), así que vale igual en ver y en iniciar. La de
plantilla manda además `plazoDias` cuando se mide en días; con minutos va nulo, para no contar dos
plazos. Lo prueban `LoQueViajaAntesDeEmpezarTest` y `FlujoPruebaPropiaIT`.

**`fechaConcedidaAMano`** (`V89`, en las dos pruebas): verdadero, **solo antes de empezar**, si su
fecha se la pusieron a mano con «El plazo de esta persona» —también si se puso después de «Darle
más tiempo»—, porque entonces al pulsar «Empezar» el reloj llega hasta esa fecha y los minutos no
cuentan. La fecha de «Darle más tiempo» por sí sola **no** cuenta: es el tope de su cronómetro.
Empezada, siempre falso. Es la misma regla con la que `POST …/inicio` decide el vencimiento
(`IntentoPrueba.fechaConcedidaAMano`), y existe para que la pantalla previa no prometa «N minutos
desde que pulses Empezar» a quien tendrá hasta su fecha.

### Simulación de trabajo

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| POST `/sesiones-simulacion` | Crear una sesión con fecha y cupo. Publicarla mueve a quien estaba esperando | `crear_sesiones_simulacion` |
| GET `/sesiones-simulacion` · `/{id}` | Las sesiones. **También entra quien solo puede ver inscritos**, recortado a las que tocan una vacante suya | `crear_sesiones_simulacion` **o** `ver_inscritos_simulacion` |
| GET `/sesiones-simulacion/{id}/inscritos` | **Quién eligió esta fecha**: nombre, vacante y la `inscripcionId` que piden las marcas y la asistencia. Recortado por el alcance del rol | `ver_inscritos_simulacion` |
| POST `/sesiones-simulacion/{id}/cupo` · `/cancelacion` | Ampliar o cancelar. Al cancelar se avisa a los inscritos | `crear_sesiones_simulacion` |
| POST `/sesiones-simulacion/{id}/responsables` | Quién conduce la sesión | `crear_sesiones_simulacion` |
| GET/POST `/sesiones-simulacion/{id}/informacion-critica` | Qué debería preguntar un candidato fuerte | `definir_informacion_critica` |
| GET/POST `/inscripciones/{id}/marcas` | Los diez eventos observables, marcados en vivo. Una inscripción fuera de alcance responde 404 | `marcar_eventos_simulacion` |
| POST `/inscripciones/{id}/asistencia` | Si asistió. Si no, vuelve a la bandeja del equipo | `marcar_asistencia` |
| POST `/postulaciones/{id}/ausencia-simulacion` | Qué hacer con quien faltó: otra fecha o cerrar | `decidir_sobre_ausente` |
| POST `/postulaciones/{id}/simulacion/...` | Poner notas y ponderarlas, como en la prueba | `calificar_simulacion` |
| GET/POST `/postulaciones/{id}/conversacion-final` | Las 3-5 preguntas y lo que se respondió | `hacer_conversacion_final` |
| POST `/postulaciones/{id}/conversacion-final/generar` | Pedirle al agente `SIMULACION` que escriba las preguntas, sacadas de las contradicciones entre lo que dijo y lo que se le vio hacer. **No puntúa nada**, y una pregunta ya contestada no se rehace | `hacer_conversacion_final` |
| POST `/conversacion-final/{preguntaId}/respuesta` | Anotar lo que el candidato respondió a una pregunta concreta | `hacer_conversacion_final` |

**El portal del candidato es `/portal/simulacion/{codigo}`**: ver las fechas de su vacante que
tengan cupo, elegir una, y consultar la que eligió.

⚠️ **Los dos GET de sesiones admiten dos permisos, y no es una excepción caprichosa.** El
responsable del área no crea sesiones, pero marca la asistencia de sus candidatos y necesita
las `inscripcionId` que ese endpoint le da: con un solo permiso podía leer los inscritos de una
sesión y no había endpoint que le dijera qué sesiones existen, así que tenía la lista de un
`{id}` que no había forma de averiguar. Con el alcance acotado ve solo las sesiones que tocan
una vacante suya, y una que no responde **404**, no 403.

**El conteo `inscritos` se recorta con el mismo criterio en los dos GET.** Una sesión sirve a
varias vacantes a la vez, así que para el responsable del área la cifra que ve es la de sus
candidatos, no la de la sala entera —y es la misma en la lista, en el detalle y en el número de
filas de `/inscritos`—. Decir «6» y luego enseñar dos no se lee como un permiso: se lee como que
faltan cuatro. **El conteo** lo recorta la base y no un filtro en memoria —contar es un
`COUNT` con su `WHERE`, y traerse las filas para descartarlas después sería traer datos que
quien mira no puede ver—; con `PROPIO` ni siquiera se pregunta, porque la respuesta es cero sin
mirar. Y los dos GET deciden con la misma función, `contarInscritos`, que es donde están los
cuatro casos del alcance y el único sitio donde están — no dos copias que se separan.

`/inscritos` sí recorta en memoria, y no es un descuido: para saber si una inscripción es «de
sus vacantes» hay que pasar por su postulación, así que las postulaciones se traen igual. Lo
que se pide **después** de recortar son los nombres, que es el dato personal: de los descartados
no se pregunta ni cómo se llaman.

**Las tres cifras cuadran con cualquier reparto, no solo con el que siembra la V40.** Son dos
preguntas distintas y cada una la contesta su permiso: *qué sesiones veo* lo decide
`crear_sesiones_simulacion` si quien llama lo tiene y si no `ver_inscritos_simulacion`; *a
cuántos inscritos alcanzo* lo decide siempre `ver_inscritos_simulacion`, porque contar inscritos
es verlos. Así, un rol al que se le den los dos permisos **con alcances distintos** —un solo PUT
desde `administrar_permisos`— abre todas las sesiones y sigue contando solo a los suyos. Quien
no tenga el segundo permiso ve el conteo entero: no puede abrir la lista, así que no hay dos
cifras que puedan contradecirse, y un número de inscritos es aforo, no identidades.

**`PROPIO` no alcanza a ningún inscrito**: ninguna fila en `/inscritos`, y lo mismo en las
marcas y la asistencia. Y cuando además es el alcance con el que se miran las sesiones —el de
`crear_sesiones_simulacion`, o el de `ver_inscritos_simulacion` si no se tiene el primero—, la
lista sale vacía y el detalle responde **404**. En el panel nada de esto es de
quien mira —son candidatos—, y `/panel/**` exige un token `TIPO_EQUIPO`, así que quien entra
por ahí no tiene postulación propia que enseñarse a sí mismo.

Y con `PROPIO` el conteo es **cero**, que es lo que `/inscritos` devuelve con ese alcance. Nadie
lo tiene hoy así, pero es un valor válido y se pone con ese mismo PUT: a quien además tuviera
`crear_sesiones_simulacion` en `TODO`, la sesión le diría «6» y la lista le devolvería cero
filas si el conteo no distinguiera los tres casos.

⚠️ **Las marcas y la asistencia también miran el alcance, y la inscripción también mira la
organización.** Los tres endpoints de `/inscripciones/{id}` pedían su permiso y tiraban el
alcance, así que un `SUS_VACANTES` valía tanto como un `TODO`; y la inscripción se buscaba por
id a secas, sin comprobar de qué organización era. Hoy el único que se escapaba de verdad es
`GET /marcas` —`marcar_eventos_simulacion` está sembrado acotado para el responsable del área—;
en `/asistencia` el permiso arranca en `TODO` a propósito, porque quien marca puede estar en la
sala sin dirigir esa vacante, así que ahí el recorte no cambia nada **hoy**: cambia el día que
alguien edite esa fila desde el panel. Una inscripción de otra organización responde lo mismo
que una que no existe.

⚠️ **Tres reglas mueven al candidato solo**, y son el único punto del sistema donde el estado de
una postulación depende de otra tabla: publicar una sesión o ampliar su cupo mueve a quien
esperaba; llenar la última devuelve a quien no se inscribió; cancelar devuelve a los inscritos.
**Faltar a la sesión no reinscribe solo** — eso lo decide una persona.

**Solo se registra lo que se hizo, nunca lo que se supone que pensó.** El evento «detectó el
bloqueo» no existe: quedan «apareció el cambio» y «lo abrió», que son dos actos observables.

### Validación práctica

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/postulaciones/{id}/validacion` | El periodo, su modalidad y sus fechas | `completar_metricas_validacion` |
| POST `/postulaciones/{id}/validacion/habilitacion` | Modalidad y días. **El trabajo real exige la figura contractual** | `habilitar_validacion` |
| POST `/postulaciones/{id}/validacion/inicio` | Arrancar: fija inicio y fin | `iniciar_validacion` |
| GET/POST `/postulaciones/{id}/validacion/metricas` | Las nueve métricas, con de dónde salió cada valor | `completar_metricas_validacion` |
| POST `/postulaciones/{id}/validacion/cierre` | Ponderar y pasar a la etapa que sigue en el recorrido de la vacante: la decisión en el recorrido completo; desde la `V95`, la que toque, entrando como se entra a ella. Si la validación es la última, la persona se queda en «Validación · por confirmar» y se contrata o se descarta | `cerrar_validacion` |

**El periodo nace al entrar en la etapa**, con «Avanzar» o con un movimiento manual desde otra
etapa, y hay uno por postulación: volver a entrar lo reutiliza sin tocarlo (05/10/2026). Quien
se movió a mano a Validación antes de esa fecha puede no tenerlo, y estas rutas le responden
**404** hasta que vuelva a entrar.

⚠️ **No se pone a nadie a trabajar de verdad sin figura contractual registrada.** La otra
modalidad —simulación extendida, sin trabajo productivo— no la necesita y se puede usar desde
el primer día.

**Quién facilita y quién completa métricas es configurable** desde
`PUT /panel/parametros/{codigo}`: `roles_facilitador_simulacion` y
`roles_completan_metricas_validacion`. No hace falta un rol nuevo ni tocar código.

### La decisión final (hito 3)

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/postulaciones/{id}/semaforo` | La Puntuación Global y una propuesta de semáforo. Si la versión de pesos de la vacante no tiene ningún peso de etapa responde «no se puede calcular todavía», nunca un cero en rojo (04/09). **Desde la `V95` solo cuentan las etapas del recorrido de la vacante**, con los pesos de su versión repartidos entre ellas (57,14 y 42,86 con la v4 y Perfil → Prueba → Decisión), y en `faltan` solo entran las del recorrido que pesan y aún no tienen nota. Con las cinco etapas, lo mismo que antes. Ninguna etapa del recorrido con peso: lo mismo que sin pesos | `ver_semaforo_decision` |
| POST `/postulaciones/{id}/decision` | Decidir. El motivo es siempre obligatorio (RF-119). **Desde la `V64` es también lo que hace «Contratar» en la ficha del panel**, con `VERDE`, desde cualquier etapa no final: no hay otro camino a `CONTRATADO` ni cambia su transición, y contratar dos veces no crea dos decisiones | `decidir_contratacion` la primera vez, `cambiar_decision` para corregir |
| POST `/postulaciones/{id}/evidencia-adicional` | Pedir evidencia adicional cuando sale ámbar. Tope configurable | `pedir_evidencia_adicional` |
| POST `/postulaciones/{id}/barreras-detectadas` | Marcar qué barrera crítica de la vacante disparó este candidato, con su evidencia, antes de decidir. Es distinto de `/vacantes/{id}/barreras-criticas`, que las DEFINE | `decidir_contratacion` |

⚠️ **La decisión de contratar no es de Talento.** Es del responsable del área o de
Dirección (RF-119) — la primera vez en el sistema que Talento no tiene el permiso de
escritura más importante de un flujo.

### Gestión de personas: colaboradores, sedes y cargos (`V64`, 29/09/2026)

La ficha de quien trabaja en la empresa, **aparte de `persona` y del perfil del portal**. Sin
permiso, **403**; una ficha de otra empresa, o un permiso con alcance distinto de `TODO`, **404**:
en esta versión solo cuenta `TODO`. Los códigos (tipo de documento, contrato, régimen, motivo de
cese) son los de SUNAT; la pantalla enseña el texto, que llega en `/colaboradores/opciones`.

⚠️ **El sueldo no viaja a quien no tiene `ver_sueldos`**: ni en la lista, ni en la ficha, ni en el
historial, ni en la plantilla, ni en los errores de la carga. Y para esa persona **un ajuste de
solo sueldo no existe**, programado o ya vigente: no sale en la ficha ni en el historial, y
anularlo —aunque ya esté anulado— responde 404, como un cambio que no hay.

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/colaboradores?estado=&sede=&area=&cargo=&porVencer=&q=&pagina=` | La lista, por apellidos, en páginas de 50. `estado` es `POR_INGRESAR`, `ACTIVO` o `CESADO`, calculado con la fecha de Lima; sin él, Activos y Por ingresar. **`porVencer=true` trae los contratos que vencen en 30 días o menos y también los ya vencidos de personas activas**. `q` busca por nombre o número de documento | `ver_colaboradores` |
| GET `/colaboradores/opciones` | Lo que ofrecen los formularios hoy: catálogos, sedes, áreas y cargos activos, y si quien pregunta puede editar y ver sueldos | `ver_colaboradores` |
| GET `/colaboradores/pendientes` | Las postulaciones `CONTRATADO` de la empresa sin ficha, anteriores a la `V64` y hechas por la API incluidas. Quedan fuera las de vacantes eliminadas y las marcadas como «No dar de alta» | `ver_colaboradores` |
| POST `/colaboradores/pendientes/{postulacionId}/descarte` | «No dar de alta», con `motivo`: la saca del aviso y queda en la auditoría. La postulación sigue `CONTRATADO` | `editar_colaboradores` |
| GET `/colaboradores/precarga?postulacion=` | Lo que ya se sabe de un contratado para precargar su alta: nombres, apellidos (enteros, en el paterno), correo de la cuenta —salvo los inventados por la carga de CV—, celular —el de su cuenta; si no tiene, el que la IA leyó del CV solo si cumple la regla del celular; siempre en E.164— (12/11/2026), cargo y área de la vacante y, solo con `ver_sueldos`, el sueldo fijo que publicaba | `editar_colaboradores` |
| POST `/colaboradores` | Dar de alta: ficha, primer periodo y primera situación con motivo `INGRESO`, en una transacción. Con `postulacionId`, queda enlazada a esa contratación, que da como mucho un alta. **409 con `colaboradorId`** si el documento ya tiene ficha en la empresa, activa o cesada | `editar_colaboradores` |
| GET `/colaboradores/plantilla` | La plantilla `.xlsx` con tres hojas —«Colaboradores», «Instrucciones» y «Valores»—, generada con los valores válidos de hoy. La columna de sueldo solo sale con `ver_sueldos` | `editar_colaboradores` |
| POST `/colaboradores/carga` | Cargar el Excel (`multipart`, campo `archivo`; `.xlsx` de hasta 10 MB y 5.000 filas). **Todo o nada**: si hay algún error, **400 con la lista entera** —fila, columna, valor y qué pasa— y no se guarda nada. Cada fila se identifica por tipo y número de documento: si no existe es un alta (motivo `CARGA_INICIAL`), si está activa actualiza los datos personales y un puesto o contrato distinto del vigente es error, y si está cesada es error. Sin `ver_sueldos`, un archivo con columna de sueldo se rechaza entero. En la auditoría queda una fila con el nombre del archivo y los dos recuentos | `editar_colaboradores` |
| GET `/colaboradores/{id}` · `/{id}/historial` | La ficha —perfil, situación vigente hoy, periodo actual y cambios programados— y la línea de tiempo, de lo más reciente a lo más antiguo. **Un cambio anulado se compara con la copia `antes_*` que se tomó al anularlo** (`V65`), no con lo que hoy tiene delante | `ver_colaboradores` |
| PUT `/colaboradores/{id}/perfil` | Corregir los datos personales, sin historial: queda en la auditoría con el valor anterior y el nuevo | `editar_colaboradores` |
| POST `/colaboradores/{id}/cambios` | Registrar un cambio de situación con `vigenteDesde`, `tipoMotivo` (`PROMOCION`, `TRASLADO`, `CAMBIO_JEFE`, `RENOVACION_CONTRATO`, `AJUSTE_REMUNERACION`, `CORRECCION`, `OTRO` —este con detalle—) y la situación nueva, que debe cambiar algo. Con fecha futura queda programado. No puede regir antes del ingreso, del último cambio del periodo ni después del cese. Sin `ver_sueldos`, el sueldo pasa igual a la situación nueva | `editar_colaboradores` |
| POST `/colaboradores/{id}/cambios/{situacionId}/anulacion` | Anular un cambio **programado**, con `motivo`. Uno vigente o pasado no se anula: se corrige con otro de tipo `CORRECCION`, y la situación con la que se entra tampoco | `editar_colaboradores` |
| POST `/colaboradores/{id}/cese` · `/cese/anulacion` | Registrar el cese —fecha, que es el último día trabajado, motivo de la tabla 17 y observación—, que anula los cambios programados posteriores; y deshacerlo con motivo, mientras no haya un reingreso posterior | `editar_colaboradores` |
| POST `/colaboradores/{id}/reingreso` | Reingresar a un cesado: abre un periodo nuevo con motivo `REINGRESO` desde una fecha posterior al último cese. Puede ir enlazado a otra postulación contratada | `editar_colaboradores` |
| GET `/sedes` · `/cargos` | Las sedes y el catálogo de cargos —que son los puestos—, activos y desactivados. **Los lee cualquiera del equipo**: Configuración las enseña sin acciones a quien no puede editarlas | cualquier cuenta del equipo |
| POST `/sedes` · PUT `/sedes/{id}` · POST `/sedes/{id}/desactivacion` · `/reactivacion` | Crear, editar, desactivar y reactivar una sede. Nombre único en la empresa sin distinguir mayúsculas; código de establecimiento de SUNAT opcional, de 4 cifras. No se borran | `editar_estructura` |
| POST `/cargos` · PUT `/cargos/{id}` · POST `/cargos/{id}/desactivacion` · `/reactivacion` | Crear (nombre, nivel y familia), renombrar —el nombre nuevo sale en todas partes, vacantes incluidas— y desactivar o reactivar. Un cargo desactivado no se elige en altas, cambios, cargas ni solicitudes nuevas, y quien ya lo usa lo conserva | `editar_estructura` |

**El celular de la ficha sigue la regla del de la cuenta** (12/11/2026). En `POST /colaboradores`,
`PUT /colaboradores/{id}/perfil` y la carga por Excel, `celular` es opcional, pero si llega tiene
que valer lo mismo que en el registro del portal —nueve cifras que empiezan por 9, con o sin el
51, o el número completo con su prefijo (`whatsapp/service/Celular`)— y se guarda en E.164
(`+51987654321`). Si no vale, la petición responde **400** con el mensaje de la regla («Escribe un
celular de 9 cifras que empiece por 9, o el número completo con su prefijo») y no guarda nada; en
la carga es un error más de la lista —esa fila, la columna Celular, el valor y el mensaje— y el
archivo entero se rechaza. **El valor que ya estaba guardado y vuelve tal cual no se comprueba**:
un celular de antes de esta regla no obliga a corregirlo para guardar el resto de la ficha ni para
repetir el mismo Excel, y en la carga no cuenta como cambio. Una celda vacía no toca el celular
de una ficha que ya existe, y un número que Excel guardó como cifra (`987654321`) vale igual que
escrito como texto. Los celulares guardados antes no se convirtieron.

**Cómo se lee la auditoría de un cambio.** Guarda **qué campos cambiaron, nunca el importe del
sueldo**: la auditoría la lee quien tiene `ver_auditoria`, que no es lo mismo que `ver_sueldos`.
Cuando alguien sin `ver_sueldos` registra un cambio y detrás hay ajustes de solo sueldo que no
ve, esos ajustes heredan lo que cambió y la fila lo dice en `situacionesQueLoHeredan`; al anular
un cambio, los ajustes de solo sueldo que venían detrás vuelven a partir de la situación
anterior, y la fila los lista en `situacionesQueLoPierden`.

⚠️ **Dos efectos de anular que no avisan.** Talento puede anular un cambio programado que toca el
sueldo y otra cosa, y con él se deshace también el sueldo, que no ve. Y anular un programado que
está en medio de una cadena hace que el siguiente traiga igualmente, en su fecha, los datos que
el anulado había cambiado: cada situación es una foto completa, no una diferencia.

**Cada escritura sobre una ficha bloquea su fila** (`SELECT … FOR UPDATE`) antes de leer: dos
anulaciones o dos ceses simultáneos pasan de uno en uno, y el segundo responde 409 en vez de
repetirlo.

### El banco de preguntas

El repositorio del que sale el examen del Perfil Integral. Se administra entero desde aquí:
el banco v4 que venga no necesitará una migración. El ciclo es
**BORRADOR → PUBLICADA → ARCHIVADA**, y tres reglas lo sostienen:

- **Solo un borrador se edita.** Una versión publicada no admite ni una opción más: su clave
  no se altera por debajo de un examen en curso.
- **Publicar valida y hace el relevo.** Valida la coherencia de cada formato (un EF-4 sin
  valores, un SEC con huecos o un CD sin denominador se rechazan con el código del ítem) y
  archiva a la versión que reemplaza. Quien tenía una evaluación sin empezar pasa al banco
  nuevo sin notarlo; quien ya empezó conserva el suyo (RF-138).
- **La clave se ve aquí y solo aquí.** El panel devuelve puntajes, valores ocultos y
  distractores —quien edita el banco necesita ver lo que escribió—; al portal del candidato
  no viaja ninguno, y `logicaInterna` entra pero no sale ni por aquí (RF-53).

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/banco-preguntas/versiones` | Todas las visibles, con su estado; las archivadas también: son historia. **Desde la `V74`, solo las de la propia organización**: el banco de RENASER ya no se presta a otra empresa, ni en solo lectura, y pedir una de sus versiones por id responde 404 | `ver_banco_preguntas` |
| POST `/banco-preguntas/versiones` | Crear una versión, en borrador | `editar_banco_preguntas` |
| POST `/banco-preguntas/versiones/{id}/publicacion` | Validar, publicar y archivar a la saliente | `publicar_version_banco` |
| POST `/banco-preguntas/versiones/{id}/archivado` | Retirarla sin reemplazo. Se bloquea si dejaría candidatos esperando sin banco | `publicar_version_banco` |
| GET/POST `/banco-preguntas/versiones/{id}/preguntas` | Las preguntas: los 15 formatos (6 del v0.1 + 8 del v3 + `ABIERTA` del banco CAZATALENTOS, que lleva su guía del evaluador: C3 esperado, C4 esperado y señal de 0) | `ver` / `editar_banco_preguntas` |
| GET/POST `/banco-preguntas/preguntas/{id}/opciones` | Las opciones con su clave: puntaje, valor oculto (EF-4), distractor (INV/DE), orden correcto (SEC) | `ver` / `editar_banco_preguntas` |
| GET/POST `/banco-preguntas/preguntas/{id}/rangos` | Los tramos de puntaje de los ítems V | `ver` / `editar_banco_preguntas` |
| GET/POST `/banco-preguntas/preguntas/{id}/campos-caso` | Los campos de los casos descompuestos (CD) | `ver` / `editar_banco_preguntas` |
| GET/POST `/banco-preguntas/versiones/{id}/pares-consistencia` | Emparejar dos preguntas de la versión para vigilar contradicciones | `ver` / `editar_banco_preguntas` |
| POST `/banco-preguntas/importaciones` | **Subir la plantilla Excel** (multipart: `archivo`, `nivelPuestoCodigo`, `etiqueta`). Crea una versión en borrador con todo el archivo; si algo no cuadra, 400 con la lista `{hoja, fila, mensaje}` y no se importa nada. Traga dos formatos y elige solo: la plantilla v3, o el libro CAZATALENTOS (se delata por su hoja «Prueba RENASER» y entra con método `CRITERIOS`) | `editar_banco_preguntas` |
| GET `/banco-preguntas/dimensiones` | El catálogo de dimensiones: lo que vale escribir en la columna «Qué mide» | `ver_banco_preguntas` |
| PUT/DELETE `/banco-preguntas/preguntas/{id}` | Reemplazar o quitar una pregunta **de un borrador**; borrarla se lleva sus opciones, campos, rangos y pares | `editar_banco_preguntas` |
| PUT/DELETE `/banco-preguntas/opciones/{id}`, `/rangos/{id}`, `/campos-caso/{id}`, `/pares-consistencia/{id}` | Lo mismo para cada pieza de un borrador | `editar_banco_preguntas` |
| DELETE `/banco-preguntas/versiones/{id}` | Descartar un borrador entero: se borra de verdad, con sus preguntas. Solo un borrador, que nunca se le asignó a nadie | `editar_banco_preguntas` |
| PATCH `/banco-preguntas/preguntas/{id}/textos` | **Corregir una errata de lo ya publicado**: enunciado, situación o nota interna. La clave, el peso y la estructura no se tocan por aquí (RF-138) | `publicar_version_banco` |
| PATCH `/banco-preguntas/opciones/{id}/textos`, `/campos-caso/{id}/textos`, `/rangos/{id}/textos`, `/pares-consistencia/{id}/textos` | Igual para el texto de cada pieza publicada; su clave nunca viaja en el cuerpo | `publicar_version_banco` |
| PATCH `/banco-preguntas/versiones/{id}/etiqueta` | Renombrar una versión publicada | `publicar_version_banco` |

### Las plantillas de evaluación (`/api/v1/panel/plantillas-evaluacion`)

La plantilla es lo que una vacante elige en `POST /vacantes/{id}/plantilla-evaluacion`: qué
versión del banco se responde y cuántos ítems de cada dimensión entran (las cuotas). Desde la
V20 el banco v3 se aplica **entero por nivel**, así que las cuotas solo tienen sentido para bancos
que se muestrean.

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/plantillas-evaluacion` | Las plantillas de la organización (o las de la plataforma, si la bandera de personalización está apagada) | `elegir_plantilla_evaluacion` |
| POST `/plantillas-evaluacion` | Crear una en borrador sobre una versión del banco | `editar_plantillas_evaluacion` |
| GET/POST `/plantillas-evaluacion/{id}/cuotas` | Cuántos ítems de cada dimensión entran | `elegir_plantilla_evaluacion` / `editar_plantillas_evaluacion` |
| POST `/plantillas-evaluacion/{id}/publicacion` | Publicar: desde ahí la eligen las vacantes y ya no se edita | `editar_plantillas_evaluacion` |

### Los pesos del embudo (`/api/v1/panel/pesos`)

Una versión de pesos dice cuánto vale cada etapa (40/30/15/15 en la sembrada), cada dimensión,
cada criterio y cada componente. **Se publica y ya no se edita**: cada nota queda atada a la
versión con la que se calculó y nada se recalcula solo. Una vacante elige la suya con
`POST /vacantes/{id}/version-pesos`; sin elegir, rige la publicada más reciente de la
organización (o la de la plataforma). **Desde la `V74` la cambia también con candidatos
dentro**, y entonces se recalcula a todos a la vez con la versión nueva (ver «Vacantes»).

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET/POST `/pesos/versiones` | Las versiones y crear una en borrador. **Desde la `V80` el POST acepta `pesoBusquedaCv`**, opcional: cuánto pesa «Qué buscar en el CV» dentro de la nota del CV, en %, de 0 a 50; si falta, 25, y fuera de rango, **400**. La lista no lo devuelve: se lee en la confirmación del cambio de versión de una vacante con líneas | `publicar_version_pesos` |
| GET/POST `/pesos/versiones/{id}/etapas` | El reparto entre las cuatro etapas; tiene que sumar 100 | `publicar_version_pesos` |
| GET/POST `/pesos/versiones/{id}/dimensiones` · `/criterios` · `/componentes` | El reparto dentro de cada etapa: dimensiones del banco, criterios del currículum, y componentes del Perfil Integral | `publicar_version_pesos` |
| POST `/pesos/versiones/{id}/publicacion` | Publicar. La aduana exige que todos los repartos estén completos y cuadren | `publicar_version_pesos` |

El guion `scripts/completar-y-publicar-pesos-cazatalentos.py` recorre exactamente estas llamadas.

⚠️ **El peso de «Qué buscar en el CV» no tiene pantalla** (`V80`): todas las versiones que existían
quedaron en 25, y para usar otro se crea una versión nueva —por esta API o por SQL— y se elige en la
vacante con el desplegable de siempre, que recalcula a todos. Copiar una versión a otra empresa
copia también ese peso.

### Administración

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/catalogos` | Los catálogos que llenan los desplegables del panel (puestos, niveles, familias, etapas, estados). Desde la `V95` cada etapa trae `{codigo, nombre, descripcion, fijaPrimera, fijaUltima, enPredeterminado, orden}` (`fijaUltima` desde la `V98`: la etapa que, si está, va siempre la última; hoy solo la Decisión): con eso «Etapas de esta vacante» pinta también las que la vacante no tiene, con su ⓘ | cualquier cuenta del equipo |
| GET `/areas` | Las áreas **activas** de la organización: es la lista que llena el desplegable de la solicitud, y hace falta una para registrarla. **No cambia ni debe cambiar**: una área retirada ahí sería una solicitud nueva colgada de algo que la empresa dio por cerrado | `ver_solicitudes` |
| GET `/areas/todas` | Las áreas con las retiradas. Es una ruta aparte y no un parámetro de la anterior, para que ese contrato no se afloje por descuido | `crear_usuarios_y_asignar_roles` |
| POST `/areas` · PUT `/areas/{id}` | Crear y renombrar. El nombre repetido se rechaza antes de llegar al `UNIQUE`, sensible a mayúsculas igual que la restricción | `crear_usuarios_y_asignar_roles` |
| POST `/areas/{id}/desactivacion` · `/reactivacion` | Retirar y volver a activar. **La última área activa no se puede retirar**: sin ninguna, la empresa no puede volver a registrar una solicitud | `crear_usuarios_y_asignar_roles` |
| GET `/areas/{id}/impacto` · POST `/areas/{id}/borrado` | Cuántas solicitudes y usuarios cuelgan del área, y borrarla. **Borrar exige reasignar**: las claves ajenas no declaran `ON DELETE`, así que se mueven primero las solicitudes y los usuarios al área de destino y se borra después, en una transacción. Sin destino solo se admite si está vacía; si no, **409 con los dos recuentos**. La auditoría del borrado lleva el nombre y los recuentos porque es lo único que sobrevive | `crear_usuarios_y_asignar_roles` |
| GET/PUT `/parametros` | Los valores que Renaser cambia sin programar. `tope_mensual_ia` se ve pero no se edita desde aquí: lo administra la plataforma. Desde la `V73` la plataforma tiene aquí `whatsapp_novedades_activo` (`BOOLEANO`, apagado): el interruptor de la beta de WhatsApp | `editar_parametros` |
| GET/POST `/plantillas-correo` | Los textos de correo. Editar = crear versión nueva. **Los retirados no salen en la lista ni admiten versión nueva (400)**: hoy solo `REMUNERACION_ACTUALIZADA`, que dejó de mandarse el 19/09. Sus filas se conservan para explicar los correos que ya salieron | `editar_textos_correo` |
| GET/POST `/textos-consentimiento` | Los textos legales, con su historia. El POST crea la versión nueva **y la publica**. **Desde el 14/09 solo lo usa la plataforma**: los tres textos son suyos —el de postular es uno solo para todas las empresas, con el nombre de cada una puesto al leerlo— y una empresa que intente publicar cualquiera de los tres recibe un **400**. Con ello se retiró el freno que exigía texto propio para publicar una vacante | `editar_textos_correo` |
| GET `/auditoria` | El registro, paginado. No se puede modificar ni borrar | `ver_auditoria` |
| GET `/solicitudes-borrado` · POST `/{id}/ejecucion` | Ver y ejecutar los borrados: la persona queda vacía, la trazabilidad queda. **Solo desde la plataforma**: los candidatos son cuentas de plataforma y la anonimización cruza empresas | `ejecutar_borrado_datos`, y ser la plataforma |
| GET/POST `/usuarios` · POST `/{id}/roles` · GET `/roles` | El equipo y sus roles. El último administrador no se puede quitar | `crear_usuarios_y_asignar_roles` |
| GET/POST `/usuarios/invitaciones` · DELETE `/{id}` | Invitar a alguien al equipo, ver las invitaciones y revocar una sin canjear. La respuesta del POST devuelve el enlace a quien invita | `crear_usuarios_y_asignar_roles` |
| GET `/roles/{id}/permisos` | La matriz de un rol: el catálogo entero, con el alcance de lo concedido y vacío en lo que no | `administrar_permisos` |
| PUT `/roles/{id}/permisos/{codigo}` · POST `…/revocacion` | Conceder con alcance, o quitar. **Motivo obligatorio** | `administrar_permisos` |

**Qué puede cada rol se edita aquí, no en el código.** El `FiltroIdentidad` relee
`rol_permiso` en cada petición, así que un cambio surte efecto en la siguiente llamada de
cada afectado: sin desplegar y sin que nadie tenga que volver a entrar. Por eso mismo
**`ServicioContexto` no lleva caché**, y ponérsela rompería justo esto.

⚠️ `administrar_permisos` va aparte de `crear_usuarios_y_asignar_roles` a propósito: dar un
rol a alguien es una cosa, redefinir lo que ese rol significa es otra bastante mayor —quien
escribe en `rol_permiso` puede concederse todo—. Y **el último rol de la organización que
conserva `administrar_permisos` no se puede quedar sin él**: revocarlo dejaría el reparto sin
nadie que pudiera volver a tocarlo, y de ahí solo se sale entrando a la base a mano. El
candado cuenta por organización y no en total, para que dos organizaciones no se tapen la una
a la otra.

### Las instrucciones de la IA (`/api/v1/panel/agentes-ia`)

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/agentes-ia` | El catálogo de agentes: cuáles existen y cuáles tienen clase | `editar_instrucciones_ia` |
| GET `/agentes-ia/instrucciones?agenteCodigo=` | Las instrucciones de un agente con su historia de versiones. Sin `agenteCodigo`, **400** con el nombre del parámetro (hasta el 13/10/2026 respondía 500) | `editar_instrucciones_ia` |
| POST `/agentes-ia/instrucciones` · POST `…/{id}/publicacion` | Escribir una versión nueva de la instrucción de un agente, y publicarla. Publicada, es la que usa la siguiente calificación | `editar_instrucciones_ia` |

⚠️ **La instrucción es una para todo el mundo**: `instruccion_ia` no tiene `organizacion_id`.
Por eso la del agente `PRUEBA_PUESTO` solo puede hablar del oficio de calificar; lo propio de
cada prueba va en la **guía de calificación** de su versión (`guiaCalificacion`, hasta 2000
caracteres, se congela al publicar). Y la IA de la prueba nota **por criterio**, nunca sobre
100: ver [Prueba del puesto](PRUEBA-DEL-PUESTO.md). Lo mismo en las preguntas propias de una
vacante (`V66`): su guía vive en su versión, y la instrucción del `EVALUADOR` —publicada de
nuevo por la `V66`— vale para sus tres escalas: 0–4, puntos de cada pregunta y criterios vistos.
Igual con «Qué buscar en el CV» (`V80`): la instrucción de `BUSQUEDA_CV` es global y editable
aquí, y las líneas de cada vacante viajan en los datos de cada llamada, envueltas como texto de la
empresa. Y con la del redactor del informe (`REDACTOR_INFORME`, `V84`), la del seguimiento de
pendientes (`SEGUIMIENTO_PENDIENTES`, `V94`) y la del informe general (`INFORME_GENERAL`, `V101`):
globales y editables aquí; lo de cada etapa o cada grupo les llega en los datos de cada llamada, y el
formato exacto del JSON va en código. La del informe general es la de quien escribe: **lo que mira la
segunda llamada, la que revisa, va en código y no se puede quitar desde aquí**.

**La fecha de hoy y la regla de los datos personales no se editan aquí** (17/11/2026). Las añade el
ejecutor común a cada llamada, entre la instrucción y el formato, igual para todos los agentes, y
quedan en el `envio` guardado; ninguna versión de una instrucción puede quitarlas. Ver [Calificación
con IA](CALIFICACION-CON-IA.md), «La fecha de hoy y la regla de los datos personales, en cada
llamada».

### La plataforma y las empresas

Desde el 25/08/2026 el sistema es multiempresa: cada empresa se registra por invitación de
Renaser, publica sus vacantes y ve solo a sus candidatos. El porqué de cada decisión está en
`docs/superpowers/specs/2026-08-25-*.md`.

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/plataforma/empresas` | La ficha del continente: cada empresa con su estado (activa o suspendida), su tope de IA, sus banderas de personalización —desde la `V74`, solo `pesosPropios` y `plantillasEvaluacionPropias`— y su consumo del mes corriente | `administrar_plataforma`, y ser la plataforma |
| POST `/plataforma/empresas` | Dar de alta una empresa: nace con roles, parámetros, textos legales en borrador, correos activos y el tope de IA si se pide (`topeMensualIa` opcional), y con la invitación de su primer administrador ya enviada | `administrar_plataforma`, y ser la plataforma |
| POST `/plataforma/empresas/{id}/suspension` | Suspenderla, con motivo: su equipo no entra —ni con tokens vivos—, sus vacantes salen del tablón, y los candidatos que ya estaban dentro conservan acceso y datos. La plataforma no puede suspenderse a sí misma | `administrar_plataforma`, y ser la plataforma |
| POST `/plataforma/empresas/{id}/reactivacion` | Reactivarla, con motivo: todo vuelve tal cual | `administrar_plataforma`, y ser la plataforma |
| PUT `/plataforma/empresas/{id}/tope-ia` | Poner, subir o quitar (`tope` en blanco) el tope mensual de IA. Lo que quedó en espera lo despierta solo el sondeo de la cola | `administrar_plataforma`, y ser la plataforma |
| POST/DELETE `/plataforma/empresas/{id}/personalizacion/{instrumento}` | Encender o apagar la personalización **de otra empresa**, con motivo, cuando ella lo pide fuera del sistema. Misma copia y misma auditoría que si lo hiciera ella. **`BANCO` y `PRUEBA` responden 400** desde la `V67`, igual que en la ruta de la empresa | `administrar_plataforma`, y ser la plataforma |
| GET `/plataforma/consumo?mes=YYYY-MM` | El consumo de IA del mes por empresa y por agente: total, tokens y llamadas. Con estos números Renaser factura fuera del sistema | `administrar_plataforma`, y ser la plataforma |
| GET `/plataforma/recalificacion-por-la-fecha` | **Modo de prueba** del comando de una vez `scripts/recalificar-afectados-por-la-fecha.py` (17/11/2026): las postulaciones en curso de vacantes abiertas que la IA calificó sin la fecha de hoy o sin ver sus años de experiencia. Trae los totales (`pendientes`, `porLaFecha`, `porLosAnios`, `enMarcha`, `fallidas`, `llamadasEstimadas`), cuántas hay por vacante y cada afectada con su candidato, su vacante, sus dos motivos, su `estado` —`PENDIENTE`, `EN_CURSO` (ya en la cola) o `DETENIDA` (falló la vez anterior, con `motivoDelFallo`)— y sus `llamadas`. **No llama a la IA ni escribe nada** | `administrar_plataforma`, y ser la plataforma |
| POST `/plataforma/recalificacion-por-la-fecha` | **Con confirmación**: reencola el CV y el retrato de cada afectada por el carril `RECALIFICA`, sin mover a nadie de etapa, sin el pase automático y sin pisar lo ajustado a mano; deja cada encolado en la auditoría. Responde `{encoladas, yaEnMarcha, fallidas: [{postulacionId, candidato, motivo}], llamadasEstimadas}`. Un fallo con una no frena a las demás, y quien ya tiene un trabajo vivo no se encola dos veces. Las reglas, en [Calificación con IA](CALIFICACION-CON-IA.md), «Recalificar a los afectados por la fecha» | `administrar_plataforma`, y ser la plataforma |
| GET `/plataforma/recalificacion-cazatalentos` | **Modo de prueba** del comando de una vez `scripts/recalificar-cazatalentos.py` (08/12/2026): las postulaciones en curso de vacantes abiertas que rinden el banco CAZATALENTOS de su nivel, sin contratados, con la evaluación entregada y calificada por la IA. Con `?vacantes=` (ids separados por comas), solo esas. Trae `porRecalificar`, `alDia`, `enMarcha`, `llamadasEstimadas` y cada candidata con su vacante, estado, nota, grupo, abiertas y `situacion` (`POR_RECALIFICAR`, `AL_DIA` —ya calificada con el formato vigente— o `EN_MARCHA`). **No llama a la IA ni escribe nada** | `administrar_plataforma`, y ser la plataforma |
| POST `/plataforma/recalificacion-cazatalentos/{postulacionId}/simulacion` | Recalifica a una persona con el formato vigente (C1 sin fecha ni lugar) y **deshace todo**: devuelve `{postulacionId, resultado, motivo, antes, despues}`, con la nota del Perfil Integral, el grupo, el estado y cada abierta con sus criterios antes y después. `resultado`: `SIMULADA`, `AL_DIA`, `EN_MARCHA`, `NO_APLICA`, `SIN_IA` o `FALLIDA`. Solo queda la llamada en la bitácora de la IA, que cuenta para el tope. Síncrono: unos 45 s | `administrar_plataforma`, y ser la plataforma |
| POST `/plataforma/recalificacion-cazatalentos/{postulacionId}` | Lo mismo, **guardando** (`resultado: APLICADA`): las notas de las abiertas, la nota del Perfil Integral y el grupo. Nadie cambia de etapa, no se avisa al pase automático ni sale ningún correo o WhatsApp; lo ajustado a mano no se pisa; queda en la auditoría (`recalificar_cazatalentos`). Quien ya está al día sale `AL_DIA` sin llamar a la IA. Las reglas, en [Calificación con IA](CALIFICACION-CON-IA.md), «Recalificar los bancos CAZATALENTOS» | `administrar_plataforma`, y ser la plataforma |
| GET `/resenas-reportadas?resueltos=` | «Reseñas reportadas» (`V63`): los reportes de reseñas —de la persona— y de respuestas —de la empresa autora— en las mismas listas. Sin parámetro, los pendientes del más antiguo al más reciente; con `resueltos=true`, los resueltos, el último arriba. Cada uno dice qué se juzga (`RESENA` o `RESPUESTA`), empresa y persona, estrellas, los textos, motivo, comentario y fecha | `moderar_resenas`, y ser la plataforma |
| POST `/resenas-reportadas/{id}/resolucion` | `decision` `MANTENER` u `OCULTAR`, con `nota` obligatoria. Ocultar es definitivo: deja de verse y de contar para todos, y la empresa autora —o la persona, si era su respuesta— lo ve atenuado con la nota. Avisa en la campana a quien corresponda | `moderar_resenas`, y ser la plataforma |
| GET `/organizacion/personalizacion` | Qué instrumentos tiene propios esta organización, bandera por bandera: **`{pesosPropios, plantillasEvaluacionPropias}`**. Desde la `V74` ya no viajan `bancoPropio` ni `pruebasPuestoPropias`: el banco y las pruebas de una empresa son siempre los suyos | `personalizar_instrumentos` |
| POST `/organizacion/personalizacion` | Encender una bandera (`PESOS` o `PLANTILLA_EVALUACION`): copia el instrumento publicado de la plataforma y desde ahí se lee y edita lo propio. **Personalizar el banco y las pruebas ya no existe (`V67`)**: `BANCO` y `PRUEBA` responden **400 «Esta personalización ya no existe: cada empresa escribe sus preguntas y su prueba técnica en cada vacante.»**, por aquí y por la ruta de la plataforma, sin copiar nada ni tocar la bandera. Quien ya los tenía personalizados conserva lo copiado y lo sigue usando en sus vacantes de antes | `personalizar_instrumentos` |
| DELETE `/organizacion/personalizacion/{instrumento}` | Apagarla: se vuelve a leer el de la plataforma. La copia propia se archiva, nunca se borra. **Con `BANCO` o `PRUEBA`, 400** (`V67`): esas banderas ya no se mueven | `personalizar_instrumentos` |

Con la bandera apagada la empresa **lee** el instrumento de la plataforma —los listados del
panel enseñan el método de Renaser en solo lectura, y una mejora de Renaser llega sola— pero
no lo edita: mutar algo ajeno responde 404. Lo operativo (vacantes, solicitudes,
postulaciones, sesiones) jamás se comparte: lo de otra empresa responde «no existe».

⚠️ **Desde la `V74` solo se prestan los pesos y las plantillas de evaluación.** El banco de
preguntas y las pruebas del puesto de una empresa son siempre los suyos: las listas y las
lecturas por id usan la organización de quien pregunta, y una versión de RENASER le responde 404.
Lo que una vacante de antes ya usaba de RENASER no se pierde: el banco queda fijado en la propia
vacante (`vacante.version_banco_fija_id`, y lo enseña `bancoFijo` en su detalle) y la prueba
asignada se sigue rindiendo y leyendo por su id (`pruebaPrestada`).

**Renaser administra el continente, no el contenido.** Los endpoints de plataforma llegan a
la ficha de la empresa —estado, tope, banderas, consumo— y ahí se acaban: no existe ningún
camino desde la plataforma hacia los candidatos, notas, alertas ni decisiones de una
empresa, y esa ausencia es el diseño (pieza F). Las grietas conscientes son dos, y las dos
quedan auditadas: el borrado de la ley 29733, que se ejecuta desde la plataforma porque el
candidato es una cuenta de plataforma, y desde el 28/09/2026 **la moderación de reseñas**, que
enseña a la plataforma lo reportado —reseña o respuesta— de cualquier empresa, y nada más.

**Las reseñas son la única lectura entre empresas del panel** (`V63`). Una empresa lee las que
otras dejaron a la persona que se postula a su vacante, siempre entrando por una postulación
suya, nunca por un id suelto. `moderar_resenas` no se copia en el alta de empresas, igual que
`administrar_plataforma`.

### El perfil de la empresa (`V85`, 16/11/2026)

Lo que la empresa cuenta de sí misma para que el candidato la conozca. Se llena en el panel, en el
módulo «Perfil de la empresa», y el portal lo pinta en cada vacante y en el perfil público (ver «El
portal del candidato»). **Siempre es la empresa de quien ha entrado**: la dirección no lleva su id,
y la plataforma tampoco edita aquí la de una empresa cliente.

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET `/organizacion/presentacion` | Lo guardado: sector, tamaño, año de fundación, «Quiénes somos», `propositoEmpresa`, beneficios, `videoPresentacion`, `paginaWeb`, `redes` (mapa por red), las direcciones del logo y la portada, y de solo lectura el nombre, el código y las sedes activas con su provincia. Desde la `V86`, también `mision`, `vision`, `plantillaBrochure` y `colorBrochure` | `editar_presentacion_empresa` |
| PUT `/organizacion/presentacion` | Guardar todo junto: **reemplaza lo que había**, y lo que falta o llega vacío queda «sin dato». Recorta los espacios de los bordes y a un enlace sin `http://` ni `https://` le pone `https://` delante. Si algún campo no vale, **400 «No se guardó nada»** con todos los que fallan en `errores`, por campo. Si cambió algo, audita `editar_presentacion_empresa` con el antes y el después. Desde la `V86` acepta `mision` y `vision`, y también `plantillaBrochure` y `colorBrochure`, que son **la excepción al reemplazo**: si no vienen, se queda lo que había (no existe «sin plantilla»). El panel ya no las manda por aquí: las guarda la pestaña «Brochure» con su propio PUT | `editar_presentacion_empresa` |
| PUT `/organizacion/presentacion/brochure` | `{plantillaBrochure, colorBrochure}` (`V86`): guarda **solo** la plantilla y el color del brochure, sin tocar lo demás. Los dos son obligatorios y del catálogo; si falta uno o no está en él, **400 «No se guardó nada»** con `plantillaBrochure` o `colorBrochure` en `errores`. Si cambió algo, audita `elegir_brochure_empresa` con el antes y el después; repetir la misma elección no audita | `editar_presentacion_empresa` |
| GET `/organizacion/presentacion/brochure` | El brochure de la propia empresa en PDF A4 (`V86`), con lo **guardado**: el mismo que la dirección pública, con `Content-Disposition: inline; filename="Brochure - {empresa}.pdf"` y `no-store`. Sin «Quiénes somos» guardado, **409** «Falta «Quiénes somos»: guárdalo y vuelve a descargar el brochure.» | `editar_presentacion_empresa` |
| POST `/organizacion/presentacion/imagenes/{logo\|portada}` | Subir el logo o la portada (multipart `archivo`): JPG o PNG de hasta 2 MB, el logo de al menos 200 × 200 y la portada de al menos 1200 × 300, y como mucho 4096 por lado. **Se vuelve a codificar en el servidor sin metadatos** (GPS, cámara, fecha) y sustituye a la anterior. Audita `cambiar_logo_empresa` o `cambiar_portada_empresa` | `editar_presentacion_empresa` |
| DELETE `/organizacion/presentacion/imagenes/{logo\|portada}` | Quitarla. Audita `quitar_logo_empresa` o `quitar_portada_empresa` | `editar_presentacion_empresa` |
| GET `/organizacion/presentacion/video` | `{tieneVideo}`: si la empresa tiene video. Lo pide el formulario de la vacante para el chip «Se usará el video de la empresa», y por eso va con el permiso de leer vacantes | `ver_vacantes` |

**Qué enlace vale.** Solo `http` o `https`, con dominio, sin usuario ni contraseña delante, sin
espacios y hasta 500 caracteres; si no, «Escribe una dirección web que empiece por https://». El
video, de YouTube (`watch?v=`, `youtu.be/`, `shorts/`, `embed/`) o de Vimeo (`vimeo.com/<número>`
y `vimeo.com/<número>/<clave>`, el de un video oculto); si no, «Pega el enlace de un video de
YouTube o de Vimeo». Cada red, de su dominio: «Este enlace no es de Instagram». No se comprueba
que la página exista. El propósito y «Quiénes somos», hasta 1500; el sector, hasta 60; el año,
entre 1800 y el actual; hasta 12 beneficios de 40. Desde la `V86`, la misión y la visión hasta 400
(«La misión admite hasta 400 caracteres», «La visión admite hasta 400 caracteres»), y la plantilla
y el color, del catálogo («Esa plantilla no está entre las que se ofrecen», «Ese color no está entre
los que se ofrecen»).

**Lo que viaja al portal.** `empresa` en cada vacante es `{proposito, video, paginaWeb, redes,
logo}`, y nulo si la empresa no llenó nada. `video` y `videoPuesto` son `{servicio, identificador,
clave, enlace}`: **el portal monta el reproductor con el servicio, el identificador y la clave**,
nunca copiando `enlace`, que es el que se pegó y sirve para «Ver en YouTube». `proposito` dentro de
`empresa` es el de la empresa; el `proposito` de la vacante sigue siendo el del puesto. `empresa`
se repite en cada vacante de la misma empresa a propósito: con 1500 caracteres como mucho, sale
más barato que una segunda llamada. **El tablón carga las redes de todas las empresas del lote en
una sola consulta**, nunca una por vacante.

**El logo y la portada son los primeros archivos que se ven sin cuenta.** Solo se sirven por
`/portal/empresas/{codigo}/imagenes/…`, y su dirección lleva el id del archivo (`?v=`): con la
caché de un día, cambiar el logo cambia la dirección. Nunca se da un enlace al almacén privado ni a
otro archivo.

**El brochure** (`V86`, 17/11/2026). Es el perfil público pasado a papel, en PDF A4: se arma en el
backend con el motor de PDF de los informes por etapa (`comun/pdf/`, PDFBox con sus fuentes
incrustadas), sin ningún servicio externo, en una de tres plantillas —`CLASICA` («Clásica»), la de
por defecto; `PORTADA` y `COLUMNAS`— y uno de seis colores —`AZUL` (por defecto), `VERDE`, `ROJO`,
`NOCHE`, `PETROLEO` y `CIRUELA`—, un catálogo fijo en el código y sin color libre. Lleva, solo con lo
que esté lleno y en este orden: el logo (sin logo, las iniciales) y el nombre con «Sector · Tamaño ·
Fundada en AAAA»; «Quiénes somos» y «Nuestro propósito»; «Misión» y «Visión»; «Beneficios»; «Dónde
estamos», que son las provincias de las sedes activas, sin direcciones; «Contacto» —el perfil en EX,
la web, las redes y el video, como enlaces que se pueden pulsar y con la dirección escrita, y solo los
`http` o `https`—; y al pie de la última hoja «Brochure generado con EX · {fecha}». Nada se recorta:
lo largo pasa a la hoja siguiente. **Lo mínimo es «Quiénes somos» guardado**; sin él, el panel
responde 409, la dirección pública 404 y el perfil trae `brochure` nulo.

**No se guarda en ningún sitio**, ni en la base ni en el almacén: se arma al pedirlo con lo guardado.
Para que pedirlo muchas veces no cargue el servidor, **se recuerda en memoria el último PDF de cada
empresa** y solo se vuelve a armar cuando cambia algo de lo que lleva —lo guardado en el módulo, sus
sedes, su logo o su portada, la plantilla, el color o la fecha del pie—. El recuerdo se pierde al
reiniciar, y es de cada instancia. Si el logo o la portada no se pueden leer del almacén, el PDF sale
sin ellos y no se recuerda, para que la siguiente descarga lo vuelva a intentar. El nombre del archivo
quita los signos que un disco rechaza y recorta el nombre de la empresa a 80 caracteres.

**El panel abre la dirección pública.** «Descargar brochure (PDF)» pide primero
`GET /organizacion/presentacion/brochure` —es lo que comprueba el permiso y lo mínimo, y deja el PDF
recordado— y después lleva la pestaña nueva a `/portal/empresas/{codigo}/brochure`, que lo sirve del
recuerdo: así el visor del navegador propone el nombre «Brochure - {empresa}.pdf» y deja guardarlo y
volver a él. Si dos personas eligen plantilla o color a la vez, gana la última.

### El perfil del candidato

Nuevo desde el 25/08/2026. El candidato tiene un perfil único —de la persona, no de la
postulación— que se llena solo con su currículum y que él corrige. **El contrato completo,
con las reglas que Swagger no cuenta, está en
[APIS-PERFIL-DEL-CANDIDATO.md](APIS-PERFIL-DEL-CANDIDATO.md).** En corto:

| Método y ruta | Qué hace | Permiso |
|---|---|---|
| GET/PUT `/portal/perfil` · GET `/portal/perfil/descarga` | El dueño ve su perfil entero y lo descarga (ley 29733). Vacío responde 200, nunca 404. El PUT **reemplaza** la cabecera, no la fusiona. Desde el 28/09/2026 el GET trae `resenas`, el resumen de sus reseñas de empresas para la cabecera, y la descarga además `misResenas`: sus reseñas, sus respuestas y sus reportes con el resultado. Sin reseñas, `resenas` llega con cantidad 0 y promedio nulo. Desde el 09/10/2026 (`V71`) el GET, la descarga y el perfil del panel traen `logros`, de 0 a 3 logros clave, nunca nulo. **Única excepción al reemplazo**: un PUT sin `logros` (o con `null`) no los toca; con `[]` los borra. Más de tres o uno de más de 100 caracteres, **400** | El propio token; lo ajeno es 404 |
| POST/PUT/DELETE + POST `/{id}/confirmacion` en `/portal/perfil/experiencia`, `/educacion`, `/idiomas`, `/certificaciones` · PUT `/orden` solo en las dos primeras | Añadir, corregir, borrar y dar por bueno lo que se sacó del currículum | El propio token |
| POST y DELETE `/portal/perfil/enlaces` | **Solo esas dos**: un enlace no lleva origen ni confirmación, así que no se edita — se borra y se crea | El propio token |
| POST/GET/DELETE `/portal/perfil/foto`, `/portada` (y PUT `/portada/galeria`), `/cv`; POST/GET/DELETE `/portal/perfil/certificaciones/{id}/archivo` | Desde el 05/09 (V51): la foto (JPG, PNG o WebP, hasta 2 MB), la portada propia o una del catálogo (nunca las dos), el currículum del perfil (PDF o Word, hasta 10 MB; **se lee al subirlo**, sin esperar a que postule) y el diploma de una certificación (PDF hasta 10 MB, o imagen hasta 2 MB). **Los GET devuelven los bytes**, no un enlace firmado: un `<img src>` no manda cabecera. **Nada de esto llega al panel ni a la IA** | El propio token |
| GET `/portal/catalogos/niveles-educativos` · `/niveles-idioma` | Los desplegables, para no escribirlos a mano. Devuelven `codigo` y `nombre` ya ordenados: no hay campo `orden`. El tercero del grupo, `/catalogos/ubigeo`, **es el único que responde sin token**, porque su desplegable sale en el registro | Token de candidato |
| GET `/panel/postulaciones/{id}/perfil` | La trayectoria del candidato sin abrir su archivo. **No puntúa** | `ver_perfil_candidato`; la pretensión pide además `ver_pretension` **y** que la vacante publique lo que paga |

---

## La puerta de las integraciones (`/api/v1/integraciones`, `V73`)

Nueva desde el 13/10/2026. La usa **el bot de WhatsApp de RENASER** (el servicio de conversación
del CRM) para preguntarle a EX por los postulantes que le escriben. **El contrato entero —cuerpos,
límites, errores, reintentos, la firma con sus vectores de prueba y lo que EX le manda al bot—
está en [CONTRATO-NOVEDADES-POR-WHATSAPP.md](CONTRATO-NOVEDADES-POR-WHATSAPP.md)**, que es el
mismo que el de la spec 007 del CRM: si uno cambia, cambian los dos.

| Método y ruta | Qué hace |
|---|---|
| POST `/whatsapp/vinculos` | Un número anunciado escribió: vincula todas sus postulaciones anunciadas y devuelve el nombre de pila y las novedades. `404 SIN_ANUNCIO`, `409 PROCESO_TERMINADO` o `409 BETA_APAGADA` con el `texto` que el bot contesta tal cual |
| POST `/whatsapp/novedades` | Las novedades de cada proceso activo vinculado a ese número, o la lista vacía. Funciona con la beta apagada: los vínculos activos siguen recibiendo |
| POST `/whatsapp/bajas` | El número escribió BAJA: desvincula todo lo suyo y lo marca como suprimido. 204 |
| GET `/whatsapp/falso/registro?telefono=` | **Solo con `WHATSAPP_MODO=falso`** (desarrollo y E2E): lo que el bot falso aceptó —esperas, avisos, revocaciones, desde la `V92` vinculaciones y desde la `V97` recordatorios a invitados—. En producción no existe |
| POST `/whatsapp/falso/caido` · `/sin-conversacion` · `/suprimido` · `/confirmacion-vieja` | **Solo con `WHATSAPP_MODO=falso`** (`V92`): que el bot falso conteste como caído, que no conozca un número (`404 SIN_CONVERSACION`; desde el 09/12/2026 activar falla) o que lo tenga dado de baja (`409 SUPRIMIDO`). `/confirmacion-vieja {telefono}` (09/12/2026) da por hecha hace más de 24 h la última confirmación a ese número, para que la próxima activación vuelva a traer `confirmacionEnviada` en `true`. Para el QA de los ajustes de avisos |

**No vale ningún token, solo la firma del bot.** Cada llamada lleva `X-Renaser-Marca` (segundos
Unix) y `X-Renaser-Firma`, el HMAC-SHA256 en hexadecimal de `marca + "." + ruta + "." + cuerpo`
con el secreto `WHATSAPP_SECRETO_DESDE_EL_BOT`; se compara en tiempo constante y una marca a más
de 5 minutos de la hora del servidor se rechaza. Sin firma, con firma mala, de otra ruta o fuera
de la ventana: **401** y no se hace nada. Sin ese secreto configurado, todo es 401.

⚠️ **Esta cadena va antes de la cadena por defecto a propósito** (`ConfiguracionSeguridad`,
`@Order(4)`, con `FiltroFirmaWhatsapp`): la por defecto deja pasar lo que no es portal ni panel,
y una ruta de integración que cayera ahí quedaría abierta. Desde la `V97` la precede la del script
de Drive (`@Order(3)`), que solo cubre `/api/v1/integraciones/drive/**`.

Los errores de esta puerta no van en RFC 7807 sino en el formato del contrato, `{codigo, texto}`:
`400 VALIDACION` con un cuerpo que no es JSON, sin `telefono` o con uno que no es internacional, y
`401 FIRMA_INVALIDA`.

### Los invitados de Drive que no postularon (`V97`, 02/12/2026)

El script de Drive le cuenta a EX a quién invitó por correo; EX tacha la invitación cuando esa
persona postula a esa vacante y, si a las 24 horas no postuló, le pide al CRM **un solo WhatsApp**
(`POST /v1/ex/recordatorios`, la plantilla `continuar_postulacion`). El contrato entero —campos,
estados, el barrido, el horario, el tope, el interruptor y los vectores de la firma— está en
[CONTRATO-RECORDATORIOS-A-INVITADOS.md](CONTRATO-RECORDATORIOS-A-INVITADOS.md).

| Método y ruta | Quién llama | Qué hace |
|---|---|---|
| POST `/drive/invitaciones` | El script de Drive, con **su propio secreto** (`INVITACIONES_SECRETO_DESDE_DRIVE`) | Apunta de 1 a 200 invitaciones (`archivoId`, `vacanteId`, `nombre`, `correo`, `celular?`, `plataforma?`, `invitadoEn`, `historica?`). `200 {invitaciones: [{archivoId, estado, codigo?}]}`, una por cada una y en el mismo orden, **solo con el estado**: nunca nombre, correo, celular ni datos de la postulación. Idempotente por archivo y por correo en la misma vacante. Una que no vale vuelve `RECHAZADA` con su código sin tumbar a las demás; una tanda vacía, de más de 200 o con un cuerpo ilegible, `400 VALIDACION` |
| POST `/whatsapp/recordatorios/resultado` | El CRM, con la firma del bot | Lo que dijo Meta de un recordatorio: `{recordatorioId, resultado, codigo?, en}`, con `ENTREGADO`, `LEIDO` o `RECHAZADO`. Solo se guarda; no cambia el estado de la invitación. `204`, también con un `recordatorioId` que EX no conoce; `400 VALIDACION` si falta algo |

**Las dos firmas no se cruzan.** La de Drive usa el mismo HMAC que la del bot, pero su propia
cadena (`@Order(3)`, con su autoridad y cuerpos de hasta 1 MB): la firma del bot no abre
`/drive/**` y la de Drive no abre ninguna ruta del bot, `401` y no se escribe nada. Sin
`INVITACIONES_SECRETO_DESDE_DRIVE`, o si es igual al del bot, la puerta de Drive queda cerrada.

**Nada sale hasta que se encienda.** `INVITACIONES_WHATSAPP_MODO` vale `apagado` en todo entorno:
las invitaciones se apuntan y se tachan, pero no pasa nada a la cola. Con `simulacro` quedan
`SIMULADA` sin llamar al CRM; con `real` envía de verdad solo si el bot (`WHATSAPP_MODO`) también
está en `real`: con el bot apagado cuenta como `apagado`, y con el falso no sale nada real. Dos
límites conocidos, en el contrato: un reintento pendiente a las 20:00 sale al día
siguiente fuera del tope, y un `vacanteId` que no es número rechaza la tanda entera con `400`.

### La consulta v2 (`/api/v2/integraciones/whatsapp/contexto`, `V76`, 19/10/2026)

Misma cadena, misma firma y mismo formato de error; la firma va sobre la ruta completa, así que
una de `/api/v1/…` no vale aquí. Su contrato está en
[CONTRATO-CONTEXTO-Y-RESULTADOS-POR-WHATSAPP-V2.md](CONTRATO-CONTEXTO-Y-RESULTADOS-POR-WHATSAPP-V2.md),
C-3, que **todavía no está activo**: EX ya la responde, pero el bot no la llama hasta C-10. Desde
la `V95` el `procedimiento` enumera solo las etapas del recorrido de la vacante, en su orden, y el
`orden` de cada una es su posición en ese recorrido (1, 2, 3…).

| Método y ruta | Qué hace |
|---|---|
| POST `/whatsapp/contexto` | Cuerpo `{telefono, postulacionRef?, cursor?}`. Sin referencia, el listado de las postulaciones consultables de ese número, de 9 en 9, las más recientes primero, con un `cursor` atado a ese número. Con referencia, su contexto público: ficha, procedimiento, situación, acción y resultado. **Solo lee**: no mueve estados, intentos, relojes ni consentimiento. `400 VALIDACION` si se combinan referencia y cursor o pasan de su largo (64 y 200); `404 SIN_ACCESO`, el mismo, para una referencia o un cursor inexistente, ajeno o sin acceso |

Consultable es lo que sigue en carrera con el vínculo `ACTIVO`, y lo que terminó con el vínculo
activo durante 30 días desde el resultado. `revisionContexto` es la fecha real del último cambio
(`actualizadoEn`) en milisegundos, distinta de `consultadoEn`. Lo que EX eligió donde el contrato
lo deja abierto está al final de ese documento, «Cómo lo cumple EX».

---

## Lo que conviene saber antes de consumirlas

**Los correos no salen todavía.** Cada aviso al candidato queda guardado con su texto exacto en
la base (`correo_enviado`), pero el envío real espera a que Renaser confirme su dominio de
correo. Cuando exista, se enchufa el transporte y nada más cambia.

⚠️ **«¿Olvidaste tu contraseña?» depende de eso por completo.** Con el transporte en `log`
—el valor por defecto— la pantalla dice que el enlace salió y **nadie lo recibe**. En producción
`CORREO_TRANSPORTE` tiene que ser `smtp`, con `CORREO_REMITENTE` y las credenciales del
servidor de correo. El envío real de este enlace **no se ha probado todavía**: en las pruebas
se leyó el enlace de `correo_enviado`.

**Las tres últimas etapas ya viven aquí, pero les falta contenido** (18/08/2026). La mecánica
está construida y se puede llamar; lo que todavía no existe es lo que va dentro:

| Etapa | Qué ya funciona | Qué falta |
|---|---|---|
| Prueba del puesto | El cronómetro corre en el servidor, el cambio aparece en un minuto sorteado, el candidato sube sus entregables y entrega | **La califica una persona**, criterio por criterio: el agente que lo haría no está escrito. Y falta el enunciado real de una prueba en formato de dos horas, que lo escribe Renaser |
| Simulación de trabajo | Sesiones con fecha y cupo, el candidato elige la suya, el facilitador marca los diez eventos y se califica | **El contenido de la sesión**: el enunciado del encargo y la matriz de información crítica —qué se le oculta al candidato y debería preguntar— los escribe Renaser, sesión por sesión. Y las preguntas de la conversación final se escriben a mano, porque el agente que las generaría tampoco está |
| Validación práctica | Habilitar la modalidad, arrancar el periodo, cargar las nueve métricas y cerrar | **Las métricas se cargan a mano.** El campo dice de dónde salió cada valor y hoy todas dicen `PERSONA`; que RENASER OS las alimente solo es la integración que falta |

Ninguna de esas faltas frena a la de al lado: un candidato puede recorrer las etapas de su vacante
—las cinco, si las tiene— de punta a punta hoy mismo, con personas poniendo las notas.

**El id público de una postulación es su `uuid`,** no el número interno. Es lo que ve el
candidato y lo que viaja en sus rutas.

**El módulo de agentes IA** (`/api/v1/agent-runs`, `/flows`, `/rag`, `/supabase`) es otra zona,
del proyecto original de agentes. **Desde el 24/08/2026 pide token de equipo**, el mismo del
panel; antes estaba abierta a cualquiera.

Lo que obligó a cerrarla: `POST /api/v1/rag/ingest` recibía una ruta del sistema de ficheros
del servidor, la leía, y su texto quedaba consultable por `GET /api/v1/rag/search`. Sin token.
Cualquier PDF de la máquina se podía sacar desde internet.

Ahora la ingesta pide además que la ruta caiga dentro de `renaser.rag.directorio-base`, y esa
propiedad **viene vacía a propósito**: mientras nadie la configure, la ingesta por ruta está
apagada. No hay ningún cliente que la use.

El contrato (`/v3/api-docs`) y Swagger siguen siendo públicos: el fuzzing nocturno los lee
antes de tener token.

---

# Documentos relacionados

| Documento | Qué contiene |
|---|---|
| [Qué hace el sistema](00-QUE-HACE-EL-SISTEMA.md) | El sistema entero, sin nada técnico |
| [Alcance del MVP](08-ALCANCE-DEL-MVP.md) | Qué se construye primero y por qué |
| [Roles y permisos](04-ROLES-Y-PERMISOS.md) | Quién puede hacer qué, acción por acción |
| [Estados de la postulación](03-ESTADOS-POSTULACION.md) | Los estados que mueve esta API |
| [Diccionario de datos](07-DICCIONARIO-DE-DATOS.md) | Las tablas que hay detrás |
| [Ampliación de RR.HH.](AMPLIACION-RRHH.md) | Los apartados que se construyen después de la selección, empezando por la gestión de personas |
| [Contrato de las novedades por WhatsApp](CONTRATO-NOVEDADES-POR-WHATSAPP.md) | Lo que se dicen EX y el bot de WhatsApp, en las dos direcciones, con la firma |
| [Contrato v2 de WhatsApp](CONTRATO-CONTEXTO-Y-RESULTADOS-POR-WHATSAPP-V2.md) | La consulta del contexto y los resultados finales hacia el bot. Aún no activo |
| [Contrato de los recordatorios a invitados](CONTRATO-RECORDATORIOS-A-INVITADOS.md) | Lo que se dicen el script de Drive, EX y el CRM para el WhatsApp de las 24 horas a quien no postuló (`V97`). Apagado por defecto |

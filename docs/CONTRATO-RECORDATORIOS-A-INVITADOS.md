# Contrato: el WhatsApp a los invitados que no postularon (Drive ↔ EX ↔ CRM)

Lo que se dicen el script de Drive, EX (este backend) y el CRM (el servicio de conversación del
bot) para mandar **un** WhatsApp a quien recibió la invitación por correo y a las 24 horas
todavía no postuló. Repite «Las rutas» de
[la spec](../specs/Done/whatsapp-a-invitados-que-no-postularon.md) (`V97`). Si uno cambia,
cambian los dos, y este documento con ellos.

Hereda del [contrato de las novedades](CONTRATO-NOVEDADES-POR-WHATSAPP.md) la firma, el formato
de los errores del bot y los reintentos. Aquí solo va lo nuevo.

## La idea en una línea

El script de Drive manda el correo de invitación y, justo después, le cuenta a EX a quién invitó.
EX la apunta como **PENDIENTE** y la tacha sola cuando esa persona postula a esa vacante. A las 24
horas, si sigue pendiente y nada lo impide, EX le pide al CRM que le mande la plantilla
`continuar_postulacion`. El CRM le cuenta después a EX si Meta la entregó, la leyó o la rechazó.
**Una invitación recibe como mucho un WhatsApp en toda su vida.**

## La firma

Igual que la del bot (`X-Renaser-Marca`, `X-Renaser-Firma` = HMAC-SHA256 en hexadecimal de
`marca + "." + ruta + "." + cuerpo`, marca de **5 minutos**), con un secreto por puerta:

| Quién llama | A qué ruta | Con qué secreto |
|---|---|---|
| El script de Drive | `POST /api/v1/integraciones/drive/invitaciones` | `INVITACIONES_SECRETO_DESDE_DRIVE` (propio de Drive) |
| El CRM | `POST /api/v1/integraciones/whatsapp/recordatorios/resultado` | `WHATSAPP_SECRETO_DESDE_EL_BOT` (el del bot) |
| EX | `POST /v1/ex/recordatorios` | `WHATSAPP_SECRETO_HACIA_EL_BOT` (el de siempre hacia el bot) |

- La firma del bot **no** abre la ruta de Drive, y la de Drive no abre ninguna del bot: 401 y no
  se escribe nada.
- Sin `INVITACIONES_SECRETO_DESDE_DRIVE`, o si es el mismo que el del bot, la puerta de Drive
  queda cerrada (todo 401).
- La ruta de Drive acepta cuerpos de hasta 1 MB.
- Vectores de prueba con el secreto `un-secreto-de-pruebas-de-32-bytes!!`, la marca `1760000000`
  y el cuerpo `{"telefono":"+51987654321"}`:

  | Ruta | Firma |
  |---|---|
  | `/api/v1/integraciones/drive/invitaciones` | `5aaa9ca780d0e5d6d034e312b6f651aff96f46e5586deaa67ffedbf4e3ac09cf` |
  | `/api/v1/integraciones/whatsapp/recordatorios/resultado` | `19f8b4028fb15733564beec3d6729dc6cb8e4cdd6bd9c8a50f2eb3ff07473618` |
  | `/v1/ex/recordatorios` | `c9437fcf7a78e640a23d4396175bf2e0221bc1e1f0788fa247a5b2150e6eda9a` |

## Drive llama a EX

### `POST /api/v1/integraciones/drive/invitaciones` — a quién se invitó

```json
{ "invitaciones": [
  { "archivoId": "1AbC…", "vacanteId": 29, "nombre": "Ana María Pérez",
    "correo": "ana@correo.pe", "celular": "987 654 321", "plataforma": "INDEED",
    "invitadoEn": "2026-12-02T10:15:00-05:00", "historica": false }
] }
```

| Campo | Regla |
|---|---|
| `archivoId` | Obligatorio, el id del archivo del CV en Drive, de 1 a 200 caracteres |
| `vacanteId` | Obligatorio, un número: el id de una vacante que exista. Si no es un número, se rechaza la tanda entera (ver «Limitaciones conocidas») |
| `nombre` | Obligatorio; se guardan hasta 200 caracteres |
| `correo` | Obligatorio; se guarda en minúsculas y sin espacios, hasta 254 caracteres |
| `celular` | Opcional; se normaliza a E.164 como en el portal. Si no se puede, se guarda vacío y la invitación vale igual (no recibirá WhatsApp: `SIN_CELULAR`) |
| `plataforma` | Opcional: `INDEED`, `BUMERAN` u `OTRA`. Cualquier otra («Computrabajo», por ejemplo) se guarda como `OTRA` y el mensaje dice «una plataforma de empleo» |
| `invitadoEn` | Obligatorio: la hora en que salió el correo, ISO-8601 con zona (`…-05:00` o `…Z`) |
| `historica` | Opcional, booleano: `true` para la carga del historial; queda apuntada y se tacha si postula, pero **nunca** recibe WhatsApp |

- De **1 a 200** invitaciones por llamada. Vacía, con más de 200 o con un JSON que no es este:
  `400 {codigo: "VALIDACION", texto}` y no se apunta ninguna.
- `200 {invitaciones: [{archivoId, estado, codigo?}]}`, una por cada una recibida y en el mismo
  orden. Devuelve **solo el estado**: nunca el nombre, el correo, el celular ni datos de la
  postulación.
- `estado` de una nueva: `PENDIENTE`; `POSTULO` si esa persona ya había postulado a esa vacante
  (por correo o celular); `HISTORICA` si venía marcada; `DESCARTADA` si otra invitación no
  histórica de la misma vacante ya tiene ese celular (dos CV de la misma persona: `DUPLICADA`).
- **Idempotente.** Una que ya estaba (mismo `archivoId`, o mismo correo en la misma vacante) no
  crea otra y responde el estado que tiene ahora. El script puede repetir una tanda sin miedo.
- Una que no vale vuelve con `estado: "RECHAZADA"` y un `codigo`, y **no tumba a las demás**:

  | `codigo` | Cuándo |
  |---|---|
  | `FALTAN_DATOS` | Falta `archivoId`, `vacanteId`, `nombre`, `correo` o `invitadoEn`, o el elemento es `null` |
  | `ARCHIVO_INVALIDO` | `archivoId` de más de 200 caracteres |
  | `CORREO_INVALIDO` | El correo no tiene forma de correo o pasa de 254 caracteres |
  | `FECHA_INVALIDA` | `invitadoEn` no es una hora ISO-8601 con zona |
  | `VACANTE_INEXISTENTE` | La vacante no existe |
  | `NO_SE_PUDO_GUARDAR` | Falló la base; se puede reintentar |

## EX decide

Un barrido cada 5 minutos toma las **PENDIENTE** cuyo correo salió hace 24 horas o más, **las más
antiguas primero**, y para cada una, en este orden:

1. Si ya postuló a esa vacante (correo o celular) → `POSTULO`.
2. Si la vacante ya no acepta postulaciones (el mismo colador que el tablón público: no
   publicada, eliminada, fecha de cierre pasada o empresa suspendida) → `DESCARTADA`
   `VACANTE_CERRADA`. Reabrirla no la reactiva.
3. Sin celular → `DESCARTADA` `SIN_CELULAR`.
4. El celular está en las bajas de WhatsApp → `DESCARTADA` `BAJA`.
5. Su hora de envío (correo + 24 h) quedó atrás más de 72 horas → `DESCARTADA` `VENCIDA`.
6. Fuera del horario (9:00 a 20:00 de Lima) → espera. Lo de la noche sale desde las 9:00.
7. Otra invitación de la misma vacante con ese celular ya entró a la cola, o es más antigua y
   sigue pendiente → `DESCARTADA` `DUPLICADA`.
8. Llegó el tope del día (100 en el día de Lima, contando también las `SIMULADA`) → espera a
   mañana.
9. Si no, entra a la cola: `POR_ENVIAR` con su `recordatorioId` (en `simulacro`, `SIMULADA`).

Los descartes (1–5) ocurren a cualquier hora; solo la entrada a la cola espera al horario y al
tope. Dos barridos a la vez no duplican: cada fila se toma bloqueada sin esperar y el tope y los
duplicados se deciden de uno en uno.

**El tachado.** Cuando alguien postula desde el portal, después del commit, toda invitación de
esa vacante con el correo de la cuenta o el celular de la persona pasa a `POSTULO`, en el estado
que estuviera (también `ENVIADO`, que conserva la hora del WhatsApp para medir si funcionó, y
`HISTORICA`). Coincidir solo por nombre no tacha nada. Si el tachado falla, la postulación no se
cae: el barrido y el envío vuelven a mirarlo. Los correos de reenvío de Indeed
(`…@indeedemail.com`) nunca coinciden con el de la cuenta: para Indeed cuenta el celular.

### Los estados

| Estado | Qué es | Puede pasar a |
|---|---|---|
| `PENDIENTE` | Correo enviado, no ha postulado, aún no toca WhatsApp | `POSTULO`, `POR_ENVIAR`, `SIMULADA`, `DESCARTADA` |
| `POSTULO` | Postuló a esa vacante | Nunca |
| `POR_ENVIAR` | En cola hacia el CRM | `ENVIADO`, `FALLIDO`, `POSTULO` |
| `ENVIADO` | El CRM lo aceptó (202) | `POSTULO` |
| `FALLIDO` | El CRM lo rechazó, no respondió tras los reintentos o venció en la cola | `POSTULO` |
| `SIMULADA` | Se habría enviado (modo `simulacro`) | `POSTULO` |
| `DESCARTADA` | No se le escribe; con `motivo` | `POSTULO` |
| `HISTORICA` | Cargada del historial; nunca se le escribe | `POSTULO` |

Los estados van sin tilde (`POSTULO`, `HISTORICA`), en la base y en las respuestas, aunque la
spec los escriba «POSTULÓ» e «HISTÓRICA».

`motivo` de una `DESCARTADA`: `VACANTE_CERRADA`, `SIN_CELULAR`, `BAJA`, `VENCIDA` o `DUPLICADA`.
De una `FALLIDO`: el `code` que devolvió el CRM (`RECORDATORIO_DISTINTO`, `VALIDACION`…),
`RECHAZADO_POR_EL_CRM` si no traía ninguno, `SIN_RESPUESTA` si se agotaron los reintentos o
`VENCIDA` si pasaron las 72 horas mientras esperaba en la cola. Nada vuelve a `PENDIENTE`.

## EX llama al CRM

### `POST /v1/ex/recordatorios` — mándale la plantilla (lo implementa el CRM)

```json
{ "recordatorioId": "0199d5a2-0000-7000-8000-000000000097", "telefono": "+51987654321",
  "nombre": "Ana", "vacante": "Asistente contable", "vacanteId": 29, "plataforma": "Indeed" }
```

| Campo | Qué es |
|---|---|
| `recordatorioId` | UUID de EX, uno por invitación. Es la clave de idempotencia |
| `telefono` | E.164 con `+` |
| `nombre` | El nombre de pila (la primera palabra; con mayúscula inicial si venía toda en mayúsculas o toda en minúsculas), hasta 60 caracteres |
| `vacante` | El título de la vacante, cortado con «…» a 60 caracteres. Se fija al entrar en la cola: un reintento manda exactamente lo mismo |
| `vacanteId` | El id de la vacante, para el botón |
| `plataforma` | `Indeed`, `Bumeran` o, si no se conoce, «una plataforma de empleo», para que la frase siga siendo cierta |

- `202` → aceptado: `ENVIADO`. El mismo `recordatorioId` con el mismo contenido vuelve a dar
  `202` **sin enviar otra vez**; con otro contenido, `409` con `code: "RECORDATORIO_DISTINTO"`.
- Los errores van en el formato de siempre del bot (`{code, message}`). Un `5xx`, `429`, `401`
  o una caída de red se reintentan con la misma clave y espera creciente (30 s, 2 min, 8 min,
  32 min; `app.whatsapp.maximo-de-intentos`, 5 en total). Cualquier otro `4xx`, o una respuesta
  que no sea `202`, es definitivo: `FALLIDO` con su código.
- Justo antes de cada intento, EX comprueba **una última vez** que no haya postulado. Solo se
  manda en modo `real` y dentro del horario; la cola la vacía el mismo sondeo de los avisos del
  bot (`app.whatsapp.sondeo-ms`).
- **La plantilla.** El CRM manda `continuar_postulacion` (aprobada en Meta el 02/12/2026,
  Utility, `es`): cuerpo `{{1}}` = `nombre`, `{{2}}` = `vacante`, `{{3}}` = `plataforma`; botón
  URL «Completar postulación» = `…/vacantes/{{1}}` con `vacanteId`. Es la página pública de la
  vacante, **sin token**: ningún mensaje automático lleva `/acceso?token=`. El texto dice «si ya
  postulaste, ignora este mensaje» y ofrece BAJA.
- **La base legal.** La persona postuló por una plataforma de empleo y el mensaje lo dice; es un
  aviso de utilidad sobre su propia postulación, una sola vez. El CRM registra ese origen como la
  autorización del envío.

## El CRM llama a EX

### `POST /api/v1/integraciones/whatsapp/recordatorios/resultado` — cómo terminó en Meta

```json
{ "recordatorioId": "0199d5a2-0000-7000-8000-000000000097", "resultado": "LEIDO",
  "codigo": null, "en": "2026-12-03T15:02:11Z" }
```

- `resultado`: `ENTREGADO`, `LEIDO` o `RECHAZADO`. `codigo` es opcional (el error de Meta de un
  rechazo; se guardan hasta 100 caracteres). `en` es ISO-8601 con zona.
- `204`. Un `recordatorioId` que EX no conoce **también** da `204`, para que el CRM no reintente.
- Solo se guarda; no cambia el estado de la invitación. Uno más viejo que llega tarde no pisa
  al último.
- Sin `recordatorioId`, con otro `resultado`, sin `en` o con un JSON que no es este:
  `400 {codigo: "VALIDACION", texto}`. Un `recordatorioId` que no es un UUID cuenta como
  desconocido: `204`.

## El interruptor

`INVITACIONES_WHATSAPP_MODO` (`app.invitaciones.whatsapp.modo`):

- `apagado` (por defecto en todo entorno): se apuntan y se tachan invitaciones, pero el barrido
  no mueve nada.
- `simulacro`: el barrido decide igual y deja `SIMULADA` con la hora en que habría entrado a la
  cola (`encolada_en`). No llama al CRM. Sirve para revisar la lista antes de encender.
- `real`: envía. Si el bot está en `apagado` (`WHATSAPP_MODO`), cuenta como `apagado`; con el
  bot en `falso`, los recordatorios van al bot falso y no sale nada de verdad.

Un valor que no es ninguno de los tres cuenta como `apagado`.

## El bot falso

Con `WHATSAPP_MODO=falso`, `POST /v1/ex/recordatorios` contesta como el CRM de verdad: `400
validacion` si falta un campo o se pasa de largo, `409 RECORDATORIO_DISTINTO` si el mismo
`recordatorioId` llega con otro contenido, y apunta cada llamada aceptada (tipo `RECORDATORIO`) en
el registro de ese número (`GET /api/v1/integraciones/whatsapp/falso/registro?telefono=…`). El
mando `…/falso/caido` también lo hace contestar como caído.

## Los datos

- La tabla `invitacion_drive` (`V97`). Únicas: (vacante, archivo) y (vacante, correo).
- El **borrado de datos** de una persona se lleva sus invitaciones: las de sus postulaciones, las
  de su correo y las de su celular.
- **Retención:** el barrido borra las invitaciones de vacantes cerradas (o eliminadas) hace más de
  90 días (`app.invitaciones.dias-de-retencion`). Una vacante reabierta conserva las suyas.
- No cambia ninguna pantalla del portal ni del panel; las cifras por vacante se consultan en la
  base hasta su spec.

## Configuración de EX

| Variable / propiedad | Qué es | Por defecto |
|---|---|---|
| `INVITACIONES_WHATSAPP_MODO` | `apagado`, `simulacro` o `real` | `apagado` |
| `INVITACIONES_SECRETO_DESDE_DRIVE` | Con lo que firma el script de Drive; distinto del del bot | (vacío: todo 401) |
| `app.invitaciones.whatsapp.hora-de-inicio` / `hora-de-fin` | El horario de envío, en horas enteras | `9` / `20` |
| `app.invitaciones.whatsapp.zona-horaria` | La zona del horario y del día del tope | `America/Lima` |
| `app.invitaciones.whatsapp.tope-diario` | Cuántas entran a la cola por día | `100` |
| `app.invitaciones.whatsapp.horas-de-espera` | Desde el correo hasta el WhatsApp | `24` |
| `app.invitaciones.whatsapp.horas-de-vencimiento` | Cuánto puede esperar tras su hora de envío | `72` |
| `app.invitaciones.whatsapp.barrido-ms` | Cada cuánto corre el barrido | `300000` (5 min) |
| `app.invitaciones.dias-de-retencion` | Días tras el cierre de la vacante | `90` |

Hacia el CRM se usan `WHATSAPP_URL_SERVICIO` y `WHATSAPP_SECRETO_HACIA_EL_BOT`, y desde el CRM
`WHATSAPP_SECRETO_DESDE_EL_BOT`, los del [contrato de las novedades](CONTRATO-NOVEDADES-POR-WHATSAPP.md#configuración-de-ex).
Los secretos van en las variables del despliegue, nunca en el repositorio.

## Limitaciones conocidas

- **Un reintento pendiente al cerrar el horario sale al día siguiente fuera del tope.** El tope
  cuenta el día en que la invitación entró a la cola (`encolada_en`), no el día en que sale. Si el
  CRM falla por la tarde y un reintento queda pendiente a las 20:00, sale al día siguiente desde las
  9:00 y se suma a las 100 nuevas de ese día. Solo pasa cuando el CRM falló la tarde anterior.
- **Un dato del tipo equivocado rechaza la tanda entera.** Un `vacanteId` que no es un número, o un
  `historica` que no es booleano, hace que EX no pueda leer el cuerpo: `400 VALIDACION` y no se
  apunta ninguna de la tanda. Los valores inválidos del tipo correcto (un correo mal formado, una
  vacante que no existe) sí vuelven `RECHAZADA` de una en una. El script de Drive tiene que mandar
  `vacanteId` como número.

## Lo que no está en este contrato

- **El CRM**: la ruta `/v1/ex/recordatorios`, el envío de la plantilla y el aviso del resultado.
- **El script de Drive**: llamar a la ruta tras cada correo y cargar el historial (unas 1260
  filas, en tandas de hasta 200 con `historica: true`). El secreto va en las propiedades del
  script.
- **El panel**: ver por vacante cuántos se invitaron, postularon y recibieron WhatsApp.

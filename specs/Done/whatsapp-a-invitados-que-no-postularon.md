# WhatsApp a los invitados que no postularon
Estado: TERMINADO

Crear, completar o revisar esta spec no autoriza su implementación. Solo el usuario
puede habilitar la versión revisada mediante `/harness ready <ruta-spec>` y la
confirmación `LISTA PARA IMPLEMENTAR <código>` que devuelve el controlador.
El controlador cambia el estado; no marcarla lista manualmente. Esta autorización
no inicia un trabajo ni sustituye la aprobación de la entrega después del QA.
Antes de iniciar un trabajo, si se modifica una spec ya autorizada, devolverla a
borrador con `spec-draft` y solicitar una nueva autorización.

Escrita el 02/12/2026 contra `origin/main` del backend `d3047f7` (#152, migraciones hasta la
V95). Reserva la **V97** (la V96 es del video de la empresa).

## Objetivo

Quien recibió la invitación por correo y a las 24 horas **todavía no postuló** a esa vacante
recibe **un solo WhatsApp** (plantilla `continuar_postulacion`) para que termine. Quien ya
postuló no recibe nada.

Hoy el correo sale desde el script de Drive y nadie sabe quién terminó postulando: eso solo lo
sabe EX. Con esta spec **EX guarda la lista de invitados, la tacha sola con cada postulación y
decide a quién escribir**. El CRM solo envía.

| Pieza | Única responsabilidad |
|---|---|
| Script de Drive | Leer el CV, mandar el correo y avisar a EX de cada invitación |
| **EX (esta spec)** | Guardar la invitación, tacharla cuando la persona postula, decidir a las 24 h y pedir el envío |
| CRM | Enviar la plantilla y contarle a EX cómo terminó (fuera de esta spec) |

## Flujo principal

### 1. Llega una invitación

1. Alguien sube un CV a la subcarpeta de su vacante en Drive. El script lo lee y manda el
   correo de invitación (como hoy).
2. Justo después, el script llama a EX con: id del archivo de Drive, vacante, nombre, correo,
   celular (si lo encontró y es fiable), plataforma (`INDEED`, `BUMERAN`, `OTRA`) y la hora en
   que salió el correo.
3. EX la apunta como **PENDIENTE**. Si ya tenía esa misma invitación (mismo archivo, o mismo
   correo en la misma vacante), no crea otra y responde lo que ya tiene.
4. Antes de apuntarla, EX mira si esa persona **ya postuló** a esa vacante (por correo o
   celular). Si es así, queda directamente **POSTULÓ**.

### 2. Alguien postula

1. Una persona postula a la vacante 29 desde el portal.
2. Después del commit de la postulación, EX busca invitaciones **PENDIENTE** de la vacante 29
   cuyo correo coincida con el de la cuenta, o cuyo celular coincida con el de la persona.
3. Las encontradas pasan a **POSTULÓ**, con la postulación y la hora. Si ya se le había mandado
   el WhatsApp, también pasan a POSTULÓ y conservan la hora del WhatsApp (así se mide si
   funcionó).
4. Si este paso falla, la postulación **no** se cae: el barrido del punto 3 vuelve a comprobar
   antes de enviar.

### 3. A las 24 horas

Un barrido cada 5 minutos toma las invitaciones **PENDIENTE** cuyo correo salió hace 24 horas o
más y, una por una:

1. **Vuelve a comprobar** si ya postuló (correo o celular, misma vacante). Si sí → POSTULÓ.
2. Si la vacante ya **no acepta postulaciones** (mismo colador que el tablón público: cerrada,
   archivada, eliminada, fecha de cierre pasada o empresa suspendida) → **DESCARTADA**, motivo
   `VACANTE_CERRADA`.
3. Sin celular válido → DESCARTADA, `SIN_CELULAR`.
4. El celular está en las **bajas de WhatsApp** → DESCARTADA, `BAJA`.
5. Fuera del **horario de envío** (por defecto 9:00 a 20:00 de Lima) → se queda pendiente para
   el siguiente barrido dentro del horario. Lo que se juntó de noche (p. ej. una invitación de las
   23:00 del día anterior que cumplió sus 24 h a las 23:00) sale en el primer barrido desde las 9:00.
6. Si ya se llegó al **tope diario** (por defecto 100 por día, en hora de Lima) → se queda para
   mañana. El barrido toma siempre **las más antiguas primero**, así que lo acumulado de la noche
   pasa antes que lo nuevo y nada se queda atrás indefinidamente (hasta las 72 h del punto 7).
7. Si su hora de envío pasó hace más de **72 horas** sin poder enviarse (EX o el CRM caídos
   varios días) → DESCARTADA, `VENCIDA`. Un WhatsApp de «continúa tu postulación» a los cinco
   días ya no sirve.
8. Si pasa todo → **POR_ENVIAR**, y entra a la cola hacia el CRM.

### 4. La cola hacia el CRM

1. EX manda cada POR_ENVIAR al CRM con el mismo mecanismo que ya usa para los avisos del bot:
   su propia transacción, la fila bloqueada sin esperar, reintentos con espera creciente y un
   identificador (`recordatorioId`) para que el CRM nunca envíe dos veces el mismo.
2. Justo antes de cada envío, EX comprueba **una última vez** que no haya postulado.
3. El CRM responde 202 → **ENVIADO**. Un 4xx definitivo → **FALLIDO** con el código. Agotados
   los reintentos → FALLIDO.
4. El CRM avisa después el resultado de Meta (entregado, leído, rechazado) a una ruta de EX.
   Solo se guarda; no cambia nada más.

**Una invitación recibe como mucho un WhatsApp en toda su vida.** Nada la devuelve a PENDIENTE.

### 5. El interruptor

`app.invitaciones.whatsapp.modo`:

- `apagado` (por defecto en todo entorno): se apuntan y se tachan invitaciones, pero el barrido
  no pasa nada a la cola.
- `simulacro`: el barrido decide igual y deja la invitación en **SIMULADA** con la hora en que
  se habría enviado. No llama al CRM. Sirve para revisar la lista antes de encender.
- `real`: envía.

Si el modo es `real` pero el bot está en modo `apagado` o `falso` (`app.whatsapp.modo`), no se
envía nada de verdad.

### 6. Las invitaciones que ya existen (historial)

La hoja «Invitaciones desde Drive» tiene unas 1260 filas. Se pueden cargar a EX con la misma
ruta en tandas, marcadas como **históricas**: quedan apuntadas y se tachan si postulan, pero
**nunca** reciben WhatsApp, aunque tengan menos de 24 horas.

## Estados de una invitación

| Estado | Significa | Sale de ahí |
|---|---|---|
| PENDIENTE | Correo enviado, no ha postulado, aún no toca WhatsApp | POSTULÓ, POR_ENVIAR, SIMULADA, DESCARTADA |
| POSTULÓ | Postuló a esa vacante | Nunca |
| POR_ENVIAR | En cola hacia el CRM | ENVIADO, FALLIDO, POSTULÓ |
| ENVIADO | El CRM lo aceptó | POSTULÓ (si postula después) |
| FALLIDO | El CRM lo rechazó o no respondió tras los reintentos | POSTULÓ |
| SIMULADA | Se habría enviado (modo simulacro) | POSTULÓ |
| DESCARTADA | No se le escribe; con motivo | POSTULÓ |
| HISTÓRICA | Cargada del historial; nunca se le escribe | POSTULÓ |

## Las rutas

### Desde Drive: `POST /api/v1/integraciones/drive/invitaciones`

- Firmada con HMAC como las del bot (`X-Renaser-Marca`, `X-Renaser-Firma`, marca de 5
  minutos), pero con **su propio secreto** `app.invitaciones.secreto-desde-drive`. La firma del
  bot no abre esta ruta y la de Drive no abre las del bot.
- Cuerpo: `{ invitaciones: [ { archivoId, vacanteId, nombre, correo, celular?, plataforma?,
  invitadoEn, historica? } ] }`, de 1 a 200 por llamada.
- Respuesta 200: por cada una, `{ archivoId, estado }`. Devuelve **solo el estado**, nunca datos
  de la persona ni de su postulación.
- Una invitación que no vale (vacante inexistente, correo mal formado) devuelve su
  `estado: "RECHAZADA"` con un código, y no tumba a las demás de la tanda.
- El celular se normaliza con `Celular.comoE164`. Si no se puede, se guarda vacío; la invitación
  vale igual.
- El correo se guarda en minúsculas y sin espacios.

### Desde el CRM: `POST /api/v1/integraciones/whatsapp/recordatorios/resultado`

- Firmada con el secreto del bot.
- Cuerpo: `{ recordatorioId, resultado: ENTREGADO | LEIDO | RECHAZADO, codigo?, en }`.
- 204. Un `recordatorioId` desconocido también da 204, para que el CRM no reintente.

### Hacia el CRM: `POST /v1/ex/recordatorios` (contrato; lo implementa el CRM)

- Firmada con `secretoHaciaElBot`, como las demás `/v1/ex/…`.
- Cuerpo: `{ recordatorioId, telefono, nombre, vacante, vacanteId, plataforma }`.
- 202 → aceptado. 409 `RECORDATORIO_DISTINTO` si llega el mismo id con otro contenido.
- El CRM lo manda con la plantilla `continuar_postulacion` (aprobada en Meta el 02/12/2026, Utility,
  `es`): cuerpo `{{1}}` = `nombre` (nombre de pila), `{{2}}` = `vacante` (título), `{{3}}` =
  `plataforma` («Computrabajo», «Indeed»…); botón URL «Completar postulación» =
  `…/vacantes/{{1}}` con `vacanteId`. Es la página pública de la vacante, **sin token** (ningún
  mensaje automático lleva `/acceso?token=`).
- Sin `plataforma` conocida, EX manda «una plataforma de empleo» para que la frase siga siendo cierta.
- Este contrato se documenta en `docs/` junto al de las novedades.

## Criterios de aceptación

1. Una invitación nueva queda PENDIENTE; repetirla con el mismo archivo o con el mismo correo en
   la misma vacante no crea otra.
2. Si la persona ya había postulado a esa vacante, la invitación entra como POSTULÓ.
3. Al postular, toda invitación PENDIENTE, POR_ENVIAR, ENVIADO, FALLIDO, SIMULADA o DESCARTADA de
   esa vacante con el mismo correo o celular pasa a POSTULÓ. Una de otra vacante no cambia.
4. Coincidir solo por nombre no tacha nada.
5. Una invitación con menos de 24 horas nunca pasa a la cola.
6. Con modo `apagado` nada pasa a la cola; con `simulacro` queda SIMULADA y no se llama al CRM.
7. Vacante cerrada, sin celular, número dado de baja o más de 72 horas tarde dan DESCARTADA con su
   motivo.
8. Fuera del horario o con el tope diario cumplido, la invitación espera y sale en el siguiente
   barrido válido; lo acumulado de la noche sale desde las 9:00, más antiguas primero, y el día
   no pasa de 100 envíos.
9. Una invitación nunca genera dos envíos, aunque dos barridos corran a la vez o EX se reinicie a
   mitad del envío.
10. Si la persona postula entre que la invitación entra a la cola y su envío, no se envía.
11. Las históricas nunca pasan a la cola.
12. Sin firma, con firma mala, con la firma del bot en la ruta de Drive o con la de Drive en las
    del bot: 401 y no se escribe nada.
13. Ninguna respuesta de las rutas nuevas devuelve nombre, correo, celular ni datos de la
    postulación.
14. Si el CRM está caído, las invitaciones esperan con reintentos y la postulación del portal
    sigue funcionando igual.

## Casos límite y errores

- **Correos de reenvío de Indeed** (`…@indeedemail.com`): nunca coinciden con el correo de la
  cuenta, así que para Indeed el tachado depende del celular. Es esperado.
- **Dos invitaciones con el mismo celular** en la misma vacante (dos CV de la misma persona con
  distinto correo): la segunda queda DESCARTADA, `DUPLICADA`, para que no reciba dos WhatsApp.
- **Postula con otro correo y otro celular**: no se reconoce y puede recibir el WhatsApp. El
  texto de la plantilla debe decir «si ya postulaste, ignora este mensaje».
- **La vacante se reabre** después de DESCARTADA por cierre: no se reactiva.
- **Borrado de datos de la persona**: sus invitaciones también se borran.
- **Retención**: las invitaciones se borran 90 días después del cierre de su vacante.

## Datos y compatibilidad

- **V97**: una tabla de invitaciones con vacante, organización, archivo de Drive, nombre, correo,
  celular, plataforma, invitada en, estado, motivo, postulación, hora en que postuló, datos del
  envío (recordatorioId, intentos, próximo intento, enviado en, resultado del CRM, último error),
  si es histórica y fechas de creación. Únicos: (vacante, archivo) y (vacante, correo). Índices
  para buscar por (vacante, correo), (vacante, celular) y por (estado, invitada en).
- Configuración nueva en `app.invitaciones`: secreto desde Drive, modo, horario, tope diario,
  horas de espera (24) y horas de vencimiento (72). Los secretos van en las variables del
  despliegue, nunca en el repositorio.
- No cambia ninguna pantalla del portal ni del panel.

## Verificación

- Pruebas unitarias del barrido (cada motivo de descarte, horario, tope, 24 h, 72 h, históricas).
- Pruebas de integración: firma de Drive y del bot cruzadas, idempotencia, tachado al postular
  por correo y por celular, otra vacante no se tacha, dos barridos a la vez no duplican.
- El bot falso (`app.whatsapp.modo: falso`) registra los recordatorios para comprobar el envío y
  los reintentos.

## Fuera de esta spec

- **El CRM**: la ruta `/v1/ex/recordatorios`, el envío de la plantilla y el aviso de resultado.
- **El script de Drive**: llamar a la ruta nueva tras cada correo y cargar el historial. El
  secreto lo pone el usuario en las propiedades del script.
- **El panel**: ver por vacante cuántos se invitaron, postularon y recibieron WhatsApp. Va en una
  spec aparte; mientras tanto se consulta en la base.

## Dependencias y dudas

- ~~Aprobación de `continuar_postulacion` en Meta~~: aprobada el 02/12/2026. Falta confirmar el
  método de pago de la cuenta de WhatsApp.
- EX y el CRM levantados para la prueba real.
- **Decidido el 02/12/2026:** tope diario **100** (el número tiene el nivel de Meta de 250
  personas distintas al día, compartido con los avisos de prueba y avance y con los eventos),
  horario **9:00–20:00** de Lima con lo de la noche saliendo a las 9:00, y la base legal descrita
  abajo.
- **Base legal (decidida):** la persona postuló por una plataforma de empleo y el mensaje lo dice
  («enviada por {plataforma}»); es un aviso de utilidad sobre su propia postulación, una sola vez,
  con la opción BAJA. Los términos de EX los acepta o rechaza al entrar al portal. El CRM debe
  registrar ese origen como la autorización del envío (su política exige una con evidencia).

# Avisos por WhatsApp con un interruptor, sin tener que escribir primero
Estado: TERMINADO

## Objetivo
Que el postulante active sus avisos por WhatsApp con un solo clic en el portal, sin tener que
mandar antes un mensaje al bot. Hoy casi nadie termina de activarlos: de unas 150 personas que
pulsaron «activar», solo 25 los tienen funcionando (08/12/2026). Las demás se quedaron esperando a
que escribieran desde su celular, y el plazo de ese paso venció.

## Contexto
- Comportamiento actual (V92, spec [novedades-por-whatsapp](novedades-por-whatsapp.md)):
  - El interruptor de «Ajustes de avisos» (la tuerca de la campana del portal) tiene dos caminos
    (`InterruptorWhatsapp`):
    - **Número comprobado** (esa cuenta ya escribió alguna vez al bot desde ese número): un clic. EX
      pide al bot `POST /v1/ex/vinculaciones` con motivo `ACTIVACION`; el bot vincula sus procesos
      vivos, levanta su BAJA si la tenía y manda la plantilla `avisos_activados`.
    - **Número sin comprobar**: EX «anuncia» el número para cada proceso vivo (vínculo `PENDIENTE`
      con caducidad) y el portal abre el chat del bot (`wa.me`). Solo queda activo cuando la persona
      escribe desde ese número. Si no escribe antes de que caduque el anuncio, no queda nada.
  - El bot responde `404 SIN_CONVERSACION` a una vinculación de un número que nunca le escribió
    (CRM, `conversation-service`, `dominio/postulantes.py`, `vincular`).
  - Un vínculo `PENDIENTE` no recibe ningún aviso: `AvisosPorWhatsapp` solo encola para vínculos
    `ACTIVO`. Quien se quedó esperando recibe sus novedades solo por correo y campana.
  - El bot entra en su modo postulante (menú «Mi proceso», «Sobre la vacante», «Etapas del
    proceso»…) solo para números con vínculos activos. Un número sin vínculos se atiende como un
    contacto general del CRM.
- Datos de producción al 08/12/2026: 25 personas con WhatsApp `ACTIVO`, 123 con vínculos
  `PENDIENTE` (116 ya caducados) y 7 con `REVOCADO`.
- Pantallas o procesos afectados: «Ajustes de avisos» del portal y el paso 3 de su guía de la
  primera vez (Frontend-EX, `src/ui/notificaciones/Ajustes.tsx` y `Guia.tsx`); el interruptor en EX
  (`InterruptorWhatsappImpl`); la vinculación del bot (repo Renaser/crm, spec propia, ver
  «Dependencias»).
- Plantillas de Meta: `avisos_activados` está **APROBADA** («Hola {{1}}, listo: te avisaremos por
  aquí de tus procesos de selección y puedes escribirnos si tienes dudas. Responde BAJA para dejar
  de recibir estos mensajes.»).

## Alcance
- Incluye:
  - Encender el interruptor activa los avisos **siempre con un clic**, esté el número comprobado o
    no. Es el consentimiento: se sigue firmando `WHATSAPP_CUENTA` como hoy.
  - Desaparece el camino por mensaje: el portal deja de abrir el chat al activar y dejan de existir
    los estados «Te abrimos WhatsApp. Envía el mensaje…» (`ESPERANDO`) y «No nos llegó tu mensaje»
    (`NO_LLEGO`). El interruptor solo enciende o apaga.
  - Sin camino de respaldo: si el bot contesta `404 SIN_CONVERSACION` (o cualquier error), es un
    fallo de activación como los demás.
  - Un apartado **«¿Tienes dudas?»**, separado del interruptor, que aparece **solo con WhatsApp
    encendido**, con un enlace `wa.me` al número del bot.
  - Con el interruptor encendido, el número al que llegan los avisos y «Cambiar número», que lleva al
    celular de «Mi cuenta» como hoy.
  - Las personas con vínculos `PENDIENTE` (las 123) pasan a verlo **apagado**, sin activarlas de
    oficio.
  - Un despliegue coordinado con el bot, con WhatsApp en pausa mientras dura (ver «Datos y
    compatibilidad»).
- Queda fuera:
  - El cambio del bot: va en su propia spec del CRM (ver «Dependencias»).
  - Activar de oficio a quien tenía vínculos `PENDIENTE` o avisarle por correo.
  - Detectar que el número no tiene WhatsApp a partir del estado de entrega de Meta.
  - Cambiar qué avisos salen o sus plantillas.
  - Lo que el bot responde a un número que le escribe sin tener los avisos activados.
  - El flujo de invitados del Drive (`continuar_postulacion`).

## Comportamiento esperado
1. El postulante abre «Ajustes de avisos» y enciende «Avisos por WhatsApp».
2. EX firma su consentimiento `WHATSAPP_CUENTA` (una vez por persona y versión) y pide al bot la
   vinculación `ACTIVACION` de todos sus procesos vivos con su número.
3. El bot vincula esos procesos, levanta la BAJA del número si la tenía y le manda
   `avisos_activados` (como plantilla, o como texto si la ventana de 24 h está abierta). Como mucho
   una confirmación cada 24 h por número.
4. El portal muestra el interruptor encendido, debajo «Te llegan al +51 …» con «Cambiar número», y
   «Te mandamos un WhatsApp para confirmarlo» solo si el bot dice que la envió. Aparece «¿Tienes
   dudas?». No abre ningún chat.
5. Desde ahí, cada aviso «te toca» (`prueba_disponible_postulante`, `avance_postulacion`) le llega
   por WhatsApp como a los que ya estaban activos. Sus postulaciones nuevas se vinculan solas, como
   hoy (`alPostular`), sin otra confirmación.
6. **Sin procesos vivos** al encender: queda encendido (la preferencia de la cuenta) y no se envía
   nada. En su próxima postulación se vincula sola; si el bot nunca había hablado con ese número, su
   primer mensaje es `avisos_activados` y después llegan sus avisos. Regla general: **el primer
   mensaje a un número nuevo siempre es la confirmación** (lo garantiza el bot, ver su spec).
7. Apagarlo funciona como hoy: cierra sus vínculos con `DEJAR_DE_RECIBIR` y se lo dice al bot.
8. «¿Tienes dudas?» («Escríbenos por WhatsApp» y el botón «Abrir chat») abre el chat del bot con el
   texto prellenado «Hola, tengo una duda sobre mi postulación». Escribir ahí no cambia el
   interruptor. Como el número ya está vinculado, el bot le atiende en su modo postulante.
9. Si el bot falla o no contesta al activar: no cambia nada (ni BAJA, ni vínculos, ni preferencia),
   el portal dice «No pudimos activarlo. Vuelve a intentarlo en un momento.» y el interruptor vuelve
   a apagado.
10. El paso 3 de la guía de la primera vez («Activar WhatsApp») hace lo mismo que el interruptor: un
    clic, sin abrir el chat.

## Referencia visual
- Maqueta o Artifact: lienzo «Avisos por WhatsApp con un interruptor»,
  https://claude.ai/artifact/Nej6CYFgH1X841p4KZXXD4 (privado del usuario). Tableros: «Ajustes de
  avisos (pruébalo)» interactivo, «Móvil 390×844», «Los seis estados, escritorio», «El flujo» y
  «Casos de prueba».
- Versión aprobada: 09/12/2026, versión del lienzo `1796833989-27f2`.
- Capturas locales aprobadas: no hay; el lienzo exige sesión del usuario. Los estados se describen
  abajo con sus textos exactos para que QA pueda comparar sin él.
- Pantallas y estados relevantes de la fila de WhatsApp:
  - **Apagado**: interruptor gris; debajo el texto de consentimiento actual («Al activarlo aceptas
    recibir por WhatsApp las novedades de tus procesos. Escribe BAJA cuando quieras dejarlo.»). Sin
    «¿Tienes dudas?».
  - **Activando**: interruptor encendido, atenuado y deshabilitado; «Activando…».
  - **Recién activado**: interruptor verde; «Te mandamos un WhatsApp para confirmarlo.» en verde; un
    recuadro con «Te llegan al **+51 987 654 321**» y el enlace «Cambiar número»; aparece «¿Tienes
    dudas?».
  - **Encendido** (otro día, o encendido sin procesos vivos): igual que el anterior sin la línea de
    confirmación.
  - **Error del bot**: interruptor apagado; «No pudimos activarlo. Vuelve a intentarlo en un
    momento.» en rojo. Sin «¿Tienes dudas?».
  - **Sin celular**: sin interruptor; el campo y «Guardar» como hoy.
  - «¿Tienes dudas?»: bloque propio bajo las tres filas de canales, fondo índigo muy claro, título
    «¿Tienes dudas?», línea «Escríbenos por WhatsApp.» y botón con borde índigo «Abrir chat ↗».
  - Se quita la línea final «Te avisamos cuando cambia tu proceso o cuando te toca hacer algo. Nunca
    publicidad.».
- Escritorio y móvil: ventana de 480 px en 1280×800; hoja inferior con su asa y la flecha «Volver a
  tus avisos» en 390×844.
- Diseño existente: el del portal («El cielo despejado», índigo `#615FFF`; la excepción verde del
  interruptor de WhatsApp), sin textos de ayuda bajo los campos (solo etiquetas, chips y errores).
- Fidelidad requerida: interruptor y «¿Tienes dudas?» separados; «¿Tienes dudas?» solo con WhatsApp
  encendido; el número visible con el interruptor encendido; ningún chat al activar. Puede
  adaptarse: disposición exacta, espaciados y textos secundarios no citados aquí.

## Criterios de aceptación
Activar:
- AC-01: Dada una persona con procesos vivos y un número que **nunca** escribió al bot, cuando
  enciende el interruptor, entonces sus procesos vivos quedan con vínculo `ACTIVO`, el interruptor
  queda encendido con su número y «Te mandamos un WhatsApp para confirmarlo», y el bot encola
  `avisos_activados`; el portal no abre ningún chat.
- AC-02: Dada una persona con el número ya comprobado, cuando enciende el interruptor, entonces el
  resultado es el mismo que en AC-01.
- AC-03: Dada una persona activada por AC-01, cuando una de sus postulaciones pasa a la prueba,
  entonces se encola el aviso `PRUEBA_DISPONIBLE` por WhatsApp, igual que para cualquier activo.
- AC-04: Dada una persona activada, cuando postula a otra vacante, entonces la postulación nueva
  queda vinculada sola y no recibe otra confirmación.
- AC-05: Dado un número con BAJA, cuando la persona enciende el interruptor, entonces la BAJA se
  levanta y recibe `avisos_activados`.
- AC-06: Dado un doble clic o dos pestañas, cuando se enciende a la vez, entonces hay una sola
  activación y una sola confirmación.
- AC-07: Dada una persona que recibió la confirmación hace menos de 24 h, cuando apaga y vuelve a
  encender, entonces queda encendido sin otra confirmación.

Apagar:
- AC-08: Dada una persona con el interruptor encendido, cuando lo apaga, entonces sus vínculos se
  cierran con `DEJAR_DE_RECIBIR`, deja de recibir WhatsApp y el correo y la campana siguen.
- AC-09: Dada una persona activa, cuando responde BAJA en el chat, entonces al abrir los ajustes ve
  el interruptor apagado con «Lo apagaste escribiendo BAJA», como hoy.

Sin procesos vivos:
- AC-10: Dada una persona sin procesos vivos, cuando enciende el interruptor, entonces queda
  encendido con su número, sin «Te mandamos un WhatsApp» y sin enviar ningún mensaje.
- AC-11: Dada la persona de AC-10 con un número que el bot no conoce, cuando postula a una vacante,
  entonces su postulación queda vinculada y el bot le manda primero `avisos_activados`; ningún aviso
  de etapa sale antes de la confirmación.
- AC-12: Dada la persona de AC-10 con un número que ya hablaba con el bot, cuando postula, entonces
  queda vinculada como hoy, sin confirmación.

Quien se quedó esperando (vínculos `PENDIENTE`):
- AC-13: Dada una persona con vínculos `PENDIENTE` (caducados o no) antes del despliegue, cuando abre
  los ajustes después, entonces ve el interruptor apagado con el texto normal, sin «No nos llegó tu
  mensaje» ni «Envía el mensaje para terminar».
- AC-14: Dada esa persona sin tocar nada, cuando avanza de etapa, entonces le llegan correo y
  campana y ningún WhatsApp.
- AC-15: Dada esa persona, cuando enciende el interruptor, entonces sigue el flujo de AC-01.

Errores:
- AC-16: Dado el bot caído, con error o respondiendo `404 SIN_CONVERSACION`, cuando la persona
  enciende el interruptor, entonces no cambia nada en EX ni en el bot y el portal muestra «No
  pudimos activarlo. Vuelve a intentarlo en un momento.» con el interruptor apagado.
- AC-17: Dada una persona sin celular, cuando abre los ajustes, entonces la fila pide el número y,
  al guardarlo, aparece el interruptor apagado.
- AC-18: Dada una persona con el interruptor encendido, cuando pulsa «Cambiar número», entonces
  llega al celular de «Mi cuenta».
- AC-19: Dada una persona con una postulación cerrada (`PROCESO_TERMINADO`, `BORRADO_DATOS`), cuando
  enciende, entonces solo se vinculan sus procesos vivos y la cerrada no se reabre.

«¿Tienes dudas?»:
- AC-20: Dada una persona con WhatsApp encendido, cuando pulsa «Abrir chat», entonces se abre el chat
  del bot (`wa.me`) con «Hola, tengo una duda sobre mi postulación» y el interruptor no cambia.
- AC-21: Dada una persona con WhatsApp apagado (o activando, con error o sin celular), cuando abre los
  ajustes, entonces no aparece «¿Tienes dudas?».

Despliegue y pantallas:
- AC-22: Dada la pausa puesta (`whatsapp_novedades_activo` apagado), cuando una persona abre los
  ajustes, entonces no aparece la fila de WhatsApp y correo y campana siguen.
- AC-23: Dados el bot y EX nuevos y la pausa quitada, cuando una persona hace AC-01 de punta a punta
  en producción, entonces funciona igual que en las pruebas.
- AC-24: Dados 1280×800 y 390×844, cuando se abre «Ajustes de avisos» en cada estado de «Referencia
  visual», entonces cumple la maqueta aprobada.
- AC-25: Dada la guía de la primera vez, cuando pulsa «Activar WhatsApp» en su paso 3, entonces activa
  con un clic como el interruptor y no abre ningún chat.

## Casos límite y errores
- Sin celular en la cuenta: 409 como hoy, con el acceso para agregarlo.
- Número que no tiene WhatsApp o que no es de la persona: el bot manda la plantilla y Meta no la
  entrega, o la recibe otra persona. La plantilla ya ofrece BAJA y el número visible ayuda a detectar
  el error. Detectar el «no entregado» desde los estados de Meta queda para después.
- Doble clic o dos pestañas: la fila de preferencias sigue bloqueada mientras dura la activación; la
  vinculación del bot es idempotente por teléfono y postulación.
- Postulación cerrada (`PROCESO_TERMINADO`, `BORRADO_DATOS`): no se reabre.
- Límite de confirmaciones: como mucho una `avisos_activados` cada 24 h por número.
- `alPostular` con el bot caído: el vínculo de la postulación nueva se queda pendiente y lo reintenta
  el sondeo de siempre; no debe hacer que el portal muestre ningún estado de espera.
- Calidad del número ante Meta: si muchos destinatarios marcan la plantilla como spam, baja la
  calificación. Vigilarla en las primeras semanas.

## Datos y compatibilidad
- Información que debe guardarse: lo de hoy (consentimiento, vínculos, preferencia de la cuenta).
- Registros existentes: una migración de datos **V100** cierra los vínculos `PENDIENTE` anunciados
  desde el portal (las 123 personas, caducados o no) como `REVOCADO`, con un motivo de cierre que
  diga que caducaron sin mensaje, y deja su preferencia de WhatsApp apagada. No se les envía nada.
  No toca a quien tenga algún vínculo `ACTIVO`: un `PENDIENTE` suyo (una postulación nueva que el
  bot aún no confirmó) sigue su curso.
  Antes de fusionar, contar en producción las filas que tocará y compararlas con las ~130 esperadas
  (una migración que dependía de datos ya tumbó producción el 25/11/2026).
- V100 está libre al 09/12/2026 (main llega a V99). Si otra rama la toma antes, subir el número.
- Compatibilidad y despliegue (fusionar a main despliega EX solo; no hay vuelta atrás):
  1. Poner la pausa: apagar el parámetro de plataforma `whatsapp_novedades_activo`. La fila de
     WhatsApp desaparece del portal y no se vincula nada.
  2. Desplegar el bot con su spec y comprobar que la versión nueva está arriba.
  3. Fusionar EX (backend y frontend) y esperar sus despliegues.
  4. Quitar la pausa y hacer AC-23.
  - Durante la pausa, los avisos de WhatsApp de las 25 personas activas **no se envían ni se
    guardan** (siguen correo y campana): hacerlo a una hora tranquila, de noche.
- Sin cambios en las plantillas de Meta.

## Verificación
- Actor/rol y datos de prueba: postulante del portal con celular de prueba y un proceso vivo; otro
  sin procesos vivos; otro con un vínculo `PENDIENTE` previo a la migración; el bot falso de EX
  (`BotFalsoWhatsappController`) contestando éxito, error y `404 SIN_CONVERSACION`.
- E2E repetibles en headless: encender sin número comprobado (AC-01); encender sin procesos vivos
  (AC-10); apagar (AC-08); error del bot y 404 (AC-16); «¿Tienes dudas?» solo con encendido y sin
  cambiar el interruptor (AC-20, AC-21); quien estaba pendiente lo ve apagado (AC-13); la guía
  (AC-25).
- Riesgos que QA debe explorar con Chrome visible: los seis estados en escritorio y móvil, mensajes de
  error, que no se abra ningún chat al activar.
- Comparación visual de QA: los estados de «Referencia visual» en 1280×800 y 390×844 frente a sus
  descripciones; registrar como hallazgo cualquier diferencia en los elementos obligatorios.
- Resultado que quiero comprobar personalmente: activar desde mi propio celular sin escribir antes y
  recibir el WhatsApp de confirmación; abrir «¿Tienes dudas?» y ver el menú de postulante; después,
  avanzar una postulación de prueba y recibir el aviso.

## Dependencias y dudas
- Requiere: la spec del CRM
  «045 — El bot escribe primero a números nuevos» (repo Renaser/crm, `specs/Ready/045-bot-escribe-primero/spec.md`),
  implementada y desplegada antes que esta (paso 2 del despliegue). La plantilla `avisos_activados`
  aprobada (ya lo está).
- Decisiones tomadas (09/12/2026):
  - Las personas con vínculos `PENDIENTE` no se activan de oficio: lo ven apagado.
  - Sin camino de respaldo por mensaje; despliegue con pausa, bot primero.
  - El primer mensaje a un número nuevo siempre es `avisos_activados`, también al encender sin
    procesos vivos (llega con su próxima postulación).
  - «¿Tienes dudas?» solo con WhatsApp encendido; textos «Escríbenos por WhatsApp» y «Hola, tengo una
    duda sobre mi postulación».
  - Maqueta aprobada.
- Decisiones pendientes: ninguna.

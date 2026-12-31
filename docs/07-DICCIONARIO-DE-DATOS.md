# Diccionario de datos

Sistema de selección de personal — Renaser Consulting
Versión 3.26 · 2026-12-31 · Puesto al día con las migraciones hasta la `V101` (la V101 trae el informe general de una vacante: las tablas `informe_general`, cada vez que se piden sus textos, e `informe_general_postulacion`, a quiénes comparaba, y el agente `INFORME_GENERAL` con su instrucción; la V100 no crea columnas: suma `CADUCO_SIN_MENSAJE` al CHECK de `vinculo_whatsapp.motivo_cierre`, cierra con ese motivo los vínculos `PENDIENTE` de quien no tiene ninguno `ACTIVO` y le apaga `preferencia_aviso.whatsapp_activo`; la V99 no toca el esquema: quita notas del Perfil Integral de quien no entregó la evaluación; la V98 añade `etapa.fija_ultima`, la etapa que, si el recorrido la tiene, va siempre la última —solo la Decisión—, con el índice único parcial `etapa_una_sola_fija_ultima`; no toca `vacante_etapa`; la V97 trae la tabla `invitacion_drive`, las invitaciones por correo que manda el script de Drive, que EX tacha cuando la persona postula y que a las 24 horas sin postular pasan a la cola de un solo WhatsApp hacia el CRM; no hay V96: la reserva el video de la empresa por webcam, aún sin fusionar; la V95 trae el recorrido de cada vacante: la tabla `vacante_etapa`, sus etapas en orden, con el trigger que deja la etapa fija siempre en el primer lugar, y en `etapa` las columnas `descripcion` —obligatoria—, `fija_primera` y `en_predeterminado`; toda vacante que existía recibió las cinco etapas en el orden de siempre; la V94 trae el seguimiento de pendientes entre etapas: la tabla `seguimiento_pendiente`, cómo quedó cada duda del CV tras la evaluación y tras la prueba, y el agente `SEGUIMIENTO_PENDIENTES` con su instrucción; la V93 añade `preferencia_aviso.guia_avisos_vista_en`, cuándo dio por vista el candidato la guía de los avisos de la primera vez; la V92 trae las notificaciones del candidato: la tabla `preferencia_aviso` —correo, campana, el interruptor de WhatsApp de la cuenta y el contador del mensaje flotante—, el tipo `WHATSAPP_CUENTA` de `texto_consentimiento` con su 1.0, un celular por cuenta —el índice único parcial `persona_telefono_unico`— y `vinculo_whatsapp.postulacion_id` opcional para el anuncio de un número sin procesos vivos; no hay V90 ni V91: la V90 la reservaba el seguimiento de pendientes, que entró como V94, y la V91 la reserva el video de la empresa; la V89 trae «Darle más tiempo» a quien no completó la prueba del puesto: `intento_prueba.mas_tiempo_en`, `mas_tiempo_por_usuario_id` y `mas_tiempo_motivo`, el correo `PRUEBA_MAS_TIEMPO` en todas las organizaciones, el tipo `PRUEBA_MAS_TIEMPO` de `aviso_whatsapp` con sus columnas `intento_prueba_id` y `plazo_en` —y `transicion_estado_id` vacía solo en ese tipo— y el mismo tipo en la campana; no hay V87 ni V88: las reservan dos specs aún sin fusionar, la convocatoria desde el propósito y el video por webcam; la V86 trae el brochure de la empresa: cuatro columnas en `organizacion` —`mision`, `vision`, `plantilla_brochure` y `color_brochure`—, sin tablas ni permisos nuevos; la fecha de hoy en cada llamada a la IA, del 17/11/2026, no trae migración: cambian solo el contenido de `ejecucion_ia.envio`, el recorte de `cv.texto_anonimizado` y un uso más del modo `RECALIFICA`; la V85 trae el perfil de la empresa: nueve columnas en `organizacion` —`proposito_empresa`, `quienes_somos`, `sector`, `tamano`, `anio_fundacion`, `video_presentacion`, `pagina_web`, `logo_archivo_id` y `portada_archivo_id`—, las tablas `organizacion_beneficio` y `organizacion_red_social`, la columna `vacante.video_presentacion` y el permiso `editar_presentacion_empresa`; su spec reservaba la V81 y entró como V85 porque la V84 ya estaba aplicada; la V84 trae la tabla `texto_informe`, con los textos del redactor de los informes por etapa, y el agente `REDACTOR_INFORME` con su instrucción; no hay V81 a V83: los números los reservaban otras specs todavía sin construir, que tendrán que llevar uno mayor que la última aplicada; la V80 trae las tablas `linea_busqueda_cv`, `busqueda_cv` y `resultado_busqueda_cv` de «Qué buscar en el CV», la columna `version_pesos.peso_busqueda_cv`, el agente `BUSQUEDA_CV` y el modo `REBUSCA` de `trabajo_ia`; la V79 no crea tablas: publica la 1.3 del texto `PLATAFORMA` y una versión nueva del correo `RECORDATORIO_EVALUACION`; la V78 no añade columnas: pasa a `PERMANENTE` las vacantes «Por plazas» y las publicadas con la fecha vencida, lleva las fechas de cierre a las 23:59:59 de Lima y quita la fecha al Perfil Integral abierto; la V77 añade `contexto_actualizado_en` a `vacante`, `intento_prueba` y `evaluacion`, que fechan triggers solo cuando cambia un dato que viaja en la consulta v2 del bot de WhatsApp; la V76 trae las tablas `resultado_whatsapp` y `evento_whatsapp` del contrato v2 con el bot, todavía no activo; la V75 añade `nota_criterio.puntaje_original` y `maximo_original`, la nota de la simulación y la validación tal como se puso, de la que se recalcula al cambiar los pesos de la vacante; la V74 añade `vacante.version_banco_fija_id`, pasa a `PRUEBA_PROPIA` los borradores de antes con `PLANTILLA` sin prueba, deja sin uso `organizacion.banco_propio` y `pruebas_puesto_propias` y vacía `version_banco.url_consigna`; la V73 trae las tablas `vinculo_whatsapp`, `aviso_whatsapp` y `whatsapp_baja`, el CHECK de E.164 de `persona.telefono`, el tipo `WHATSAPP` de `texto_consentimiento` con su 1.0, la versión 1.2 del texto `PLATAFORMA` y el parámetro `whatsapp_novedades_activo` de la plataforma; la V72 no crea tablas: hace obligatoria `vacante.nota_minima`, entera de 0 a 100 y 60 por defecto, y publica la versión 1.1 del texto `PLATAFORMA`; la V71 añade `perfil_candidato.logros`, los logros clave que escribe el candidato; la V70 añade `transicion_estado.aviso_al_candidato` y la tabla `recordatorio_enviado`, siembra en todas las organizaciones tres parámetros y los correos `RECORDATORIO_EVALUACION` y `RECORDATORIO_PRUEBA`, publica una versión nueva de los textos de `PRUEBA_DISPONIBLE` que decían «desde este correo» y documenta siete tipos de aviso de la campana; la V69 añade `criterio_banco.puntos_del_criterio`, lo que vale entero un criterio de la prueba técnica; la V68 trae el alcance de los entregables de la prueba del editor —`entregable_requerido.alcance` y `pregunta_id` y la tabla `entregable_cubre_pregunta`—, desde la que «Mira» se deduce, y deja sin días los borradores de esa prueba; la V67 trae la prueba técnica escrita en el editor —las tablas `criterio_banco_entregable` y `nota_criterio_prueba`, el tercer valor `PRUEBA_PROPIA` de `vacante.instrumento_etapa_tecnica`, el propósito `PRUEBA_PUESTO` con el caso y el tiempo en `version_banco`, la parte calificada en `criterio_banco`, `entregable_requerido`, `intento_prueba` y `respuesta_prueba` colgando también de la versión del editor, `intento_prueba.no_completada` y el propósito en `propuesta_preguntas`—; la V66 trae las preguntas propias de cada vacante —las tablas `criterio_banco` y `propuesta_preguntas`, `vacante.origen_preguntas`, el propósito, el método `PUNTOS` y la guía en `version_banco`, los tres tipos nuevos con sus puntos en `pregunta`, el orden en `opcion`, la nota hasta 100 y la de la IA aparte en `nota_respuesta`, el modo `RECALIFICA` y el agente `RECOMENDADOR`—; la V64 trae la gestión de personas —`sede`, `colaborador`, `periodo_laboral`, `situacion_laboral`, `cese_anulado` y `contratado_sin_alta`— y sus cuatro permisos; la V65 añade las columnas `antes_*` de `situacion_laboral`; la V49 y la V50 solo siembran pesos; la V51 trae la tabla `lectura_cv_perfil` y los archivos del perfil; la V52 y la V53 no crean tablas; la V55 pone el sueldo en la vacante y la pretensión en la postulación; la V56 trae la tabla `aviso_portal`; la V57 no crea tablas, solo siembra los precios de los dos modelos de DeepSeek; la V58 no crea tablas: suma el aviso `VACANTE_ACTUALIZADA` y apaga el correo `REMUNERACION_ACTUALIZADA`; la V59 añade `vacante.archivada_en`; la V60 añade `vacante.eliminada_en` —el borrado lógico—, el motivo de cierre y el tipo de aviso `VACANTE_ELIMINADA`, y el permiso `eliminar_vacante`; la V61 trae la tabla `recuperacion_clave`, tres parámetros y los dos correos de «¿Olvidaste tu contraseña?»; la V62 añade `vacante.ciudad_ubigeo`; la V63 trae las tablas `resena`, `respuesta_resena` y `reporte_resena`, los tres permisos de las reseñas de empresas y cuatro tipos de aviso)

Cada tabla con todas sus columnas, tipos y claves. **Este documento se consulta**, no se lee de
corrido: es la base para escribir las migraciones de Flyway.

Lo que llegó después de la versión 2.0 va marcado con su migración entre paréntesis.

⚠️ **Tres tablas de la base no tienen ficha aquí.** `agent_run` es del motor de agentes y no de
selección, así que no la tendrá nunca. `invitacion` (`V37`) y `tarifa_modelo` (`V38`) sí
deberían tenerla: llegaron con el multiempresa y su ficha está pendiente. Hasta que se
escriban, para esas dos manda la migración. De las **137 tablas de selección y de gestión de
personas** que existen hoy, aquí hay ficha de 135, más otras diez que están solo diseñadas y
todavía no existen.

Para entender *por qué* el modelo es así, está el [Modelo de datos](05-MODELO-DE-DATOS.md).

---

## Cómo leer esto

**Todas las tablas tienen estas dos columnas** aunque no se repitan cada vez:

| Columna | Tipo | Qué guarda |
|---|---|---|
| `id` | bigint, autogenerado | Clave primaria |
| `creado_en` | timestamptz | Cuándo se creó la fila. Por defecto, ahora |

Las excepciones están marcadas en su tabla.

**Tipos que se usan:**

| Tipo | Para qué |
|---|---|
| `bigint` | Claves y referencias |
| `text` | Cualquier texto. En PostgreSQL no cuesta más que `varchar` |
| `text` con restricción | Los códigos de catálogo y los valores cerrados |
| `boolean` | Sí o no |
| `timestamptz` | Fecha y hora **con zona horaria**. Nunca `timestamp` a secas |
| `date` | Solo fecha, sin hora |
| `numeric(5,2)` | Puntajes y pesos |
| `integer` | Cuentas, minutos, posiciones |
| `jsonb` | Solo donde la forma del dato es libre |
| `uuid` | El identificador público de una postulación |

**Convenciones de las claves foráneas:**

- Todas son `bigint` y llevan el nombre de la tabla destino más `_id`.
- Las que apuntan a un catálogo llevan `_codigo` y son `text`.
- **Casi ninguna borra en cascada**, porque casi nada se borra en este sistema. Las excepciones lo
  dicen en su tabla.

**La columna `organizacion_id`** va en la raíz de cada árbol, no en cada hoja. Las tablas que la
llevan están marcadas. Los catálogos globales no la llevan.

---

# 1 · Organización

## `organizacion`

Renaser, y mañana cada cliente de consultoría.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `codigo` | text | sí | `RENASER` |
| `nombre` | text | sí | |
| `es_activa` | boolean | sí | Por defecto verdadero |
| `pesos_propios` | boolean | sí | (`V37`) Encendida, la empresa usa su copia de las versiones de pesos; apagada, lee las de la plataforma. Por defecto apagada |
| `plantillas_evaluacion_propias` | boolean | sí | (`V37`) Lo mismo con las plantillas de evaluación |
| `banco_propio` | boolean | sí | (`V37`) **Sin uso desde la `V74`**: el banco de una empresa es siempre el suyo y el de RENASER ya no se presta. Se conserva con su valor como registro de quién lo había personalizado |
| `pruebas_puesto_propias` | boolean | sí | (`V37`) **Sin uso desde la `V74`**, por lo mismo con las pruebas del puesto |
| `proposito_empresa` | text | no | (`V85`) Por qué existe la empresa, como la cuenta ella. De 1 a 1500 caracteres. **No es `vacante.proposito`**, que es el del puesto |
| `quienes_somos` | text | no | (`V85`) «Quiénes somos», de 1 a 1500 caracteres |
| `sector` | text | no | (`V85`) Texto libre, de 1 a 60 caracteres |
| `tamano` | text con restricción | no | (`V85`) `DE_1_A_10`, `DE_11_A_50`, `DE_51_A_200`, `DE_201_A_500`, `DE_501_A_1000` o `MAS_DE_1000` colaboradores |
| `anio_fundacion` | integer | no | (`V85`) 1800 o más. Que no pase del año actual lo comprueba la aplicación |
| `video_presentacion` | text | no | (`V85`) El enlace del video de YouTube o de Vimeo, tal como se pegó, de 1 a 500 caracteres. El portal monta el reproductor con el servicio y el identificador, nunca copiando este texto |
| `pagina_web` | text | no | (`V85`) De 1 a 500 caracteres |
| `logo_archivo_id` | bigint → `archivo` | no | (`V85`) El logo, ya re-codificado sin metadatos |
| `portada_archivo_id` | bigint → `archivo` | no | (`V85`) La foto de portada, igual |
| `mision` | text | no | (`V86`) La misión de la empresa, de 1 a 400 caracteres. Vacía, no sale en el perfil público ni en el brochure |
| `vision` | text | no | (`V86`) La visión, igual |
| `plantilla_brochure` | text con restricción | sí | (`V86`) La plantilla del brochure en PDF: `CLASICA`, `PORTADA` o `COLUMNAS`. Por defecto `CLASICA`. El catálogo vive en el código (`PlantillaDelBrochure`) |
| `color_brochure` | text con restricción | sí | (`V86`) El color del brochure: `AZUL`, `VERDE`, `ROJO`, `NOCHE`, `PETROLEO` o `CIRUELA`. Por defecto `AZUL`. Todos llevan texto blanco encima; el catálogo vive en el código (`ColorDelBrochure`) |

**Clave primaria:** `id` · **Único:** `codigo`

Arranca con una sola fila. Todo lo demás la referencia, directa o indirectamente.

**Las banderas las interpreta un solo sitio**, `DuenoDelInstrumento`, y desde la `V74` solo
resuelve los pesos y las plantillas de evaluación. Las del banco y las pruebas se dejaron en la
tabla porque quitarlas no daba nada que valiera lo que cuesta deshacerlo; la entidad ya no las
mapea.

**El perfil de la empresa** (`V85`) son las nueve columnas marcadas así y las dos tablas que siguen.
Todo es opcional y un campo vacío es nulo, nunca una cadena vacía: por eso cada CHECK pide al menos
un carácter. Las empresas que existían quedaron sin datos. El logo y la portada son los primeros
archivos que se ven sin cuenta, y solo se sirven por `/api/v1/portal/empresas/{codigo}/imagenes/…`.

**El brochure** (`V86`) son las cuatro columnas que lo dicen. La misión y la visión siguen la regla
de la `V85` —vacío es nulo—; la plantilla y el color nunca van vacíos, y las empresas que existían
quedaron con «Clásica» y «Azul». **El PDF no se guarda**: se arma al pedirlo con lo guardado, así que
no hay tabla ni archivo en el almacén que lo represente.

## `organizacion_beneficio` (`V85`)

Los beneficios que la empresa enseña en su perfil, en su orden. **Guardar los reemplaza todos**:
se borran y se escriben de nuevo, sin historia propia; el cambio queda en la auditoría.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave. Sin `creado_en` |
| `organizacion_id` | bigint → `organizacion` | sí | |
| `texto` | text | sí | De 1 a 40 caracteres |
| `orden` | integer | sí | De 1 a 12 |

**Clave primaria:** `id` · **Único:** `(organizacion_id, orden)`, así que como mucho 12 por empresa

## `organizacion_red_social` (`V85`)

El enlace de la empresa en cada red. **Una red vacía es una fila que no existe.**

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave. Sin `creado_en` |
| `organizacion_id` | bigint → `organizacion` | sí | |
| `red` | text con restricción | sí | `FACEBOOK`, `INSTAGRAM`, `LINKEDIN`, `TIKTOK` o `YOUTUBE` |
| `enlace` | text | sí | De 1 a 500 caracteres |

**Clave primaria:** `id` · **Único:** `(organizacion_id, red)`

---

# 2 · Personas, acceso y permisos

## `persona`

Quién es alguien. Vale para el equipo de Renaser y para quien postula.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `nombre` | text | no | Se vacía al anonimizar |
| `apellidos` | text | no | Se vacía al anonimizar |
| `telefono` | text | no | El celular de la cuenta, en E.164 (`+51987654321`). Lo pide el registro y se cambia en «Mi cuenta» (`V73`); vacío en las cuentas anteriores. CHECK `persona_telefono_e164_check`: vacío o `^\+[1-9][0-9]{7,14}$`. **Desde la `V92`, de una sola cuenta**: índice único parcial `persona_telefono_unico` sobre los no vacíos; el portal responde antes 409 `TELEFONO_EN_USO`. Se vacía al anonimizar |
| `documento` | text | no | DNI o equivalente. Se vacía al anonimizar |
| `fecha_nacimiento` | date | no | Se vacía al anonimizar |
| `ciudad_ubigeo` | varchar(6) | no | Dónde vive, como código de `ubigeo`. Se pide al crear la cuenta |
| `anonimizado_en` | timestamptz | no | Vacío mientras la persona conserva sus datos |

**Clave primaria:** `id` · **Índice parcial:** `persona_ciudad_idx` sobre `ciudad_ubigeo`, solo
donde no es nulo

Todas las columnas de identidad admiten vacío **porque el borrado las vacía**. Si fueran
obligatorias, anonimizar exigiría borrar la fila y con ella toda la trazabilidad.

`ciudad_ubigeo` es la única que el borrado **no** toca hoy: el anonimizado vacía nombre,
apellidos, teléfono, documento y fecha de nacimiento, y deja el código de la provincia puesto.
Queda por decidir si debe vaciarse también.

La ciudad vive aquí y no en `perfil_candidato` porque el perfil **se crea perezosamente** —solo
cuando el agente propone datos sacados del currículum— y la ciudad se pide al crear la cuenta,
cuando la única fila que existe de esa persona es esta. **El celular, por lo mismo** (`V73`).

⚠️ **`telefono` no es `dato_cv.telefono`.** Ese es el que la IA lee del currículum, texto libre y
sin formato; este es el que la persona escribió al registrarse y el único desde el que se le
reconoce en WhatsApp. La `V73` normalizó a E.164 los valores sueltos de nueve cifras peruanos y
vació los demás antes de poner el CHECK: uno que no se cumpliera en una fila tumbaría cualquier
UPDATE posterior de esa persona. Dos cuentas pueden tener el mismo celular (una familia que
comparte teléfono).

**El visor de informes enseña este celular** (17/11/2026) y, si la cuenta no tiene, el de
`dato_cv.telefono`; de una persona con `anonimizado_en` puesto no enseña ninguno. ⚠️ El borrado
vacía este, pero **no** `dato_cv.telefono`: ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md), n.º 22.

## `ubigeo`

El catálogo geográfico del Perú, del INEI: dónde se puede decir que uno vive. Desde la `V62`
también dice dónde está el puesto (`vacante.ciudad_ubigeo`).

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | varchar(6) | sí | Código INEI: 2 cifras el departamento, 4 la provincia, 6 el distrito. `EXT` para fuera del Perú |
| `nivel` | smallint | sí | 1 departamento, 2 provincia, 3 distrito. Entre 1 y 3 |
| `padre` | varchar(6) | no | El de arriba en el árbol. Apunta a esta misma tabla. Vacío en los departamentos y en `EXT` |
| `nombre` | text | sí | |
| `activo` | boolean | sí | Por defecto verdadero |

**Clave primaria:** `codigo` · **Sin columna `id`** · **Sin `creado_en`** · **Índice parcial:**
`ubigeo_padre_idx` sobre `padre`, solo donde `activo`

Es `varchar(6)` y no `text`, que es lo que usa el resto de los catálogos, porque el código INEI
tiene un ancho fijo y conocido: seis cifras es el distrito, el nivel más hondo que puede existir.
El tipo dice por sí solo que ahí no cabe una dirección escrita a mano.

**Hoy están sembradas 222 filas:** los 25 departamentos, las 196 provincias y la fila `EXT`,
«Fuera del Perú». **El distrito no está sembrado**, y el árbol está preparado para él sin migrar
nada: cuando haga falta se insertan sus filas con `nivel = 3` y `persona.ciudad_ubigeo` no
cambia, porque ya es `varchar(6)`. Dos columnas planas —departamento y provincia— habrían
obligado a migrar la tabla de personas para ganar un nivel.

`EXT` es una fila del catálogo y no un booleano aparte: con un booleano, «dónde vive» tendría
dos fuentes de verdad y habría que consultar las dos para pintar una celda.

## `usuario`

Cómo entra al sistema. Apunta a una persona.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `persona_id` | bigint | sí | |
| `correo` | text | no | Se anula al borrar los datos |
| `contrasena_hash` | text | no | BCrypt. Candidatos y, desde el 25/08/2026, también el equipo. Se cambia con el enlace de `recuperacion_clave` (`V61`) |
| `usuario_renaser_os_id` | text | no | **Solo el equipo.** Vacío en los candidatos |
| `area_id` | bigint | no | Vacío en los candidatos |
| `es_activo` | boolean | sí | |
| `ultimo_acceso_en` | timestamptz | no | |

**Clave primaria:** `id`
**Único:** `persona_id` + `organizacion_id` · `organizacion_id` + `lower(correo)`
**Apunta a:** `organizacion`, `persona`, `area`
**Restricción:** no puede tener `contrasena_hash` y `usuario_renaser_os_id` a la vez

`usuario_renaser_os_id` es **texto y no una clave foránea**: RENASER OS es otro servicio que
habla por HTTP y no comparte base de datos con este. Hoy ningún flujo real la llena: el equipo
entra con correo y contraseña propios desde el 25/08/2026.

El correo es único **dentro de una organización**, no en toda la base. La misma persona puede ser
candidata en dos empresas distintas.

## `area`

El departamento que contrata.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `nombre` | text | sí | |
| `es_activa` | boolean | sí | Un área retirada. **Sigue existiendo y conserva lo suyo**: solo desaparece de la lista con la que se registra una solicitud nueva |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `nombre`

Hace falta para dos cosas: saber qué ve un responsable de área, e impedir que alguien sea
Evaluador de Estándar de su propia área.

**`es_activa` estuvo a medio usar hasta el 31/08/2026**: existe desde la `V2`, se escribía `true`
al crear y nadie la volvía a tocar. Desde entonces el panel administra las áreas enteras
—renombrar, retirar, reactivar, consultar impacto y borrar reasignando— **sin ninguna migración
nueva**. Lo que hay que saber para tocar esta tabla:

⚠️ **Dos claves ajenas apuntan aquí y ninguna declara `ON DELETE`:**
`solicitud_talento.area_id` (obligatoria) y `usuario.area_id` (admite nulo). Postgres aplica
entonces NO ACTION, así que un `DELETE` **revienta mientras quede una sola fila apuntando**,
también contra la que admite nulo. Por eso borrar un área exige decir a qué otra se mudan sus
solicitudes y sus usuarios; sin destino, solo se admite si el área está vacía.

⚠️ **La última área activa de una organización no se puede retirar.** Registrar una Solicitud de
Talento exige un área, y la solicitud es el paso previo a cualquier vacante: sin ninguna activa,
la empresa no puede volver a contratar y no hay pantalla que lo explique.

⚠️ **Un área es de una organización y solo de una.** Las dos claves ajenas comprueban que el área
exista, no que sea de la misma empresa: dar de alta a alguien o registrar una solicitud contra un
área ajena creaba una fila invisible para todo lo que consulta por organización —incluido el
recuento que decide si un área se puede borrar—. Desde el 31/08/2026 las dos puertas lo
comprueban y responden «no existe».

## `rol`

Un nombre y una lista de permisos.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `codigo` | text | sí | `TALENTO`, `DIRECCION`… |
| `nombre` | text | sí | Como se muestra |
| `descripcion` | text | no | |
| `es_sistema` | boolean | sí | Los cinco iniciales. No se pueden borrar |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `codigo`

## `permiso`

Una acción suelta que se puede conceder o no. **Sembrados hay 79**, contados sobre los bloques
`INSERT INTO permiso` de las migraciones. La matriz de
[Roles y permisos](04-ROLES-Y-PERMISOS.md) enumera 81, y **las dos listas no se contienen la
una a la otra**: allí hay acciones diseñadas que la base todavía no tiene —el Radar entero y
casi todas las métricas—, y aquí hay cuatro permisos sembrados que aquella matriz no enumera,
porque llegaron con una función o un arreglo concreto y nadie volvió a la tabla a añadir la
fila (`ver_banco_preguntas` de la `V13`, `corregir_contacto_candidato` de la `V27`,
`ver_perfil_candidato` y `ver_pretension` de la `V36`). Ese documento describe el sistema
completo; este sigue al código.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `codigo` | text | sí | `cerrar_vacante` |
| `etiqueta` | text | sí | «Cerrar una vacante». En lenguaje normal |
| `grupo` | text | sí | `SOLICITUDES`, `VACANTES`, `CANDIDATOS`, `EVALUACION`, `SESIONES`, `VALIDACION`, `DECISION`, `CIERRE`, `RADAR`, `METRICAS`, `CONFIGURACION`, `PERSONAS` |
| `orden` | integer | sí | Dentro de su grupo |

**Clave primaria:** `id` · **Único:** `codigo`

Los grupos que existen de verdad hoy son diez —`DECISION` y `RADAR` están solo diseñados, y
`PERSONAS` llegó con la `V64`—, y la simulación va en `SESIONES`, no en `SIMULACION`.

**No lleva organización:** los permisos son los mismos para todos. Lo que cambia es quién los
tiene. Solo crece con una migración: `ver_inscritos_simulacion` y `administrar_permisos`
llegaron con la `V40`, `eliminar_vacante` con la `V60`, y los tres últimos con la `V63`:
`resenar_contratado` y `ver_resenas_candidato` (grupo `CANDIDATOS`) y `moderar_resenas` (grupo
`CONFIGURACION`), este solo para el Administrador de la plataforma y fuera de la copia del alta
de empresas. La `V64` suma los cuatro del grupo `PERSONAS` —`ver_colaboradores`,
`editar_colaboradores`, `ver_sueldos` y `editar_estructura`— para Talento y Dirección de todas
las organizaciones, con alcance `TODO`; `ver_sueldos`, solo para Dirección. La `V85` suma
`editar_presentacion_empresa` (grupo `CONFIGURACION`, «Editar el perfil de la empresa») para
Talento, Dirección y Administrador de todas las organizaciones, con alcance `TODO`; las empresas
nuevas lo reciben con la copia de roles del alta.

La etiqueta existe porque la pantalla donde se reparten permisos nunca debe mostrar nombres
técnicos.

## `usuario_rol`

Una persona puede tener varios roles.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `usuario_id` | bigint | sí | |
| `rol_id` | bigint | sí | |
| `asignado_por_usuario_id` | bigint | no | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `usuario_id` + `rol_id` · **Sin columna `id`**

Puede hacer lo que le permita cualquiera de sus roles.

## `rol_permiso`

Qué permisos tiene un rol y con qué alcance.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `rol_id` | bigint | sí | |
| `permiso_id` | bigint | sí | |
| `alcance` | text | sí | `PROPIO`, `SUS_VACANTES` o `TODO` |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `rol_id` + `permiso_id` · **Sin columna `id`**

El alcance va aquí y no en el permiso porque es **el mismo permiso** el que tienen el responsable
del área y el Equipo de Talento: lo que cambia es hasta dónde llega.

**Esta tabla ya se escribe por la API** (`V40`), con `administrar_permisos`: `PUT` para conceder
con alcance y `POST …/revocacion` para quitar, cada uno con motivo escrito y su fila de
auditoría. Tres consecuencias para quien lea esta ficha:

- **`creado_en` es cuándo se concedió el permiso, no cuándo cambió el alcance.** Subir un
  `SUS_VACANTES` a `TODO` deja la fecha como estaba a propósito: cuándo cambió y por qué lo dice
  la auditoría, que es donde vive la historia. Esta tabla solo sabe cómo están las cosas hoy.
- **Nadie relee esto en diferido.** `FiltroIdentidad` lo consulta en cada petición y no hay
  caché en medio, así que un cambio vale desde la siguiente llamada del afectado — sin desplegar
  y sin que vuelva a entrar. Ponerle caché a `ServicioContexto` rompería justo eso.
- **`PROPIO` en un permiso que se acota por vacante no lo acota: lo apaga.** Es el alcance del
  portal —lo que es de quien mira— y en el panel nada lo es: la bandeja sale vacía y cualquier
  `{id}` responde 404. Lo decide un solo sitio, `AlcanceSobreLaVacante`, para todo lo que
  cuelga de una postulación o de una vacante. No vale para todos los permisos: en
  `ver_solicitudes` la fila sí tiene dueño dentro del equipo y con `PROPIO` se ven las propias;
  y hay servicios que piden el alcance y lo descartan —lo usan solo para que quien no tenga el
  permiso reciba un 403—, como `ver_banco_preguntas` y `elegir_plantilla_evaluacion`, que
  ordenan catálogos de la organización y no filas de una vacante, o `descargar_entregables`.
  **Que un alcance esté sembrado no significa que se aplique**, y esta ficha no puede decir
  cuál: eso se mira en el servicio. Los tres valores pasan el `CHECK` de la `V2` y los tres los
  acepta el `PUT`, así que ponerlos es configuración válida y no un error.

**El último `administrar_permisos` de una organización no se puede revocar**: dejaría el reparto
sin nadie que pudiera volver a tocarlo, y de ahí solo se sale entrando a la base a mano. El
candado cuenta filas dentro de la organización y no en toda la tabla, para que dos empresas no
se tapen la una a la otra.

## `enlace_acceso`

Cómo entra el candidato al portal **sin contraseña**: se le manda un enlace por correo. Llegó
con la `V24`. **Desde el 15/10/2026 solo lo crea el equipo, a mano**, con
`POST /panel/postulaciones/{id}/enlace-acceso`: los avisos de etapa y los recordatorios ya no
crean ninguno, y su `{{enlace}}` es la dirección del proceso, que pide la contraseña.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `token_hash` | text | sí | El SHA-256 del token en hexadecimal, 64 caracteres |
| `vence_en` | timestamptz | sí | |
| `primer_uso_en` | timestamptz | no | |
| `ultimo_uso_en` | timestamptz | no | |
| `usos` | integer | sí | Por defecto 0 |
| `revocado_en` | timestamptz | no | Se llena para invalidarlo antes de tiempo, **sin borrar la fila** |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `token_hash` · **Apunta a:** `postulacion`

Se guarda **la huella del token, no el token**: quien lea la base no puede entrar como el
candidato.

Las dos fechas de uso no son adorno: un enlace mandado y nunca usado señala **a un candidato al
que hay que llamar**, y sin ellas no hay forma de distinguirlo de uno que entró y se fue.

## `recuperacion_clave`

El enlace de «¿Olvidaste tu contraseña?», del portal y del panel: quien lo abre elige una
contraseña nueva. Llegó con la `V61`.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `usuario_id` | bigint | sí | La cuenta cuya contraseña cambia. **Se borra con ella** (`ON DELETE CASCADE`) |
| `token_hash` | text | sí | El SHA-256 del token en hexadecimal, 64 caracteres |
| `creado_en` | timestamptz | sí | Cuándo se pidió. Por defecto, ahora |
| `vence_en` | timestamptz | sí | `creado_en` + `minutos_vida_recuperacion` (60 por defecto) |
| `usado_en` | timestamptz | no | Se llena al guardar la contraseña nueva. Usado, ya no sirve |
| `invalidado_en` | timestamptz | no | Se llena cuando la misma cuenta pide otro: vale solo el último |

**Clave primaria:** `id` · **Único:** `token_hash` · **Apunta a:** `usuario`
**Restricción:** `vence_en` posterior a `creado_en`

**Índices:** `recuperacion_clave_usuario_idx` (`usuario_id`, `creado_en`), con el que se cuentan
los enlaces que pidió una cuenta en la última hora; y `recuperacion_clave_una_viva_idx`
(`usuario_id`), **único y parcial** sobre las filas sin usar ni invalidar: una cuenta tiene como
mucho un enlace vivo, aunque dos solicitudes lleguen a la vez.

Como `enlace_acceso` e `invitacion`, se guarda **la huella del token, no el token**. El token
existe una sola vez, dentro del correo: con transporte `log`, en el cuerpo guardado en
`correo_enviado`, que es de donde lo leen las pruebas.

**Abrir el enlace no lo gasta**, porque los programas de correo abren los enlaces por su cuenta
para mostrar una vista previa. Solo lo gasta guardar la contraseña nueva, y el gasto es
condicional en la base: con el mismo enlace abierto en dos pestañas, solo la primera lo consigue.

Cuelga de la cuenta y no del correo: el mismo correo puede tener cuenta de equipo en dos
empresas, y cada enlace cambia solo la contraseña de la suya. Los vencidos se quedan: la tabla
se consulta siempre acotada por fecha.

---

# 3 · Consentimiento y borrado

## `texto_consentimiento`

El texto que se acepta, versionado y con su huella.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `tipo` | text | sí | `PLATAFORMA`, `PROCESO`, `FUTUROS_CONTACTOS`, desde la `V73` `WHATSAPP` (un proceso) o, desde la `V92`, `WHATSAPP_CUENTA` (todos sus procesos, al encender el interruptor de «Ajustes de avisos»; firmado sin postulación, uno por persona y versión) |
| `version` | text | sí | `1.0`, `1.1`… |
| `texto` | text | sí | El texto completo |
| `hash` | text | sí | Huella SHA-256 del texto |
| `publicado_en` | timestamptz | no | Vacío mientras es borrador |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `tipo` + `version`

**Nunca se modifica una versión publicada.** Editar crea otra.

**Los tipos, y con quién se firma cada uno** (desde la `V54`, 14/09/2026; el cuarto, desde la
`V73`; el quinto, desde la `V92`):

| `tipo` | Con quién se firma | Cuándo | De quién es la fila |
|---|---|---|---|
| `PLATAFORMA` | Renaser | Al crear la cuenta | De la organización plataforma |
| `PROCESO` | La empresa de la vacante | Al postular | De la organización plataforma: **una sola fila para todas** |
| `FUTUROS_CONTACTOS` | Renaser | Al crear la cuenta, opcional | De la organización plataforma |
| `WHATSAPP` (`V73`) | Renaser | Al pulsar «Escribir por WhatsApp», una vez por postulación y versión. Sin uso en el portal desde la `V92`; quien lo firmó sigue ligado a él | De la organización plataforma. Su 1.0 es literalmente la frase que el portal pintaba bajo el botón |
| `WHATSAPP_CUENTA` (`V92`) | Renaser | Al encender WhatsApp en «Ajustes de avisos», sin postulación, una vez por persona y versión: vale para todos sus procesos | De la organización plataforma. Su 1.0 es literalmente el consentimiento que la ventana pinta bajo el interruptor |

**Vigente es el publicado más reciente** de esa organización y ese tipo, no «el marcado como
activo»: publicar una versión nueva no despublica la anterior, y `publicado_en` vacío es un
borrador que no rige. Así entró la `PLATAFORMA` 1.1 (`V72`, 12/10/2026), y así la 1.2 (`V73`,
13/10/2026), que suma el celular, WhatsApp y Meta Platforms a lo que decía la 1.1: la firman las
cuentas nuevas, y las firmas de la 1.0 y la 1.1 siguen apuntando a la suya. Y así la 1.3 (`V79`,
11/11/2026), que es la 1.2 con una sola frase cambiada: el proceso se cierra «si la vacante se
cierra antes de que termine mi evaluación, o si se me pasa el plazo que tenía para dar una
prueba». ⚠️ Cada versión se publica
**al menos un segundo después** de la última de su tipo: si dos migraciones corrieran en la misma
transacción tendrían el mismo `now()`, y el vigente quedaría al azar.

**Los tres son de la plataforma, y solo ella los publica.** Una empresa que intente publicar
cualquiera de los tres recibe un **400**. Dar de alta una empresa **no le copia ninguno**: hasta
la V54 se le dejaba una copia en borrador para que la reescribiera con su nombre, y esas copias
la V54 las retiró.

**El texto de `PROCESO` lleva un hueco donde va el nombre de la empresa**, y ese nombre se pone
al leerlo. Dentro de ese texto a la plataforma se la nombra «Renaser» a secas y no por su razón
social, para que la frase de quién presta la plataforma no se confunda con el nombre sustituido.
Quién es Renaser con su RUC y su domicilio se dice en el texto de `PLATAFORMA`, que el candidato
ya aceptó y al que esa misma frase le manda.

⚠️ **El hueco no sale nunca del backend**: quien sirve un texto lo sirve ya compuesto. Con el
nombre real de la empresa cuando se pide el de una vacante, y con «la empresa que publica la
vacante» en la lista pública, donde no hay ninguna. Si el marcador viajara hasta el portal, un
cliente que lo sustituyera por su cuenta enseñaría el hueco en crudo en una página legal el día
que el marcador cambiara, sin que nada fallara.

## `consentimiento`

Que esta persona aceptó esta versión concreta.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `persona_id` | bigint | sí | |
| `texto_consentimiento_id` | bigint | sí | |
| `postulacion_id` | bigint | no | La postulación que lo firmó (`V38`). Vacío = es de la cuenta, con la plataforma |
| `texto_firmado` | text | no | El texto tal como se le pintó, con el nombre de la empresa ya puesto (`V54`). Vacío = lo firmado es el texto literal de su fila |
| `nombre_registrado` | text | no | Cómo se llamaba al aceptar |
| `aceptado_en` | timestamptz | sí | |
| `ip` | text | no | |
| `id_sesion` | text | no | |
| `user_agent` | text | no | |
| `retirado_en` | timestamptz | no | Solo aplica al de futuros contactos |

**Clave primaria:** `id` · **Único parcial:** `persona_id` + `texto_consentimiento_id` cuando
`postulacion_id` está vacío, y `postulacion_id` + `texto_consentimiento_id` cuando está lleno

**Son dos unicidades y no una, desde la `V38`.** La de antes —una persona no acepta dos veces el
mismo texto— impedía re-postular: quien postula a dos vacantes de la misma empresa firma dos
veces la misma fila, y con razón. Así que esa regla se conservó **solo para las filas de cuenta**,
donde sigue siendo verdad, y las de postulación tienen la suya: una postulación firma su texto
una sola vez. La de `WHATSAPP` (`V73`) es de postulación: el doble clic en el botón no firma dos
veces.

Se guarda la **versión aceptada**, no un simple «sí acepté». Con eso, la huella, la sesión y el
navegador, la evidencia se puede exportar entera.

⚠️ **`texto_firmado` existe porque la fila apuntada dejó de ser lo leído.** Desde la `V54` el
texto de `PROCESO` es uno solo para todas las empresas y lleva un hueco donde va el nombre: dos
candidatos de dos empresas apuntan a la misma fila y leyeron cosas distintas. Se guarda el texto
entero, y no solo el nombre de la empresa, porque el nombre puede cambiar después —
`organizacion.nombre` ya cambió una vez— y entonces lo leído no se podría reconstruir.

⚠️ **Con qué empresa se firmó lo dicen `postulacion_id` y `texto_firmado`, no el dueño de la fila
del texto**, que es siempre la plataforma. Preguntárselo a `texto_consentimiento.organizacion_id`
era cierto cuando cada empresa tenía su texto, y dejó de serlo.

`retirado_en` permite quitar el consentimiento de futuros contactos **sin tocar** ninguno de los
otros dos.

⚠️ **`ip` es la prueba de que el permiso lo dio esa persona**, y el texto que firma lo dice con
esas palabras. Con un proxy delante y sin configurarlo, esa columna guarda la dirección interna
del proxy y todas las aceptaciones salen desde la misma: una columna con el mismo valor repetido
no prueba nada. Está resuelto en el perfil de despliegue y solo ahí — en local la aplicación se
expone directa y cualquiera podría mandar esa cabecera a mano.

## `politica_conservacion`

Cuánto se guardan los datos y qué se hace al vencer.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `meses` | integer | sí | |
| `accion_al_vencer` | text | sí | `ELIMINAR`, `ANONIMIZAR` o `RENOVAR_CONSENTIMIENTO` |
| `es_activa` | boolean | sí | Solo una activa por organización |
| `definida_por_usuario_id` | bigint | no | |

**Clave primaria:** `id` · **Único parcial:** `organizacion_id` cuando `es_activa`

El plazo **es un dato, no un número en el código**. La ley obliga a fijarlo y a decirlo en el
texto de consentimiento; escribirlo en el código significa un despliegue cada vez que el abogado
cambie de opinión.

⚠️ **Hoy esta tabla no la lee nadie, y el plazo que se aplica sale de otro sitio.** Quien decide
es el parámetro `meses_conservar_perfil` (arranca en 24), y de las tres acciones que enumera
`accion_al_vencer` solo ocurre una: **eliminar**, y solo el perfil. La persona, el usuario, las
postulaciones y lo respondido en ellas se conservan mientras haya cuenta. Además, como el perfil
es de la persona y es transversal, **el plazo que manda es el más largo de todas las
organizaciones**, no el de cada una.

## `solicitud_borrado`

Pedir el borrado y ejecutarlo son dos cosas distintas, con días de por medio.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `persona_id` | bigint | sí | |
| `motivo` | text | no | Lo que escribió la persona |
| `solicitado_en` | timestamptz | sí | |
| `ejecutado_en` | timestamptz | no | Vacío hasta que se ejecuta |
| `ejecutado_por_usuario_id` | bigint | no | |

**Clave primaria:** `id`

Solo Dirección o Administrador pueden ejecutarla.

---

# 4 · Solicitud de Talento

## `solicitud_talento`

Por qué hace falta contratar, antes de que exista la vacante.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `origen` | text | sí | `DIRECTA` o `DETECTADA` |
| `urgencia` | text | sí | `NORMAL`, `PRIORITARIA` o `URGENTE` |
| `estado` | text | sí | `BORRADOR`, `ABIERTA`, `CON_VACANTE`, `RECHAZADA`, `ARCHIVADA`. Eliminar su vacante (`V60`) la devuelve de `CON_VACANTE` a `ABIERTA`, auditado como `liberar_solicitud`; si ya no estaba en `CON_VACANTE`, no se toca |
| `area_id` | bigint | sí | |
| `nivel_puesto_codigo` | text | no | |
| `familia_codigo` | text | no | |
| `resultado_principal` | text | sí | El resultado del cargo |
| `motivo` | text | sí | Por qué se necesita la persona |
| `consecuencia_no_contratar` | text | sí | Qué pasa si no se contrata |
| `requerida_para` | date | no | Cuándo se necesita |
| `analisis_capacidad` | text | sí | Qué podría eliminarse, automatizarse o redistribuirse |
| `capacidades_indispensables` | text | no | |
| `capacidades_aprendibles` | text | no | |
| `modalidad` | text | no | |
| `horario` | text | no | |
| `compensacion` | text | no | |
| `solicitada_por_usuario_id` | bigint | no | Vacío si la detectó el sistema |
| `responsable_usuario_id` | bigint | no | Quién se hace cargo de contratar |

**Clave primaria:** `id`
**Apunta a:** `organizacion`, `area`, `nivel_puesto`, `familia`, `usuario`

`analisis_capacidad` es **obligatorio en las dos entradas**. Que la necesidad la pida una persona
no la exime de responder si el trabajo se podría evitar.

Subir la urgencia **no quita ningún requisito**: solo cambia el orden en la bandeja.

## `resultado_esperado`

Los 3 a 5 resultados del cargo, con su indicador.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `solicitud_talento_id` | bigint | sí | |
| `descripcion` | text | sí | |
| `indicador` | text | no | Cómo se mide |
| `orden` | integer | sí | |

**Clave primaria:** `id` · **Único:** `solicitud_talento_id` + `orden`

Que sean entre 3 y 5 es una comprobación del código, no de la base.

## `evidencia_necesidad`

Qué dato hizo que el sistema recomendara la solicitud.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `solicitud_talento_id` | bigint | sí | |
| `tipo` | text | sí | `CARGA`, `RETRASO`, `CALIDAD`, `CAPACIDAD`, `RETRABAJO`, `CRECIMIENTO` |
| `descripcion` | text | sí | |
| `valor` | text | no | La cifra, si la hay |
| `ejecucion_ia_id` | bigint | no | Qué ejecución la produjo |

**Clave primaria:** `id`

Solo existe cuando `solicitud_talento.origen` es `DETECTADA`.

---

# 5 · Vacantes

## `nivel_puesto`

Los tres niveles. Catálogo cerrado.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | `DIRECCION`, `SUPERVISION`, `EJECUCION` |
| `nombre` | text | sí | |
| `preguntas_banco` | integer | sí | 90, 60 o 50 |
| `minutos_objetivo_min` | integer | sí | 40, 35 o 25 |
| `minutos_objetivo_max` | integer | sí | 50, 45 o 35 |
| `orden` | integer | sí | |

**Clave primaria:** `codigo` · **Sin columna `id`**

Los minutos objetivo son lo que permite avisar cuando una plantilla de evaluación se pasa.

## `familia`

Las siete familias de trabajo. Catálogo cerrado.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | `DIRECCION_NEGOCIO`, `OPERACIONES`, `CRECIMIENTO`, `TECNOLOGIA`, `CREATIVO`, `TALENTO`, `SEGURIDAD_CRITICA` |
| `nombre` | text | sí | |
| `descripcion` | text | no | |
| `orden` | integer | sí | |

**Clave primaria:** `codigo` · **Sin columna `id`**

La familia es lo que decide qué preguntas se seleccionan y si una evaluación se puede reutilizar.

## `familia_afin`

Qué familias se parecen lo bastante para reutilizar evaluaciones.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `familia_codigo` | text | sí | |
| `familia_afin_codigo` | text | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `familia_codigo` + `familia_afin_codigo` · **Sin columna `id`**
**Restricción:** las dos no pueden ser iguales

**Arranca vacía**, porque Renaser todavía no ha dicho qué familias son afines. Vacía significa que
no se reutiliza nada, que es el comportamiento seguro.

La relación **se guarda en los dos sentidos**: si A es afín a B, hacen falta las dos filas. Es
más simple que una consulta que mire en ambas direcciones cada vez.

## `puesto`

El catálogo de puestos, con su nivel y su familia.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `codigo` | text | sí | |
| `nombre` | text | sí | |
| `nivel_puesto_codigo` | text | sí | |
| `familia_codigo` | text | sí | |
| `es_activo` | boolean | sí | Por defecto verdadero. Desde la `V64` se cambia en Configuración › «Cargos»: desactivado, no se elige en solicitudes, vacantes, altas, cambios ni cargas, y lo que ya lo usa lo conserva |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `codigo`

**Desde la `V64` es también el catálogo de cargos** de la gestión de personas, sin tabla aparte:
`situacion_laboral.puesto_id` apunta aquí. Renombrarlo cambia el nombre en todas partes, vacantes
incluidas.

## `vacante`

Una convocatoria concreta.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `solicitud_talento_id` | bigint | sí | **Toda vacante cuelga de una solicitud** |
| `puesto_id` | bigint | sí | |
| `titulo` | text | sí | Como se publica |
| `descripcion` | text | sí | |
| `proposito` | text | no | |
| `responsabilidades` | text | no | |
| `requisitos` | text | no | Los que se publican |
| `modalidad` | text | no | Texto libre. El panel ofrece tres —Presencial, Híbrido y Remoto— y la exige al crear; las viejas pueden traer otra forma («PRESENCIAL») o nada |
| `horario` | text | no | |
| `ubicacion` | text | no | **La zona o referencia** desde la `V62`: barrio, distrito o dirección, texto libre y opcional. Se ve en la ficha y no se filtra. Antes era el único dato de dónde estaba el puesto |
| `ciudad_ubigeo` | varchar(6) | no | (`V62`) La ciudad del puesto, como código de `ubigeo`: una provincia o `EXT`. Vacío = sin ciudad. Es lo que filtra el portal |
| `compensacion_publica` | text | no | **RETIRADA (`V55`).** Era el sueldo en prosa: «S/ 3500», «a convenir», «según experiencia» o nada. Se conserva por las vacantes creadas antes, pero **ninguna pantalla la lee ni la escribe**, y no viaja en ningún contrato. El sueldo vive en las cuatro columnas de abajo |
| `remuneracion_tipo` | text | sí | (`V55`) `OCULTA`, `FIJA` o `RANGO`. Por defecto `OCULTA`. **Es lo que decide si declarar pretensión al postular es obligatorio** |
| `remuneracion_min` | numeric(12,2) | no | (`V55`) Con `FIJA`, el monto; con `RANGO`, el mínimo. Vacío con `OCULTA` |
| `remuneracion_max` | numeric(12,2) | no | (`V55`) Solo con `RANGO`, y nunca menor que `remuneracion_min` |
| `remuneracion_moneda` | text | no | (`V55`) `PEN` o `USD`. Vacío con `OCULTA` |
| `remuneracion_actualizada_en` | timestamptz | no | (`V55`) Cuándo se cambió el sueldo por última vez. Vacío: nunca se tocó desde que se creó. El portal lo usa para pintar «actualizado el …» sobre el monto nuevo |
| `tipo_cierre` | text | sí | Cómo se cierra: `PERMANENTE` (la cierra alguien del equipo) o `FECHA` (se cierra sola en `cierra_en`). **Desde la `V78` ninguna vacante guarda `PLAZAS`**: la migración pasó las que había a `PERMANENTE`, el servidor rechaza cualquier otro valor con 400 y el CHECK lo sigue admitiendo solo por las filas de antes |
| `plazas` | integer | no | **Ya no se lee** (`V78`): era el número de «Por plazas». Las que tenía una vacante se quedaron en la columna; se vacían si cambia su forma de cierre |
| `abre_en` | timestamptz | no | |
| `cierra_en` | timestamptz | no | Con `tipo_cierre = 'FECHA'`, **cuándo se cierra sola** (`V78`): las 23:59:59 de Lima del día elegido. El servidor pone la hora —toma el día de Lima del instante recibido; la medianoche UTC exacta se lee como ese día UTC, que es como la mandaba el panel antes— y exige un día no anterior a hoy al crear, al editar y al publicar. El sondeo de vencimientos cierra la vacante publicada como mucho un minuto después, con el sistema como autor, y eso vence su Perfil Integral sin terminar. La `V78` pasó las fechas guardadas a las 23:59:59 de Lima de su día. Con `PERMANENTE` no rige nada, y pasar a `PERMANENTE` la vacía |
| `estado` | text | sí | `BORRADOR`, `PUBLICADA`, `CERRADA` |
| `nota_minima` | numeric(5,2) | sí (60) | La nota del Perfil Integral que hace falta para pasar sola a la prueba del puesto con `calificacion_automatica` encendida (V72). Entera, de 0 a 100 (CHECK), 60 por defecto. Quien no llega espera en `PERFIL_POR_CONFIRMAR`: nunca se descarta por nota. Interna, nunca se publica |
| `version_pesos_id` | bigint | sí | Qué versión de pesos rige. **Desde la `V74` se cambia también con candidatos dentro**, mientras la vacante no esté cerrada, archivada ni eliminada: en la misma transacción se recalculan las notas de todos con la versión nueva, sin IA y sin mover a nadie |
| `version_plantilla_prueba_id` | bigint | no | |
| `plantilla_evaluacion_id` | bigint | no | |
| `aplica_evaluacion` | boolean | sí | Apagado, quien postula no recibe la evaluación del banco: va directo a la bandeja del equipo y su única evaluación es la prueba del puesto. Por defecto encendido. En el panel es «Sin evaluación» |
| `origen_preguntas` | text | sí | (`V66`) De dónde salen sus preguntas cuando `aplica_evaluacion` está encendido: `NIVEL` (el banco de la empresa para el nivel del puesto) o `VACANTE` (sus preguntas propias, en un `version_banco` con propósito `PERFIL_INTEGRAL`). Por defecto `NIVEL`, que es lo que quedó en todas las anteriores a la `V66`; **las nuevas nacen con `VACANTE`**, también en RENASER. `NIVEL` solo se elige si la empresa tiene un banco **propio** publicado para ese nivel, y desde la primera postulación no cambia: las dos reglas viven en `ServicioVacantesPanelImpl` |
| `version_banco_fija_id` | bigint | no | (`V74`) La versión del banco de RENASER que rinde esta vacante, fija. **Solo la tiene una vacante de antes de una empresa sin banco propio que leía el de RENASER**: al postular se usa esta y no la última publicada, así que sus candidatos nuevos rinden la misma que los de antes, aunque RENASER publique otra o archive esta. La migración puso la de su evaluación más reciente si ya tenía postulantes, o la publicada de RENASER para su nivel si no; un nivel sin banco publicado se quedó vacío. Se vacía si la vacante deja el banco del nivel, y no vuelve. Vacía en todas las demás |
| `calificacion_automatica` | boolean | sí | Encendido, la postulación se califica sola y pasa sola a la prueba del puesto **si su nota completa del Perfil Integral llega a `nota_minima`** (`V72`); quien no llega espera en `PERFIL_POR_CONFIRMAR`. Tras la prueba, se califica sola y espera a una persona. La prueba al instante (07/10/2026, sin esperar a la nota) se retiró con la `V72`. Por defecto **apagado**: en automático cada postulante cuesta una llamada al modelo desde el momento en que postula |
| `prueba_cierra_en` | timestamptz | no | Cuándo cierra la prueba de esta vacante, para todos. Vacío: se cuentan los días de la versión de la plantilla desde que cada uno empieza. **También se puede fijar sobre una versión `CRONOMETRADA`** (22/09/2026): al empezar rige el plazo que caiga antes entre el reloj y esta fecha, así que no anula el cronómetro — lo que hace es impedir empezar la prueba después de esta fecha. **Con `PRUEBA_PROPIA` (`V68`) es la fecha límite de la prueba del editor**: obligatoria y futura para publicarla, se puede poner antes de publicar y no viaja al copiar la prueba |
| `responsable_usuario_id` | bigint | sí | Quién se hace cargo de contratar |
| `publicada_en` | timestamptz | no | |
| `cerrada_en` | timestamptz | no | |
| `archivada_en` | timestamptz | no | (`V59`) Cuándo se retiró de la lista habitual del panel. Vacío = no archivada, y es lo que trae por defecto `/admin`. **No es un estado**: la vacante sigue `CERRADA` y sus postulaciones quedan como estaban. Desarchivar la vuelve a dejar vacía. Quién la archivó no está aquí: eso lo guarda `auditoria`, con persona, fecha y acción |
| `contexto_actualizado_en` | timestamptz | no | (`V77`) Cuándo cambió por última vez lo que la vacante cuenta a quien postula por WhatsApp: ficha pública, requisitos indispensables, empresa, convocatoria, procedimiento y plazos de la prueba. La fechan triggers; vacía si no cambió desde la `V77`. Ver abajo |
| `eliminada_en` | timestamptz | no | (`V60`) Cuándo se eliminó por **borrado lógico**. Vacío = existe, como todas las anteriores a la `V60`. Con fecha, deja de salir en el panel (lista habitual, Archivadas y su contador), el tablón, «Mis procesos», los rankings, las exportaciones, la selección de sesiones de simulación y los procesos automáticos, y consultarla por id responde 404. **No se borra ninguna fila**. Persona y motivo van en `auditoria`, acción `eliminar_vacante`. No hay vuelta desde el panel: soporte la restaura vaciando la fecha en la base |
| `video_presentacion` | text | no | (`V85`) «Video del puesto»: el enlace de un video de YouTube o de Vimeo propio de esta vacante, de 1 a 500 caracteres, con las mismas reglas que `organizacion.video_presentacion`. Vacío, el portal enseña el de la empresa. Cambiarlo con la vacante publicada se audita y no avisa a nadie. No está en el trigger de `contexto_actualizado_en` |

**Clave primaria:** `id`
**Apunta a:** `organizacion`, `solicitud_talento`, `puesto`, `version_pesos`,
`version_plantilla_prueba`, `plantilla_evaluacion`, `usuario`, `ubigeo` (`ciudad_ubigeo`),
`version_banco` (`version_banco_fija_id`, `V74`)
**Índice parcial (`V62`):** `vacante_ciudad_idx` sobre `ciudad_ubigeo`, solo donde no es nulo

**La ciudad y la zona son dos columnas** desde la `V62`. Con el texto libre de `ubicacion`,
«Lima», «LIMA» y «Selva Alegre» convivían y el portal no podía filtrar por ciudad. La migración
**rescató la ciudad solo cuando el texto era exactamente el nombre de una sola provincia**, sin
mirar mayúsculas, tildes ni espacios de los bordes: «Lima» y «LIMA» quedaron en Lima; «Arequipa,
Perú», «Selva Alegre» o «test» quedaron sin ciudad, y la elige el equipo desde el panel. No
adivina de más a propósito: una ciudad equivocada se filtra mal para cada persona que busca.
`ubicacion` no se tocó: sigue guardando lo que el equipo escribió.

**Restricción `vacante_remuneracion_coherente` (`V55`).** La base hace cumplir las tres formas, no
solo el código: con `OCULTA` los cuatro campos van vacíos; con `FIJA` hay monto en
`remuneracion_min`, `remuneracion_max` vacío y moneda; con `RANGO` hay los dos montos, el máximo
no menor que el mínimo, y moneda. Una vacante `FIJA` sin monto sería una vacante que promete un
sueldo que nadie escribió, y un formulario no es la única forma de escribir en una tabla.

⚠️ **`FIJA` guarda su monto en `remuneracion_min` y deja `remuneracion_max` vacío**, en vez de
tener una columna `monto` aparte. Con una columna aparte, «¿cuánto paga esta vacante?» habría que
mirarlo en dos sitios distintos según el tipo, y toda consulta por rangos llevaría un `COALESCE`.

⚠️ **El suelo y el techo no están en la base, están en el código** (`Remuneracion`): los sueldos
van en **cifras enteras**, mínimo 100 y máximo 1 000 000. Sin decimales a propósito — con ellos no
hay forma de distinguir «3,50» de un 3500 mal tecleado, y ese error publicaba vacantes prometiendo
tres soles y medio. Cien y no el sueldo mínimo legal porque la cifra también viaja en dólares: lo
que se para es el error de magnitud, no la oferta modesta.

⚠️ **Hay una referencia circular** entre `vacante` y `version_plantilla_prueba`: la vacante apunta
a la versión que usa, y una versión puede ser una copia privada de una vacante. Flyway no puede
crear las dos a la vez: se crean las tablas primero y una de las dos claves foráneas se añade
después.

**Restricción `vacante_archivada_solo_si_cerrada` (`V59`).** Solo se archiva una `CERRADA`, y lo
dice también la base: archivar una publicada la sacaría de la lista del panel dejándola viva en
el portal, o sea recibiendo postulaciones que nadie mira. «Sin nadie en carrera» es la otra
mitad de la regla y **no** se comprueba aquí —depende de `postulacion` y cambia con cada
movimiento—: vive en `ServicioVacantesPanelImpl`. La eliminada sigue sujeta a este CHECK: una
archivada tiene que estar `CERRADA`, eliminada o no.

**Índices parciales de las dos listas (`V60`).** `ix_vacante_lista_habitual` (`organizacion_id`,
`creado_en DESC`) `WHERE archivada_en IS NULL AND eliminada_en IS NULL` es el de la pantalla que
más se abre y sustituye al `ix_vacante_sin_archivar` de la `V59`; `ix_vacante_archivadas_vivas`
(`organizacion_id`, `archivada_en DESC`) `WHERE archivada_en IS NOT NULL AND eliminada_en IS
NULL` es el de Archivadas. Ninguno es único, así que archivar o eliminar no tiene ningún orden de
escritura que respetar.

**`contexto_actualizado_en` la escriben triggers, nunca la aplicación** (`V77`). Es una de las
fuentes de `actualizadoEn` y `revisionContexto` de la consulta v2 del bot de WhatsApp. La pone
el trigger `vacante_contexto_actualizado` cuando cambia de verdad alguna de las columnas que esa
consulta cuenta —la ficha pública (`titulo`, `descripcion`, `proposito`, `responsabilidades`,
`requisitos`, `modalidad`, `horario`, `ubicacion`, `ciudad_ubigeo`), el sueldo (`remuneracion_*`),
la convocatoria (`estado`, `publicada_en`, `cerrada_en`) y el procedimiento y los plazos de la
prueba (`aplica_evaluacion`, `instrumento_etapa_tecnica`, `minutos_etapa_tecnica`,
`version_plantilla_prueba_id`, `prueba_cierra_en`)—; guardar lo mismo no la mueve. También la
tocan los triggers de `requisito_objetivo` (un requisito indispensable activo), de `version_banco`
(la prueba propia `PRUEBA_PUESTO` publicada: estado, modalidad, minutos y días) y de
`organizacion` (su `nombre`, en todas sus vacantes). **Si la consulta empieza a contar otra
columna de la vacante, se añade al trigger.**

**«Qué buscar en el CV» no vive en esta tabla** (`V80`). Es privado, así que no va en `requisitos`
ni en ninguna columna que lea el portal o el bot: sus líneas están en `linea_busqueda_cv` (ver
«Qué buscar en el CV», al final de las tablas) y no mueven `contexto_actualizado_en`.

**`eliminada_en` no lleva CHECK, a propósito** (`V60`): una vacante mal creada se elimina esté
donde esté —borrador, publicada, cerrada o archivada—. Quién puede hacerlo lo decide el permiso
`eliminar_vacante`. Dos eliminaciones a la vez no duplican nada: la marca se escribe con un
`UPDATE` condicional (`... WHERE eliminada_en IS NULL`) y la segunda responde 404.

Cerrar una vacante **detiene las postulaciones nuevas pero no cierra las que van a mitad**.

## `vacante_etapa`

El recorrido de una vacante (`V95`): sus etapas, en orden. La etapa siguiente de cada postulación
sale de aquí, no del orden del catálogo.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `vacante_id` | bigint | sí | La vacante. Borrar la vacante se lleva sus filas (`ON DELETE CASCADE`) |
| `etapa_codigo` | text | sí | Una etapa del catálogo `etapa` |
| `orden` | integer | sí | Su lugar en el recorrido, desde 1 (CHECK `orden > 0`). El servicio lo escribe siempre 1, 2, 3… |
| `creado_en` | timestamptz | sí | Por defecto, ahora |

**Clave primaria:** `vacante_id` + `etapa_codigo` · **Único:** `vacante_id` + `orden`
(`vacante_etapa_orden_unico`) · **Sin columna `id`** · **Apunta a:** `vacante`, `etapa`

**El trigger `vacante_etapa_fija_primera`** rechaza, al insertar o actualizar, una fila de una etapa
`fija_primera` con un `orden` distinto de 1 (`check_violation`). Es el último muro: la validación
completa —que empiece por el Perfil Integral, sin repetidas, con códigos que existan y, desde la
`V98`, que termine en la etapa `fija_ultima` si la tiene— vive en el servicio, que responde 400.
Para la etapa `fija_ultima` no hay trigger: solo la exige el servicio.

**Quién la escribe.** Al crear una vacante, el servicio inserta las etapas `en_predeterminado` del
catálogo en el orden de `etapa.orden` (hoy Perfil Integral → Prueba del puesto → Decisión).
`PUT /panel/vacantes/{id}/etapas` borra las filas y escribe las nuevas, **solo mientras la vacante
no tenga ninguna postulación**, de cualquier estado, y no esté cerrada, archivada ni eliminada. La
migración dio a cada vacante que ya existía las cinco etapas, con `orden` = `etapa.orden`. **Una
vacante sin filas se lee como si tuviera las cinco**, en el orden del catálogo.

## `ficha_vacante`

La ficha del método CAZATALENTOS (`V42`): las 10 preguntas al dueño y sus salidas. Una por
vacante; es el insumo del agente REDACTOR. Ver `docs/DISENO-PRUEBA-TECNICA-FICHA-Y-REDACTOR.md`.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `vacante_id` | bigint | sí | Única: una ficha por vacante |
| `organizacion_id` | bigint | sí | |
| `q1_resultado` … `q10_espejo` | text | no | Las 10 respuestas del dueño, con sus palabras. Q10 (espejo) solo aplica si ya contrató antes |
| `gente_en_empresa` / `gente_a_cargo` | integer | no | Los números de Q5, aparte del texto: de ellos se deriva el tamaño |
| `riesgo_1` … `riesgo_4` | text | no | **El orden es la velocidad de daño** y lo decide el dueño: manda en el cuestionario |
| `eliminatoria_1` / `eliminatoria_2` | text | no | Máximo 2, regla del método |
| `requerimiento_1` … `requerimiento_3` | text | no | Lo imprescindible de Q9, máximo 3 |
| `familias` | text | no | `F1`..`F7` separadas por coma (diccionarios de textura, ciclo 4). **No es** el catálogo `familia` de puestos: son taxonomías distintas |
| `tamano` | text | no | Derivado: ≤30 `MICRO` · 31–200 `MEDIA` · 200+ `GRANDE`. La única dependencia de la etapa 2 hacia la 1: elige los pesos de pilar de DIRECCION |
| `estado` | text | sí | `BORRADOR` (a medias) o `COMPLETA` (calculado al guardar; es lo que permite generar) |
| `actualizado_en` | timestamptz | sí | Contra esto se computa «el cuestionario quedó desactualizado» |

**Clave primaria:** `id` · **Único:** `vacante_id` · **Apunta a:** `vacante`, `organizacion`

Casi todo admite NULL a propósito: `BORRADOR` es «a medias mientras el dueño la piensa», y qué
la vuelve `COMPLETA` lo decide el servicio, no la base.

## `plantilla_correo_vacante`

Qué texto de correo usa **esta** vacante en lugar del que el sistema mandaría. Sin fila, sale
el de siempre.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `vacante_id` | bigint | sí | |
| `aviso_codigo` | text | sí | El código que la máquina de estados iba a mandar (`PRUEBA_DISPONIBLE`, `POSTULACION_AVANZA`…) |
| `plantilla_codigo` | text | sí | El que sale en su lugar |
| `creado_en` | timestamptz | sí | |

**Único:** `vacante_id` + `aviso_codigo` · **Apunta a:** `vacante`

No hay clave foránea contra `plantilla_correo`: allí el código se repite por versión, así que
no hay a qué apuntar. Que el código exista y esté activo se comprueba al configurarlo.

## `requisito_objetivo`

Lo único que puede detener una postulación sin que intervenga nadie.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `vacante_id` | bigint | sí | |
| `descripcion` | text | sí | «Licencia de conducir vigente» |
| `regla` | text | sí | La comprobación exacta que se aplica |
| `es_activo` | boolean | sí | |

**Clave primaria:** `id`

Se guarda la **regla exacta**, no solo su descripción: hay que poder demostrar por qué se detuvo
esa postulación.

## `barrera_critica`

Lo que ningún promedio alto compensa, definido por vacante.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `vacante_id` | bigint | sí | |
| `descripcion` | text | sí | |
| `es_activa` | boolean | sí | |

**Clave primaria:** `id`

Antes era un catálogo por nivel. Ahora las define **cada vacante**, y las del nivel se cargan como
valores iniciales que se pueden cambiar.

## `evaluador_estandar`

Quién revisa que la urgencia no baje el nivel, en esta vacante.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `vacante_id` | bigint | sí | |
| `usuario_id` | bigint | sí | |
| `puede_bloquear` | boolean | sí | Por defecto falso |
| `asignado_por_usuario_id` | bigint | sí | |

**Clave primaria:** `id` · **Único:** `vacante_id` + `usuario_id`

Antes se llamaba Bar Raiser. `puede_bloquear` arranca en falso: emite una recomendación
registrada, que es lo que Renaser pide para la primera versión.

**Que no sea del área que contrata** es una comprobación del código: exige mirar la vacante y el
área en la misma consulta.

---

# 6 · Radar de Talento

⚠️ **Estas tres tablas se crean vacías.** El Radar se modela ahora y se construye después.

## `prospecto`

Alguien que interesa aunque no haya vacante.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `persona_id` | bigint | sí | |
| `fuente` | text | sí | `PROCESO_ANTERIOR`, `REFERIDO`, `MANUAL`, `CONVOCATORIA_PERMANENTE` |
| `nivel_estimado_codigo` | text | no | |
| `capacidades` | text | no | |
| `evidencia` | text | no | |
| `disponibilidad` | text | no | |
| `interes` | text | no | |
| `ultima_evaluacion_id` | bigint | no | La evaluación vigente, si la hay |
| `es_activo` | boolean | sí | Falso si retiró el consentimiento |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `persona_id`

Apunta a `persona`, **no duplica sus datos**. Alguien puede ser prospecto y candidato a la vez sin
tener dos fichas.

Un prospecto **solo existe si dio su consentimiento de futuros contactos**. Si lo retira,
`es_activo` pasa a falso.

## `prospecto_familia`

Para qué familias encaja, y cuánto.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `prospecto_id` | bigint | sí | |
| `familia_codigo` | text | sí | |
| `compatibilidad` | numeric(5,2) | no | 0 a 100 |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `prospecto_id` + `familia_codigo` · **Sin columna `id`**

## `contacto_prospecto`

Cada vez que se habló con esa persona.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `prospecto_id` | bigint | sí | |
| `usuario_id` | bigint | sí | Quién lo contactó |
| `canal` | text | sí | |
| `resumen` | text | sí | |
| `ocurrido_en` | timestamptz | sí | |

**Clave primaria:** `id`

---

# 7 · Postulación y su historia

## `estado_postulacion`

Catálogo cerrado de los **18 estados**. Solo cambia con una migración.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | `PERFIL_POR_CONFIRMAR` |
| `nombre` | text | sí | Como se muestra |
| `etapa_codigo` | text | no | Vacío en los estados de entrada y finales |
| `momento_codigo` | text | no | `POR_HABILITAR`, `TURNO_CANDIDATO`, `CALIFICANDO`, `POR_CONFIRMAR` |
| `espera_a` | text | sí | `CANDIDATO`, `SISTEMA`, `TALENTO`, `AREA`, `NADIE` |
| `orden` | integer | sí | Para el recorrido normal |
| `es_final` | boolean | sí | |

**Clave primaria:** `codigo` · **Sin columna `id`**

Guardar **etapa** y **momento** aparte es lo que permite calcular el siguiente estado —el
siguiente momento de esta etapa, o el primero de la siguiente— en vez de mantener a mano una
tabla de transiciones. Desde la `V95` «la siguiente» es la que sigue en el recorrido de la vacante
(`vacante_etapa`), y `orden` ya no decide qué etapa viene después: solo ordena los estados dentro
del catálogo.

`espera_a` es lo que arma la bandeja de trabajo: «muéstrame todo lo que me está esperando a mí».

Los 18: `POSTULADA` · `PERFIL_TURNO_CANDIDATO` · `PERFIL_CALIFICANDO` · `PERFIL_POR_CONFIRMAR` ·
`PRUEBA_TURNO_CANDIDATO` · `PRUEBA_CALIFICANDO` · `PRUEBA_POR_CONFIRMAR` ·
`SIMULACION_POR_HABILITAR` · `SIMULACION_TURNO_CANDIDATO` · `SIMULACION_POR_CONFIRMAR` ·
`VALIDACION_POR_HABILITAR` · `VALIDACION_TURNO_CANDIDATO` · `VALIDACION_POR_CONFIRMAR` ·
`DECISION_TURNO_CANDIDATO` · `DECISION_POR_CONFIRMAR` · `CONTRATADO` · `NO_CONTINUA` · `CERRADA`

## `postulacion`

Un usuario en una vacante.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `uuid` | uuid | sí | El identificador que se muestra al candidato |
| `usuario_id` | bigint | sí | |
| `vacante_id` | bigint | sí | |
| `estado_codigo` | text | sí | Uno solo a la vez, nunca dos |
| `grupo_prioridad` | text | no | `ALTA`, `POTENCIAL_CON_RIESGO`, `NO_PRIORIZADO`, `INCOMPATIBLE` |
| `motivo_cierre` | text | no | Solo en los estados finales de cierre |
| `evaluacion_id` | bigint | no | Cuál evaluación le corresponde |
| `rondas_evidencia_usadas` | integer | sí | Por defecto 0. Tope configurable |
| `pretension_monto` | numeric(12,2) | no | (`V55`) Cuánto dijo que quiere ganar **al postular a esta vacante**. Un monto único, no una banda |
| `pretension_moneda` | text | no | (`V55`) `PEN` o `USD` |
| `pretension_declarada_en` | timestamptz | no | (`V55`) Cuándo lo declaró |
| `movido_en` | timestamptz | sí | Cuándo cambió de estado por última vez |

**Clave primaria:** `id` · **Único:** `usuario_id` + `vacante_id` · `uuid`
**Apunta a:** `organizacion`, `usuario`, `vacante`, `estado_postulacion`, `evaluacion`

`uuid` existe para no exponer un número correlativo: con un `id` secuencial cualquiera puede
adivinar cuántas postulaciones hay.

`grupo_prioridad` es **una columna, no un estado**, y cambia cada vez que se recalifica una etapa.

`motivo_cierre` toma valores distintos según el estado:

| Estado | Motivos |
|---|---|
| `NO_CONTINUA` | `REQUISITO_OBJETIVO`, `BARRERA_CRITICA`, `DECISION_ROJA`, `DECISION_PERSONA`, `PASA_A_RESERVA` |
| `CERRADA` | `INACTIVIDAD`, `CIERRE_MANUAL`, `RETIRO_CANDIDATO`, `PLAZO_VENCIDO`, `BORRADO_DATOS`, `VACANTE_ELIMINADA` |

`VACANTE_ELIMINADA` (`V60`) no es un `CIERRE_MANUAL`, aunque también lo decide una persona: es el
cierre que provoca eliminar la vacante entera, y se separa para que «¿por qué se cerró?» pueda
contestar «porque se retiró la convocatoria» en cualquier informe de motivos.

`PLAZO_VENCIDO` cambió de causa con la `V78` y conserva el nombre: antes, se acabaron los 14 días
del Perfil Integral; desde entonces, **la vacante se cerró —a mano o por su fecha— sin que lo
terminara**. Para separar unas de otras en un informe hay que mirar la fecha de la transición.

`movido_en` es lo que alimenta «cuántos días lleva sin avanzar» y el cierre por inactividad.

**La pretensión es un monto único y no un rango, y es deliberado.** El perfil de la persona sigue
guardando su banda (`perfil_candidato.pretension_min`–`max`): esa es su expectativa general y es
la que prellena el formulario, con el **centro** de la banda. Pero al postular a una vacante
concreta se le pide **un** número, porque es lo único que se puede poner de frente contra el
presupuesto de la vacante y contestar «entra o no entra». Rango contra rango contesta «se
solapan», que no sirve para decidir. La restricción `postulacion_pretension_coherente` obliga a
que los tres campos vayan juntos o ninguno.

⚠️ **Vacío NO significa «no quiso decirlo».** Son tres motivos distintos y el panel tiene que
poder decir cuál es: la postulación es anterior a la `V55`, la vacante tenía el sueldo oculto y no
se le exigió nada, o quien mira no tiene `ver_pretension`. Un guion a secas se lee siempre como el
único de los tres que acusa al candidato.

**Lo declarado vuelve al perfil solo si el perfil estaba vacío.** Propone, nunca pisa: quien ya
tenía su banda escrita se la queda tal cual.

**Al ejecutar un borrado de datos de la ley 29733, los tres campos se vacían.** Es el mismo dato
con el mismo tratamiento declarado que la banda del perfil, que también se borra.

## `transicion_estado`

Cada cambio de estado. **No se modifica ni se borra nunca.**

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `estado_anterior_codigo` | text | no | Vacío en la primera |
| `estado_nuevo_codigo` | text | sí | |
| `usuario_id` | bigint | no | Vacío si lo hizo el sistema |
| `rol_id` | bigint | no | Con qué rol lo hizo |
| `es_sistema` | boolean | sí | |
| `es_por_lote` | boolean | sí | Si se despachó en bloque |
| `motivo` | text | no | **Obligatorio si no es del sistema** |
| `ocurrida_en` | timestamptz | sí | |
| `aviso_al_candidato` | text | no | (`V70`) Cómo se enteró el candidato: `CORREO` (correo y aviso en la campana), `NINGUNO` (movida «sin avisar») o `POR_LA_CAMPANA` (solo el aviso propio, como el cierre por vacante eliminada). **Vacía en todas las anteriores a la `V70`** |

**Clave primaria:** `id`
**Restricción:** `motivo` no puede estar vacío cuando `es_sistema` es falso; `aviso_al_candidato`
es vacío o uno de sus tres valores
**No admite UPDATE ni DELETE**

`es_por_lote` marca las transiciones hechas en bloque. Aunque se despachen cien de una vez,
**cada una guarda su propio motivo**.

Se guarda el rol además del usuario porque una persona puede tener varios, y la auditoría necesita
saber con cuál actuó.

**`aviso_al_candidato` vacía es a propósito** (`V70`): los recordatorios solo cuentan los turnos
que se abrieron con `CORREO`, así que un turno abierto antes del despliegue nunca recibe uno de
golpe. Añadir la columna no actualizó ninguna fila, y por eso el trigger de inmutabilidad no saltó.

## `recordatorio_enviado`

(`V70`) Qué recordatorio salió, o se dio por omitido, para qué turno de una postulación. **El
turno es la transición que lo abrió**: si el candidato vuelve a entrar en el mismo estado, es otra
transición y otro turno, con sus dos recordatorios.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `transicion_estado_id` | bigint | sí | El turno: la transición que lo abrió |
| `tipo` | text | sí | `TRAS_ENTRAR` (el de las 24 horas) o `ANTES_DEL_PLAZO` (el de 24 horas antes de vencer) |
| `plazo_en` | timestamptz | no | La fecha que se recordó. **Solo la lleva `ANTES_DEL_PLAZO`**, y siempre |
| `resultado` | text | sí | `ENVIADO` u `OMITIDO` |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id`
**Apunta a:** `postulacion`, `transicion_estado`
**Únicos y parciales:** `recordatorio_tras_entrar_una_vez` (`transicion_estado_id`) donde
`tipo = 'TRAS_ENTRAR'`, y `recordatorio_antes_del_plazo_una_vez` (`transicion_estado_id`,
`plazo_en`) donde `tipo = 'ANTES_DEL_PLAZO'`: reiniciar el servidor, o dos sondeos a la vez, no
repiten nada. Si la fecha del plazo se mueve, el del plazo puede volver a salir para la nueva, una
sola vez.
**Índice:** `recordatorio_enviado_postulacion_idx` (`postulacion_id`)

**`OMITIDO` es «este ya no sale».** El de las 24 horas se da por gastado solo si cae a menos de
12 horas del del plazo o con el turno ya vencido; a 12 horas justas salen los dos. Queda escrito
para que el sondeo, que corre cada 60 segundos, no lo vuelva a considerar.

**«Darle más tiempo» (`V89`) también escribe `OMITIDO`**, en el turno en que está la persona,
porque no abre turno nuevo: el `TRAS_ENTRAR`, si aún no estaba, para que no salga tarde; y el
`ANTES_DEL_PLAZO` de la fecha nueva cuando esta queda a menos de las horas del recordatorio, porque
saldría justo detrás del aviso de «más tiempo». Con la fecha nueva más lejos, el del plazo sale
una vez con ella, también a quien ya la había empezado.

Cada fila se escribe en la misma transacción que su correo. El aviso de la campana sale después de
confirmarla.

---

# 8 · Criterios y notas

## `criterio`

Cualquier cosa que se puntúa, de la etapa que sea.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `codigo` | text | sí | `RESULTADOS_DEMOSTRABLES` |
| `nombre` | text | sí | |
| `descripcion` | text | no | |
| `etapa_codigo` | text | sí | A qué etapa pertenece |
| `version_plantilla_prueba_id` | bigint | no | **Solo los de la prueba del puesto** |
| `puntos` | numeric(5,2) | no | Solo los de la prueba. Los globales van en `peso_criterio` |
| `metodo_verificacion` | text | sí | `SISTEMA`, `AGENTE` o `PERSONA` |
| `orden` | integer | sí | |

**Clave primaria:** `id`
**Único:** `codigo` + `version_plantilla_prueba_id`, **declarado `NULLS NOT DISTINCT`**

⚠️ **Sin `NULLS NOT DISTINCT` esta restricción no sirve para los criterios globales.** En
PostgreSQL dos NULL no chocan en un índice único, así que los ocho criterios del currículum
—que tienen `version_plantilla_prueba_id` vacío— se podrían insertar repetidos con el mismo
código y nada se quejaría. La alternativa es un índice único parcial sobre `codigo` cuando la
columna es nula.

`metodo_verificacion` dice **quién puede comprobar ese criterio**. El tiempo lo mide el sistema;
la argumentación la califica un agente; el criterio visual lo califica un agente y lo revisa una
persona. Sin esta columna se asume que la IA puede observarlo todo con la misma fiabilidad.

Hay dos clases. **Los globales** —currículum, simulación, validación— tienen
`version_plantilla_prueba_id` vacío y su peso vive en la versión de pesos. **Los de la prueba**
pertenecen a una versión congelada y sus puntos van en la propia fila.

## `nota_criterio`

El puntaje de un criterio para una postulación, y por qué.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `criterio_id` | bigint | sí | |
| `puntaje` | numeric(5,2) | sí | En la simulación y la validación, en la escala del peso del criterio para el nivel en la versión de pesos de la vacante |
| `puntaje_original` | numeric(5,2) | no | (`V75`) La nota tal como la puso quien califica, en la escala del máximo de entonces. Solo la usan los criterios que valen su `peso_criterio` (simulación y validación): al cambiar los pesos de la vacante, `puntaje` se recalcula desde aquí y esta no cambia. La migración la rellenó en esas dos etapas; vacía en las demás |
| `maximo_original` | numeric(5,2) | no | (`V75`) Sobre cuánto se puso `puntaje_original`: el peso del criterio en la versión de la vacante de entonces. Vacío si ese criterio no tenía peso para el nivel |
| `explicacion` | text | sí | **Obligatoria siempre** |
| `origen` | text | sí | `AUTOMATICO`, `AGENTE` o `PERSONA` |
| `confianza` | numeric(5,2) | no | Solo si la puso un agente |
| `ejecucion_ia_id` | bigint | no | Qué ejecución la produjo |
| `calificada_por_usuario_id` | bigint | no | Si la puso una persona |
| `ajustada_por_usuario_id` | bigint | no | Si alguien la cambió después |
| `motivo_ajuste` | text | no | **Obligatorio si hay ajuste** |
| `ajustada_en` | timestamptz | no | |

**Clave primaria:** `id` · **Único:** `postulacion_id`

`resultado_orgulloso` es «cuéntanos qué cambió gracias a tu trabajo y cómo lo comprobaste», que
el formulario exige. Vive aquí y no en la postulación porque es evidencia del candidato, como el
CV, y se vacía junto con él al anonimizar. + `criterio_id`
**Restricción:** `motivo_ajuste` no puede estar vacío si `ajustada_por_usuario_id` no lo está

`origen` dice de dónde salió el valor. En la validación práctica es lo que permite mostrar si la
métrica llegó sola de RENASER OS o la puso el responsable.

**Una nota sin explicación no se guarda.** No es una convención: es una restricción.

**Por qué guardar la nota de partida** (`V75`). Al cambiar los pesos de una vacante con
candidatos, un 7 sobre 15 pasa a 4,67 sobre 10. Si se reescalara desde el último `puntaje`, ir y
volver a la versión de antes dejaba un 7,01 por el redondeo, y un criterio que pasaba por peso 0
se quedaba en 0 para siempre. Calculado desde `puntaje_original` y `maximo_original`, el
resultado solo depende de ellos y del peso de ahora. Cada vez que alguien pone o corrige una nota
de la simulación o la validación (`CalificacionPorCriterio.ponerNota`), las dos se reescriben con
el valor y el máximo de ese momento.

---

# 9 · El currículum

## `cv`

El currículum de una postulación, en sus dos versiones.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `archivo_original_id` | bigint | no | Lo que subió. Se borra al anonimizar |
| `archivo_anonimizado_id` | bigint | no | Lo único que ve la máquina |
| `texto_extraido` | text | no | El texto completo, tal cual salió del archivo. De aquí se rehace el recorte cuando cambia la regla |
| `resultado_orgulloso` | text | no | El texto obligatorio del formulario de postular. Se vacía al anonimizar |
| `texto_anonimizado` | text | no | El texto que **de verdad** viaja al proveedor, sin edad, sexo ni estado civil (`V16`). Desde el 17/11/2026 deja ver los años de experiencia, y cada vez que la IA vuelve a leer el CV se recorta otra vez desde `texto_extraido` con la regla de hoy y se guarda si cambió |
| `anonimizado_en` | timestamptz | no | Cuándo se recortó por última vez. Vacío significa que todavía no ha pasado por ahí |

**Clave primaria:** `id` · **Único:** `postulacion_id`

Son **dos archivos, no uno**. Antes de que la máquina lea un currículum se le quitan foto, edad,
sexo y estado civil, y esa versión recortada es la única que se le envía. Se guarda cuál se mandó
para poder demostrar que la regla se cumplió.

## `enlace_cv`

Portafolio, repositorio, proyectos.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `cv_id` | bigint | sí | |
| `url` | text | sí | |
| `tipo` | text | no | `PORTAFOLIO`, `REPOSITORIO`, `PUBLICACION`, `PRODUCTO`, `OTRO` |

**Clave primaria:** `id`

## `afirmacion_cv`

Algo que el currículum dice, con su clasificación.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `cv_id` | bigint | sí | |
| `texto` | text | sí | |
| `clasificacion` | text | sí | `DEMOSTRADA`, `DECLARADA`, `CONTRADICHA`, `FALTA_INFO` |
| `pregunta_validacion` | text | no | Qué habría que repreguntar |
| `ejecucion_ia_id` | bigint | no | |

**Clave primaria:** `id`

Cuatro valores y no dos. **«Declarada» nunca equivale a mentira**: es algo que hace falta
repreguntar, y por eso la columna de al lado guarda la pregunta.

## `dato_cv`

La ficha que la IA saca del currículum: los datos sueltos, ya ordenados. Llegó con la `V19`.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `nombre` | text | no | |
| `email` | text | no | |
| `telefono` | text | no | Tal cual venía escrito en el CV. Lo usa el Excel del ranking y, si la cuenta no tiene celular, el visor de informes (17/11/2026). ⚠️ El borrado de datos no lo vacía: ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md), n.º 22 |
| `perfil_resumen` | text | no | |
| `habilidades` | text | no | Separadas por `\|`, **no en su propia tabla**: no se consultan por habilidad, se enseñan. Una tabla aparte solo añadiría un JOIN |
| `experiencia_meses_total` | integer | no | |
| `ultimo_puesto` | text | no | |
| `ultima_empresa` | text | no | |
| `ultima_meses_duracion` | integer | no | |
| `educacion_maxima` | text | no | |
| `ejecucion_ia_id` | bigint | no | De qué llamada salió. Es lo que permite **abrir una ficha de hace seis meses y ver qué se le mandó al modelo y qué contestó** |
| `actualizado_en` | timestamptz | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `postulacion_id` · **Apunta a:** `postulacion`, `ejecucion_ia`

Una fila por postulación. Cuando el candidato postula a tres vacantes su currículum se lee tres
veces y quedan tres filas sin relación entre sí: eso es lo que vino a resolver el
[perfil del candidato](#20--el-perfil-del-candidato), que cuelga de la persona.

---

# 10 · Banco de preguntas

## `dimension`

Las 22 cosas que se miden, más los 7 pilares del banco CAZATALENTOS (`V41`: `PIL_INICIATIVA`
… `PIL_INTEGRIDAD`, órdenes 23–29). Los pilares no son dimensiones que se observen: son la
taxonomía con que ese banco agrega y pondera, y viven aquí para que `pregunta_dimension` y
`peso_dimension` sirvan tal cual, sin una tabla más.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | `INT`, `OWN`, `INI`, `CRI`, `SER`, `COM`, `CTL`, `SUP`, `PRI`, `DEC`, `VEL`, `LRN`, `SYS`, `QUA`, `REL`, `AUT`, `PPL`, `BUS`, `POT`, `SELF`, `VAL`, `FIT` |
| `nombre` | text | sí | |
| `definicion` | text | sí | Qué debe observar el sistema |
| `es_obligatoria` | boolean | sí | Trece de las veintidós |
| `orden` | integer | sí | |

**Clave primaria:** `codigo` · **Sin columna `id`**

`es_obligatoria` marca las trece que el sistema tiene que observar siempre. Las otras nueve se
usan en preguntas concretas.

Cuatro de los códigos —`POT`, `SELF`, `VAL`, `FIT`— no están en el banco maestro pero se usan en
preguntas reales. Sin ellos, esas preguntas apuntarían a dimensiones que no existen.

## `version_banco`

Una versión del banco, en borrador o publicada.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | De quién es. **Obligatoria desde la `V37`**: los bancos de Renaser son filas de la plataforma, y desde la `V74` no se prestan a otras empresas |
| `tipo_banco` | text | sí | `NIVEL`, `ALINEACION` o `VACANTE` (`V42`: un banco de una vacante; desde la `V66`, su cuestionario técnico o sus preguntas propias, según `proposito`) |
| `nivel_puesto_codigo` | text | no | Solo si `tipo_banco` es `NIVEL` |
| `etiqueta` | text | sí | |
| `estado` | text | sí | `BORRADOR`, `PUBLICADA` o `ARCHIVADA` |
| `publicada_por_usuario_id` | bigint | no | |
| `publicada_en` | timestamptz | no | |
| `vacante_id` | bigint | no | `V42`. Vacío = banco por nivel, como siempre. Con valor = un banco de ESA vacante: su cuestionario técnico (método CAZATALENTOS etapa 2), desde la `V66` sus preguntas propias y desde la `V67` su prueba técnica escrita en el editor; lo dice `proposito`. Índices parciales: a lo sumo un `BORRADOR` y una `PUBLICADA` por vacante **y propósito** (`V66`) |
| `proposito` | text | no | (`V66`) Solo en los bancos de una vacante: `PERFIL_INTEGRAL` (sus preguntas propias), `CUESTIONARIO_TECNICO` (su cuestionario CAZATALENTOS) o, desde la `V67`, `PRUEBA_PUESTO` (su prueba técnica escrita en el editor). Vacío en los bancos por nivel. Los de vacante que ya existían pasaron a `CUESTIONARIO_TECNICO` |
| `metodo_calificacion` | text | no | `V41`. Vacío = motor de claves versionadas (v0.1 y v3) · `CRITERIOS` = conteo C1..C4 del banco CAZATALENTOS · `PUNTOS` (`V66`) = preguntas propias de una vacante y, desde la `V67`, su prueba técnica: todo suma 100. Es lo que decide qué motor califica |
| `guia_calificacion` | text | no | (`V66`) La guía que la empresa escribe para que la IA califique las abiertas de sus preguntas propias. Hasta 2000 caracteres, como la de la prueba del puesto (`V46`), y con la misma envoltura al mandarla |
| `version_guia` | integer | sí | (`V66`) Por defecto 1. Sube cada vez que se corrigen las instrucciones de la IA de una versión publicada —la guía, el «qué evalúa» o el «qué debe tener»—. Cada nota de una abierta guarda con cuál se calculó (`nota_respuesta.version_guia`), y un resultado que llega calculado con una anterior se descarta. En la prueba del editor (`V67`), igual con `nota_criterio_prueba.version_guia` |
| `enunciado` | text | no | (`V67`) El caso de la prueba técnica, hasta 10 000 caracteres. **Opcional desde la `V68`**, haya o no entregables |
| `consigna_archivo_id` | bigint | no | (`V67`) El enunciado en PDF o Word, como la consigna de las plantillas. Es lo único que se guarda del adjunto: el panel, y el portal después de «Empezar», lo abren con un enlace fresco cada vez |
| `url_consigna` | text | no | (`V67`) **Sin uso desde la `V74`, y vacía**: ni se escribe ni se lee. Era un enlace firmado de 180 días a ese archivo, pensado para el aviso `PRUEBA_DISPONIBLE`, que dejó de llevarlo el 10/10/2026. La migración vació los que había y la columna se queda |
| `materiales` | text | no | (`V67`) Hasta 2000 caracteres |
| `herramientas_permitidas` | text | no | (`V67`) Hasta 1000 caracteres |
| `modalidad` | text | no | (`V67`) `CRONOMETRADA` o `PLAZO_ABIERTO`, que desde la `V68` es «Sin cronómetro»: se trabaja hasta la fecha límite de la vacante. **Sin cambio inesperado**. Que una cronometrada traiga sus minutos lo exige el servidor al publicar: un borrador se escribe por partes |
| `duracion_minutos` | integer | no | (`V67`) Con `CRONOMETRADA`, al menos 5 |
| `plazo_dias` | integer | no | (`V67`) Con `PLAZO_ABIERTO`, al menos 1. **Desde la `V68` ya no se escribe**: la migración lo vació en los borradores, y solo lo conservan las publicadas de antes, que sin fecha límite cuentan esos días desde que se abre |

**Clave primaria:** `id` · **Apunta a:** `archivo` (`consigna_archivo_id`, `V67`)

**Restricciones (`V66`).** `version_banco_proposito_amarrado_check`: hay propósito si y solo si
hay vacante. `version_banco_propias_por_puntos_check`: el propósito `PERFIL_INTEGRAL` —y desde la
`V67` también `PRUEBA_PUESTO`— siempre va con el método `PUNTOS`. **Un trigger, `version_banco_proposito_por_omision`**, pone
`CUESTIONARIO_TECNICO` a un banco de vacante que llegue sin propósito: quien lo crea como antes —el
REDACTOR, un guion, una prueba— no deja una fila a medias, y eso es lo que eran todos hasta la
`V66`.

**Cada empresa lee solo su banco** (`V74`). Hasta entonces una empresa sin banco propio leía las
versiones de la plataforma; ahora las listas y las lecturas por id usan la organización de quien
pregunta, y una vacante de antes que rendía el de Renaser lo tiene fijado en
`vacante.version_banco_fija_id`.

**Una versión publicada no se modifica.** El borrador lo prepara Talento; publicar es de
Dirección.

`tipo_banco` existe porque no se puede deducir del código de la pregunta: las de autogestión se
llaman C01 a C12, pero el «banco C» es el de Ejecución, cuyas preguntas son O01 a O50.

## `pregunta`

Una pregunta dentro de una versión.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_banco_id` | bigint | sí | |
| `codigo` | text | sí | `D01`, `S14`, `O33`, `C07` |
| `bloque` | text | no | Para las de alineación personal |
| `tipo` | text | sí | Los 6 del v0.1 (`ESTILO`…`CONSISTENCIA`), los 8 del v3 (`EF-4`, `SJT-R`, `SEC`, `INV`, `DE`, `CD`, `V`, `PC`), `ABIERTA` (banco CAZATALENTOS, `V41`, y preguntas propias) y, desde la `V66`, `OPCION_UNICA`, `OPCION_MULTIPLE` y `ESCALA`, los de las preguntas propias de una vacante |
| `enunciado` | text | sí | |
| `situacion` | text | no | El contexto, cuando lo hay |
| `logica_interna` | text | no | Qué se espera. **Nunca llega al portal** |
| `es_puntuable` | boolean | sí | Falso en estilo y consistencia |
| `orden` | integer | sí | |
| `peso` | smallint | no | De 0 a 2 (`V20`). **Vacío en las 200 preguntas del v0.1, y eso es lo correcto**: aquel banco no tenía pesos, y ponerle uno inventado cambiaría notas ya dadas |
| `es_clave` | boolean | sí | El ítem clave (★ del documento). En el v3 siempre coincide con peso 2, pero se guarda aparte porque son dos cosas: una dice cuánto vale y la otra que hay que preguntar por ella en la entrevista |
| `es_eliminatorio` | boolean | sí | Descarta aunque el puntaje sea alto. Marcarla **no basta para aplicar el filtro** —la condición vive en `filtro_eliminatorio`—, pero evita mostrarla como si sumara |
| `formula_puntaje` | text | no | La fórmula escrita, en los ítems V que no dan tramos |
| `rangos_de_pregunta_codigo` | text | no | Remite a los tramos de otra pregunta («Misma tabla que D57»). Se guarda la remisión, no una copia: si cambia la de origen, no quedan dos versiones |
| `casos_pedidos` | smallint | no | Cuántos casos se piden. Un «5 campos x 3» son 15 casillas pero **cinco preguntas repetidas tres veces** |
| `c3_esperado` | text | no | Solo `ABIERTA` (`V41`): qué cuenta como dato duro en esta pregunta. La guía del evaluador; el candidato no la ve |
| `c4_esperado` | text | no | Solo `ABIERTA`: qué cuenta como la parte incómoda |
| `senal_de_cero` | text | no | Solo `ABIERTA`: si la respuesta la cumple, el puntaje es 0 y se acaba el cálculo. En la eliminatoria, cumplirla es además descarte |
| `presencial` | boolean | sí | `V42`. La muestra de trabajo del cuestionario técnico: se guarda pero **jamás se envía al candidato** — regala el diagnóstico del negocio. Es del dueño, para su entrevista |
| `puntos` | integer | no | (`V66`) Lo que vale una pregunta propia, entero de 0 a 100. **No es `peso`**, que sigue siendo el multiplicador 0–2 del v3. En el método `PUNTOS` decide esta columna: `es_puntuable` se guarda como `puntos > 0` y nada del método lo lee. Una de 0 puntos se guarda y se ve, pero no suma |
| `criterio_banco_id` | bigint | no | (`V66`) El criterio al que pertenece. Obligatorio para publicar; un borrador puede tener preguntas sin criterio |
| `que_debe_tener` | text | no | (`V66`) «Qué debe tener una buena respuesta», hasta 1000 caracteres. Solo en las abiertas; llega a la IA junto a la respuesta y **nunca al candidato** |

**Clave primaria:** `id` · **Único:** `version_banco_id` + `codigo`
**Índice parcial (`V66`):** `pregunta_criterio_banco_idx` sobre `criterio_banco_id`, solo donde no es nulo

Las de **estilo no suman nota**: solo dibujan el perfil, y el cliente prohíbe expresamente usarlas
como filtro. Las de **consistencia** tampoco: generan alertas. Eso es lo que dice `es_puntuable`.

## `opcion`

Las opciones de respuesta.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `pregunta_id` | bigint | sí | |
| `letra` | text | sí | `A`, `B`, `C`, `D` |
| `texto` | text | sí | |
| `puntaje` | numeric(5,2) | no | **Admite vacío** |
| `valor` | numeric(5,2) | no | El valor de −2 a +2 que EF-4 esconde detrás de cada afirmación (`V20`) |
| `es_distractor` | boolean | sí | Los elementos inventados que INV y DE mezclan, y que el candidato no distingue |
| `orden_correcto` | smallint | no | En SEC, que pide ordenar cinco pasos: el lugar que le toca a este |
| `orden` | integer | no | (`V66`) El orden explícito de las opciones de las preguntas propias. Ordenar por `letra` como texto deja 1, 10, 2… con diez niveles de escala. En la escala es el número del nivel, y el rótulo va en `texto`. Los tipos del v3 siguen ordenándose como antes |

**Clave primaria:** `id` · **Único:** `pregunta_id` + `letra`

`puntaje` admite vacío porque en las preguntas de estilo no hay respuesta correcta, y en algunas
de situación solo se define la opción buena.

En las preguntas propias (`V66`), `puntaje` son los puntos de la opción o del nivel: **enteros**,
y en la opción múltiple pueden ser negativos. Como la columna es `numeric(5,2)` y la comparte el
v3, lo de entero lo exige el servidor al guardar y al publicar, no un CHECK. La `letra` la pone
el servidor; quien escribe las preguntas no la ve.

## `criterio_banco`

(`V66`) Los criterios de las preguntas propias de una vacante: lo que se califica, y lo que la
ficha del candidato enseña con su nota.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_banco_id` | bigint | sí | La versión de preguntas propias a la que pertenece |
| `nombre` | text | sí | No vacío, hasta 120 caracteres |
| `que_evalua` | text | no | Hasta 1000 caracteres. Llega a la IA; nunca al candidato |
| `orden` | integer | sí | |
| `creado_en` | timestamptz | sí | |
| `puntos_calificados` | integer | no | (`V67`) Solo en la prueba técnica: los puntos de su **parte calificada**, de 0 a 100. Vacío o 0 = sin parte calificada. En las preguntas propias no se usa. **Desde la `V69` no se escribe a mano**: con `puntos_del_criterio` puesto, la parte calificada se deduce al leer (el total menos sus cerradas), y esta columna se deja escrita al guardar el criterio y al publicar, con el valor que leerá la calificación. En un borrador puede ir por detrás de sus cerradas |
| `calificador` | text | no | (`V67`) Quién califica esa parte: `IA` o `PERSONA` |
| `puntos_del_criterio` | integer | no | (`V69`) Solo en la prueba técnica: **lo que vale el criterio entero**, cerradas incluidas; es lo que escribe quien arma la prueba. CHECK: vacío o 0 en adelante. Vacío = una versión publicada antes de la `V69`, que lee `puntos_calificados` tal cual; la migración se lo puso a los borradores (cerradas más parte calificada). En las preguntas propias no se usa |

**Clave primaria:** `id` · **Apunta a:** `version_banco`
**Índice:** `criterio_banco_version_idx` sobre `version_banco_id`

**Sus puntos no se guardan**: son la suma de los de sus preguntas. **Se identifica por id**, nunca
por nombre: habrá muchos «Conocimiento técnico» en vacantes distintas. No se reutilizó `criterio`,
que ya mezcla los ocho del currículum con los de la rúbrica de la prueba. **No hay nota por
criterio guardada**: se calcula al leer con las notas de sus preguntas.

**En la prueba técnica (`V67`) las abiertas no llevan puntos**: el criterio vale la suma de sus
cerradas —su parte automática, que tampoco se guarda— más `puntos_calificados`. La nota de esa
parte sí se guarda, en `nota_criterio_prueba`. **Desde la `V69` se guarda el total**
(`puntos_del_criterio`) y la parte calificada sale de restarle las cerradas: si las cerradas
cambian, el criterio sigue valiendo lo mismo. Si lo suman todo no queda parte calificada, y si lo
pasan es una falta al publicar.

## `criterio_banco_entregable`

(`V67`) Qué entregables mira cada criterio de la prueba técnica, **marcado a mano**. Un entregable
puede estar en varios criterios. ⚠️ **Desde la `V68` solo lo leen las versiones publicadas antes
de esa migración**: en las demás «Mira» se deduce al leer del alcance de los entregables
(`entregable_requerido.alcance`) y aquí no se escribe nada. La migración borró las filas de los
borradores abiertos después de pasar sus entregables a generales.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `criterio_banco_id` | bigint | sí | |
| `entregable_requerido_id` | bigint | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `criterio_banco_id` + `entregable_requerido_id` ·
**Apunta a:** `criterio_banco`, `entregable_requerido`
**Índice:** `criterio_banco_entregable_entregable_idx` sobre `entregable_requerido_id`

Es lo que le dice a la IA y a quien califica qué leer, y lo que permite impedir que un criterio de
IA dependa solo de enlaces, que la IA no lee. Lo deducido desde la `V68` sirve para lo mismo.

## `propuesta_preguntas`

(`V66`) Lo que el agente `RECOMENDADOR` propone para completar el borrador de preguntas propias
de una vacante. **No toca el borrador**: una persona agrega lo que quiera.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `vacante_id` | bigint | sí | |
| `indicacion` | text | no | Lo que pidió quien la encargó, hasta 1000 caracteres |
| `puntos_que_faltan` | integer | sí | De 1 a 100: lo que le faltaba al borrador al pedirla, y lo que la propuesta tiene que sumar exactamente |
| `estado` | text | sí | `PEDIDA` (por defecto), `LISTA` o `FALLIDA` |
| `contenido` | jsonb | no | Los criterios y preguntas propuestos, cuando está `LISTA` |
| `motivo_fallo` | text | no | Por qué falló, dicho para quien la pidió |
| `pedida_por_usuario_id` | bigint | no | |
| `creado_en` | timestamptz | sí | |
| `terminada_en` | timestamptz | no | |
| `proposito` | text | sí | (`V67`) `PERFIL_INTEGRAL` (por defecto, lo que eran todas) o `PRUEBA_PUESTO`. Una vacante puede pedir recomendaciones para sus preguntas y para su prueba, y las dos no se pisan |

**Clave primaria:** `id` · **Apunta a:** `organizacion`, `vacante`, `usuario`
**Índice:** `propuesta_preguntas_vacante_idx` sobre (`vacante_id`, `proposito`, `id`): la última de
una vacante para cada propósito. La `V67` sustituyó al de (`vacante_id`, `id`)

`contenido` es `jsonb` porque es una propuesta, no un dato del sistema: nada la lee salvo el panel
que la enseña y el paso que copia lo elegido al borrador, que lo vuelve a validar.

## `opcion_dimension`

Cuánto suma cada opción a cada dimensión.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `opcion_id` | bigint | sí | |
| `dimension_codigo` | text | sí | |
| `incremento` | numeric(5,2) | sí | Normalmente 2 en la principal y 1 en la secundaria |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `opcion_id` + `dimension_codigo` · **Sin columna `id`**

## `pregunta_dimension`

Qué dimensiones evalúa una pregunta abierta, que no tiene opciones.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `pregunta_id` | bigint | sí | |
| `dimension_codigo` | text | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `pregunta_id` + `dimension_codigo` · **Sin columna `id`**

Esta tabla es la que dice **qué pilar alimenta cada respuesta abierta** en el desglose del panel
(`GET /panel/postulaciones/{id}/evaluacion`, desde el 02/09). Se lee **filtrando por el prefijo
`PIL_`**, y el filtro no es un detalle: una misma pregunta puede colgar además de alguna de las 22
dimensiones del catálogo viejo, y esas no son pilares. Es el mismo filtro que aplica
`CalificacionCriterios` al ponderar, y tiene que serlo — agrupar la ficha por una dimensión que
allí no pondera diría que una respuesta sostiene algo que **no mueve ninguna nota**.

Una pregunta sin ningún `PIL_` sale sin pilar, y eso es información, no un hueco. Y si tuviera
dos, el panel se queda con uno solo a propósito: agrupar es repartir cada respuesta en un sitio.
El banco de hoy no produce ese caso.

## `par_consistencia`

Dos preguntas que miden lo mismo y deberían responderse parecido.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_banco_id` | bigint | sí | |
| `pregunta_a_id` | bigint | sí | |
| `pregunta_b_id` | bigint | sí | |
| `diferencia_maxima` | numeric(5,2) | no | A partir de aquí se genera alerta. **Dejó de ser obligatoria en la `V20`**: los pares del v3 no la usan |
| `penalizacion_porcentaje` | numeric(5,2) | no | Cuánto descuenta la contradicción, en los pares del v3 (`V20`) |
| `separacion_minima_items` | smallint | no | Cuántos ítems tienen que mediar entre las dos preguntas para que el candidato no las vea juntas |
| `condicion` | text | no | Cuándo cuenta como contradicción, cuando no basta con la diferencia |

**Clave primaria:** `id` · **Único:** `pregunta_a_id` + `pregunta_b_id`

**Arranca vacía.** Los documentos del cliente dicen que hay preguntas que se comparan entre sí,
pero nunca dicen cuáles con cuáles.

## `campo_caso`

Los campos que hay que llenar en un caso descompuesto (CD). Llegó con la `V20`.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `pregunta_id` | bigint | sí | |
| `orden` | integer | sí | |
| `etiqueta` | text | sí | El rótulo de la casilla |
| `validacion` | text | no | Qué se acepta: la lista de valores, el rango o el límite de caracteres |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `pregunta_id` + `orden` · **Apunta a:** `pregunta`

## `rango_pregunta`

Los tramos de puntaje de los ítems V: según en qué tramo caiga la respuesta, ese es el puntaje.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `pregunta_id` | bigint | sí | |
| `orden` | integer | sí | |
| `condicion` | text | sí | El tramo, tal como lo escribe el documento |
| `puntaje` | numeric(5,2) | sí | Lo que vale caer ahí |
| `genera_bandera` | boolean | sí | Algunos tramos no solo dan 0: además **levantan una bandera para la entrevista** |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `pregunta_id` + `orden` · **Apunta a:** `pregunta`

## `multiplicador_bloque`

Cuánto pesa cada bloque según la familia del puesto: el mismo bloque no vale igual para un
cargo de dirección que para uno de ejecución.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_banco_id` | bigint | sí | |
| `familia_documento` | text | sí | El nombre de familia **tal como lo escribe el documento del cliente** |
| `familia_codigo` | text | no | La familia del catálogo, cuando se ha podido casar |
| `bloque` | text | sí | |
| `multiplicador` | numeric(4,2) | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `version_banco_id` + `familia_documento` + `bloque`
**Apunta a:** `version_banco`, `familia`

Se guardan **las dos** formas de nombrar la familia a propósito: la del documento no siempre
coincide con el catálogo, y perder la original impediría rastrear de dónde salió el número.

## `umbral_nivel`

A partir de qué porcentaje se considera cada resultado.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_banco_id` | bigint | sí | |
| `porcentaje_min` | numeric(5,2) | sí | Desde cuánto aplica |
| `resultado` | text | sí | Lo que se concluye |
| `nivel` | text | no | La etiqueta del nivel, si la hay |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `version_banco_id` + `porcentaje_min`
**Apunta a:** `version_banco`

Cuelgan de la **versión** y no de la configuración general: cambiar un umbral no puede mover la
nota de quien ya se evaluó.

## `filtro_eliminatorio`

Los cinco filtros de la sección 0.4 del documento: descartan al candidato **aunque su puntaje
sea alto**.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_banco_id` | bigint | sí | |
| `codigo` | text | sí | |
| `descripcion` | text | sí | |
| `preguntas` | text | sí | Los códigos a los que mira, separados por coma. Son varios porque **la misma regla aplica al ítem equivalente de cada banco** (D70, C44, O39) |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `version_banco_id` + `codigo` · **Apunta a:** `version_banco`

Aquí vive la condición; `pregunta.es_eliminatorio` solo sirve para no mostrar la pregunta como
si sumara.

---

# 11 · Plantilla de evaluación

Es lo que decide **qué preguntas del banco le tocan a cada vacante**. Sin esto, el banco entero se
aplicaría a todos, que es justo lo que el cliente pide evitar.

## `plantilla_evaluacion`

Una receta de selección de preguntas, versionada.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `nombre` | text | sí | |
| `nivel_puesto_codigo` | text | sí | |
| `familia_codigo` | text | no | Vacío si vale para todas |
| `version` | integer | sí | |
| `estado` | text | sí | `BORRADOR` o `PUBLICADA` |
| `minutos_objetivo` | integer | sí | |
| `vigencia_meses` | integer | sí | Cuánto se puede reutilizar lo respondido |
| `publicada_por_usuario_id` | bigint | no | |
| `publicada_en` | timestamptz | no | |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `nombre` + `version`

`minutos_objetivo` es lo que permite avisar al creador cuando la configuración se pasa de 60
minutos. `vigencia_meses` decide cuánto tiempo se puede reutilizar lo respondido en otra vacante.

## `cuota_plantilla_evaluacion`

Cuántas preguntas de cada tipo y dimensión entran.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `plantilla_evaluacion_id` | bigint | sí | |
| `tipo_banco` | text | sí | `NIVEL` o `ALINEACION` (su CHECK no admite `VACANTE`: una plantilla no pide preguntas del cuestionario de una vacante) |
| `tipo_pregunta` | text | no | Vacío si no importa el tipo |
| `dimension_codigo` | text | no | Vacío si no importa la dimensión |
| `cantidad_min` | integer | sí | |
| `cantidad_max` | integer | sí | |

**Clave primaria:** `id`
**Restricción:** `cantidad_min` no puede ser mayor que `cantidad_max`

---

# 12 · Evaluación

Esta área cuelga del **usuario**, no de la postulación. Es lo que permite no hacerle repetir lo
que ya contestó.

## `evaluacion`

Las respuestas de un usuario a una plantilla concreta.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `usuario_id` | bigint | sí | |
| `plantilla_evaluacion_id` | bigint | sí | |
| `version_banco_nivel_id` | bigint | sí | |
| `version_banco_alineacion_id` | bigint | no | |
| `reutiliza_de_evaluacion_id` | bigint | no | De cuál sacó el núcleo ya respondido |
| `estado` | text | sí | `PENDIENTE`, `EN_CURSO`, `TERMINADA`, `VENCIDA` |
| `vence_en` | timestamptz | no | Plazo para completarla. **En el Perfil Integral, vacío mientras está abierta** (`V78`): nace sin fecha y dura hasta que la vacante se cierra; al cerrarse, la que no se entregó pasa a `VENCIDA` con el momento del cierre aquí, que es el límite que cuenta la consulta de WhatsApp. El cuestionario técnico CAZATALENTOS sigue naciendo con `dias_plazo_evaluacion` |
| `iniciada_en` | timestamptz | no | |
| `terminada_en` | timestamptz | no | |
| `vigente_hasta` | timestamptz | no | Hasta cuándo se puede reutilizar |
| `contexto_actualizado_en` | timestamptz | no | (`V77`) Cuándo cambió por última vez lo que la evaluación cuenta por WhatsApp. Nace con `now()` y el trigger `evaluacion_contexto_actualizado` la mueve solo si cambian `estado`, `vence_en`, `iniciada_en` o `terminada_en`. Vacía en las anteriores a la `V77`. La aplicación la lee y nunca la escribe |

**Clave primaria:** `id`
**Apunta a:** `organizacion`, `usuario`, `plantilla_evaluacion`, `version_banco`, `evaluacion`

`vence_en` y `vigente_hasta` son **dos cosas distintas**: el primero es el plazo para terminarla;
el segundo, hasta cuándo sirve para otra vacante.

**La `V78` quitó la fecha a las del Perfil Integral abiertas** (`PENDIENTE` o `EN_CURSO`) en
vacantes publicadas: hasta entonces vencían a los 14 días de postular. A nadie se le avisó: solo
ganaron tiempo. Las que seguían abiertas en vacantes ya cerradas no las tocó la migración: las
vence el sondeo en su primera vuelta tras desplegar, con los avisos de siempre (ver
[Estados de la postulación](03-ESTADOS-POSTULACION.md), «Se cierra la convocatoria»).

**`reutiliza_de_evaluacion_id` es lo que hace posible la reutilización parcial.** La regla no es
todo o nada: el núcleo común se reutiliza y las preguntas propias del puesto se vuelven a
generar. Así que cuando alguien postula a un puesto de familia afín se crea una evaluación
**nueva** —que contiene solo lo regenerado— y esta columna apunta a la anterior, de donde sale el
núcleo.

Para calcular la nota se leen las dos: las respuestas propias y las de la cadena. Con una sola
referencia desde la postulación no se podría, porque habría que elegir entre reutilizarlo todo o
nada.

La cadena tiene **un solo eslabón**: una evaluación nueva reutiliza de una anterior, y esa
anterior ya no reutiliza de ninguna. Encadenar más haría imposible saber qué versión del banco
respondió cada cosa.

Que haya empezado lo dice `iniciada_en`, **no un estado de la postulación**. Esa es la razón de
que los estados bajaran de 25 a 18.

**La evaluación de las preguntas propias de una vacante** (`V66`) es del propósito
`PERFIL_INTEGRAL`, guarda en `version_banco_nivel_id` la versión publicada de las preguntas de esa
vacante —el candidato queda atado a ella aunque después se publique otra— y **no lleva plantilla ni `vigente_hasta`**: su
tiempo lo dice la versión y no se reutiliza en otra vacante. Por eso la `V66` quitó el CHECK
`evaluacion_plantilla_solo_del_perfil_check` de la `V43`, y la exigencia de plantilla para las
demás del Perfil Integral vive ahora en `ServicioEvaluacionImpl`, que es el que sabe de dónde sale
cada una.

## `orden_pregunta`

En qué orden se le mostró cada pregunta y sus opciones.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `evaluacion_id` | bigint | sí | |
| `pregunta_id` | bigint | sí | |
| `posicion` | integer | sí | |
| `orden_opciones` | text | sí | `C,A,D,B` |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `evaluacion_id` + `pregunta_id` · **Sin columna `id`**
**Único:** `evaluacion_id` + `posicion`

Sin esta tabla **no se puede reproducir el examen tal como lo vio**. Es la única forma de mostrar
meses después exactamente lo que rindió.

También es lo que congela qué preguntas le tocaron de todo el banco: la plantilla decide las
cuotas, y aquí queda la selección concreta.

## `respuesta`

Lo que contestó.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `evaluacion_id` | bigint | sí | |
| `pregunta_id` | bigint | sí | |
| `opcion_id` | bigint | no | En las cerradas |
| `texto` | text | no | En las abiertas. Se vacía al anonimizar |
| `segundos` | integer | no | Cuánto tardó |
| `respondida_en` | timestamptz | sí | |
| `detalle` | jsonb | no | La respuesta de los formatos del banco v3, que no caben en una opción ni en un texto: el orden de una secuencia, los campos de un caso, la matriz (`V21`). Los ítems V siguen usando `texto` |

**Clave primaria:** `id` · **Único:** `evaluacion_id` + `pregunta_id`
**Restricción:** la pregunta tiene que estar en `orden_pregunta` de esa evaluación

Se guarda al momento, así que si se corta la luz retoma donde quedó. Una vez enviada no puede
volver atrás a cambiarla.

⚠️ **La fila desaparece si el candidato vacía el recuadro** (16/09/2026): mandar la respuesta en
blanco la borra, y esa pregunta queda sin responder. Antes se rechazaba y el texto anterior se
quedaba guardado, que es lo que hacía imposible cuadrar lo que enseñaba la pantalla con lo que
contaba el sistema. Los seis formatos del banco v3 —los que responden en `detalle`— son la
excepción y no borran. El porqué, y lo que habrá que decidir el día que se califique con el
examen abierto, está en [Modelo de datos](05-MODELO-DE-DATOS.md).

## `nota_respuesta`

El puntaje de esa respuesta y por qué.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `respuesta_id` | bigint | sí | |
| `puntaje` | numeric(5,2) | sí | La nota que vale. De 0 a 4 en los bancos de siempre; en las preguntas propias (`V66`), de 0 a los puntos de la pregunta. El CHECK de la base pasó a 0..100, y el 0..4 de los métodos de siempre lo exige el código al guardar (`PuenteCalificacionIaImpl`): **fuera de rango se rechaza, no se acota** |
| `explicacion` | text | sí | **Obligatoria siempre** |
| `evidencia_citada` | text | no | Qué parte de la respuesta usó |
| `confianza` | numeric(5,2) | no | |
| `ejecucion_ia_id` | bigint | no | |
| `ajustada_por_usuario_id` | bigint | no | |
| `motivo_ajuste` | text | no | **Obligatorio si hay ajuste** |
| `ajustada_en` | timestamptz | no | |
| `c1_episodio` … `c4_incomodidad` | boolean ×4 | no | `V41`, solo bancos `CRITERIOS`: qué criterios vio el agente. El `puntaje` sale de **contarlos en código**, no de la aritmética del modelo. **Vacías = ese banco no las medía**, no «no cumplió ninguna» |
| `cumple_senal_cero` | boolean | no | Si la respuesta cumple la señal de 0 de su pregunta → puntaje 0 |
| `puntaje_ia` | numeric(5,2) | no | (`V66`) La nota que había puesto la IA, guardada en el **primer** ajuste a mano y nunca más tocada: así la ficha enseña las dos. Vacía si nadie la ajustó, y también si la puso una persona porque la IA no pudo —entonces `explicacion` lleva el motivo— |
| `version_guia` | integer | no | (`V66`) Con qué guía de la versión se calculó (`version_banco.version_guia`). Vacía en los métodos de siempre y en las que puso una persona sin IA |

**Clave primaria:** `id` · **Único:** `respuesta_id`

**Cambiar los puntos de una pregunta propia con candidatos dentro** (`V66`) escala `puntaje` y
`puntaje_ia` en proporción al máximo nuevo (12 de 20 pasa a 9 de 15), también en una nota ajustada,
que conserva su motivo. Lo cerrado no se reescribe: se calcula al leer con los puntos de la versión.

`evidencia_citada` guarda qué parte de la propia respuesta usó el agente para justificar la nota.
Es lo que permite discutir una calificación sin releerlo todo.

**Las cinco columnas de la `V41` ya llegan al panel, y los patrones del cuestionario ya son
consultas.** Desde el 02/09 `GET /panel/postulaciones/{id}/evaluacion` devuelve las cuatro señales
de cada respuesta y calcula sobre ellas `SIN_INCOMODIDAD` y `SOLO_NOSOTROS` — **contando filas, sin
otra pasada de IA**, que es exactamente para lo que la `V41` las persistió. Hasta entonces se
guardaban y no las veía nadie: el panel enseñaba el número y no de qué estaba hecho.

⚠️ **Las cinco se escriben juntas o no se escribe ninguna.** `PuenteCalificacionIa` descarta la
nota de un banco `CRITERIOS` a la que le falte cualquiera de ellas, así que basta mirar
`c1_episodio` para saber si esa nota trae señales. Por eso el panel puede decidir con una sola
columna si enseña el bloque o lo omite — y por eso **nunca sustituye un nulo por `false`**: las
notas del v0.1 y del v3 no midieron nada de esto, y cuatro falsos convertirían cada evaluación
anterior a CAZATALENTOS en un cero de cuatro que nadie le puso.

⚠️ **El `puntaje` no es la suma a secas de las cuatro.** Es 0 si `cumple_senal_cero`, y 0 también
si falta `c1_episodio` aunque las otras tres estén; y una pregunta que declare tope lo recorta —la
regla dura de R11, «sin ninguna cifra, el máximo es 2»—. Leer el puntaje como el conteo y ver un 0
con casillas marcadas parece un error de cálculo y no lo es: la fórmula entera vive en
`FormulasCazatalentos.puntaje`.

## `repregunta`

Lo que el agente vuelve a preguntar cuando la respuesta es superficial.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `respuesta_id` | bigint | sí | |
| `texto` | text | sí | |
| `busca` | text | no | `NUMERO`, `CONTEXTO`, `ACCION_PROPIA`, `HERRAMIENTA`, `RESULTADO`, `APRENDIZAJE` |
| `orden` | integer | sí | |
| `ejecucion_ia_id` | bigint | no | |

**Clave primaria:** `id` · **Único:** `respuesta_id` + `orden`

Son dos tablas y no columnas sueltas porque puede haber varias por respuesta. El tope está en
`parametro`: el cliente avisa de no convertir cada pregunta en una entrevista interminable.

## `respuesta_repregunta`

Lo que contestó a esa repregunta.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `repregunta_id` | bigint | sí | |
| `texto` | text | sí | Se vacía al anonimizar |
| `respondida_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `repregunta_id`

## `resultado_alineacion`

El semáforo de cada uno de los tres bloques.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `evaluacion_id` | bigint | sí | |
| `bloque` | text | sí | `DINERO`, `MADUREZ`, `AUTOGOBIERNO` |
| `semaforo` | text | sí | `VERDE`, `AMBAR`, `ROJO` |
| `explicacion` | text | no | |

**Clave primaria:** `id` · **Único:** `evaluacion_id` + `bloque`

**Un rojo no descarta a nadie.** Genera hipótesis y preguntas de validación.

⚠️ **Esta tabla está vacía y nadie la llena todavía.** Ningún agente escribe los semáforos: el
catálogo de agentes tiene el de alineación pendiente. Desde el 25/08 el panel **sí la lee** —
`GET /panel/postulaciones/{id}/evaluacion` devuelve `alineacion`—, así que hoy esa lista sale
vacía siempre. Vacía significa «no calculado», no «todo en verde».

## `alerta`

Contradicciones y respuestas demasiado ideales.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `tipo` | text | sí | `CONTRADICCION` o `DEMASIADO_IDEAL` |
| `descripcion` | text | sí | |
| `pregunta_a_id` | bigint | no | |
| `pregunta_b_id` | bigint | no | |
| `ejecucion_ia_id` | bigint | no | |
| `confirmada_por_usuario_id` | bigint | no | |

**Clave primaria:** `id`

Cuelga de la **postulación** y no de la evaluación, porque una contradicción puede salir de cruzar
la evaluación con la prueba o con la simulación.

Una alerta **nunca descarta a nadie**. Queda visible en la ficha y se convierte en preguntas para
la conversación final.

---

# 13 · Perfil de Talento

## `perfil_talento`

El retrato consolidado de una postulación. No es una nota.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `adecuacion` | numeric(5,2) | no | Qué tan compatible es con el cargo |
| `potencial` | numeric(5,2) | no | |
| `alto_rendimiento` | numeric(5,2) | no | |
| `confianza_evidencia` | numeric(5,2) | sí | Cuánta evidencia respalda esto |
| `resumen` | text | no | |
| `version_pesos_id` | bigint | sí | Con qué versión se lee su nota. Al cambiar los pesos de la vacante (`V74`) pasa a la nueva; el retrato no cambia |
| `ejecucion_ia_id` | bigint | no | |
| `actualizado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `postulacion_id`

`confianza_evidencia` distingue a quien fue evaluado a fondo de quien apenas dejó rastro. Sin
ella, un perfil con dos etapas hechas y otro con cinco se leen igual.

## `hallazgo_perfil`

Cada fortaleza o riesgo, con su tipo y su evidencia.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `perfil_talento_id` | bigint | sí | |
| `tipo` | text | sí | `FORTALEZA`, `RIESGO_CRITICO`, `RIESGO_DESARROLLABLE`, `PREFERENCIA`, `FALTA_EVIDENCIA` |
| `descripcion` | text | sí | |
| `evidencia` | text | no | En qué se basa |
| `es_canalizable` | boolean | sí | Si se puede aprovechar en otro rol |
| `sugerencia` | text | no | Cómo desarrollarlo o mitigarlo |

**Clave primaria:** `id`

Los cinco tipos **no se pueden mezclar**, que es una regla explícita del cliente. Un riesgo
desarrollable y una falta de evidencia parecen lo mismo en una lista y significan cosas opuestas:
uno es algo que la persona hace mal y se puede corregir; el otro es algo que no sabemos.

## `sugerencia_puesto`

«Encajaría mejor en otro sitio».

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `perfil_talento_id` | bigint | sí | |
| `puesto_id` | bigint | no | |
| `familia_codigo` | text | no | Si no hay un puesto concreto |
| `motivo` | text | sí | |
| `ejecucion_ia_id` | bigint | no | |

**Clave primaria:** `id`

**No mueve nada sola**: es información para que una persona decida.

---

# 14 · Prueba del puesto

## `plantilla_prueba`

La prueba de un puesto.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `puesto_id` | bigint | no | Vacío si vale para varios |
| `nombre` | text | sí | |
| `es_activa` | boolean | sí | |

**Clave primaria:** `id`

⚠️ **Arranca VACÍA.** Aquí decía «arranca con once plantillas cargadas» y no es cierto: ninguna
migración inserta una sola fila. Las once del requisito son un objetivo, no una semilla, y las
pruebas que existen se cargan **por la API con los guiones de `scripts/`**. Corregido el
01/09/2026.

## `version_plantilla_prueba`

Una versión concreta. Si tiene vacante, es una copia privada de esa vacante.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `plantilla_prueba_id` | bigint | sí | |
| `vacante_id` | bigint | no | Si está, es una variante de esa vacante |
| `version` | integer | sí | |
| `enunciado` | text | sí | |
| `url_consigna` | text | no | Dónde vive el enunciado completo, para que el aviso al candidato lo llevara (`V29`). **Desde el 10/10/2026 el aviso ya no lo lleva**: `{{enlacePrueba}}` va vacía, porque el caso se lee dentro del reloj. Se sube desde el panel mientras la versión está en `BORRADOR`; el enlace se firma para 180 días. **La `V74` no la toca**, aunque vació la de `version_banco`: aquí no hay id de archivo y este enlace es la única pista de dónde está el PDF |
| `materiales` | text | no | |
| `herramientas_permitidas` | text | no | De dónde puede sacar información, **incluida la IA** |
| `modalidad` | text | sí | `CRONOMETRADA` (lo normal) o `PLAZO_ABIERTO` (solo para cargar las viejas) |
| `duracion_minutos` | integer | no | **Solo si es cronometrada.** Al menos 5; **sin techo** desde el 31/08/2026 |
| `plazo_dias` | integer | no | **Solo si es de plazo abierto.** Días para entregar |
| `minuto_cambio_min` | integer | no | Inicio del rango |
| `minuto_cambio_max` | integer | no | Fin del rango |
| `minutos_extra` | integer | no | Cuánto tiene para adaptarse tras el cambio |
| `guia_calificacion` | text | no | Lo que esta prueba le dice al agente que la califica: qué mirar, qué pesa en este oficio, qué error descarta. **Máximo 2000 caracteres** (`V46`) |
| `estado` | text | sí | `BORRADOR` o `PUBLICADA` |
| `publicada_en` | timestamptz | no | |

**Clave primaria:** `id` · **Único:** `plantilla_prueba_id` + `version`
**Restricción:** si `modalidad` es `CRONOMETRADA`, `duracion_minutos` es obligatorio; si es
`PLAZO_ABIERTO`, lo es `plazo_dias`
**Restricción:** `minuto_cambio_min` no puede ser mayor que `minuto_cambio_max`
**Restricción:** `guia_calificacion` no pasa de 2000 caracteres (`V46`)

⚠️ **Aquí decía además que los dos minutos del cambio «tienen que caber dentro de
`duracion_minutos`», y esa restricción no existe** — ni en la `V15` ni en ninguna posterior, ni
tampoco en el código. Nunca existió. Lo que lo hacía cierto en la práctica era el rango 60-120
que se exigía al publicar, y ese rango se retiró. Ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md).

⚠️ **`duracion_minutos` ya no es la última palabra sobre el reloj.** Si la vacante que rinde esta
versión fijó `minutos_etapa_tecnica`, mandan los suyos, y la prueba se comporta como cronometrada
aunque aquí ponga `PLAZO_ABIERTO`. Esta columna no se toca: la misma versión la puede rendir otra
vacante que no fije nada.

**Decidido el 15/08: las pruebas nuevas son `CRONOMETRADA`.** El cronómetro y el cambio a mitad
son justo la mejora que Renaser quiere; las cinco pruebas de `insumos/pruebas-tecnicas/` son
anteriores y valen como **modelo de contenido y de tono, no de formato**.

`PLAZO_ABIERTO` se queda por una sola razón: poder cargar esas cinco tal como están y adaptarlas
sin reescribirlas fuera del sistema. No es una modalidad que se ofrezca en una vacante nueva. Si
se decide que nunca se usará, quitar `modalidad` y `plazo_dias` es un cambio de una línea
**mientras no exista la migración**.

**El cambio inesperado ya no tiene minuto fijo**: hay un rango, y al empezar el intento se sortea
uno concreto. Si fuera siempre el mismo, el segundo candidato ya sabría cuándo llega. Solo aplica
a las cronometradas.

Que los puntos de la rúbrica sumen 100 **se comprueba al publicar**, no al guardar el borrador.
Eso vive en el código: la base no distingue esos dos momentos con una restricción simple.

## `variante_cambio`

Las distintas formas que puede tomar el cambio inesperado.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_plantilla_prueba_id` | bigint | sí | |
| `texto` | text | sí | |
| `orden` | integer | sí | |

**Clave primaria:** `id` · **Único:** `version_plantilla_prueba_id` + `orden`

## `pregunta_prueba`

El catálogo de preguntas de la prueba: previas, universales y del puesto. **No tiene
`organizacion_id`**: desde el 05/10/2026 solo la plataforma lo lista, le añade preguntas y las
elige para una versión; a cualquier otra empresa la API le responde 404. Sin migración.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `codigo` | text | sí | |
| `enunciado` | text | sí | |
| `tipo` | text | sí | `PREVIA`, `UNIVERSAL` o `ESPECIFICA` |
| `puesto_id` | bigint | no | Solo en las específicas |
| `revela` | text | no | «Criterio», «Tradeoffs»… |
| `orden` | integer | sí | |

**Clave primaria:** `id` · **Único:** `codigo`

Antes eran 17 fijas para todos. Ahora hay tres tipos: las **previas** se responden antes de
producir, y cada plantilla elige entre 8 y 10 **universales** más 3 a 5 **específicas**.

## `pregunta_version_plantilla`

Cuáles eligió esta plantilla.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `version_plantilla_prueba_id` | bigint | sí | |
| `pregunta_prueba_id` | bigint | sí | |
| `orden` | integer | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `version_plantilla_prueba_id` + `pregunta_prueba_id` · **Sin columna `id`**

Que sean entre 8 y 10 universales y 3 a 5 específicas se comprueba al publicar, en el código.

## `entregable_requerido`

Qué cosas distintas tiene que entregar, cada una con su regla.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `version_plantilla_prueba_id` | bigint | no | La plantilla de la que cuelga. **Obligatoria hasta la `V67`**; ahora va vacía en los de la prueba del editor |
| `version_banco_id` | bigint | no | (`V67`) La versión de la prueba del editor de la que cuelga |
| `nombre` | text | sí | `MVP funcional`, `Video explicativo`, `Plano o esquema` |
| `detalle` | text | sí | La regla: «máximo 5 minutos», «máx. 10 diapositivas». Es lo que lee el candidato |
| `formato` | text | sí | `ARCHIVO`, `ENLACE` o `CUALQUIERA` |
| `es_obligatorio` | boolean | sí | |
| `orden` | integer | sí | |
| `que_debe_tener` | text | no | (`V67`) «Qué debe tener una buena entrega», hasta 1000 caracteres. Llega a la IA y a quien califica, **nunca al portal** |
| `alcance` | text | no | (`V68`) Solo en la prueba del editor: `PREGUNTA` (el archivo de `pregunta_id`), `TODA_LA_PRUEBA` (un general que reúne el resultado de toda la prueba) o `PREGUNTAS` (un general que reúne las respuestas de las preguntas de `entregable_cubre_pregunta`). De él se deduce qué criterios lo miran. Vacío = un entregable de una plantilla, o uno publicado antes de la `V68`, que sigue con su «Mira» marcado a mano en `criterio_banco_entregable` |
| `pregunta_id` | bigint | no | (`V68`) Con `PREGUNTA`, la pregunta del editor de la que es el archivo. Quitar la pregunta quita el archivo |

**Clave primaria:** `id` · **Único:** `version_plantilla_prueba_id` + `orden`
**Restricción `entregable_requerido_de_una_version_check` (`V67`):** cuelga de una plantilla o
de una versión del editor, exactamente de una
**Restricciones (`V68`):** `entregable_requerido_alcance_pregunta_check` —hay `pregunta_id` si y
solo si el alcance es `PREGUNTA`— y `entregable_requerido_alcance_del_editor_check` —solo un
entregable del editor lleva alcance—
**Índice parcial (`V67`):** `entregable_requerido_version_banco_idx` sobre `version_banco_id`,
solo donde no es nulo
**Índice único y parcial (`V68`):** `entregable_requerido_uno_por_pregunta_idx` sobre
`pregunta_id`, solo donde no es nulo: una pregunta pide como mucho un archivo

Antes esto era una columna de texto libre en la versión de la plantilla, y no servía: **el
sistema no podía decir «falta el video»**, ni la rúbrica podía puntuar un entregable concreto.

Las cinco pruebas reales de `insumos/pruebas-tecnicas/` piden entre uno y cuatro entregables
distintos, cada uno con su propia regla: producto funcional más video de 5 minutos más documento
de 1 página; o documento de 5 páginas más plano más imágenes más video. Una presentación de 10
diapositivas cuenta como uno solo. Por eso es una tabla y no una columna.

## `entregable_cubre_pregunta`

(`V68`) Las preguntas que cubre un entregable general de alcance `PREGUNTAS` en la prueba del
editor. Lo miran los criterios de esas preguntas.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `entregable_requerido_id` | bigint | sí | El entregable general |
| `pregunta_id` | bigint | sí | Una pregunta de la misma versión que reúne |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `entregable_requerido_id` + `pregunta_id` ·
**Apunta a:** `entregable_requerido`, `pregunta`
**Índice:** `entregable_cubre_pregunta_pregunta_idx` sobre `pregunta_id`

Un general de alcance `PREGUNTAS` sin ninguna fila aquí no cubre nada y no se publica. Si se
quita la única pregunta que cubría, el general queda sin cubrir y sale como falta.

## `intento_prueba`

Cuando un candidato rinde.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `version_plantilla_prueba_id` | bigint | no | La versión congelada con que rindió. **Obligatoria hasta la `V67`**; vacía en la prueba del editor |
| `version_banco_id` | bigint | no | (`V67`) La versión de la prueba del editor con que rindió (RF-138: queda atado a ella) |
| `iniciado_en` | timestamptz | sí | Desde aquí corre el reloj |
| `vence_en` | timestamptz | sí | Cuándo se le cierra. **Se calcula al empezar y se guarda**: entre el reloj de la prueba (`ahora + minutos`) y la fecha de la vacante (`prueba_cierra_en`) rige **el que caiga antes**, y sin ninguno de los dos, los días de la versión de la plantilla desde que empieza. ⚠️ **Los días nunca acercan la fecha de la vacante**, solo un cronómetro puede; y con `plazo_propio` manda la fecha puesta a mano. **En la prueba del editor (`V68`)** una «Sin cronómetro» vence en la fecha límite, y al mover esa fecha a quien ya abrió una cronometrada le queda lo que llegue antes entre su inicio más los minutos y la nueva fecha: mover la fecha no le alarga el reloj |
| `plazo_propio` | boolean | sí | A esta persona se le fijó su fecha a mano, con «El plazo de esta persona» o, desde la `V89`, con «Darle más tiempo». Mover la de la vacante no se la toca |
| `entregado_en` | timestamptz | no | Cuándo se entregó. Vacío = no llegó a entregarse. «Darle más tiempo» (`V89`) lo vacía junto con `no_completada` y `es_entrega_automatica` |
| `es_entrega_automatica` | boolean | sí | Si lo entregó el reloj por él |
| `no_completada` | boolean | sí | (`V67`) Por defecto falso. Solo en la prueba del editor: venció con algo sin responder o sin un entregable obligatorio y **se cerró sin entregar**. No se califica, no gasta IA y la postulación no cambia de etapa sola. `entregado_en` guarda cuándo se cerró, para que el barrido no lo vuelva a mirar. **Desde la `V89` sale en el ranking como «No la completó»**, solo en «Toda la tanda», y «Darle más tiempo» la vuelve a falso |
| `mas_tiempo_en` | timestamptz | no | (`V89`) La última vez que el equipo le dio más tiempo. Vacía si nunca se le dio. Es lo que la ficha cuenta («más tiempo dado el 18 nov por Ana: …») y la marca con la que el recordatorio previo al plazo alcanza también a quien ya la había empezado. **No es un historial**: el historial entero (fecha anterior, nueva, motivo y quién) está en `auditoria`, acción `dar_mas_tiempo_prueba` |
| `mas_tiempo_por_usuario_id` | bigint → `usuario` | no | (`V89`) Quién le dio más tiempo la última vez |
| `mas_tiempo_motivo` | text | no | (`V89`) Por qué. Va con `mas_tiempo_en`: las dos o ninguna (CHECK) |
| `variante_cambio_id` | bigint | no | Cuál le tocó. Nunca en la prueba del editor, que no tiene cambio inesperado |
| `minuto_cambio` | integer | no | El sorteado dentro del rango |
| `cambio_mostrado_en` | timestamptz | no | |
| `contexto_actualizado_en` | timestamptz | no | (`V77`) Cuándo cambió por última vez lo que el intento cuenta por WhatsApp. Nace con `now()` y el trigger `intento_prueba_contexto_actualizado` la mueve solo si cambian `iniciado_en`, `vence_en`, `plazo_propio`, `entregado_en`, `no_completada` o la versión. Vacía en los anteriores a la `V77`. La aplicación la lee y nunca la escribe |

**Clave primaria:** `id` · **Único:** `postulacion_id`
**Restricciones (`V67`):** `intento_prueba_de_una_version_check` —de una plantilla o de una
versión del editor, exactamente de una— e `intento_prueba_no_completada_cerrada_check` —uno no
completado tiene `entregado_en`—. **(`V89`):** `intento_prueba_mas_tiempo_con_motivo_check` —quien
recibió más tiempo lleva su motivo—

El reloj lo lleva el servidor. Si cierra la página, el tiempo sigue corriendo. **No hay
acumulador de pausas porque no se puede pausar.**

`vence_en` se guarda en vez de calcularse cada vez: así el barrido que busca relojes agotados es
una consulta sobre una columna indexada, y no depende de que la plantilla siga igual.

Cuando se acaba, el sistema entrega solo. **No existe entregar tarde**, y por eso hay una marca en
vez de un estado. **En la prueba del editor (`V67`) solo se entrega sola si está completa**; si
falta algo, se cierra con `no_completada`. Desde la `V89` esa persona sale en el ranking como «No
la completó», solo en «Toda la tanda», y el equipo puede darle más tiempo desde su ficha: la
prueba vuelve a abrirse con sus respuestas y sus archivos, que nunca se tocaron.

Estas columnas y la nota son además **lo que decide el texto de la pestaña «Prueba del puesto»**
del ranking cuando esa persona no tiene nota de etapa (`V89`): con `entregado_en` y sin
`no_completada`, «Pendiente de calificación»; con `no_completada`, o sin abrir (`iniciado_en`
vacío) y con `vence_en` ya pasado, «No la completó»; abierta y sin entregar, «En curso»; y sin
abrir con plazo vigente o sin fecha, «Sin empezar». **No se guarda ningún estado nuevo**: se
calcula al leer, también el «se le pasó la fecha sin abrirla», que el barrido no cierra. Ver
[La prueba del puesto, por dentro](PRUEBA-DEL-PUESTO.md).

## `entregable`

Lo que sube o el enlace que pega.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `intento_prueba_id` | bigint | sí | |
| `entregable_requerido_id` | bigint | sí | **Cuál de los que se le pidieron es** |
| `archivo_id` | bigint | no | |
| `enlace` | text | no | |
| `version` | integer | sí | Por si entrega varias veces |
| `subido_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `intento_prueba_id` + `entregable_requerido_id` + `version`
**Restricción:** tiene que tener archivo o enlace, no puede estar vacío de los dos

Saber cuál de los pedidos es cada archivo es lo que permite avisar de que falta uno antes de que
se acabe el plazo, y lo que permite que un criterio de la rúbrica apunte a un entregable
concreto: «claridad del video» no se puntúa mirando el documento.

## `respuesta_prueba`

Sus respuestas a las preguntas de la prueba.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `intento_prueba_id` | bigint | sí | |
| `pregunta_prueba_id` | bigint | no | La pregunta del catálogo. **Obligatoria hasta la `V67`**; vacía en la prueba del editor |
| `pregunta_id` | bigint | no | (`V67`) La pregunta de la versión del editor a la que responde |
| `texto` | text | no | Se vacía al anonimizar. **Obligatorio hasta la `V67`**: una cerrada del editor no lleva texto |
| `opcion_id` | bigint | no | (`V67`) La opción elegida en una de opción única o en una escala |
| `detalle` | jsonb | no | (`V67`) Las marcadas de una de opción múltiple, en `detalle.marcadas`: la misma forma que en la evaluación |
| `respondida_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `intento_prueba_id` + `pregunta_prueba_id`
**Restricción `respuesta_prueba_de_una_pregunta_check` (`V67`):** responde a una pregunta del
catálogo o a una del editor, exactamente a una
**Índice único y parcial (`V67`):** `respuesta_prueba_pregunta_unica_idx` sobre
(`intento_prueba_id`, `pregunta_id`), solo donde `pregunta_id` no es nulo

⚠️ **Aquí también, la fila desaparece si el candidato vacía el recuadro** (16/09/2026). Es la
misma regla que en la evaluación, y hasta esa fecha esta pantalla no la seguía: el vacío se
rechazaba antes de llegar a decidirse nada, lo cual en una prueba cronometrada era un error en
mitad del reloj por haber borrado lo que uno mismo escribió. En la prueba del editor (`V67`)
pasa lo mismo con una cerrada sin opción marcada.

## `nota_criterio_prueba`

(`V67`) La nota de la **parte calificada** de un criterio de la prueba escrita en el editor, para
un intento. **Por el id del criterio de esa versión**, nunca por código ni por nombre: con
criterios por vacante hay muchos que se llaman igual. No se usa `nota_criterio`, cuya clave ajena
apunta a `criterio` y que mezcla las tres etapas.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `intento_prueba_id` | bigint | sí | |
| `criterio_banco_id` | bigint | sí | |
| `puntaje` | numeric(6,2) | sí | La que vale, de 0 a la parte calificada del criterio. El CHECK de la base es 0..100; el tope del criterio lo pone el código |
| `puntaje_ia` | numeric(6,2) | no | La que puso la IA, guardada en el **primer** ajuste a mano y nunca más tocada |
| `explicacion` | text | sí | |
| `evidencia` | text | no | Lo que citó la IA |
| `origen` | text | sí | `IA` (la puso el agente, aunque después se ajustara) o `PERSONA` |
| `confianza` | numeric(5,2) | no | |
| `ejecucion_ia_id` | bigint | no | |
| `version_guia` | integer | no | Con qué guía se calculó (`version_banco.version_guia`). Vacía si la puso una persona; un resultado calculado con una guía vieja se descarta |
| `calificada_por_usuario_id` | bigint | no | |
| `ajustada_por_usuario_id` | bigint | no | |
| `motivo_ajuste` | text | no | Obligatorio si hay ajuste |
| `ajustada_en` | timestamptz | no | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `intento_prueba_id` + `criterio_banco_id` ·
**Apunta a:** `intento_prueba`, `criterio_banco`, `ejecucion_ia`, `usuario`
**Índice:** `nota_criterio_prueba_criterio_idx` sobre `criterio_banco_id`
**Restricción:** un ajuste (`ajustada_por_usuario_id`) lleva `motivo_ajuste` no vacío

**Solo se guarda la parte calificada.** La automática —las cerradas— se calcula al leer con los
puntos que tenga la versión, así que cambiar una clave mal puesta mueve la nota de todos a la vez
sin reescribir nada. La nota del criterio es la suma de las dos; uno con parte calificada sin
fila aquí está **pendiente**, y la nota de la etapa no existe hasta que todos están enteros.

---

# 15 · Simulación de trabajo

## `sesion_simulacion`

Una fecha con cupo. No hay límite de cuántas se crean.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `fecha_hora` | timestamptz | sí | |
| `duracion_minutos` | integer | sí | Hasta 120 |
| `modalidad` | text | sí | `GRUPAL` o `INDIVIDUAL` |
| `lugar` | text | no | |
| `enlace` | text | no | Si es a distancia |
| `cupo` | integer | sí | |
| `estado` | text | sí | `PUBLICADA`, `LLENA`, `CANCELADA`, `TERMINADA` |
| `enunciado` | text | no | El ejercicio de la sesión |
| `creada_por_usuario_id` | bigint | sí | |

**Clave primaria:** `id`

`modalidad` arranca en grupal y es configurable: antes el modelo daba por hecho que siempre era
grupal y presencial.

## `sesion_responsable`

Quién conduce cada sesión. Son varios, así que va en su propia tabla.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `sesion_simulacion_id` | bigint | sí | |
| `usuario_id` | bigint | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `sesion_simulacion_id` + `usuario_id` · **Sin columna `id`**
**Apunta a:** `sesion_simulacion`, `usuario`

## `sesion_vacante`

Para qué vacantes sirve esa sesión: una, varias o todas.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `sesion_simulacion_id` | bigint | sí | |
| `vacante_id` | bigint | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `sesion_simulacion_id` + `vacante_id` · **Sin columna `id`**

El candidato solo ve las sesiones de su vacante.

## `inscripcion_sesion`

El candidato eligió esta fecha.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `sesion_simulacion_id` | bigint | sí | |
| `postulacion_id` | bigint | sí | |
| `inscrita_en` | timestamptz | sí | |
| `asistio` | boolean | no | Vacío hasta que alguien lo marca |
| `marcada_por_usuario_id` | bigint | no | |
| `es_vigente` | boolean | sí | Falso si la sesión se canceló y eligió otra |

**Clave primaria:** `id`
**Único parcial:** `postulacion_id` cuando `es_vigente`

`es_vigente` permite guardar el historial: si su primera sesión se canceló, esa inscripción se
queda como estaba y se crea otra.

Esta tabla es lo que permite que los tres momentos que antes eran estados —elegir fecha, esperar
el día, estar en la sesión— sean uno solo: la bandeja los distingue cruzando la inscripción con
la fecha de la sesión.

⚠️ **No lleva `organizacion_id`, y eso obliga a comprobarla por sus dos lados.** La empresa está
en la sesión y está en la postulación, no aquí. Quien cargue una inscripción por su id a secas
—las marcas, la asistencia— tiene que mirar las dos: comprobar solo una deja pasar una
inscripción ajena, y marcar asistencia sobre ella **transiciona la postulación de la otra
empresa**. Comprobar las dos no es redundante: una inscripción cuya sesión fuera de una empresa
y cuya postulación fuera de otra son datos rotos, y así no llegan a existir.

Desde la `V40` estas filas también salen por el panel: `GET /sesiones-simulacion/{id}/inscritos`
devuelve el `id` de la inscripción —que es lo que las marcas y la asistencia piden por ruta—,
junto con `inscrita_en`, `asistio` y el nombre del candidato. `asistio` vacío significa **que
nadie ha marcado nada todavía**, que no es lo mismo que «no vino»: eso es `false`, y además
apaga `es_vigente`.

## `tramo_simulacion`

Cómo se reparten los minutos de esta sesión.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `sesion_simulacion_id` | bigint | sí | |
| `codigo` | text | sí | `CONTEXTO`, `PREGUNTAS`, `EJECUCION`, `CAMBIO`, `ENTREGA`, `CONVERSACION` |
| `nombre` | text | sí | |
| `minuto_inicio` | integer | sí | |
| `minuto_fin` | integer | sí | |

**Clave primaria:** `id` · **Único:** `sesion_simulacion_id` + `codigo`

Era un catálogo global de seis filas. Ahora **cada sesión guarda los suyos**, porque el reparto es
configurable. Se copian de un valor por defecto al crear la sesión: 0–10, 10–20, 20–80, 80–100,
100–105, 105–120.

## `informacion_critica`

Qué debería preguntar un candidato fuerte, qué es opcional y qué hay que descubrir.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `sesion_simulacion_id` | bigint | sí | |
| `tipo` | text | sí | `DEBE_PREGUNTAR`, `OPCIONAL` o `DEBE_DESCUBRIR` |
| `texto` | text | sí | |
| `orden` | integer | sí | |

**Clave primaria:** `id`

Es lo que permite evaluar la calidad de sus preguntas sin adivinar. Si no se declara de antemano
qué debería haber preguntado, calificar «no preguntó lo importante» es una opinión.

## `marca_tiempo_simulacion`

Los momentos **observables** que el sistema anota solo.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `inscripcion_sesion_id` | bigint | sí | |
| `evento` | text | sí | Ver abajo |
| `ocurrida_en` | timestamptz | sí | Con precisión de segundos |

**Clave primaria:** `id` · **Único:** `inscripcion_sesion_id` + `evento`

Los eventos son: `INICIO`, `PRIMERA_PREGUNTA`, `INICIO_TRABAJO`, `PRIMERA_EVIDENCIA`,
`APARECE_CAMBIO`, `ABRE_CAMBIO`, `PRIMERA_REACCION_CAMBIO`, `COMUNICA_RIESGO`, `ENTREGA`,
`AUTOCRITICA`.

⚠️ **Antes había una marca para «cuándo detectó el bloqueo», y ya no existe.** El cliente lo
prohíbe expresamente: no se puede registrar lo que alguien pensó, solo lo que hizo. Lo que queda
es cuándo apareció el bloqueo y cuándo el candidato lo abrió, que son dos actos observables.

## `pregunta_generada`

Las 3 a 5 preguntas para la conversación final, y qué se respondió.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `texto` | text | sí | |
| `alerta_id` | bigint | no | De qué contradicción salió |
| `ejecucion_ia_id` | bigint | no | |
| `respuesta` | text | no | Lo que contestó, en breve |
| `riesgo_resuelto` | boolean | no | Vacío hasta la conversación |
| `observacion` | text | no | |
| `registrada_por_usuario_id` | bigint | no | |
| `orden` | integer | sí | |
| `motivo` | text | no | Por qué se le hace esa pregunta (`V23`). **Una pregunta cuyo motivo no se ve no se puede repreguntar bien.** Las que se registran a mano entran sin él |

**Clave primaria:** `id`

Las genera un agente a partir de las contradicciones entre currículum, evaluación, prueba y
simulación. La conversación dura unos 15 minutos y **no se vuelve a preguntar lo que ya está
demostrado**.

`riesgo_resuelto` es lo que evita un módulo de entrevista aparte: con eso y la observación basta.

---

# 16 · Validación práctica y decisión

## `validacion`

El periodo de trabajo.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `modalidad` | text | sí | `SIMULACION_EXTENDIDA` o `TRABAJO_REAL` |
| `tipo_vinculacion` | text | no | **Obligatorio si la modalidad es trabajo real** |
| `dias` | integer | sí | Configurable. Arranca en 7 |
| `inicio_en` | timestamptz | no | |
| `fin_en` | timestamptz | no | Fecha concreta, no calculada |
| `estado` | text | sí | `POR_HABILITAR`, `EN_CURSO`, `TERMINADA` |
| `habilitada_por_usuario_id` | bigint | no | Quién dio el visto bueno |
| `responsable_usuario_id` | bigint | no | |

**Clave primaria:** `id` · **Único:** `postulacion_id`
**Restricción:** `tipo_vinculacion` no puede estar vacío si `modalidad` es `TRABAJO_REAL`

La modalidad de trabajo real **no se puede habilitar** hasta que `tipo_vinculacion` esté
registrado. Es lo que impide que una aceptación digital sustituya una obligación legal.

**Una fila por postulación, para siempre.** Nace `POR_HABILITAR` al entrar en Validación —con
«Avanzar» o con un movimiento manual desde otra etapa— y, si la persona sale y vuelve, se
reutiliza esta misma fila sin cambiarle nada (05/10/2026). Salir de Validación tampoco la toca.
Las métricas, en su tabla, se quedan igual.

`fin_en` se guarda como fecha concreta para que el barrido que cierra periodos vencidos sea una
consulta directa.

## `etapa`

Las cinco etapas del embudo. Catálogo cerrado: solo cambia con una migración, y desde la `V95` es
la lista de la que cada vacante elige las suyas (`vacante_etapa`).

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | `PERFIL_INTEGRAL`, `PRUEBA_PUESTO`, `SIMULACION`, `VALIDACION`, `DECISION` |
| `nombre` | text | sí | |
| `orden` | integer | sí | El orden del catálogo, que es también el del recorrido con el que nace una vacante |
| `descripcion` | text | sí | (`V95`) La explicación corta que Talento lee en la ⓘ de «Etapas de esta vacante». No puede ser solo espacios (CHECK `etapa_descripcion_no_vacia`): una etapa nueva no se registra sin ella. La migración puso los textos aprobados de las cinco |
| `fija_primera` | boolean | sí (false) | (`V95`) Va siempre primera en todo recorrido y no se quita ni se mueve. Solo `PERFIL_INTEGRAL` |
| `fija_ultima` | boolean | sí (false) | (`V98`) Si el recorrido de una vacante tiene esta etapa, va siempre la última: se puede quitar, pero no mover. Solo `DECISION`; como máximo una etapa del catálogo |
| `en_predeterminado` | boolean | sí (false) | (`V95`) Forma parte del recorrido con el que nace una vacante nueva: `PERFIL_INTEGRAL`, `PRUEBA_PUESTO` y `DECISION` |

**Clave primaria:** `codigo` · **Único parcial:** `fija_ultima` donde es verdadera
(`etapa_una_sola_fija_ultima`, `V98`): una sola etapa puede ir siempre la última · **Sin columna
`id`**

⚠️ **Cada etapa necesita además su pieza en el código** (`DefinicionDeEtapa`): una fila sin ella
no deja arrancar la aplicación. Cómo se agrega una, en [Estados de la
postulación](03-ESTADOS-POSTULACION.md), «Cómo agregar una etapa».

## `nota_etapa`

La nota de cada etapa, atada a la versión de pesos con que se calculó.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `etapa_codigo` | text | sí | |
| `puntaje` | numeric(5,2) | sí | Sobre 100 |
| `version_pesos_id` | bigint | sí | **Nunca vacío** |
| `calculada_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `postulacion_id` + `etapa_codigo`

Apuntar a la versión de pesos es lo que permite reproducir la decisión tal como se tomó. **Las
notas históricas no se recalculan solas.** Solo cambian cuando la vacante cambia de versión de
pesos (`V74`), y entonces cambian todas las de la vacante a la vez: se recalculan y pasan a decir
la versión nueva. La de la prueba del puesto no cambia de valor —lleva sus propios puntos—, solo de
versión. La fila de `decision` no se toca.

## `decision`

El semáforo final.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `semaforo` | text | sí | `VERDE`, `AMBAR`, `ROJO`, `SIN_DATOS`, `RESERVA` |
| `nota_global` | numeric(5,2) | no | Orientativa, no decide sola |
| `version_pesos_id` | bigint | sí | Con qué versión se decidió. Un cambio de pesos de la vacante (`V74`) no la reescribe, ni a `nota_global`: es lo que se decidió con la vara de entonces |
| `decidida_por_usuario_id` | bigint | no | Vacío mientras la propone el sistema |
| `motivo` | text | no | **Obligatorio cuando decide una persona** |
| `decidida_en` | timestamptz | no | |

**Clave primaria:** `id` · **Único:** `postulacion_id`

**Cinco valores, no cuatro.** «Sin datos» es distinto de rojo —falta evidencia, no falla la
persona— y «reserva» es distinto de los dos: la persona vale, pero para otra cosa.

## `barrera_detectada`

Una barrera crítica encontrada en un candidato concreto.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `barrera_critica_id` | bigint | sí | |
| `explicacion` | text | sí | En qué se basa |
| `ejecucion_ia_id` | bigint | no | |
| `confirmada_por_usuario_id` | bigint | no | **Vacío hasta que una persona la confirma** |
| `confirmada_en` | timestamptz | no | |
| `descartada_en` | timestamptz | no | Si la persona dice que no aplica |

**Clave primaria:** `id` · **Único:** `postulacion_id` + `barrera_critica_id`

La puede detectar la máquina, pero **mientras `confirmada_por_usuario_id` esté vacío no bloquea a
nadie**.

## `opinion_evaluador_estandar`

Su revisión escrita.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `usuario_id` | bigint | sí | |
| `texto` | text | sí | |
| `bloquea` | boolean | sí | Solo si su asignación se lo permite |
| `resuelta_en` | timestamptz | no | Si bloqueaba y ya se resolvió |

**Clave primaria:** `id` · **Único:** `postulacion_id` + `usuario_id`

`bloquea` solo puede ser verdadero si `evaluador_estandar.puede_bloquear` lo era. En la primera
versión arranca en falso: emite una recomendación registrada.

## `evidencia_adicional`

Lo que se pide cuando sale ámbar.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `numero` | integer | sí | 1 o 2. Tope configurable |
| `motivo` | text | sí | Qué duda hay que resolver |
| `enunciado` | text | sí | |
| `solicitada_por_usuario_id` | bigint | sí | |
| `entregada_en` | timestamptz | no | |
| `puntaje` | numeric(5,2) | no | |
| `explicacion` | text | no | |

**Clave primaria:** `id` · **Único:** `postulacion_id` + `numero`

El tope está en `parametro`, con 2 por defecto. Al llegar, el sistema ya no permite otra y obliga
a decidir con lo que hay. Sin tope, una postulación puede quedar dando vueltas para siempre.

---

# 17 · Configuración

## `version_pesos`

Una versión de todos los pesos.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `etiqueta` | text | sí | |
| `estado` | text | sí | `BORRADOR` o `PUBLICADA` |
| `publicada_por_usuario_id` | bigint | no | |
| `publicada_en` | timestamptz | no | |
| `peso_busqueda_cv` | numeric(5,2) | sí (25) | (`V80`) Cuánto pesa «Qué buscar en el CV» dentro de la nota del CV, en %, igual para todos los niveles: nota del CV = criterios generales × (1 − p) + lo buscado × p. De 0 a 50 (CHECK `version_pesos_peso_busqueda_cv_check`). La migración dejó en 25 todas las que existían, también las copias de las empresas, y no tiene efecto hasta que una vacante tenga líneas. Se copia al copiar la versión. Publicada no se edita: se crea otra y se elige en la vacante |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `etiqueta`

## `peso_etapa`

Cuánto pesa cada etapa. **Ya no depende del nivel.**

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `version_pesos_id` | bigint | sí | |
| `etapa_codigo` | text | sí | |
| `peso` | numeric(5,2) | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `version_pesos_id` + `etapa_codigo` · **Sin columna `id`**

El nivel **salió de la clave**. Los pesos son 40 / 30 / 15 / 15 para todos, y lo que cambia por
vacante es a qué versión apunta.

Que sumen 100 se comprueba al publicar, en el código.

**Desde la `V95` se reparten entre las etapas del recorrido de cada vacante**, al calcular y sin
escribir nada aquí: cada etapa del recorrido con fila pesa lo suyo dividido entre la suma de las
del recorrido, por 100, con dos decimales, y la última que pesa absorbe el redondeo. Con la v4 y
Perfil Integral → Prueba → Decisión, 57,14 y 42,86. Una etapa sin fila no cuenta en la nota
global ni la espera.

## `peso_componente_perfil`

Cómo se reparte el 40% del Perfil Integral.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `version_pesos_id` | bigint | sí | |
| `componente` | text | sí | `CV`, `PSICOMETRICO`, `EVALUACION` |
| `peso` | numeric(5,2) | sí | 10, 5 y 25 |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `version_pesos_id` + `componente` · **Sin columna `id`**

El módulo psicométrico todavía no existe. De la tercera versión de pesos en adelante su 5% está
repartido entre los otros dos, y por eso esto son datos y no números escritos en el código.

⚠️ **En la versión inicial sembrada `PSICOMETRICO` sigue valiendo 5, y nadie lee ese peso.** La
nota del Perfil Integral se calcula solo con `CV` y `EVALUACION`, reescalada sobre lo que suman
esos dos; el psicométrico no entra ni en la suma ni en el divisor. Aun así el componente se
admite al guardar y la comprobación de publicar cuenta su peso dentro de lo que los componentes
tienen que sumar, así que una versión que le dé peso pasa todas las puertas. Ver
[Defectos conocidos](DEFECTOS-CONOCIDOS.md).

## `peso_dimension`

Cuánto pesa cada dimensión en cada nivel.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `version_pesos_id` | bigint | sí | |
| `nivel_puesto_codigo` | text | sí | |
| `dimension_codigo` | text | sí | |
| `peso` | numeric(5,2) | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** los tres primeros · **Sin columna `id`**

Aquí el nivel **sí** sigue mandando: el criterio de negocio pesa en Dirección y casi nada en
Ejecución.

## `peso_criterio`

Cuánto vale cada criterio en cada nivel, en las tres etapas globales.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `version_pesos_id` | bigint | sí | |
| `nivel_puesto_codigo` | text | sí | |
| `criterio_id` | bigint | sí | |
| `peso` | numeric(5,2) | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** los tres primeros · **Sin columna `id`**

Es donde viven los ocho criterios del currículum con su reparto por nivel, los diez de la
simulación y las nueve métricas de la validación.

## `parametro`

Los valores sueltos.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `codigo` | text | sí | |
| `valor` | text | sí | |
| `tipo` | text | sí | `ENTERO`, `TEXTO`, `BOOLEANO`, `LISTA` |
| `descripcion` | text | sí | En lenguaje normal |
| `modificado_por_usuario_id` | bigint | no | |
| `modificado_en` | timestamptz | no | |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `codigo`

Arranca con: días sin avanzar antes de cerrar (60), tope de rondas de evidencia adicional (2),
cupo por defecto de una sesión, tope de repreguntas por respuesta, y **qué datos se ocultan del
currículum** antes de mandárselo a la máquina.

La `V61` suma tres, **solo de la plataforma** —antes de saber quién escribe no se sabe de qué
empresa es—: `minutos_vida_recuperacion` (60, cuánto vale el enlace de contraseña nueva),
`max_recuperaciones_por_hora` (3 enlaces por cuenta y hora) y `max_recuperaciones_por_ip_hora`
(30 solicitudes por dirección IP y hora). Si faltan, el código usa esos mismos valores.
⚠️ **La pantalla dice «Vale por 60 minutos» escrito a mano**: si se cambia
`minutos_vida_recuperacion`, hay que cambiar ese texto en el portal y en el panel. ⚠️ **El tope
por IP se cuenta en la memoria del servidor**, no en la base: se reinicia cada vez que el
servidor arranca.

La `V70` suma tres, **en todas las organizaciones** —un parámetro que no existe no se puede editar
desde el panel—: `recordatorios_activos` (`BOOLEANO`, `true`: si se mandan los recordatorios del
banco y de la prueba), `recordatorio_horas_tras_el_turno` (`ENTERO`, 24: horas desde que le toca
hasta el primero) y `recordatorio_horas_antes_del_plazo` (`ENTERO`, 24: horas antes de vencer en
que sale el segundo; desde la `V78` solo lo recibe la prueba, porque el Perfil Integral no tiene
fecha). Las empresas dadas de alta después los copian de la plataforma.

`dias_plazo_evaluacion` (`ENTERO`, 14, de la `V22`) **solo rige ya el cuestionario técnico
CAZATALENTOS**: cuántos días tiene el candidato para responderlo desde que se le habilita. Hasta
la `V78` fijaba también el plazo del Perfil Integral; desde entonces el Perfil Integral no lo lee
—dura hasta que la vacante se cierra— y la migración reescribió su `descripcion` para decirlo.
No se borra porque ese cuestionario lo sigue usando.

La `V73` suma uno, **solo de la plataforma**: `whatsapp_novedades_activo` (`BOOLEANO`, `false`),
el interruptor de la beta de WhatsApp. Encendido —y con `WHATSAPP_MODO` distinto de `apagado`—,
las vacantes de RENASER ofrecen al candidato recibir sus novedades por WhatsApp; apagado, EX no
anuncia, no vincula y no encola avisos. Se enciende cuando el número del bot atienda desde el
servicio de conversación del CRM.

## `plantilla_correo`

Los textos que se envían, versionados.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `codigo` | text | sí | |
| `version` | integer | sí | |
| `asunto` | text | sí | |
| `cuerpo` | text | sí | |
| `es_activa` | boolean | sí | La versión que sale hoy. **Falsa en todas las versiones de un código** significa que ese correo ya no se manda |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `codigo` + `version`

**`REMUNERACION_ACTUALIZADA` está retirado desde la `V58`** (19/09/2026): todas sus versiones
quedan con `es_activa = false`, no sale en la pantalla de textos de correo y no admite versión
nueva. Las filas **no se borran**: `correo_enviado` guarda el código y la versión con que salió
cada correo, y los que ya salieron tienen que poder explicarse. El cambio de sueldo se avisa
ahora solo por la campana (`aviso_portal`).

**`RECUPERAR_CLAVE_CANDIDATO` y `RECUPERAR_CLAVE_EQUIPO` (`V61`) se sembraron solo para la
plataforma.** Las empresas dadas de alta después reciben copia; las que ya existían no la tienen,
y para estos dos correos el envío usa la de la plataforma cuando a la empresa le falta. Si
tampoco la tiene la plataforma, no se crea el enlace y queda un error en el registro del
servidor: la pantalla ya le dijo a la persona que revise su correo. Ninguna frase termina en
`{{nombre_empresa}}`, porque el nombre de la plataforma ya acaba en punto y saldría «S.A.C..».

**`RECORDATORIO_EVALUACION` y `RECORDATORIO_PRUEBA` (`V70`) se sembraron en todas las
organizaciones**, no solo en la plataforma, para que cada empresa tenga el suyo que editar. Si a
alguna le faltara, el recordatorio sale con el de la plataforma. El asunto es `{{aviso}}`, la frase que pone el sistema según el
momento («Aún no has respondido tu evaluación para X», «Tu evaluación para X vence el vie 10/10 a
las 23:59»): un solo texto por etapa sirve a los dos recordatorios. Llevan `{{nombre}}` y
`{{enlace}}`.

**`{{enlace}}` de los avisos de etapa y de los recordatorios es la dirección del proceso**
(`…/procesos/{código}`), sin token, desde el 15/10/2026: quien la abre entra con su correo y su
contraseña y vuelve a ese proceso. Hasta entonces era un enlace de `enlace_acceso` que abría la
cuenta sin contraseña, y se creaba uno en cada envío aunque el texto ya no lo pegara; los
recordatorios de la `V70` lo volvieron a poner en el correo después de que el usuario quitara
esos enlaces el 03/10/2026. En producción se corrigieron los textos a mano con versión nueva.

**`PRUEBA_MAS_TIEMPO` (`V89`) se sembró en todas las organizaciones**, como los recordatorios: es
el correo de «Darle más tiempo», que sale solo si el equipo deja marcada «Avisar a {nombre}». Lleva
`{{nombre}}`, `{{vacante}}`, `{{vence}}` —la fecha nueva en hora de Lima, «jue 20 nov, 18:00», con
el año solo si no es el actual—, `{{aviso}}` —la frase entera: «Tienes más tiempo para la prueba de
{vacante}, hasta el {fecha} (hora de Lima). Entra a Mis procesos para continuarla.»— y `{{enlace}}`,
la dirección del proceso **sin token**. Si a una empresa le faltara, sale el de la plataforma.

**`PRUEBA_DISPONIBLE` ya no dice «desde este correo»** (`V70`): el reloj arranca al abrir la
prueba, no al recibir el correo. La migración publicó una versión nueva solo de los textos activos
que contenían esa frase —los de cada organización y los propios que una vacante use para ese aviso
en `plantilla_correo_vacante`— y desactivó las anteriores sin borrarlas. Lo demás del texto se
quedó como estaba. Desde entonces, en la prueba del editor (`PRUEBA_PROPIA`), `{{plazo}}` dice el
tiempo y la fecha límite que rijan para esa persona —su plazo propio o, si no, la fecha de la
vacante—, en hora de Lima («90 minutos desde que la empieces, hasta el vie 10/10 a las 23:59»,
«hasta el …», «90 minutos desde que la empieces», «7 días desde que la empieces»), y nunca sale
vacío: sin minutos, días ni fecha dice «sin fecha límite». Con `PLANTILLA` o
`CUESTIONARIO_TECNICO` se rellena como antes.

**`{{enlacePrueba}}` va siempre vacía desde el 10/10/2026**, con cualquier instrumento. Llevaba el
`url_consigna` de la versión, que es el caso entero antes de empezar, y la decisión es que el caso
se lea dentro del reloj. Se sigue rellenando, vacía, para que un texto que aún la nombre no salga
con la variable a la vista. El texto vigente de `PRUEBA_DISPONIBLE` (v3) ya no la usaba; el que
siembra la `V29` sí, y en una base recién migrada deja «DESCARGA AQUI EL ENUNCIADO:» seguido de
una línea vacía. Ver [Prueba del puesto](PRUEBA-DEL-PUESTO.md), «Nada antes del reloj».

## `instruccion_ia`

Los textos que se le mandan a cada agente, versionados.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `agente_codigo` | text | sí | |
| `version` | integer | sí | |
| `texto` | text | sí | |
| `es_activa` | boolean | sí | Solo una activa por agente |
| `publicada_por_usuario_id` | bigint | no | |
| `publicada_en` | timestamptz | no | |

**Clave primaria:** `id` · **Único:** `agente_codigo` + `version`

Son configuración versionada, igual que las preguntas. Solo Dirección las cambia, y cada
calificación guarda con qué versión se produjo.

---

# 18 · Agentes de inteligencia artificial

## `agente`

El catálogo de los agentes (once desde `V42`), con su versión.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | Ver abajo |
| `nombre` | text | sí | |
| `descripcion` | text | sí | De qué se encarga |
| `version` | integer | sí | Sube cuando cambia su forma de trabajar |
| `es_activo` | boolean | sí | |

**Clave primaria:** `codigo` · **Sin columna `id`**

Los nueve: `NECESIDAD_TALENTO`, `CAZATALENTOS`, `EVIDENCIA_CV`, `EVALUADOR`, `POTENCIAL_RIESGO`,
`PRUEBA_PUESTO`, `SIMULACION`, `DESEMPENO`, `APRENDIZAJE`. El CHECK de la `V66` admite además
`DATOS_CV`, `REDACTOR`, `EVALUADOR_TECNICO` y `RECOMENDADOR`, este último sembrado por la `V66`:
propone preguntas para una vacante y no evalúa a nadie. La `V80` rehace el CHECK y siembra
`BUSQUEDA_CV`, que busca en el CV lo que la vacante escribió en «Qué buscar en el CV», con su
instrucción activa en `instruccion_ia`. La `V84` vuelve a rehacerlo y siembra
`REDACTOR_INFORME`, el redactor de los informes por etapa, también con su instrucción activa: no
califica ni cambia ninguna nota. La `V94` lo rehace otra vez, partiendo de la lista de la `V84`, y
siembra `SEGUIMIENTO_PENDIENTES`, «Seguimiento de pendientes», con su instrucción activa: dice cómo
quedó cada duda del CV tras la evaluación y tras la prueba, y tampoco califica. La `V101` parte de la
lista de la `V94` y siembra `INFORME_GENERAL`, «Informe general de la vacante», con su instrucción
activa: explica las diferencias entre los postulantes que se comparan, sin poner notas.

El de Aprendizaje propone qué preguntas y pesos parecen útiles, pero **nunca cambia una regla por
sí solo**: cualquier recalibración crea una versión nueva aprobada.

## `trabajo_ia`

El encargo pendiente. Se procesa en segundo plano; el candidato no espera.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `agente_codigo` | text | sí | |
| `postulacion_id` | bigint | no | Vacío en los que no cuelgan de una |
| `referencia_tabla` | text | no | Sobre qué trabaja |
| `referencia_id` | bigint | no | |
| `estado` | text | sí | `PENDIENTE`, `EN_CURSO`, `TERMINADO`, `FALLIDO` |
| `intentos` | integer | sí | Por defecto 0 |
| `terminado_en` | timestamptz | no | |
| `tomado_en` | timestamptz | no | Cuándo lo tomó un trabajador (`V16`). Sin esto, un trabajo que murió a mitad se queda `EN_CURSO` **para siempre**, sin que nadie lo reintente |
| `modo` | text | sí | `RAPIDA` o `FINA`, por defecto `FINA` (`V19`). Decide si el modelo razona, y es lo que hace que pedir la criba dos veces no cueste el doble. La `V66` suma **`RECALIFICA`**: volver a calificar las abiertas de las preguntas propias tras corregir su guía. Es un carril aparte a propósito: no rehace el retrato ni mueve a nadie de etapa, y no cuenta en el «cómo va» de la calificación. La `V80` suma **`REBUSCA`**: volver a buscar «Qué buscar en el CV» tras cambiar las líneas o con «Volver a buscar», por el mismo carril aparte (CHECK `trabajo_ia_modo_check`). Desde el 17/11/2026, sin migración, `RECALIFICA` lleva también la recalificación de los afectados por la fecha: datos, evidencia y búsqueda del CV y, al acabar, el retrato —aquí sí se rehace—, sin mover a nadie de etapa ni disparar el pase automático |

**Clave primaria:** `id`

`referencia_tabla` y `referencia_id` apuntan a la fila concreta sobre la que se trabaja —una
respuesta, un intento de prueba, un currículum—. **No es una clave foránea** porque apunta a
tablas distintas según el agente. Los trabajos de `REDACTOR_INFORME` (`V84`) dicen en
`referencia_tabla` qué informe escriben —`informe_cv`, `informe_evaluacion` o `informe_prueba`—,
sin `referencia_id`. Los de `SEGUIMIENTO_PENDIENTES` (`V94`), qué etapa siguen
—`seguimiento_evaluacion` o `seguimiento_prueba`—, también sin `referencia_id`. Los de
`INFORME_GENERAL` (`V101`) no cuelgan de una postulación: llevan `informe_general` y, en
`referencia_id`, la fila que están escribiendo.

## `ejecucion_ia`

Cada intento por separado.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `trabajo_ia_id` | bigint | sí | |
| `organizacion_id` | bigint | sí | |
| `agente_codigo` | text | sí | |
| `version_agente` | integer | sí | |
| `objetivo` | text | sí | Qué se le pidió |
| `modelo` | text | sí | |
| `proveedor` | text | sí | `DEEPSEEK` para calificar, `GOOGLE` para buscar por significado |
| `version_modelo` | text | no | Cuando el proveedor la da |
| `instruccion_ia_id` | bigint | no | |
| `envio` | text | sí | Lo que se le mandó, entero. Desde el 17/11/2026, en los agentes del ejecutor común lleva entre la instrucción y el formato el bloque «Fecha de hoy: … (AAAA-MM-DD, hora de Lima)» con la regla de los datos personales: es lo que dice con qué fecha se calificó, y lo que busca la recalificación de los afectados por la fecha para saber quién se calificó sin ella |
| `respuesta` | text | no | Lo que respondió, entero |
| `confianza` | numeric(5,2) | no | Qué tan segura es su salida |
| `tokens_entrada` | integer | no | |
| `tokens_salida` | integer | no | |
| `costo` | numeric(10,4) | no | |
| `duracion_ms` | integer | no | |
| `es_exitosa` | boolean | sí | |
| `error` | text | no | Si falló |

**Clave primaria:** `id`

Un encargo reintentado tres veces tiene **tres ejecuciones, y las tres quedan**. Con una sola
tabla habría que sobrescribir el intento anterior, que es justo lo que hay que mirar cuando un
candidato reclama su nota.

Se guarda la respuesta **completa**, no solo la nota.

`version_agente` importa tanto como `version_modelo`: sin ella no se puede distinguir un error del
modelo de un cambio en las instrucciones que le dimos nosotros.

⚠️ **Es la tabla que más crece.** Con el volumen previsto, del orden de un gigabyte y medio al
año. Conviene vigilarla y decidir a qué plazo se archivan las ejecuciones viejas.

---

# 19 · Auditoría, archivos y desempeño

## `auditoria`

Toda acción que cambia una decisión. **No se modifica ni se borra.**

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `usuario_id` | bigint | no | Vacío si fue el sistema |
| `rol_id` | bigint | no | Con qué rol actuó |
| `accion` | text | sí | |
| `entidad` | text | sí | Qué tabla |
| `entidad_id` | bigint | no | Qué fila |
| `valor_anterior` | jsonb | no | |
| `valor_nuevo` | jsonb | no | |
| `motivo` | text | no | |
| `ocurrida_en` | timestamptz | sí | |

**Clave primaria:** `id` · **No admite UPDATE ni DELETE**

Que no se pueda borrar **no es configurable**: no existe la casilla para permitirlo. Solo Dirección
y Administrador la consultan.

También registra los cambios de permisos: qué permiso, sobre qué rol, y qué valor tenía antes.

`valor_anterior` y `valor_nuevo` son `jsonb` porque cada entidad tiene columnas distintas y no
tendría sentido una tabla por tipo de cambio.

## `archivo`

Los archivos viven fuera de la base; aquí solo está su ruta.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `ruta` | text | no | Se anula al borrar el archivo |
| `nombre_original` | text | no | |
| `tamano` | bigint | no | En bytes |
| `tipo` | text | no | |
| `subido_en` | timestamptz | sí | |
| `borrado_en` | timestamptz | no | |
| `contenido_hash` | text | no | La huella del contenido, que **evita pagar dos veces la lectura del mismo currículum** (`V36`). Vacío en los archivos ya subidos: significa «leer de nuevo», que es lo de siempre |

**Clave primaria:** `id`

La base guarda la ruta, **nunca el archivo**. Así los entregables pesados —vídeos, diseños,
archivos de hasta 200 MB— no la inflan.

**El almacén es propio de este sistema**, no el de RENASER OS, y es privado siempre: para abrir un
archivo el backend genera un enlace firmado que dura poco.

Al borrar los datos de alguien, el archivo se borra del almacén y la fila queda con `ruta` vacía y
`borrado_en` puesto. Así las referencias no se rompen.

## `correo_enviado`

A quién, cuándo y **qué decía**.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `usuario_id` | bigint | sí | |
| `plantilla_correo_codigo` | text | sí | |
| `version_plantilla` | integer | sí | |
| `asunto` | text | sí | |
| `cuerpo` | text | sí | Ya armado |
| `canal` | text | sí | `CORREO` por ahora |
| `estado_entrega` | text | no | Cuando el proveedor lo informa |
| `enviado_en` | timestamptz | sí | |

**Clave primaria:** `id`

Se guarda el cuerpo **ya armado**, no solo cuál plantilla se usó. Si mañana alguien edita la
plantilla, lo que se le envió a esa persona sigue siendo lo que dice el registro.

⚠️ **Al ejecutar un borrado de datos, `asunto` y `cuerpo` se sobrescriben** con «[eliminado por
solicitud de borrado]»: el cuerpo armado contiene el nombre y el correo de la persona. La fila se
conserva, así que se sigue sabiendo qué plantilla, qué versión y cuándo.

## `aviso_portal`

La campana del portal del candidato (`V56`): lo que pasó mientras no estaba, con su estado de
leído.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `usuario_id` | bigint | sí | A quién. **Del usuario y no de la persona**: la campana es de quien entra al portal, y es el usuario el que tiene sesión |
| `organizacion_id` | bigint | sí | De qué empresa viene. La misma regla que la postulación: el aviso nace en la organización **de la vacante**, que es la que hizo algo que contar |
| `tipo` | text | sí | Qué clase de noticia es. `REMUNERACION_ACTUALIZADA` (`V55`): el sueldo cambiado desde la tarjeta del detalle. `VACANTE_ACTUALIZADA` (`V58`): la vacante corregida con el formulario, **uno solo por guardado** con todo lo que cambió, sueldo incluido. `VACANTE_ELIMINADA` (`V60`): la empresa retiró la vacante y la postulación quedó cerrada; **es el único sin enlace**, con `postulacion_id` y `vacante_id` vacíos. `RESENA_PUBLICADA`, `RESENA_EDITADA` (la empresa editó una reseña ya respondida), `REPORTE_RESENA_RESUELTO` y `RESPUESTA_RESENA_OCULTADA` (`V63`): las reseñas de empresas; también llegan con `postulacion_id` y `vacante_id` vacíos, y el portal los lleva por su tipo a la sección de reseñas del perfil. De las etapas (`V70`), con el mismo código que el correo al que acompañan: `PRUEBA_DISPONIBLE`, `POSTULACION_AVANZA`, `POSTULACION_NO_CONTINUA`, `POSTULACION_CERRADA` y `RETIRO_CONFIRMADO`; y los recordatorios `RECORDATORIO_EVALUACION` y `RECORDATORIO_PRUEBA` (`V70`). `PRUEBA_MAS_TIEMPO` (`V89`): el equipo le dio más tiempo para la prueba del puesto, con el mismo texto que su correo. Todos estos llevan `postulacion_id` y `vacante_id`. Sin CHECK: un tipo nuevo no pide migración |
| `titulo` | text | sí | El texto **ya armado** |
| `cuerpo` | text | sí | El texto **ya armado** |
| `postulacion_id` | bigint | no | A dónde lleva al pulsarlo |
| `vacante_id` | bigint | no | A dónde lleva al pulsarlo |
| `leido_en` | timestamptz | no | Vacío: sigue contando para el punto de la campana |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id`
**Apunta a:** `usuario`, `organizacion`, `postulacion`, `vacante`
**Índices:** `aviso_portal_de_cada_uno` (`usuario_id`, `creado_en DESC`) para la consulta de la
campana, que corre en cada carga del portal; y `aviso_portal_sin_leer` (`usuario_id`), **parcial
sobre los no leídos**, para el contador del punto — los leídos son la inmensa mayoría en cuanto la
tabla lleva un tiempo viva, y contarlos para descartarlos sería pagar por lo que ya no importa.

**Para los cambios de etapa va junto al correo** (`V70`): recibe lo mismo que el correo, ni más
ni menos —una transición «sin avisar» no deja aviso— y se escribe después de confirmarse la
transición, en su propia transacción; si falla, el correo y la transición siguen.

**Para lo que cambia en una vacante es el único canal** desde la `V58`: no sale correo. El correo
se pierde —cae en promociones, se marca leído sin abrir, llega a una dirección que el cargador de
currículums inventó—; el aviso queda esperando dentro.

**El texto se guarda ya armado, no como plantilla con variables**, igual que en `correo_enviado`.
Un aviso que se reconstruyera al leerlo diría el sueldo de hoy y no el que cambió aquel día: la
noticia se volvería un espejo.

`postulacion_id` y `vacante_id` son opcionales porque no todo aviso colgará de una postulación:
«completa tu perfil» no cuelga de ninguna, y los cuatro de las reseñas (`V63`) tampoco.

⚠️ **Las cuatro claves foráneas no borran en cascada**, como todas las de este sistema. Un candidato
de prueba con un aviso hace fallar el borrado de su `postulacion` y de su `usuario`, y los guiones
de limpieza tienen que quitar sus avisos primero.

⚠️ **El comentario de columna de `leido_en` dice que se marca al abrir la campana; ya no es así.**
Se marca al pulsar cada aviso, o todos con el botón de la cabecera: enterarse de que hay algo no
es lo mismo que haberlo leído, y apagar el punto al abrir apagaba también el de cada fila de «Mis
procesos» sin que nadie hubiera leído nada. El comentario quedó del día de la migración y no se
puede editar sin otra migración.

**Al ejecutar un borrado de datos, los avisos de esa persona se borran enteros**, no se vacían. A
diferencia de `correo_enviado`, que conserva su fila porque demuestra que se avisó, un aviso del
portal no es prueba de nada frente a nadie.

## `seguimiento_desempeno`

El corte de los 30, 90 o 180 días, con su diagnóstico.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `postulacion_id` | bigint | sí | |
| `dias` | integer | sí | 30, 90 o 180 |
| `resultado_esperado` | text | no | |
| `porcentaje_logrado` | numeric(5,2) | no | |
| `obstaculo` | text | no | Solo si hubo desviación |
| `causa` | text | no | `CLARIDAD`, `CAPACIDAD`, `HABILIDAD`, `PROCESO`, `DEPENDENCIA`, `DECISION`, `EXTERNO` |
| `accion` | text | no | Qué hizo |
| `apoyo_requerido` | text | no | |
| `cambio_previsto` | text | no | Qué cambiará para que no se repita |
| `registrado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `postulacion_id` + `dias`

El diagnóstico va en columnas y no en tabla aparte porque es **uno por corte** y solo aparece
cuando hay desviación relevante.

**Sigue sin alimentarse solo:** la integración con RENASER OS que traería objetivos, tareas,
plazos, retrabajo y resultados no está construida; hoy los valores los pone una persona.

## `metrica_desempeno`

Cada una de las diez medidas de ese corte.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `seguimiento_desempeno_id` | bigint | sí | |
| `metrica` | text | sí | `RESULTADO`, `CALIDAD`, `VELOCIDAD`, `CONFIABILIDAD`, `AUTONOMIA`, `COMUNICACION`, `APRENDIZAJE`, `SERVICIO`, `APORTE_SISTEMA` |
| `valor` | numeric(5,2) | sí | |
| `origen` | text | sí | `RENASER_OS`, `PERSONA` o `AGENTE` |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `seguimiento_desempeno_id` + `metrica` · **Sin columna `id`**

`origen` es lo que permite mostrar de dónde salió cada dato, que el cliente pide expresamente.

---

# 20 · El perfil del candidato

Llegó con la `V36`. Hasta entonces todo lo que se sabía de una persona colgaba de **una**
postulación: quien postulaba a tres vacantes veía su currículum leído —y pagado— tres veces, y
sus datos quedaban en tres filas de `dato_cv` sin relación entre sí.

Cuelga de `persona` y **no de `usuario`**, y es una decisión de fondo: el usuario existe una vez
por organización, así que un perfil por usuario obligaría al candidato a llenarlo una vez por
empresa. Colgando de la persona sale el modelo de los portales de empleo: una persona, un
perfil, muchas empresas.

Tres reglas que el esquema hace cumplir:

- **Cada dato sabe de dónde vino** (`origen`) y si la persona lo confirmó (`confirmado_en`). Lo
  que la IA lee del currículum se **propone**; nunca pisa lo que puso o confirmó la persona.
- **El perfil no puntúa.** Ninguna de estas tablas participa en notas ni en rankings.
- **La pretensión salarial es un rango con moneda, o nada.** Un mínimo suelto no significa nada
  y una cifra exacta se lee como ultimátum.

El diseño completo está en [PROPUESTA-PERFIL-DEL-CANDIDATO.md](PROPUESTA-PERFIL-DEL-CANDIDATO.md).

## `nivel_educativo`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | Clave |
| `nombre` | text | sí | |
| `orden` | integer | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `codigo` · **Sin columna `id`**

⚠️ **No confundir con `nivel_puesto`**, que es el nivel del *puesto* —dirección, supervisión,
ejecución—, no el de estudios.

Es un catálogo cerrado **en tabla y no en un `CHECK`**: lo amplía el negocio, no una migración.

## `nivel_idioma`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `codigo` | text | sí | Clave |
| `nombre` | text | sí | |
| `orden` | integer | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `codigo` · **Sin columna `id`**

## `perfil_candidato`

La ficha de la persona. Una por persona, para siempre.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `persona_id` | bigint | sí | **De la persona, no del usuario** |
| `titular` | text | no | Cómo se presenta en una línea |
| `resumen` | text | no | |
| `logros` | jsonb | no | (`V71`) Sus logros clave: un array JSON ordenado de 1 a 3 textos de hasta 100 caracteres, que escribe la persona. **Vacía si no tiene ninguno**: guardar una lista vacía deja la columna vacía, no `[]`. El tope de 100 lo pone el backend al guardar. **Solo los escribe su dueño**: la lectura del currículum no los toca. No van con separador como `habilidades` porque un logro puede llevar dentro el `\|` |
| `habilidades` | text | no | Separadas por `\|`, como en `dato_cv`. El día que haya que buscar «quién sabe Excel», esto pasa a su propia tabla |
| `experiencia_meses` | integer | no | **Lo declara la persona**; no se calcula sumando la experiencia de abajo, porque los periodos se solapan y restarlos bien no paga la pena |
| `ubicacion` | text | no | |
| `disponibilidad` | text | no | |
| `pretension_min` | numeric(12,2) | no | |
| `pretension_max` | numeric(12,2) | no | |
| `pretension_moneda` | text | no | `PEN` o `USD` |
| `foto_archivo_id` | bigint | no | Su foto (`V51`). **Solo la ve el candidato**: no viaja al panel ni al texto que lee la IA (RF-41). Decisión del 05/09/2026; cambiarla pide un RF nuevo |
| `portada_archivo_id` | bigint | no | Su portada propia (`V51`). Excluyente con `portada_galeria` |
| `portada_galeria` | text | no | Código de una portada del catálogo del portal (`V51`) |
| `cv_archivo_id` | bigint | no | Su currículum, el último (RF-162, `V51`). Al postular se reutiliza **copiándolo** a la organización de la vacante: un archivo sellado con otra organización no se abre desde el panel de esa empresa (lo que arregló la V48) |
| `cv_actualizado_en` | timestamptz | no | Cuándo subió el último currículum (`V51`) |
| `actualizado_en` | timestamptz | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `persona_id` · **Apunta a:** `persona`
**Restricciones:** `pretension_max` ≥ `pretension_min`; de los tres campos de pretensión, **o
los tres o ninguno**; **una sola portada**: `portada_archivo_id` o `portada_galeria`, nunca las dos (`V51`); y
`logros` vacío o un array de como mucho tres (`perfil_candidato_logros_check`, `V71`)

La pretensión solo la ve quien tenga el permiso `ver_pretension`, y **nunca viaja en listas ni
en rankings**.

## `experiencia_perfil`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `perfil_candidato_id` | bigint | sí | |
| `puesto` | text | sí | |
| `empresa` | text | sí | |
| `desde` | date | sí | |
| `hasta` | date | no | **Vacío significa «sigo aquí»**, sin una bandera aparte que pueda contradecir a la fecha |
| `descripcion` | text | no | |
| `origen` | text | sí | `PERSONA` o `CURRICULUM` |
| `confirmado_en` | timestamptz | no | |
| `orden` | integer | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Apunta a:** `perfil_candidato` · **Restricción:** `hasta` ≥ `desde`

## `educacion_perfil`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `perfil_candidato_id` | bigint | sí | |
| `titulo` | text | sí | |
| `institucion` | text | sí | |
| `nivel_codigo` | text | no | |
| `desde` | date | no | |
| `hasta` | date | no | |
| `en_curso` | boolean | sí | |
| `origen` | text | sí | `PERSONA` o `CURRICULUM` |
| `confirmado_en` | timestamptz | no | |
| `orden` | integer | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Apunta a:** `perfil_candidato`, `nivel_educativo`

## `idioma_perfil`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `perfil_candidato_id` | bigint | sí | |
| `idioma` | text | sí | |
| `nivel_codigo` | text | sí | |
| `origen` | text | sí | `PERSONA` o `CURRICULUM` |
| `confirmado_en` | timestamptz | no | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `perfil_candidato_id` + `idioma`
**Apunta a:** `perfil_candidato`, `nivel_idioma`

El único se apoya en que los nombres se normalizan antes de comparar —sin mayúsculas, sin tildes
y sin espacios de más—, que es lo que impide que «Inglés» e «ingles» entren como dos idiomas.

## `certificacion_perfil`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `perfil_candidato_id` | bigint | sí | |
| `nombre` | text | sí | |
| `entidad` | text | no | |
| `emitida_en` | date | no | |
| `vence_en` | date | no | **Vacío = no caduca.** Muchas sí lo hacen —colegiatura, primeros auxilios, seguridad— y en salud eso decide si alguien puede trabajar o no |
| `origen` | text | sí | `PERSONA` o `CURRICULUM` |
| `confirmado_en` | timestamptz | no | |
| `archivo_id` | bigint | no | El diploma escaneado, si lo subió: PDF o foto del papel (`V51`). Como la foto: del candidato y para el candidato |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Apunta a:** `perfil_candidato`, `archivo`
**Restricción:** `vence_en` ≥ `emitida_en`

## `enlace_perfil`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `perfil_candidato_id` | bigint | sí | |
| `tipo` | text | sí | `LINKEDIN`, `GITHUB`, `PORTAFOLIO`, `PUBLICACION`, `PRODUCTO`, `OTRO` |
| `url` | text | sí | |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Único:** `perfil_candidato_id` + `tipo` + `url`
**Apunta a:** `perfil_candidato`

No lleva `origen` ni `confirmado_en`: los enlaces los pone siempre la persona.

## `lectura_cv_perfil` (`V51`)

En qué punto está la lectura del currículum que el candidato subió **a su perfil**. No
confundir con `cv` y `dato_cv`, que son de una postulación. Sin fila = `SIN_CV`.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `persona_id` | bigint | sí | |
| `archivo_id` | bigint | sí | El currículum que se leyó |
| `estado` | text | sí | `EN_CURSO`, `LISTA` o `NO_LEGIBLE` |
| `intentos` | integer | sí | |
| `motivo` | text | no | Por qué no salió nada, para contarlo sin que parezca culpa del candidato |
| `creado_en` | timestamptz | sí | |
| `terminado_en` | timestamptz | no | |

**Clave primaria:** `id` · **Apunta a:** `persona`, `archivo` · **Índice parcial:** una sola lectura
`EN_CURSO` por persona

**Las lecturas no se borran nunca**: son el recibo de lo ya pagado (RF-161). El estado que ve la
pantalla se busca por el archivo que hay ahora, no por la lectura más reciente. ⚠️ El índice parcial
obliga a hacer `flush` entre cerrar la anterior y crear la nueva: Hibernate ordena los INSERT antes
que los UPDATE dentro de la misma transacción.

---

# 21 · Reseñas de empresas (`V63`)

La empresa que contrató a alguien le deja de 1 a 5 estrellas y una opinión; la persona puede
responder, y cada parte puede reportar lo de la otra ante la plataforma. **Es lo único de un
proceso que leen las demás empresas**, y **no puntúa**: ninguna de estas tablas entra en notas,
ranking, pase automático, Excel ni IA. El porqué del diseño está en el
[Modelo de datos](05-MODELO-DE-DATOS.md), «Reseñas de empresas».

⚠️ **Las tres son excepción a `creado_en`: no lo llevan.** La fecha que cuenta es
`publicada_en`, y en el reporte `reportado_en`.

La auditoría registra `publicar_resena`, `editar_resena`, `borrar_resena`, `responder_resena`,
`editar_respuesta_resena`, `borrar_respuesta_resena`, `reportar_resena`,
`reportar_respuesta_resena`, `resolver_reporte_resena` y, en el borrado de datos,
`borrar_resenas_por_borrado_datos` con los recuentos. **Nunca copia el texto** de una reseña ni de
una respuesta: la auditoría no se puede borrar, y el texto sobreviviría al borrado de datos.

## `resena`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | La contratación reseñada. Única **mientras la reseña está viva** |
| `organizacion_id` | bigint | sí | La empresa autora: la firma es suya |
| `persona_id` | bigint | sí | La persona reseñada. Por persona y no por usuario: es su reputación en todas sus cuentas y empresas |
| `estrellas` | integer | sí | De 1 a 5 (CHECK) |
| `texto` | text | sí | De 30 a 1000 caracteres sin contar los espacios de los extremos (CHECK con `btrim`) |
| `escrita_por_usuario_id` | bigint | sí | Quién la escribió. Solo para la auditoría: no se enseña en ninguna pantalla |
| `publicada_en` | timestamptz | sí | La primera publicación. El plazo de 30 días para cambiarla cuenta desde aquí, y editar no lo alarga |
| `editada_en` | timestamptz | no | Lleva la marca «Editada» |
| `ocultada_en` | timestamptz | no | La plataforma la ocultó tras un reporte. Definitivo: deja de verse y de contar |
| `nota_ocultacion` | text | no | Lo que lee la empresa autora. Va con `ocultada_en`: los dos o ninguno (CHECK) |
| `borrada_en` | timestamptz | no | La empresa la borró dentro de su plazo. La fila se queda para cerrar como `RETIRADA` el reporte pendiente |

**Clave primaria:** `id` · **Apunta a:** `postulacion`, `organizacion`, `persona`, `usuario`
**Índices parciales:** `resena_una_viva_por_contratacion` (único, `postulacion_id` sin borrar) y
`resena_de_la_persona` (`persona_id` sin borrar), que es lo que piden el perfil, la ficha y la
tabla.

## `respuesta_resena`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `resena_id` | bigint | sí | La reseña a la que responde. Única **mientras la respuesta está viva** |
| `usuario_id` | bigint | sí | La cuenta del portal que respondió |
| `texto` | text | sí | De 30 a 500 caracteres sin contar los espacios de los extremos (CHECK) |
| `publicada_en` | timestamptz | sí | |
| `editada_en` | timestamptz | no | Lleva la marca «Editada» |
| `editable_hasta` | timestamptz | sí | Hasta cuándo la persona puede editarla o borrarla. Nace a 30 días y **vuelve a 30 días** cada vez que la empresa edita la reseña ya respondida: por eso se guarda y no se calcula |
| `ocultada_en` | timestamptz | no | La plataforma la ocultó tras un reporte de la empresa autora. Definitivo: la persona no puede editarla, borrarla ni responder otra vez a esa reseña |
| `nota_ocultacion` | text | no | Va con `ocultada_en` (CHECK) |
| `borrada_en` | timestamptz | no | La persona la borró dentro de su plazo, o se fue con su reseña |

**Clave primaria:** `id` · **Apunta a:** `resena`, `usuario`
**Índice parcial:** `respuesta_una_viva_por_resena` (único, `resena_id` sin borrar). Sin hilo: la
empresa no contesta a la respuesta.

Va con su reseña: si la plataforma oculta la reseña, la respuesta deja de verse con ella **pero no
se borra**, y sigue en la descarga de datos de la persona.

## `reporte_resena`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `resena_id` | bigint | sí | La reseña. Cuando se reporta la respuesta, va de contexto |
| `respuesta_id` | bigint | no | Solo si lo reportado es la respuesta |
| `objeto` | text | sí | `RESENA` o `RESPUESTA`. Un CHECK ata `RESENA` a `respuesta_id` vacío |
| `reportado_por_usuario_id` | bigint | sí | La persona reseñada, o el usuario de la empresa autora |
| `organizacion_reportante_id` | bigint | no | La empresa autora cuando reporta ella. Llena si y solo si `objeto = RESPUESTA` (CHECK) |
| `motivo` | text | sí | `OFENSIVA`, `DATOS_PERSONALES`, `DISCRIMINATORIA`, `FALSA` u `OTRO` |
| `comentario` | text | no | Hasta 500. **Obligatorio con `OTRO`** (CHECK) |
| `reportado_en` | timestamptz | sí | |
| `estado` | text | sí | `PENDIENTE` (por defecto), `MANTENIDA`, `OCULTADA` o `RETIRADA` —la empresa borró la reseña, o la persona su respuesta, antes de que se revisara— |
| `resuelto_por_usuario_id` | bigint | no | Obligatorio al mantener u ocultar |
| `resuelto_en` | timestamptz | no | Vacío si y solo si sigue `PENDIENTE` (CHECK) |
| `nota_revision` | text | no | **Obligatoria al mantener u ocultar** (CHECK): es lo que leen la empresa autora o la persona |

**Clave primaria:** `id` · **Apunta a:** `resena`, `respuesta_resena`, `usuario`, `organizacion`
**Índices:** `reporte_uno_pendiente_por_resena` y `reporte_uno_pendiente_por_respuesta` (únicos y
parciales: un solo reporte pendiente de cada cosa), `reporte_resena_pendientes` (`reportado_en`,
solo pendientes: la lista de la moderación, de la más antigua a la más reciente) y
`reporte_resena_de_la_resena` (`resena_id`).

Volver a reportar lo que la plataforma mantuvo, después de que se editara, lo decide el servicio:
la base solo impide dos pendientes a la vez. Mientras un reporte está pendiente, lo reportado
**sigue visible y contando**.

**Al ejecutar un borrado de datos, las tres se borran de verdad** para esa persona: sus reseñas,
sus respuestas y los reportes. No se vacían: con el nombre fuera, el texto seguiría señalándola.

---

# 22 · Gestión de personas (`V64`, `V65`)

La ficha de quien trabaja en la empresa y el mapa de la empresa. **Ninguna de estas tablas
apunta a `persona`**: el borrado de datos del portal y la retención de 2 años no las tocan
(Ley 29733, art. 14.5, pendiente de validar con el abogado). El porqué del diseño está en el
[Modelo de datos](05-MODELO-DE-DATOS.md), «Gestión de personas».

Los códigos son los de SUNAT —tabla 3 para el documento, 12 para el contrato, 17 para el motivo
de cese, 33 para el régimen—, salvo dos propios: el contrato `PRACTICAS` y el motivo de cese
`99`. La pantalla enseña el texto; la traducción vive en `CatalogosDePersonas`.

⚠️ **`situacion_laboral`, `cese_anulado` y `contratado_sin_alta` son excepción a `creado_en`**: la
fecha que cuenta es `registrado_en` (o `anulado_en`).

La auditoría registra `alta_colaborador`, `editar_perfil_colaborador` (valor anterior y nuevo),
`registrar_cambio_colaborador` y `anular_cambio_colaborador` —con los **nombres** de los campos
que cambiaron, nunca el importe del sueldo, y con `situacionesQueLoHeredan` o
`situacionesQueLoPierden` cuando arrastran ajustes de solo sueldo—, `registrar_cese_colaborador`,
`anular_cese_colaborador`, `reingresar_colaborador`, `no_dar_de_alta_contratado`,
`cargar_colaboradores_excel` (nombre del archivo y los dos recuentos), `crear_sede`, `editar_sede`,
`desactivar_sede`, `reactivar_sede`, `crear_puesto`, `renombrar_puesto`, `desactivar_puesto` y
`reactivar_puesto`.

## `sede`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `nombre` | text | sí | No vacío (CHECK). Único en la empresa **sin distinguir mayúsculas**, porque la carga por Excel la busca así |
| `direccion` | text | no | |
| `provincia_ubigeo` | varchar(6) | no | → `ubigeo` |
| `codigo_sunat` | varchar(4) | no | El código de establecimiento anexo: cuatro cifras (CHECK) |
| `es_activa` | boolean | sí | Por defecto verdadero. Desactivada no se elige; quien ya está en ella la conserva |

**Clave primaria:** `id` · **Apunta a:** `organizacion`, `ubigeo`
**Índice único:** `sede_nombre_unico_por_org` (`organizacion_id`, `lower(btrim(nombre))`). No se borra.

## `colaborador`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `tipo_documento` | varchar(2) | sí | Tabla 3: `01` DNI, `04` carné de extranjería, `07` pasaporte, `23` PTP, `26` CPP (CHECK) |
| `numero_documento` | text | sí | De 4 a 15 letras mayúsculas o cifras, ya limpio (CHECK). El DNI, 8 cifras, lo exige el servicio |
| `nombres` · `apellido_paterno` | text | sí | No vacíos (CHECK). Quien viene de selección trae los apellidos enteros en el paterno |
| `apellido_materno` | text | no | |
| `fecha_nacimiento` | date | sí | No futura y al menos 14 años: lo exige el servicio |
| `sexo` | varchar(1) | sí | `M` o `F` |
| `estado_civil` | text | no | `SOLTERO`, `CASADO`, `VIUDO`, `DIVORCIADO` o `CONVIVIENTE` |
| `nacionalidad` · `direccion` | text | no | |
| `celular` | text | no | Desde el 12/11/2026 lo exige el servicio con la regla del celular de la cuenta (`Celular`) en el alta, en la corrección del perfil y en la carga por Excel, y lo guarda en E.164 (`+51987654321`); la API lo limita a 30 caracteres. **Sin CHECK**, a diferencia de `persona.telefono`: los guardados antes siguen como se escribieron, y el mismo valor que ya tenía no se vuelve a comprobar hasta que alguien lo cambie |
| `correo_personal` · `correo_corporativo` | text | no | Lo exige el servicio en el alta, en la corrección del perfil y en la carga por Excel: algo, una arroba y un dominio de al menos dos tramos separados por puntos, **ninguno vacío**. Desde el 30/09/2026 `a@.b.c`, `a@b..c` y `a@b.c.` se rechazan con «El correo «…» no es válido». La comprobación no vuelve atrás (sin *backtracking*), por el aviso `java:S8786` de SonarCloud |
| `provincia_ubigeo` | varchar(6) | no | → `ubigeo` |
| `nivel_educativo_codigo` | text | no | → `nivel_educativo`, el catálogo del perfil del candidato |
| `postulacion_id` | bigint | no | La contratación de la que salió el alta, si vino de selección |
| `creado_por_usuario_id` | bigint | no | |
| `actualizado_en` | timestamptz | sí | La última corrección del perfil |

**Clave primaria:** `id` · **Único:** `organizacion_id` + `tipo_documento` + `numero_documento`
(en otra empresa, el mismo documento sí puede tener ficha) · **Apunta a:** `organizacion`,
`ubigeo`, `nivel_educativo`, `postulacion`, `usuario`
**Índice:** `colaborador_orden_idx` (`organizacion_id`, apellidos, nombres), el orden de la lista.

Corregir estos datos no deja historial: deja una fila de auditoría.

## `periodo_laboral`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `colaborador_id` | bigint | sí | |
| `fecha_ingreso` | date | sí | |
| `fecha_cese` | date | no | El último día trabajado: hasta ese día inclusive la persona sigue activa. No anterior al ingreso (CHECK) |
| `motivo_cese` | varchar(2) | no | Tabla 17: `01` renuncia, `02` renuncia con incentivos, `03` despido, `04` cese colectivo, `05` jubilación, `06` invalidez, `07` fin del contrato o de la obra, `08` mutuo disenso, `09` fallecimiento, `17` no se inició la relación laboral, y `99` otro (propio). **Va con `fecha_cese`: las dos o ninguna** (CHECK) |
| `observacion_cese` | text | no | |
| `cese_registrado_por_usuario_id` · `cese_registrado_en` | bigint · timestamptz | no | |
| `postulacion_id` | bigint | no | La contratación que abrió este periodo. **Única entre los que la tienen**: una contratación da como mucho un alta o un reingreso |
| `creado_por_usuario_id` | bigint | no | |

**Clave primaria:** `id` · **Apunta a:** `colaborador`, `postulacion`, `usuario`
**Índices:** `periodo_laboral_colaborador_idx` (`colaborador_id`, `fecha_ingreso DESC`) y
`periodo_laboral_una_alta_por_postulacion` (único y parcial).

El estado —Por ingresar, Activo, Cesado— no se guarda: sale de estas dos fechas en hora de Lima.

## `situacion_laboral`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `colaborador_id` · `periodo_id` | bigint | sí | |
| `vigente_desde` | date | sí | Puede ser futura: entonces el cambio está programado |
| `vigente_hasta` | date | no | Vacía = abierta. La cierra el cambio siguiente, el día antes. Un cambio el mismo día que el anterior la deja en `desde - 1`: un tramo vacío que sigue en el historial y que ninguna consulta de «hoy» encuentra (CHECK `>= vigente_desde - 1`) |
| `sede_id` · `area_id` · `puesto_id` | bigint | sí | → `sede`, `area`, `puesto` (el cargo) |
| `jefe_colaborador_id` | bigint | no | → `colaborador`. Nunca la propia persona (CHECK); sin círculos, lo exige el servicio |
| `tipo_contrato` | varchar(9) | sí | Tabla 12: `01` a `11` y `99`, más `PRACTICAS` (propio) |
| `fin_contrato` | date | no | Obligatorio a plazo o de temporada, no admitido en el indeterminado: lo exige el servicio |
| `fin_periodo_prueba` | date | no | |
| `regimen_laboral` | varchar(2) | sí | Tabla 33: `01` general, `16` micro, `17` pequeña, `18` agrario (Ley 27360), `20` minero, `21` construcción civil, `26` agrario (Ley 31110), `99` otros |
| `sueldo_base` | numeric(12,2) | no | ⚠️ **Solo lo ve y lo escribe quien tiene `ver_sueldos`**. No negativo, y con moneda (CHECK) |
| `moneda` | varchar(3) | no | `PEN` o `USD` |
| `tipo_motivo` | text | sí | `INGRESO`, `CARGA_INICIAL`, `REINGRESO` —los que abren un periodo— y `PROMOCION`, `TRASLADO`, `CAMBIO_JEFE`, `RENOVACION_CONTRATO`, `AJUSTE_REMUNERACION`, `CORRECCION`, `OTRO` |
| `detalle_motivo` | text | no | **Obligatorio con `OTRO`** (CHECK) |
| `registrado_por_usuario_id` · `registrado_en` | bigint · timestamptz | sí (la fecha) | |
| `anulada_en` · `anulada_por_usuario_id` · `motivo_anulacion` | timestamptz · bigint · text | no | Un cambio programado anulado, a mano o por un cese. El motivo es obligatorio al anular (CHECK) |
| `antes_sede_id`, `antes_area_id`, `antes_puesto_id`, `antes_jefe_colaborador_id`, `antes_tipo_contrato`, `antes_fin_contrato`, `antes_fin_periodo_prueba`, `antes_regimen_laboral`, `antes_sueldo_base`, `antes_moneda` (`V65`) | como sus pares | no | **La situación viva que este cambio tenía detrás al anularlo.** Solo las llevan las anuladas (CHECK) y el historial compara con ellas para siempre. `antes_sueldo_base` va con su moneda (CHECK) y, como `sueldo_base`, solo lo ve quien tiene `ver_sueldos`. La `V65` las rellenó para lo que ya estaba anulado |

**Clave primaria:** `id` · **Apunta a:** `colaborador`, `periodo_laboral`, `sede`, `area`,
`puesto`, `usuario`
**Índices:** por `(periodo_id, vigente_desde)`, `colaborador_id`, `puesto_id`, `sede_id` y
`jefe_colaborador_id` (parcial, solo con jefe).

**Cada fila es una foto completa**, no una diferencia: por eso anular un programado en medio de
una cadena hace que el siguiente traiga igualmente, en su fecha, los datos que el anulado había
cambiado. Ninguna fila se borra: un cambio ya vigente se corrige con otro de tipo `CORRECCION`.

## `cese_anulado`

Un cese deshecho, copiado aquí antes de dejar el periodo abierto otra vez.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `periodo_id` | bigint | sí | |
| `fecha_cese` · `motivo_cese` | date · varchar(2) | sí | Lo que decía el cese |
| `observacion_cese` | text | no | |
| `registrado_por_usuario_id` · `registrado_en` | bigint · timestamptz | no | Quién lo había registrado |
| `anulado_por_usuario_id` | bigint | no | |
| `anulado_en` | timestamptz | sí | Por defecto, ahora |
| `motivo_anulacion` | text | sí | No vacío (CHECK) |

**Clave primaria:** `id` · **Apunta a:** `periodo_laboral`, `usuario` · **Índice:** `periodo_id`.

## `contratado_sin_alta`

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | |
| `postulacion_id` | bigint | sí | **Única.** La contratación que RR.HH. decidió no convertir en ficha |
| `motivo` | text | sí | No vacío (CHECK), p. ej. «ya no trabaja aquí» |
| `registrado_por_usuario_id` · `registrado_en` | bigint · timestamptz | sí (la fecha) | |

**Clave primaria:** `id` · **Apunta a:** `organizacion`, `postulacion`, `usuario`

Solo la saca del aviso de contratados pendientes de alta: la postulación sigue `CONTRATADO`.

---

# 23 · Novedades por WhatsApp (`V73`, `V76`, `V92`)

El candidato escribe primero al bot de RENASER desde el celular de su cuenta, y el bot le cuenta
cómo va su proceso y le avisa cuando le toca algo. Es una beta solo de las vacantes de la
plataforma, con el parámetro `whatsapp_novedades_activo`. El porqué del diseño está en el
[Modelo de datos](05-MODELO-DE-DATOS.md), «Novedades por WhatsApp»; lo que se dicen EX y el bot,
en [el contrato](CONTRATO-NOVEDADES-POR-WHATSAPP.md). `resultado_whatsapp` y `evento_whatsapp`
(`V76`) son del [contrato v2](CONTRATO-CONTEXTO-Y-RESULTADOS-POR-WHATSAPP-V2.md), todavía no
activo.

Ninguna borra en cascada: el borrado de datos se lleva los vínculos, los avisos, los resultados
y los eventos de la persona a mano, dentro de su transacción.

## `vinculo_whatsapp`

Que un número recibe, o espera recibir, las novedades de una postulación. Desde la `V92` nace al
encender WhatsApp en «Ajustes de avisos» —una por cada proceso vivo— o al postular con el
interruptor encendido (`PENDIENTE` hasta que el bot la vincula). **Desde la `V100` (09/12/2026)
encender la deja `ACTIVO` de una vez**, haya escrito o no desde ese número; hasta entonces solo si el
número ya estaba comprobado, y si no quedaba `PENDIENTE` esperando su mensaje. Antes de la `V92`
nacía al pulsar «Escribir por WhatsApp» en cada proceso.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | no | Obligatoria desde la `V73`; **opcional desde la `V92`** solo para el anuncio de un número sin procesos vivos, que nunca pasa a `ACTIVO` (`vinculo_whatsapp_activo_con_postulacion_check`). Desde la `V100` ya no nace ninguno: encender sin procesos vivos no anuncia nada |
| `persona_id` | bigint | sí | La dueña de la cuenta. Es por donde la encuentra el borrado de datos |
| `referencia` | text | sí | **Única.** La `postulacionRef` del contrato: `pw_` y 32 cifras hexadecimales, una por vínculo. Opaca: ni el id ni el `uuid` |
| `telefono` | text | sí | El número anunciado, en E.164 (CHECK) |
| `estado` | text | sí | `PENDIENTE`, `ACTIVO`, `REVOCADO` o `SUPRIMIDO` (CHECK) |
| `consentimiento_id` | bigint | sí | Su firma del texto `WHATSAPP` (por proceso) o, desde la `V92`, `WHATSAPP_CUENTA`, con texto, versión, fecha e IP |
| `anunciado_en` · `anuncio_caduca_en` | timestamptz | sí | Cuándo se anunció el número al bot, y 24 horas después |
| `anuncio_confirmado_en` | timestamptz | no | Cuándo el bot aceptó el anuncio. Vacío mientras se reintenta |
| `anuncio_intentos` · `anuncio_proximo_intento_en` | integer · timestamptz | sí (0) · no | Los reintentos del anuncio |
| `primer_wamid` | text | no | El id del primer mensaje de WhatsApp, el que lo vinculó |
| `vinculado_en` | timestamptz | no | Cuándo quedó vinculado: cuando escribió o, con un clic, cuando el bot aceptó la vinculación. Obligatorio en `ACTIVO` (CHECK) |
| `cerrado_en` | timestamptz | no | Vacío si y solo si está vivo (`PENDIENTE` o `ACTIVO`) (CHECK) |
| `motivo_cierre` | text | no | `DEJAR_DE_RECIBIR`, `CAMBIO_CELULAR`, `PROCESO_TERMINADO`, `BAJA` o, desde la `V100`, `CADUCO_SIN_MENSAJE` (CHECK `vinculo_whatsapp_motivo_check`). `CADUCO_SIN_MENSAJE` solo lo pone la `V100`, una vez: el `PENDIENTE` de quien encendió WhatsApp desde el portal y nunca escribió. Va con `cerrado_en`: los dos o ninguno (CHECK). `BORRADO_DATOS` existe en el contrato pero no aquí: el borrado se lleva la fila |
| `revocacion_enviada_en` · `revocacion_intentos` · `revocacion_proximo_intento_en` | timestamptz · integer · timestamptz | no · sí (0) · no | Cuándo se le contó al bot que se cerró, y sus reintentos. Tras una `BAJA` no se revoca: fue el bot quien avisó. Tampoco con `CADUCO_SIN_MENSAJE`, que no es un motivo del contrato: la `V100` la deja puesta sin llamar al bot |

**Clave primaria:** `id` · **Única:** `referencia` · **Apunta a:** `postulacion`, `persona`,
`consentimiento`

## `aviso_whatsapp`

Un «te toca» que EX le debe al bot. Nace en la transición que manda el correo y la campana, si la
postulación tiene un vínculo `ACTIVO`, y lo envía después un sondeo. Desde la `V89` nace también
al darle más tiempo para la prueba, que no es una transición.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | uuid | sí | Clave. **Es el `avisoId` del contrato** (UUIDv7) y su clave de idempotencia: un reintento manda el mismo |
| `postulacion_id` | bigint | sí | |
| `vinculo_whatsapp_id` | bigint | sí | |
| `transicion_estado_id` | bigint | no | La transición que lo hizo nacer. **Obligatoria en todos los tipos menos `PRUEBA_MAS_TIEMPO`**, que va sin ella (CHECK, `V89`) |
| `intento_prueba_id` | bigint → `intento_prueba` | no | (`V89`) La prueba a la que se le dio más tiempo. Solo en `PRUEBA_MAS_TIEMPO`, y ahí obligatoria (CHECK) |
| `plazo_en` | timestamptz | no | (`V89`) La fecha nueva que se avisa. Solo en `PRUEBA_MAS_TIEMPO`, y ahí obligatoria (CHECK) |
| `tipo` | text | sí | `PRUEBA_DISPONIBLE`, `POSTULACION_AVANZA` o, desde la `V89`, `PRUEBA_MAS_TIEMPO` (CHECK). Nunca recordatorios ni cierres |
| `estado` | text | sí | `PENDIENTE`, `ENVIADO`, `FALLIDO` u `OMITIDO` —el vínculo se cerró antes de que saliera— (CHECK) |
| `telefono` · `referencia` · `nombre` · `vacante` · `texto` | text | sí | **Lo que se manda, congelado al encolar**: el número, la `postulacionRef`, el nombre de pila y el título (hasta 60) y el mensaje (hasta 1000). Un reintento es idéntico al primero aunque cambie la vacante |
| `intentos` | integer | sí | Por defecto 0. Con 5 sin éxito, o un error definitivo, queda `FALLIDO` |
| `proximo_intento_en` | timestamptz | no | Espera creciente: 30 s, 2 min, 8 min, 32 min |
| `ultimo_error` | text | no | |
| `enviado_en` | timestamptz | no | Cuando el bot respondió 202 |
| `actualizado_en` | timestamptz | sí | Por defecto, ahora |

**Clave primaria:** `id` · **Única:** `aviso_whatsapp_una_vez_por_transicion` (`transicion_estado_id`,
`tipo`) y, desde la `V89`, `aviso_whatsapp_mas_tiempo_una_vez` (`intento_prueba_id`, `plazo_en`)
solo para `PRUEBA_MAS_TIEMPO`: dar más tiempo dos veces con la misma fecha deja un solo aviso ·
**Restricción (`V89`):** `aviso_whatsapp_de_que_cuelga_check` —el de más tiempo cuelga de la
prueba y la fecha, y los demás de su transición, nunca de las dos cosas— · **Apunta a:**
`postulacion`, `vinculo_whatsapp`, `transicion_estado`, `intento_prueba`

## `whatsapp_baja`

Los números que escribieron BAJA al bot, que se lo cuenta a EX con `/bajas`. **Excepción: no
lleva `id` ni `creado_en`.**

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `telefono` | text | sí | Clave primaria, en E.164 (CHECK) |
| `dada_en` | timestamptz | sí | Por defecto, ahora |

Es del número, no de una postulación: con él aquí no sale ningún aviso. Desde la `V92` el número
sale de aquí cuando la persona vuelve desde «Ajustes de avisos» —desde la `V100`, siempre con un
clic; antes, con un clic si estaba comprobado o escribiendo con un anuncio vigente—, o con la
vinculación de su próxima postulación si lo encendió sin procesos vivos. El borrado de datos la quita si ninguna otra cuenta usa ese
celular.

## `preferencia_aviso` (`V92`)

Cómo quiere cada candidato enterarse de sus procesos: los ajustes de avisos que el portal abre con
la tuerca de la campana.
**Sin fila vale todo por defecto**; la fila nace la primera vez que algo cambia. **Excepción: la
clave es `persona_id` y no lleva `id` ni `creado_en`.**

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `persona_id` | bigint → `persona` | sí | Clave primaria. Se borra con la persona (`ON DELETE CASCADE`) |
| `correo` | boolean | sí | Por defecto `true`. Apagado, no salen los correos de sus procesos (etapas, postulación recibida, simulación, recordatorios, «más tiempo»); los de la cuenta —crearla, recuperar la clave, el borrado, invitaciones, tope de IA— salen siempre |
| `portal` | boolean | sí | Por defecto `true`. Apagado, la campana no recibe los avisos de sus procesos; los de las reseñas de su perfil sí |
| `whatsapp_activo` | boolean | sí | Por defecto `false`. El interruptor de WhatsApp de la cuenta: vale para los procesos de hoy y los que vengan. Lo enciende activarlo (con un clic —desde la `V100`, siempre— o al escribir con un anuncio vigente); lo apagan el candidato, la BAJA y el cambio de celular. Relleno: `true` para quien tenía un vínculo `ACTIVO`. La `V100` lo apagó a quien tenía vínculos `PENDIENTE` y ninguno `ACTIVO` |
| `mensaje_vistas` | smallint | sí | Por defecto 0 (CHECK ≥ 0). Las veces que se pintó el mensaje flotante (sale como mucho dos). La BAJA lo devuelve a 0. **El portal no lo usa**, igual que `mensaje_visto_en`: la invitación a activar WhatsApp es el último paso de la guía (`guia_avisos_vista_en`) |
| `mensaje_visto_en` | timestamptz | no | La última vez que se pintó: vuelve a salir solo tras otra postulación |
| `guia_avisos_vista_en` | timestamptz | no | (`V93`) Cuándo dio por vista la guía de los avisos que sale la primera vez que entra en «Mis procesos» con alguna postulación. Nula: todavía no la vio. Se marca una sola vez |
| `actualizado_en` | timestamptz | sí | Por defecto, ahora |

**Clave primaria:** `persona_id` · **Apunta a:** `persona`

## `resultado_whatsapp` (`V76`)

El resultado de una postulación que terminó con el vínculo `ACTIVO`: lo que el bot puede consultar
durante 30 días. Solo la proyección pública mínima, nunca notas, el motivo de cierre ni la ficha.
Se guarda aunque el productor v2 esté apagado. Los vínculos legados ya cerrados no se convierten
en resultados.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | **Única**: un resultado por postulación |
| `vinculo_whatsapp_id` | bigint | sí | El vínculo que estaba `ACTIVO` al terminar: solo ese número lo consulta |
| `tipo` | text | sí | `CONTRATADO`, `NO_CONTINUA` o `CERRADA` (CHECK) |
| `fecha` | timestamptz | sí | Cuándo ocurrió: la de la transición |
| `revision` | integer | sí (1) | Mayor que 0 (CHECK). Crece con cada corrección del mismo resultado; va aparte de la de la convocatoria. Hoy EX no corrige resultados: siempre 1 |
| `es_correccion` | boolean | sí (false) | Hoy siempre falso |
| `consultable_hasta` | timestamptz | sí | `fecha` + 30 días, nunca más (CHECK). Una corrección no lo alarga |
| `acceso_revocado_en` · `acceso_revocado_motivo` | timestamptz · text | no | Cuándo y por qué dejó de consultarse antes de tiempo: `BAJA`, `CAMBIO_CELULAR` o `DEJAR_DE_RECIBIR` (CHECK). Los dos o ninguno (CHECK) |
| `actualizado_en` | timestamptz | sí | Por defecto, ahora. Es una de las fuentes de `actualizadoEn` de la consulta |

**Clave primaria:** `id` · **Única:** `resultado_whatsapp_una_por_postulacion` (`postulacion_id`)
· **Apunta a:** `postulacion`, `vinculo_whatsapp`

El sondeo borra las filas que pasaron su `consultable_hasta`, y el borrado de datos las de la
persona: el expediente de selección no se toca.

## `evento_whatsapp` (`V76`)

La bandeja de salida de los eventos v2 hacia el bot (`POST /v1/ex/resultados`): un `RESULTADO` al
terminar o un `CONVOCATORIA_CERRADA` al cerrar la vacante. Se escribe en la misma transacción
que el hecho y solo con el productor v2 encendido (`WHATSAPP_PRODUCTOR_V2`); lo envía después
el sondeo. Desde la `V78`, a quien el cierre de la vacante le cierra la postulación —seguía con el
Perfil Integral sin entregar— le queda su `RESULTADO` y no un `CONVOCATORIA_CERRADA`: este se
escribe después, solo para quien sigue en carrera.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | uuid | sí | Clave. **Es el `eventoId` del contrato v2** (UUIDv7): un reintento manda el mismo |
| `postulacion_id` | bigint | sí | |
| `vinculo_whatsapp_id` | bigint | sí | |
| `tipo` | text | sí | `RESULTADO` o `CONVOCATORIA_CERRADA` (CHECK) |
| `revision` | integer | sí | Mayor que 0 (CHECK). La del resultado o la de la convocatoria, según `tipo` |
| `estado` | text | sí | `PENDIENTE`, `ACEPTADO` (el bot respondió 202: aceptado, no entregado), `FALLIDO` u `OMITIDO` (CHECK) |
| `telefono` · `referencia` · `nombre` · `vacante` | text | sí | **Lo que se manda, congelado al escribirlo**, como en `aviso_whatsapp` |
| `ocurrido_en` | timestamptz | sí | Cuándo ocurrió el hecho |
| `resultado_tipo` · `resultado_fecha` · `resultado_consultable_hasta` | text · timestamptz · timestamptz | no | Solo en `RESULTADO`, y entonces los tres (CHECK). El tipo, `CONTRATADO`, `NO_CONTINUA` o `CERRADA` (CHECK) |
| `resultado_es_correccion` | boolean | sí (false) | |
| `convocatoria_cerrada_en` | timestamptz | no | Solo en `CONVOCATORIA_CERRADA`, y siempre en él (CHECK) |
| `aviso_autorizado` · `aviso_caduca_en` | boolean · timestamptz | sí | La autorización limitada del aviso final: solo con el vínculo `ACTIVO` al confirmarse el hecho, y caduca como mucho 24 horas después de `ocurrido_en` (CHECK) |
| `cierra_vinculo` | boolean | sí | Verdadero en `RESULTADO` y falso en `CONVOCATORIA_CERRADA` (CHECK) |
| `intentos` · `proximo_intento_en` · `ultimo_error` | integer · timestamptz · text | sí (0) · no · no | Los reintentos, con la misma espera que los avisos |
| `motivo` | text | no | Por qué quedó `FALLIDO` (el código del bot, como `ruta_no_disponible`) u `OMITIDO` (`autorizacion_caducada`, `suprimido` o `revocado`) |
| `aceptado_en` | timestamptz | no | Cuando el bot respondió 202 |
| `actualizado_en` | timestamptz | sí | Por defecto, ahora |

**Clave primaria:** `id` · **Única:** `evento_whatsapp_uno_por_revision` (`postulacion_id`, `tipo`,
`revision`) · **Apunta a:** `postulacion`, `vinculo_whatsapp`

---

# 24 · Qué buscar en el CV (`V80`)

Hasta seis cosas concretas que la vacante busca en cada CV, y lo que la IA encontró de cada una en
el CV de cada persona. **Privado**: ninguna de estas tablas la lee el portal, «Mis procesos», el
bot de WhatsApp, los correos ni los agentes que escriben lo que ve el candidato. Lo que se retira
se archiva, no se borra. Cómo se usa, en [Calificación con IA](CALIFICACION-CON-IA.md), «Qué buscar
en el CV».

## `linea_busqueda_cv` (`V80`)

Una línea de lo que la vacante busca en el CV.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `vacante_id` | bigint | sí | |
| `version_lineas` | integer | sí | Mayor o igual que 1 (CHECK). Todas las líneas guardadas juntas llevan la misma; cambiarlas archiva las vivas y crea las nuevas con la siguiente. Un resultado de una versión que ya no rige se descarta |
| `orden` | integer | sí | Su puesto en la lista, de 1 a 6 (CHECK) |
| `texto` | text | sí | Lo que se busca, de 1 a 200 caracteres (CHECK), sin espacios en los extremos. Lo que no se puede buscar lo frena el código, no la base |
| `creado_en` | timestamptz | sí | |
| `archivada_en` | timestamptz | no | Cuándo dejó de regir. Vacía = viva |

**Clave primaria:** `id` · **Apunta a:** `vacante` · **Único y parcial:** `linea_busqueda_cv_viva_idx`
(`vacante_id`, `orden`) `WHERE archivada_en IS NULL`: como mucho seis vivas por vacante, una por
puesto

## `busqueda_cv` (`V80`)

Cómo acabó la búsqueda en el CV de una persona, con la versión de las líneas que se buscó.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `version_lineas` | integer | sí | Mayor o igual que 1 (CHECK) |
| `estado` | text | sí | `TERMINADA` (trae sus resultados) o `SIN_TEXTO` (CHECK): el extractor no sacó texto del CV —menos de 40 caracteres o un `.doc` viejo—, y no se llamó a la IA ni se reintenta |
| `motivo` | text | no | Por qué quedó `SIN_TEXTO` |
| `ejecucion_ia_id` | bigint | no | La llamada que la produjo |
| `creado_en` | timestamptz | sí | |
| `archivada_en` | timestamptz | no | Cuándo dejó de valer: al cambiar las líneas, o al guardarse otra búsqueda de la misma persona |

**Clave primaria:** `id` · **Apunta a:** `postulacion`, `ejecucion_ia` · **Único y parcial:**
`busqueda_cv_viva_idx` (`postulacion_id`) `WHERE archivada_en IS NULL`

Pendiente, en curso y fallida **no tienen fila aquí**: se leen del `trabajo_ia` del agente
`BUSQUEDA_CV`.

## `resultado_busqueda_cv` (`V80`)

Lo que se encontró de una línea en el CV de una persona.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `busqueda_cv_id` | bigint | sí | |
| `postulacion_id` | bigint | sí | |
| `linea_busqueda_cv_id` | bigint | sí | |
| `version_lineas` | integer | sí | Mayor o igual que 1 (CHECK) |
| `estado` | text | sí | `TIENE`, `MENCIONA` o `NO_APARECE` (CHECK). En la nota cuentan 100, 50 y 0 |
| `frase_cv` | text | no | La frase del CV que lo prueba, hasta 1000 caracteres (CHECK). **Obligatoria en `TIENE`** (CHECK `resultado_busqueda_cv_tiene_con_frase`): el servidor la busca en el CV y, si no está, guarda `MENCIONA` sin frase |
| `nota` | text | no | Por qué ese estado, en una frase |
| `pregunta` | text | no | En `MENCIONA` y `NO_APARECE`, qué preguntar en la entrevista |
| `ejecucion_ia_id` | bigint | no | La llamada que lo produjo |
| `creado_en` | timestamptz | sí | |
| `archivado_en` | timestamptz | no | Cuándo dejó de valer |

**Clave primaria:** `id` · **Apunta a:** `busqueda_cv`, `postulacion`, `linea_busqueda_cv`,
`ejecucion_ia` · **Único y parcial:** `resultado_busqueda_cv_vivo_idx` (`postulacion_id`,
`linea_busqueda_cv_id`) `WHERE archivado_en IS NULL`: uno vivo por persona y línea

---

# 25 · Los textos del informe (`V84`)

Los informes por etapa se arman cada vez que se piden y no se guardan. Esta tabla guarda solo lo
que escribe el redactor del informe (`REDACTOR_INFORME`). **No son notas**: sin estas filas, los
informes salen con las explicaciones completas de la IA. Cómo se escriben, en [Calificación con
IA](CALIFICACION-CON-IA.md), «El redactor del informe».

## `texto_informe` (`V84`)

Los textos del informe de una etapa de una postulación.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `etapa` | text | sí | `CV`, `EVALUACION` o `PRUEBA` (CHECK) |
| `huella` | text | no | El resumen de los datos con que se escribieron los textos. Si una nota o una explicación cambia, la huella de los datos de hoy ya no coincide y el informe deja de usarlos |
| `resumen` | text | no | El resumen de la etapa, si pasó la comprobación |
| `criterios` | text | no | JSON: el nombre exacto de cada criterio y su línea. Lo que no pasó la comprobación no está |
| `preguntas` | text | no | JSON: una línea por respuesta, en el orden del anexo; `null` donde se descartó |
| `descartados` | integer | sí | Cuántas líneas se tiraron por no pasar la comprobación. 0 por defecto, nunca negativo (CHECK) |
| `ejecucion_ia_id` | bigint | no | La llamada que los escribió |
| `huella_pedida` | text | no | La huella de lo último que se le pidió al redactor: el mismo pedido no se paga dos veces |
| `pedida_en` | timestamptz | no | Cuándo se le pidió |
| `escrita_en` | timestamptz | no | Cuándo se guardaron los textos |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Apunta a:** `postulacion`, `ejecucion_ia` · **Único:**
`texto_informe_una_por_etapa` (`postulacion_id`, `etapa`): una fila por postulación y etapa

---

# 26 · El seguimiento de pendientes (`V94`)

Cómo quedó cada duda del CV, y en la prueba lo que dejó la evaluación por verificar, tras una etapa.
Lo escribe el agente `SEGUIMIENTO_PENDIENTES` y lo leen los informes de la evaluación y de la prueba.
**No es una nota**: sin estas filas, los informes salen como antes, con «Por contrastar». Cómo se
decide y qué se comprueba, en [Calificación con IA](CALIFICACION-CON-IA.md), «El seguimiento de
pendientes».

## `seguimiento_pendiente` (`V94`)

El seguimiento de una etapa de una postulación.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `postulacion_id` | bigint | sí | |
| `etapa` | text | sí | `EVALUACION` o `PRUEBA` (CHECK) |
| `huella` | text | no | El resumen de los datos con que se hizo: las dudas con su estado de antes y lo que el candidato respondió o entregó, sin las notas. Si cambian, la huella de los datos de hoy ya no coincide y el informe deja de usarlo |
| `dudas` | text | no | JSON: una entrada por duda seguida, con una **copia** de su texto, su clasificación y su pregunta (las afirmaciones del CV se borran al recalificarlo), el origen (`CV` o `EVALUACION`), el estado (`RESUELTA`, `SIGUE_PENDIENTE` o `EMPEORO`), el número de pregunta o el entregable, la cita literal, la explicación y la etapa de la cita |
| `descartados` | integer | sí | Cuántas respuestas del agente se tiraron por no pasar la comprobación del código. 0 por defecto, nunca negativo (CHECK) |
| `motivos` | text | no | JSON: por qué se descartó cada una |
| `ejecucion_ia_id` | bigint | no | La llamada que lo produjo; vacío si se resolvió sin llamar, porque no había nada que leer |
| `huella_pedida` | text | no | La huella de lo último que se pidió: el mismo pedido no se paga dos veces |
| `pedida_en` | timestamptz | no | Cuándo se pidió |
| `escrita_en` | timestamptz | no | Cuándo se guardó |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Apunta a:** `postulacion`, `ejecucion_ia` · **Único:**
`seguimiento_pendiente_una_por_etapa` (`postulacion_id`, `etapa`): una fila por postulación y etapa

---

# 27 · Las invitaciones desde Drive (`V97`)

Las invitaciones por correo que manda el script de Drive. EX las tacha cuando la persona postula a
esa vacante y, si a las 24 horas no postuló, pide al CRM un solo WhatsApp. Lo que se dicen el
script, EX y el CRM está en [el contrato](CONTRATO-RECORDATORIOS-A-INVITADOS.md).

## `invitacion_drive` (`V97`)

Una invitación por correo a una vacante. **Se borra**: con el borrado de datos de la persona y 90
días después del cierre o la eliminación de su vacante.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `vacante_id` | bigint | sí | |
| `organizacion_id` | bigint | sí | La de la vacante |
| `archivo_drive_id` | text | sí | El id del archivo del CV en Google Drive, de 1 a 200 caracteres (CHECK). Único por vacante |
| `nombre` | text | sí | El nombre que leyó el script, hasta 200 caracteres. Al CRM viaja solo el nombre de pila |
| `correo` | text | sí | Al que salió la invitación, en minúsculas y sin espacios (CHECK). Único por vacante |
| `celular` | text | no | En E.164 (CHECK `^\+[1-9][0-9]{7,14}$`), o vacío si no se pudo normalizar: entonces no recibe WhatsApp |
| `plataforma` | text | no | `INDEED`, `BUMERAN` u `OTRA` (CHECK); una desconocida se guarda como `OTRA` |
| `invitado_en` | timestamptz | sí | Cuándo salió el correo. Desde aquí cuentan las 24 horas |
| `historica` | boolean | sí | Por defecto `false`. Cargada del historial: se tacha si postula y nunca recibe WhatsApp |
| `estado` | text | sí | `PENDIENTE`, `POSTULO`, `POR_ENVIAR`, `ENVIADO`, `FALLIDO`, `SIMULADA`, `DESCARTADA` o `HISTORICA`, sin tilde (CHECK). Nada vuelve a `PENDIENTE` |
| `motivo` | text | no | Hasta 60 caracteres. En una `DESCARTADA`, obligatorio: `VACANTE_CERRADA`, `SIN_CELULAR`, `BAJA`, `VENCIDA` o `DUPLICADA` (CHECK). En una `FALLIDO`, el código del CRM, `RECHAZADO_POR_EL_CRM`, `SIN_RESPUESTA` o `VENCIDA` |
| `postulacion_id` | bigint → `postulacion` | no | La postulación que la tachó. Si se borra, queda vacía |
| `postulo_en` | timestamptz | no | Cuándo postuló. Obligatoria en `POSTULO` (CHECK) |
| `recordatorio_id` | uuid | no | **El `recordatorioId` que viaja al CRM** (UUIDv7) y su clave de idempotencia. Único; obligatorio en `POR_ENVIAR` y `ENVIADO` (CHECK) |
| `titulo_vacante` | text | no | El título que viaja al CRM, cortado a 60 caracteres y **fijado al entrar en la cola**: un reintento manda lo mismo |
| `encolada_en` | timestamptz | no | Cuándo entró a la cola o, en simulacro, cuándo se habría enviado. **Es lo que cuenta el tope diario**, por día de Lima, `SIMULADA` incluidas |
| `intentos` | integer | sí | Por defecto 0. Con 5 sin éxito, o un error definitivo, queda `FALLIDO` |
| `proximo_intento_en` | timestamptz | no | Espera creciente: 30 s, 2 min, 8 min, 32 min |
| `enviado_en` | timestamptz | no | Cuando el CRM respondió 202. Se conserva si después postula |
| `ultimo_error` | text | no | |
| `resultado_crm` | text | no | Lo que dijo Meta según el CRM: `ENTREGADO`, `LEIDO` o `RECHAZADO` (CHECK). Solo se guarda; no cambia el estado |
| `resultado_codigo` | text | no | El código de error de Meta de un rechazo, hasta 100 caracteres |
| `resultado_en` | timestamptz | no | Cuándo pasó. Uno más viejo que llega tarde no pisa al último |
| `creado_en` · `actualizado_en` | timestamptz | sí | Por defecto, ahora |

**Clave primaria:** `id` · **Únicas:** `invitacion_drive_archivo_unico` (`vacante_id`,
`archivo_drive_id`), `invitacion_drive_correo_unico` (`vacante_id`, `correo`) y `recordatorio_id`
· **Restricciones:** `invitacion_drive_historica_sin_envio_check` —una histórica solo está
`HISTORICA` o `POSTULO`—, `invitacion_drive_descartada_con_motivo_check`,
`invitacion_drive_postulo_con_postulacion_check` y `invitacion_drive_en_cola_con_recordatorio_check`
· **Apunta a:** `vacante`, `organizacion`, `postulacion`

---

# 28 · El informe general de la vacante (`V101`)

Compara de 2 a 5 postulantes de una vacante. La comparación con datos se arma cada vez que se pide y
no se guarda; aquí queda **cada vez que se piden los textos a la IA**. Los PDF tampoco se guardan. No
es una nota ni una decisión. Ver [Calificación con IA](CALIFICACION-CON-IA.md), «El informe general
de la vacante».

## `informe_general` (`V101`)

Un pedido de textos. Lo guardado no se corrige solo: si después cambia una nota, la página lo avisa
y alguien pide otro. **Se borra entero** si una de las personas que compara pide borrar sus datos.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `organizacion_id` | bigint | sí | La de la vacante |
| `vacante_id` | bigint | sí | |
| `clave_personas` | text | sí | A quiénes compara: los ids de sus postulaciones, de menor a mayor («12-15-20»). El mismo grupo da la misma clave, vaya en el orden que vaya |
| `eran_los_primeros` | boolean | sí | Si eran los primeros de la vacante, y no personas elegidas a mano |
| `estado` | text | sí | `ESCRIBIENDO`, `GENERADO` o `FALLIDO` (CHECK) |
| `huella` | text | sí | El resumen de lo comparado: personas, lugar, pesos y notas. Con el mismo grupo y la misma huella no se vuelve a pagar a la IA |
| `datos` | text | sí | JSON: lo que se comparó en ese momento. **Sin nombres, correos, celulares ni pretensión**: cada persona es «Postulante A», «Postulante B»… |
| `textos` | text | no | JSON: los textos aprobados, y la frase hecha con datos donde no hubo. Obligatorio en `GENERADO` (CHECK) |
| `descartados` | integer | sí | Cuántos textos de la IA no pasaron la comprobación. 0 por defecto, nunca negativo (CHECK) |
| `motivo` | text | no | Por qué falló, si falló |
| `pedido_por_usuario_id` | bigint → `usuario` | no | Quién pulsó el botón |
| `ejecucion_ia_id` | bigint → `ejecucion_ia` | no | La llamada que escribió los textos |
| `pedido_en` | timestamptz | sí | Por defecto, ahora |
| `generado_en` | timestamptz | no | Cuándo se guardaron. Obligatorio en `GENERADO` (CHECK) |
| `creado_en` | timestamptz | sí | |

**Clave primaria:** `id` · **Restricción:** `informe_general_generado_completo` · **Apunta a:**
`organizacion`, `vacante`, `usuario`, `ejecucion_ia`

## `informe_general_postulacion` (`V101`)

A quién comparaba cada informe general y en qué lugar iba. Está aparte para poder encontrar, y
borrar, los informes de una persona.

| Columna | Tipo | Oblig. | Qué guarda |
|---|---|---|---|
| `id` | bigint | sí | Clave |
| `informe_general_id` | bigint → `informe_general` | sí | Si el informe se borra, estas filas se van con él (`ON DELETE CASCADE`) |
| `postulacion_id` | bigint → `postulacion` | sí | |
| `lugar` | integer | sí | El lugar que tenía en la vacante, mayor que 0 (CHECK) |

**Clave primaria:** `id` · **Sin `creado_en`** · **Única:** `informe_general_postulacion_una_vez`
(`informe_general_id`, `postulacion_id`) · **Apunta a:** `informe_general`, `postulacion`

---

# Índices

PostgreSQL crea un índice para cada clave primaria y cada restricción de unicidad. Estos hay que
crearlos a mano.

⚠️ **PostgreSQL no crea índice sobre una clave foránea.** Es el olvido más común y el que más
caro sale: cada consulta que filtra por el padre acaba leyendo la tabla entera.

| Índice | Para qué |
|---|---|
| `postulacion (vacante_id, estado_codigo)` | El embudo de una vacante, que es la consulta más frecuente |
| `postulacion (estado_codigo)` | La bandeja de trabajo: todo lo que espera a alguien |
| `postulacion (usuario_id)` | Las postulaciones de un candidato |
| `postulacion (organizacion_id, movido_en)` | Cuántos días lleva sin avanzar y el cierre por inactividad |
| `postulacion (grupo_prioridad, vacante_id)` | Los grupos de prioridad, y la confirmación por lote |
| `transicion_estado (postulacion_id, ocurrida_en)` | Reconstruir el recorrido de un candidato |
| `respuesta (evaluacion_id)` | Cargar un examen entero |
| `nota_criterio (postulacion_id)` | Armar la ficha del candidato |
| `nota_etapa (postulacion_id)` | Lo mismo |
| `hallazgo_perfil (perfil_talento_id)` | El informe final |
| `trabajo_ia (creado_en) WHERE estado = 'PENDIENTE'` | **Índice parcial.** La cola lee solo los pendientes, que son pocos frente al total |
| `intento_prueba (vence_en) WHERE entregado_en IS NULL` | **Índice parcial.** El barrido que busca relojes agotados |
| `validacion (fin_en) WHERE estado = 'EN_CURSO'` | **Índice parcial.** El barrido que cierra periodos vencidos |
| `ejecucion_ia (trabajo_ia_id)` | Ver los intentos de un encargo |
| `ejecucion_ia (creado_en)` | Medir gasto y tiempos por periodo |
| `auditoria (entidad, entidad_id)` | Qué le pasó a una fila concreta |
| `auditoria (organizacion_id, ocurrida_en)` | Recorrer el registro por fechas |
| `inscripcion_sesion (sesion_simulacion_id)` | Cuánto cupo queda en una sesión |
| `marca_tiempo_simulacion (inscripcion_sesion_id)` | Las marcas de un candidato |
| `vacante (organizacion_id, estado)` | Las vacantes publicadas |
| `evaluacion (usuario_id, vigente_hasta)` | Qué se le puede reutilizar a alguien |
| `prospecto_familia (familia_codigo)` | Buscar prospectos compatibles con una vacante nueva |
| `resena (persona_id) WHERE borrada_en IS NULL` | **Índice parcial.** Las reseñas de una persona: el perfil, la ficha y la columna de la tabla, en bloque (`V63`) |
| `reporte_resena (reportado_en) WHERE estado = 'PENDIENTE'` | **Índice parcial.** La lista de pendientes de la moderación (`V63`) |
| `colaborador (organizacion_id, apellido_paterno, apellido_materno, nombres)` | La lista de colaboradores, ordenada por apellidos (`V64`) |
| `situacion_laboral (periodo_id, vigente_desde)` | La línea de tiempo de un periodo y la situación vigente hoy (`V64`) |
| `situacion_laboral (jefe_colaborador_id) WHERE jefe_colaborador_id IS NOT NULL` | **Índice parcial.** Quién reporta a quién: el aviso del cese y los círculos de jefes (`V64`) |
| `periodo_laboral (postulacion_id) WHERE postulacion_id IS NOT NULL` | **Único y parcial.** Una contratación da como mucho un alta (`V64`) |
| `version_banco (vacante_id, proposito) WHERE vacante_id IS NOT NULL AND estado = 'BORRADOR'` y el mismo con `'PUBLICADA'` | **Únicos y parciales.** Un borrador y una publicada por vacante **y propósito**: su cuestionario técnico y sus preguntas propias no se pisan. Sustituyen a los de la `V42` (`V66`) |
| `criterio_banco (version_banco_id)` | Los criterios de una versión de preguntas propias (`V66`) |
| `pregunta (criterio_banco_id) WHERE criterio_banco_id IS NOT NULL` | **Índice parcial.** Las preguntas de un criterio (`V66`) |
| `propuesta_preguntas (vacante_id, proposito, id)` | La última propuesta de la IA para una vacante y cada propósito: sus preguntas o su prueba (`V67`; sustituye al de la `V66`, sin propósito) |
| `entregable_requerido (version_banco_id) WHERE version_banco_id IS NOT NULL` | **Índice parcial.** Los entregables de una prueba del editor (`V67`) |
| `criterio_banco_entregable (entregable_requerido_id)` | Qué criterios miran un entregable: quitarlo lo quita de sus «Mira» (`V67`). Desde la `V68`, solo en las versiones publicadas antes |
| `entregable_requerido (pregunta_id) WHERE pregunta_id IS NOT NULL` | **Único y parcial.** Una pregunta de la prueba del editor pide como mucho un archivo (`V68`) |
| `entregable_cubre_pregunta (pregunta_id)` | Qué generales cubren una pregunta (`V68`) |
| `respuesta_prueba (intento_prueba_id, pregunta_id) WHERE pregunta_id IS NOT NULL` | **Único y parcial.** Una respuesta por pregunta del editor en cada intento (`V67`) |
| `nota_criterio_prueba (criterio_banco_id)` | Las notas de un criterio de la prueba del editor, para recalcular o recalificar a todos (`V67`) |
| `recordatorio_enviado (transicion_estado_id) WHERE tipo = 'TRAS_ENTRAR'` y `(transicion_estado_id, plazo_en) WHERE tipo = 'ANTES_DEL_PLAZO'` | **Únicos y parciales.** Un recordatorio de cada clase por turno, y el del plazo uno por fecha (`V70`) |
| `recordatorio_enviado (postulacion_id)` | Los recordatorios de una postulación (`V70`) |
| `vinculo_whatsapp (postulacion_id) WHERE estado IN ('PENDIENTE', 'ACTIVO')` | **Único y parcial.** Un solo vínculo vivo por postulación: el doble clic renueva el anuncio (`V73`) |
| `vinculo_whatsapp (telefono) WHERE estado IN ('PENDIENTE', 'ACTIVO')` | **Índice parcial.** Lo que pregunta el bot: qué postulaciones vivas tiene ese número (`V73`) |
| `vinculo_whatsapp (persona_id)` | Lo de una persona: cambiar el celular y el borrado de datos (`V73`) |
| `vinculo_whatsapp (revocacion_proximo_intento_en) WHERE cerrado_en IS NOT NULL AND revocacion_enviada_en IS NULL` | **Índice parcial.** Las revocaciones que el sondeo aún le debe al bot (`V73`) |
| `persona (telefono) WHERE telefono IS NOT NULL` | **Único y parcial** (`persona_telefono_unico`). Un celular es de una sola cuenta (`V92`) |
| `aviso_whatsapp (proximo_intento_en) WHERE estado = 'PENDIENTE'` | **Índice parcial.** La cola de avisos que lee el sondeo (`V73`) |
| `aviso_whatsapp (postulacion_id)` | Los avisos de una postulación (`V73`) |
| `aviso_whatsapp (intento_prueba_id, plazo_en) WHERE tipo = 'PRUEBA_MAS_TIEMPO'` | **Único y parcial.** Un aviso de más tiempo por prueba y fecha nueva (`V89`) |
| `resultado_whatsapp (vinculo_whatsapp_id)` | Los resultados de un vínculo: BAJA, cambio de celular y borrado de datos (`V76`) |
| `resultado_whatsapp (consultable_hasta) WHERE acceso_revocado_en IS NULL` | **Índice parcial.** Los resultados que aún se consultan, y los vencidos que el sondeo retira (`V76`) |
| `evento_whatsapp (proximo_intento_en) WHERE estado = 'PENDIENTE'` | **Índice parcial.** La cola de eventos v2 que lee el sondeo (`V76`) |
| `evento_whatsapp (vinculo_whatsapp_id)` | Los eventos de un vínculo: su cierre, la BAJA, el cambio de celular y el borrado (`V76`) |
| `evento_whatsapp (telefono) WHERE estado = 'PENDIENTE'` | **Índice parcial.** Los pendientes de un número (`V76`) |
| `linea_busqueda_cv (vacante_id, orden) WHERE archivada_en IS NULL` | **Único y parcial.** Como mucho seis líneas vivas por vacante, una por puesto (`V80`) |
| `linea_busqueda_cv (vacante_id, version_lineas)` | Las líneas de una vacante y su última versión (`V80`) |
| `busqueda_cv (postulacion_id) WHERE archivada_en IS NULL` | **Único y parcial.** Una búsqueda viva por postulación (`V80`) |
| `resultado_busqueda_cv (postulacion_id, linea_busqueda_cv_id) WHERE archivado_en IS NULL` | **Único y parcial.** Un resultado vivo por persona y línea (`V80`) |
| `resultado_busqueda_cv (busqueda_cv_id)` | Los resultados de una búsqueda (`V80`) |
| `organizacion_beneficio (organizacion_id, orden)` | **Único.** Como mucho 12 beneficios por empresa, uno por posición (`V85`) |
| `organizacion_red_social (organizacion_id, red)` | **Único.** Una fila por empresa y red; es también el que usa el tablón para cargar las redes de todas las empresas del lote en una sola consulta (`V85`) |
| `invitacion_drive (vacante_id, celular) WHERE celular IS NOT NULL` | **Índice parcial.** El tachado y el celular repetido dentro de una vacante; por correo usa el único (`V97`) |
| `invitacion_drive (estado, invitado_en)` | El barrido de las 24 horas: las pendientes más antiguas primero (`V97`) |
| `invitacion_drive (proximo_intento_en) WHERE estado = 'POR_ENVIAR'` | **Índice parcial.** La cola hacia el CRM que lee el sondeo (`V97`) |
| `invitacion_drive (encolada_en) WHERE encolada_en IS NOT NULL` | **Índice parcial.** El tope diario: cuántas entraron a la cola o se simularon hoy (`V97`) |
| `invitacion_drive (postulacion_id) WHERE postulacion_id IS NOT NULL`, `(celular) WHERE celular IS NOT NULL` y `(correo)` | El borrado de datos de una persona (`V97`) |
| `informe_general (vacante_id) WHERE estado = 'ESCRIBIENDO'` | **Único y parcial.** Un solo informe general escribiéndose por vacante: dos clics a la vez no pagan dos veces (`V101`) |
| `informe_general (vacante_id, id DESC)` | El último informe general de una vacante (`V101`) |
| `informe_general_postulacion (postulacion_id)` | Los informes generales donde aparece una persona, para el borrado de sus datos (`V101`) |

Los índices de `organizacion_id` sueltos **no hacen falta**: van dentro de los compuestos de
arriba, porque toda consulta filtra primero por organización.

---

# Lo que la base impide por sí sola

Resumen de las restricciones que están repartidas por el documento:

- Una postulación tiene un solo estado a la vez, y ese estado existe en el catálogo.
- Un usuario no puede postular dos veces a la misma vacante.
- Una persona no puede tener dos cuentas en la misma organización.
- El correo es único **dentro de una organización**.
- Un usuario tiene contraseña o identificador de RENASER OS, nunca los dos.
- No se puede responder a una pregunta que no está en el orden de esa evaluación.
- `auditoria` y `transicion_estado` no admiten UPDATE ni DELETE.
- Toda transición manual y todo ajuste de nota exigen motivo escrito.
- Toda nota exige explicación.
- Todo puntaje de etapa apunta a una versión de pesos.
- Toda vacante apunta a una solicitud de talento.
- La validación de trabajo real exige tipo de vinculación registrado.
- Un entregable tiene archivo o enlace.
- El minuto en que empieza el rango del cambio inesperado no pasa del minuto en que acaba.
- La guía de calificación de una prueba no pasa de 2000 caracteres.
- Una reseña viva por contratación, una respuesta viva por reseña y un solo reporte pendiente de
  cada una; estrellas de 1 a 5, y cada texto con su largo (`V63`).
- Un reporte con «Otro motivo» lleva comentario, y uno mantenido u ocultado lleva quién lo
  resolvió y su nota (`V63`).
- Nunca dos fichas de colaborador del mismo documento en la misma empresa, y una contratación da
  como mucho un alta (`V64`).
- Un cese no es anterior al ingreso y va con su motivo; un cambio con motivo «otro», una
  anulación y un «No dar de alta» llevan texto; un sueldo lleva moneda; nadie es su propio jefe
  (`V64`). Solo una situación anulada lleva las columnas `antes_*` (`V65`).
- Un banco de vacante lleva propósito y uno por nivel no; las preguntas propias se califican por
  puntos; un borrador y una publicada por vacante y propósito; los puntos de una pregunta y la
  nota de una respuesta, de 0 a 100; la guía de las preguntas propias, hasta 2000 caracteres; el
  nombre de un criterio, no vacío y hasta 120; y una vacante rinde el banco del nivel o sus
  preguntas propias, nada más (`V66`).
- Una vacante rinde en su etapa técnica `PLANTILLA`, `CUESTIONARIO_TECNICO` o `PRUEBA_PROPIA`; la
  prueba del editor se califica por puntos; un entregable, un intento y una respuesta de la
  prueba cuelgan de una plantilla o del editor, nunca de los dos; una parte calificada va de 0 a
  100 y la califica `IA` o `PERSONA`; un intento no completado está cerrado; y un ajuste de la
  parte calificada lleva motivo (`V67`).
- Un entregable con alcance es del editor; uno de alcance `PREGUNTA` lleva su pregunta y los
  demás no; una pregunta pide como mucho un archivo; y un general no cubre dos veces la misma
  pregunta (`V68`). Lo que vale un criterio no es negativo (`V69`).
- Un recordatorio no sale dos veces para el mismo turno (ni el del plazo para la misma fecha); el
  del plazo lleva su fecha y el otro no; y `transicion_estado.aviso_al_candidato` es vacío,
  `CORREO`, `NINGUNO` o `POR_LA_CAMPANA` (`V70`).
- Los logros clave de un perfil son vacío o un array de como mucho tres (`V71`). Que cada uno
  mida hasta 100 caracteres lo comprueba el backend, no la base.
- La nota mínima de una vacante es obligatoria y un entero de 0 a 100
  (`vacante_nota_minima_check`, `V72`).
- Un celular va en E.164 o vacío (`persona_telefono_e164_check`, y los de `vinculo_whatsapp` y
  `whatsapp_baja`); un solo vínculo de WhatsApp vivo por postulación; uno cerrado lleva fecha y
  motivo, y uno activo, la fecha en que se vinculó; y una transición deja como mucho un aviso de
  cada tipo (`V73`). Un celular es de una sola cuenta, un vínculo `ACTIVO` lleva postulación y el
  contador del mensaje flotante no es negativo (`V92`).
- Un resultado de WhatsApp por postulación, consultable como mucho 30 días desde el hecho, y uno
  revocado lleva fecha y motivo; un solo evento v2 por postulación, tipo y revisión; un
  `RESULTADO` lleva su resultado completo y cierra el vínculo, un `CONVOCATORIA_CERRADA` lleva su
  fecha y no lo cierra; y la autorización de aviso caduca como mucho 24 horas después del hecho
  (`V76`). `contexto_actualizado_en` de `vacante`, `intento_prueba` y `evaluacion` la fechan sus
  triggers —la aplicación nunca la escribe—, y solo con un cambio real (`V77`).
- Como mucho seis líneas vivas de «Qué buscar en el CV» por vacante, de 1 a 200 caracteres; una
  búsqueda viva por postulación y un resultado vivo por persona y línea; un `TIENE` lleva su frase;
  y el peso de lo buscado en una versión de pesos va de 0 a 50 (`V80`).
- Una fila de textos del informe por postulación y etapa, de `CV`, `EVALUACION` o `PRUEBA`, y su
  recuento de descartados nunca es negativo (`V84`).
- El perfil de la empresa (`V85`): cada texto tiene su largo —propósito y «Quiénes somos» hasta
  1500, sector hasta 60, enlaces hasta 500— y un campo vacío es nulo, nunca una cadena vacía; el
  tamaño es uno de seis rangos y el año de fundación, 1800 o más. Como mucho 12 beneficios de 40
  caracteres por empresa y una fila por empresa y red, con la red entre las cinco de la lista. El
  techo del año (el actual) y las reglas de los enlaces viven en el código.
- El brochure de la empresa (`V86`): la misión y la visión, de 1 a 400 caracteres o nulas; la
  plantilla, una de tres, y el color, uno de seis, los dos sin nulos.
- «Darle más tiempo» (`V89`): quien recibió más tiempo lleva su motivo; el aviso de WhatsApp
  `PRUEBA_MAS_TIEMPO` cuelga de la prueba y de la fecha nueva, nunca de una transición, y sale
  una sola vez por prueba y fecha; los demás tipos siguen exigiendo su transición.
- Las invitaciones de Drive (`V97`): una por archivo y una por correo en cada vacante; correo en
  minúsculas y sin espacios, celular en E.164 o vacío, plataforma y estado de su lista; una
  `DESCARTADA` lleva uno de sus cinco motivos, una histórica solo está `HISTORICA` o `POSTULO`,
  una `POSTULO` lleva su hora y una `POR_ENVIAR` o `ENVIADO`, su `recordatorio_id`, único.
- El informe general (`V101`): uno solo escribiéndose por vacante; uno `GENERADO` lleva sus textos y
  su hora; y una persona va una vez en cada uno, con un lugar mayor que cero.

⚠️ Aquí decía «el rango del cambio inesperado cabe dentro de la duración de la prueba». **Eso no
lo impide nada**: no hay CHECK que lo diga ni comprobación en el código. Ver
[Defectos conocidos](DEFECTOS-CONOCIDOS.md).

Lo que **no** cabe en una restricción y hay que probar en el código está en
[Modelo de datos](05-MODELO-DE-DATOS.md), en «Lo que la base impide por sí sola, y lo que no».

---

# Documentos relacionados

- [Qué hace el sistema](00-QUE-HACE-EL-SISTEMA.md) — el sistema entero, sin nada técnico
- [Modelo de datos](05-MODELO-DE-DATOS.md) — por qué el modelo es así. **Léelo primero**
- [Alcance del MVP](08-ALCANCE-DEL-MVP.md) — qué tablas entran en cada hito
- [Requisitos funcionales](01-REQUISITOS-FUNCIONALES.md) — qué hace el sistema
- [Estados de la postulación](03-ESTADOS-POSTULACION.md) — los 18 estados y sus transiciones
- [Roles y permisos](04-ROLES-Y-PERMISOS.md) — los 82 permisos
- [Diagrama del modelo](diagramas/modelo-de-datos.html) — se abre en el navegador


---

## Lo que añadió el ciclo 2 de la prueba técnica (V43)

Que la etapa técnica de cada vacante se rinda con uno de dos instrumentos, y que el
cuestionario CAZATALENTOS se pueda contestar de verdad.

| Tabla · columna | Qué guarda |
|---|---|
| `vacante.instrumento_etapa_tecnica` | `PLANTILLA` (la prueba del puesto de siempre) o `CUESTIONARIO_TECNICO` (el banco de tipo VACANTE de esta vacante). Por defecto `PLANTILLA`: es lo que hacían todas las vacantes hasta esta migración. **Se declara, no se deduce** de si hay un cuestionario publicado. **La `V67` suma `PRUEBA_PROPIA`**, la prueba escrita en el editor (`version_banco` con propósito `PRUEBA_PUESTO`): es la de toda vacante nueva y la pone el servicio al crearla; el valor por defecto de la columna sigue siendo `PLANTILLA`. Una vacante no entra ni sale de `PRUEBA_PROPIA` por `/instrumento-tecnico` |
| `vacante.minutos_etapa_tecnica` | Cuánto tiempo tiene el candidato en esa etapa. NULL = el del instrumento elegido. Con `PRUEBA_PROPIA` va siempre vacío: la prueba lleva su tiempo dentro |
| `postulacion.evaluacion_tecnica_id` | El examen de la etapa técnica. NULL con la prueba del puesto, que va por `intento_prueba`. La columna `evaluacion_id` sigue siendo la del perfil integral: son dos exámenes y no se pisan |
| `evaluacion.proposito` | `PERFIL_INTEGRAL` o `CUESTIONARIO_TECNICO`. Decide de qué columna de la postulación cuelga y qué barrido de vencimientos lo cierra |
| `evaluacion.plantilla_evaluacion_id` | Deja de ser obligatoria: un cuestionario de vacante no tiene plantilla. Un CHECK conserva la exigencia para los del perfil integral, que es donde importaba |
| `evaluacion.minutos_objetivo` | **Vestigio.** Nació para congelar aquí los minutos al crear el examen. Hoy no la escribe nadie: el cuestionario técnico le pregunta los suyos a la vacante **al empezar**, para que corregirlos alcance a todo el que aún no haya abierto el examen. La columna sigue en la base por las filas anteriores que la traen llena |
| `agente` | Uno más: `EVALUADOR_TECNICO`. Cuenta los mismos cuatro criterios que el del banco, pero por su propio carril — compartir el código habría dejado sin calificar al perfil integral |

⚠️ **`evaluacion.version_banco_nivel_id` se quedó con un nombre corto**: en un cuestionario
técnico guarda un banco de tipo VACANTE, no uno por nivel. Se dejó así a propósito —renombrarlo
tocaba los ocho sitios que ya lo leen sin que ninguno cambiara de comportamiento— y el CHECK de
la V42 impide confundir los dos tipos.

---

## Lo que añadió la V46 · la prueba orienta a quien la califica

Una sola columna, y ninguna tabla nueva.

| Tabla · columna | Qué guarda |
|---|---|
| `version_plantilla_prueba.guia_calificacion` | Texto libre, máximo 2000 caracteres, que la empresa escribe para el agente `PRUEBA_PUESTO`: qué distingue un buen trabajo de uno regular en este oficio, qué error descarta, dónde suele estar la trampa |

**Por qué en la versión y no en la organización ni en la vacante.** Por lo mismo que la rúbrica:
es parte del instrumento, se congela al publicar, y viaja con la prueba cuando una empresa se
lleva una copia de la plataforma. Una prueba publicada califica igual hoy que dentro de un año, y
eso incluye con qué guía se calificó.

⚠️ **Orienta, no sustituye.** La rúbrica sigue siendo la única fuente de los 100 puntos y el
agente sigue devolviendo una nota **por criterio**, nunca una global ni sobre 100. Una guía que
pida «califica sobre 100» no tiene dónde escribirse: las notas se guardan en `nota_criterio` por
código de criterio, y lo que no está en la rúbrica se descarta al guardar.

⚠️ **El tope de 2000 está en cuatro sitios y ninguno sobra.** El `@Size` del contrato REST
devuelve un 400 antes de tocar nada; el CHECK de esta migración es el único que hay en los
caminos que no pasan por el DTO —la copia entre organizaciones y las cargas por SQL—; el servicio
da un mensaje que se entiende; y al armar el mensaje para el modelo se vuelve a cortar, porque
para entonces el texto pudo entrar por cualquiera de esos caminos.

**`url_consigna` no es nueva** —existe desde la `V29`— pero desde ahora se llena de otra forma:
hay un endpoint que sube el enunciado en PDF o Word mientras la versión está en `BORRADOR`. Antes
solo se llenaba por SQL o al clonar una prueba de la plataforma. Es el **enunciado y nada más**:
quien lo suba sigue teniendo que definir preguntas, entregables y rúbrica, porque de ese archivo
no sale ninguna nota. El enlace se firma para 180 días y **caduca**: ver
[Defectos conocidos](DEFECTOS-CONOCIDOS.md).

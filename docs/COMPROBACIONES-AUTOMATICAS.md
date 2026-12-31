# Lo que el proyecto se comprueba solo

Qué mira la compilación por su cuenta, qué deja pasar, y qué falta por poner.

Sirve para saber de qué te avisa el proyecto y de qué no. Lo que no está aquí, no lo mira
nadie salvo una persona leyendo el código.

---

## Cómo se lanza todo

```bash
./mvnw clean verify
```

`test` lanza solo las unitarias y las de arquitectura; `verify` añade las de integración,
que corren en su propia fase. Es lo mismo que hace la tubería de integración continua.

⚠️ **El `clean` no es adorno.** Maven copia los recursos a `target/` pero **no borra los que
desaparecieron**, así que si la rama renumeró una migración —o se cambió de rama sin limpiar— en
`target/classes` quedan las dos con el mismo número, Flyway se niega a arrancar y **las 8 clases
de integración revientan a la vez** con `FlywayException: Found more than one migration with
version N`. El código está bien; lo que está sucio es el directorio de salida. La tubería parte de
un árbol limpio y por eso allí nunca se ve.

En Linux basta con el demonio de Docker encendido: comprobado el 19/08/2026, `verify` corre
limpio sin tocar nada más.

**En Windows puede hacer falta forzar el canal de Docker.** Si el contexto activo es
`desktop-linux`, cuyo canal no existe allí, todas las pruebas de integración fallan con
«Could not find a valid Docker environment» —y **eso no es un fallo del código**—. Se
arregla apuntando al `default`:

```bash
DOCKER_HOST='npipe:////./pipe/docker_engine' ./mvnw verify
```

### Las de integración corren de tres en tres

Casi cada clase `*IT` levanta su propio Postgres y su propio RabbitMQ, y una detrás de otra
se iba casi todo el tiempo en esperar. Ahora corren tres procesos a la vez, cada uno con sus
contenedores y con la memoria limitada: juntos piden unos 6 GB. Si la máquina va justa:

```bash
./mvnw verify -Dit.procesos=1
```

**Al escribir una prueba de integración nueva**, no uses un puerto fijo, un contenedor con
nombre ni un archivo compartido: otra clase puede estar corriendo en ese mismo momento.

### La que no corre sola

`CalificacionIaRealIT` llama al proveedor de verdad y gasta saldo. Está apagada salvo que se
pida:

```bash
RENASER_IA_REAL=si ./mvnw test -Dtest=CalificacionIaRealIT
```

Se apaga por defecto y no al revés a propósito: **olvidarse de encenderla no cuesta nada;
olvidarse de apagarla, sí.** Sin la bandera se salta en milisegundos, sin levantar
contenedores ni llamar a nadie.

Lo que comprueba —que la clave llegue, que el modelo conteste y que lo que conteste encaje en
el contrato de cada agente— se mira **antes de publicar**, no en cada compilación. Todo lo
demás de la calificación se prueba con un doble del modelo y no gasta nada.

---

## 1276 pruebas

Contadas de correr `./mvnw verify` el **10/09/2026**: **1132 unitarias y 144 de integración**
(7 se saltan: las que gastan saldo o mandan correo de verdad). Es un recuento de verdad, de una
corrida completa, y no una suma de lo que fue añadiendo cada rama — la cuenta anterior llevaba
cuatro ramas arrastradas desde el 02/09 sin volver a correrlo entero.

⚠️ **`./mvnw test` no vale para dar este número**: corre solo las 1132 unitarias. Las 144 de
integración levantan la aplicación entera contra una base con todas las migraciones aplicadas, y
son las únicas que ven los efectos a distancia de un cambio de datos. Es lo que corre el CI.

⚠️ **El recibo del harness no es este recuento.** La entrega de editar vacantes (20/09/2026) pasó
en verde con **1006 unitarias y 163 de integración**, pero esa batería elige las clases por su
nombre (`*Test`, `*Tests`, `*IT`) y aparta las que gastan saldo o mandan correo. No se suma ni se
compara con las 1276: para dar el total hay que volver a correr `./mvnw verify` entero.

⚠️ **Y ese filtro por nombre deja fuera las clases `@Nested`.** Las unitarias del harness corren
con `-Dtest=*Test,*Tests` (`harness/config.json`), y una anidada se llama `Externa$Interna`, que
no casa con el patrón: no se ejecuta ni aparece en `target/surefire-reports`, así que su verde no
tiene recibo del harness. Pasó en la entrega de eliminar vacantes (22/09/2026) con los bloques
`DeUnaVacanteEliminada`, anidados en nueve clases de servicio. **El CI sí las corre**, porque
lanza `./mvnw -B verify` sin filtro, y en local basta con lo mismo.

⚠️ **El total está al día; la tabla de abajo no.** Su reparto por filas es el del recuento del
28/08/2026 (877 = 770 + 107), antes del módulo de vacantes —los tiempos de la etapa técnica, la
edición de las plantillas de prueba, el CRUD de áreas y la guía de calificación—, y esas casi
doscientas pruebas nuevas **no están repartidas por sus filas**. Se deja así a propósito en vez de
estimarlas: un reparto inventado es peor que un reparto viejo declarado como tal. Lo que sí es
verdad de las nuevas y conviene saber dónde vive:

| Qué se comprueba | Dónde |
|---|---|
| Las áreas, con dobles y contra Postgres real | `AreasDeLaOrganizacionTest` · `FlujoAreasIT` |
| Editar y quitar sobre versiones en borrador | `ServicioPlantillaPruebaEdicionTest` · `ServicioPlantillaPruebaListadoTest` |
| El reloj de la etapa técnica y sus dos instrumentos | `ServicioPruebaImplTest` · `ServicioEvaluacionImplTest` · `RelojDeLaEtapaTecnicaQaTest` |
| Que la guía de calificación no pueda mandar sobre la rúbrica | `AgentePruebaPuestoGuiaHostilTest` |
| Corregir una vacante (19/09): qué cambió, quién sigue en carrera, un solo aviso sin correo, el alcance del rol y el sueldo por sus dos puertas | `CambiosDeLaVacanteTest` · `PostulacionesEnCarreraTest` · `EditarVacanteTest` · `FlujoRemuneracionIT` |
| El Excel del ranking (26/09): las columnas de la prueba vigente, las notas de otra versión en la justificación, la descarga que sigue si la rúbrica no se lee y la altura de la cabecera. La vacante con dos versiones se siembra por SQL, porque la API ya no deja fabricarla | `ServicioExcelRankingImplTest` · `LineasDeRotuloTest` · `FlujoExcelDelRankingIT` |
| El informe general (V101, 31/12): a quiénes compara y en qué orden, qué textos de la IA se tiran, que solo se guarde lo que la segunda llamada aprueba, que un reintento no pague dos veces la primera, qué se tapa en los PDF, los permisos, el aviso de lo que cambió y el borrado de datos. **La IA va siempre simulada**: comprueban el mecanismo, no lo que escribe la de verdad | `FlujoInformeGeneralIT` · `ServicioInformeGeneralImplTest` · `AgenteInformeGeneralTest` · `ColaInformeGeneralTest` · `OrdenDeLaVacanteTest` · las de `informe/service/general/` |

⚠️ **Uno de esos tests está saltado a propósito y señala un defecto abierto**: el método
`elCambioInesperadoCabeDentroDelReloj` de `RelojDeLaEtapaTecnicaQaTest`. La clase **no** está
saltada entera —sus otros dos casos pasan—. Ver [Defectos conocidos](DEFECTOS-CONOCIDOS.md).

| Qué | Cuántas | Necesita |
|---|---:|---|
| Unitarias, con dobles | 664 | nada |
| Arquitectura | 12 | nada |
| Las fórmulas del banco v3 | 22 | nada |
| El validador de las respuestas v3 | 21 | nada |
| El perfil del candidato (paquete `perfil`: merge, lectura, CRUD, retención, borrado) | 51 | nada |
| Integración, de punta a punta | 101 | Docker |
| Contra el proveedor de verdad, y el envío de correo | 6 | Docker o SMTP, y su bandera |

El multiempresa (25/08) sumó 39 unitarias: 31 de la implementación —el login del panel, las
invitaciones, el alta de empresas, el resolutor de dueño de instrumento, el copiador y la
personalización—, una regla de arquitectura nueva y `FlujoDosEmpresasIT` (dos empresas de
verdad, de punta a punta); y 8 del QA —la carrera del canje, el equipo que no entra al
portal, el mismo correo en dos empresas, y una prueba negativa por cada fuga cerrada que no
la tenía (inscripción, barrera, prueba ajena, alerta ajena). La revisión final añadió a
`FlujoDosEmpresasIT` el viaje que faltaba: la candidata rinde el examen entero del banco de
Renaser en la vacante de ACME, la nota queda atada a los pesos de la plataforma, y ACME ve
la ficha, la nota, su bandeja y su embudo — mientras la plataforma no ve nada de eso.

Las piezas D, E y F (26/08) sumaron 37 unitarias y 7 de integración. Las unitarias: el
consentimiento firmado con la empresa de la vacante (postular sin aceptar, sin texto
publicado, la firma con IP y postulación), publicar-vacante-sin-texto-legal, la calculadora
del costo (tarifa vigente por fecha, sin tarifa, tokens ausentes), el tope mensual (el freno
exacto en el 100%, la campana única del 80%, el mes nuevo, el tope ilegible que no congela a
nadie), los estados EN_ESPERA en la cola y la barrera, la suspensión (login con mensaje
claro, la plataforma que no se suspende a sí misma, el tablón que esconde y el candidato de
dentro que no se toca) y el tope validado desde la plataforma. Las de integración:
`FlujoDosEmpresasIT` ganó la suspensión y la reactivación completas, y `FlujoPlataformaIT`
—nuevo, con la calificación encendida y un doble del modelo con tokens fijos— recorre la
vida entera del tope: nace del alta, cada lectura escribe su costo exacto, al 80% suena una
campana única, al 100% lo nuevo espera sin que la candidata se entere, y subir el tope por
el endpoint despierta lo que esperaba.

El QA de la fase 2 (26/08) sumó 8 unitarias y 1 de integración, cada una encima de un
hallazgo real. El gordo: el modelo rápido (`deepseek-chat`, la lectura de CV — una llamada
por candidato) no tenía tarifa en la V38 y todo ese gasto salía NULL, invisible para el
tope; la V39 la siembra, `ClienteModeloDeepSeek` anota el modelo PEDIDO cuando el proveedor
calla (antes anotaba siempre el caro), y un IT nuevo exige tarifa vigente para todo modelo
de `application.yaml`. **Ese IT volvió a dejar pasar el mismo fallo el 10/09/2026**, y lo que
le falta está contado más abajo y en [El modelo cambió de
nombre](EL-MODELO-CAMBIO-DE-NOMBRE.md). Los otros: la suspendida que congela también sus trabajos de IA
nuevos y a la que el barrido no despierta ni con cupo (unitarias, más el viaje
suspensión→reactivación dentro del IT del tope), la campana del 80% que ya no puede tumbar
una postulación (corre en su propia transacción y su fallo se traga), la doble llave de la
personalización desde la plataforma (una empresa con el permiso copiado no le enciende nada
a la competencia, el motivo queda auditado, el objetivo inexistente es 404 — llegó sin una
sola prueba), y el borrado 29733 que también vacía el nombre del papel firmado al postular
(aserción nueva en `FlujoDosEmpresasIT`).

Los inscritos de la simulación y los permisos editables (27/08) sumaron **34 unitarias y 1 de
integración**. Casi todas son de alcance, y casi todas existen porque el conteo y la lista se
separaron tres veces seguidas: `ServicioSimulacionImplTest` creció en 19 —que la lista, el
detalle y `/inscritos` digan el mismo número con `TODO`, con `SUS_VACANTES` y con `PROPIO`,
también cuando los dos permisos traen alcances distintos, que es un reparto que hoy nadie
tiene pero que un solo PUT deja puesto—. `PermisosDeUnRolTest` aporta 8, y las dos que más
importan no son del camino feliz: que el último `administrar_permisos` no se pueda revocar y
que ese candado cuente **dentro de la organización** y no en toda la base, o dos empresas se
taparían la una a la otra. `NombresDeUsuariosTest` aporta 5, todas sobre lo que pasa cuando
no hay nombre que dar: sin persona, con la persona borrada o a medio rellenar sale
`(anonimizado)` y nunca una cadena vacía —ese nombre lo resolvía la bandeja por su cuenta y
ahora lo resuelve un colaborador, así que `ServicioPostulacionesPanelImplTest` cambió de
cuidar cómo se resuelve a cuidar que la ficha lo traiga y que una postulación ajena siga
respondiendo 404 y no 403—. La de integración es el viaje entero por la API dentro de
`FlujoSimulacionValidacionIT`: quién eligió la fecha se ve, y **quién puede verlo se cambia
sin desplegar** — al responsable del área se le revoca el permiso desde el panel y el mismo
token deja de servir en la llamada siguiente, sin desplegar y sin volver a entrar. De paso es
lo único que ejecuta la consulta nueva del conteo contra PostgreSQL de verdad: que su JPQL
con dos saltos sea válida no se ve con dobles.

El guardián común del alcance (27/08) dejó **23 unitarias netas más y ninguna de integración**
en los archivos que tocó, y esa segunda cifra es la que hay que leer: el comportamiento
observable no cambia —salvo con `PROPIO`—, así que ningún flujo de punta a punta se tocó.
`AlcanceSobreLaVacanteTest` aporta 14 y es donde vive ahora la mecánica entera: los tres
alcances, la vacante que ya no está, la postulación nula, el 404 con el mismo texto que si no
existiera, el 403 de quien no tiene el permiso —que sale tal cual y no se disfraza de 404— y
que se mira el alcance del permiso que llega y no el de uno fijo. Antes de mover nada se
pusieron pruebas a **los tres guardianes que no tenían ninguna** —`ServicioValidacionImplTest`
(4), `ServicioCalificacionSimulacionTest` (3) y `ServicioDecisionImplTest`, que pasó de 2 a
5—: contra el código de entonces y sin tocarlo, porque su trabajo era decir si la migración
cambiaba algo. Lo que fijan no es solo que lo ajeno responda 404, sino **qué permiso mira cada
camino**: pegar el permiso de al lado al migrar no rompe nada visible —el endpoint sigue
guardado por su `@PreAuthorize`, y lo único que cambia es de dónde sale el alcance—, que es
exactamente la escalada silenciosa que la
regla existe para impedir. En los seis servicios que ya cubrían el alcance, esas pruebas
dejaron de repetir la mecánica y pasaron a comprobar que se delega y con qué permiso: por eso
`ServicioPerfilPanelImplTest` tiene una menos y no una más.

Y de paso deja al descubierto una cuenta vieja: **este trabajo no tocó ni un archivo de
`integracion/` y failsafe contaba entonces 106**, así que las 103 que decía esta tabla ya venían
cortas — no son tres pruebas nuevas. Las cifras solo se sostienen recontando los `<testcase>`,
nunca restando la de ayer de la de hoy.

La nota de la prueba (28/08) sumó **5 unitarias y 1 de integración**, y lo interesante es por qué
hacen falta las dos clases de prueba. Las cinco de `PuentePruebaIaPonderaTest` fijan la regla —la
rúbrica entera suma; a la que le falta un criterio, no; un cero es una nota puesta; una fila de
nota sin puntaje cuenta como que falta; y sin rúbrica ni se consulta la base—, pero **llaman al
método por reflexión**, así que seguirían verdes aunque nadie lo llamara. Y los **39 tests que ya
existían del puente nunca preparaban `notasCriterio.findByPostulacionId`**: el doble devolvía
lista vacía y **todos** recorrían la rama de «la rúbrica no está entera». Entre unos y otros, la
rama que suma no la guardaba nadie. Por eso la de integración, `FlujoPruebaIT` con `@Order(8)`,
contra PostgreSQL de verdad: una nota → sin nota de etapa; la segunda → nota 90; el mismo trabajo
otra vez → sigue habiendo una sola fila. **Se comprobó que se pone rojo al comentar la llamada**,
que es la única prueba de que un test prueba algo. **No se borra pensando que las unitarias la
cubren.**

⚠️ Los totales de la tabla salen de correr `./mvnw -B verify` **el 28/08/2026** (770 unitarias y
107 de integración, 0 fallos); **el reparto por filas sale de dónde viven las seis pruebas
nuevas**, no de un reconteo de los `<testcase>`. El próximo reconteo manda sobre esto. El total de
hoy es otro —930 + 142, medido el 01/09/2026— y está arriba.

⚠️ Al recontar, **no sirve el atributo `tests=`** de los XML de surefire: con clases anidadas
(`@Nested`) subcuenta, y por eso dos filas de esta tabla llevaban tiempo mal —las fórmulas
ponían 20 cuando son 22, y el validador 14 cuando son 21— aunque el total cuadrase por
compensación. Lo que hay que contar son los elementos `<testcase>`:

```bash
grep -ho "<testcase" target/surefire-reports/*.xml | wc -l
```

Las tres filas del medio se listan aparte porque se prueban solas, sin contexto de Spring:
son las que deciden la nota de una persona y las que impiden que una respuesta con mala
forma llegue a puntuarse. La fila del perfil cuenta las del paquete `perfil`; antes esta
tabla decía 64 porque sumaba pruebas de otros paquetes que tocan el perfil de pasada.

**La fila de arquitectura cuenta el paquete entero, y ya no son nueve.** Nueve son las reglas
de `ArquitecturaTest`, que es lo que enumera el apartado de abajo; las otras tres son
`MigracionesSinChoqueTest`, que no vigila el código sino los nombres de los archivos de
migración: **que dos ramas no reclamen el mismo número**. Es el único conflicto del
repositorio que git no sabe ver —dos `V40__…sql` distintos son, para git, dos archivos
distintos, y los fusiona sin marcar nada—, y quien se entera es Flyway al arrancar. Pasó el
26/08/2026 con tres ramas peleándose el 37; esta misma rama tuvo que renumerar su migración
al `V40` por eso. Vive en `arquitectura/` porque lee archivos y no necesita Docker, como las
otras nueve.

Entre las de integración hay dos que no se parecen al resto y conviene conocer: la del **banco
por el panel** (`FlujoBancoPreguntasIT`), donde un administrador construye, publica y archiva un
banco entero por la API; y la de **migraciones por fases** (`MigracionPorFasesIT`), que migra
hasta la V19, siembra los datos que había en Pruebas y solo entonces aplica la V20 — es la única
forma de que una migración se tope con datos viejos, que es donde murió el despliegue del 19/08.

Las dos tandas del banco v3 se prueban sueltas porque deciden la nota de una persona: las
fórmulas contra los ejemplos del documento del cliente, y el validador sobre todo contra lo
que tiene que **rechazar** — desde que se guarda el detalle en `jsonb`, es lo único que impide
que una respuesta con mala forma acabe convertida en un puntaje.

Las de integración levantan un PostgreSQL y un RabbitMQ de verdad con Testcontainers, y
recorren el flujo entero. **El modelo siempre se simula**: ninguna prueba de la tanda normal
llama al proveedor.

Cada prueba de integración fija además su propio broker. Suena a detalle y no lo es: sin eso
heredaban lo que cada uno tuviera en su `application-secrets.yaml`, y seis empezaron a fallar
el día que ese archivo apuntó a un broker con TLS. Una prueba que da distinto según la máquina
no sirve para nada.

Los tres consentimientos (14/09) dejan **ocho unitarias netas** —siete de un archivo nuevo, dos
añadidas a otros dos, y una que se fue con el freno que dejó de existir— y aserciones nuevas
dentro de `FlujoDosEmpresasIT`, sin ningún caso de integración nuevo.

Las siete del buscador del texto vigente: que el nombre del tipo viaje a la base tal cual
—renombrarlo sin migración rompería contra el CHECK al crear una cuenta y no aquí—; que **una
empresa sin texto propio reciba igualmente sus candidatos, leyendo el texto general con su nombre
puesto dentro**; que **aunque una empresa tenga uno suyo publicado mande el general**; que
rellenar un texto sin hueco no toque nada; que el vigente sea el de esa organización y ese tipo y
no el de al lado; y que cada corte diga qué falta, el de la vacante hablando de la vacante y el
de la cuenta hablando de la cuenta.

Las dos de fuera: que al crear la cuenta se firme el texto de la plataforma y **nadie vaya a
buscar el de una vacante**, y que **el plazo que promete el texto legal sea el que aplica el
barrido**. Esta última es rara y vale la pena explicarla: lee la migración como un archivo y
comprueba que los meses escritos dentro del texto son los mismos que usa el código. Son dos
archivos que no se citan entre sí, así que no hay forma de que git avise si alguien cambia uno y
no el otro, y lo que está en juego es borrar datos en un plazo que nadie consintió.

La que se fue era la que exigía texto propio para publicar una vacante: ese freno se retiró con
la V54, y el IT que chocaba contra él ahora comprueba lo contrario — que la vacante se publica a
la primera.

En el IT: que el alta **no le copie ningún texto** a la empresa nueva; que **el texto que leen
sus candidatos venga con su nombre dentro** —comprobado antes de que ella publique nada, porque
con un texto suyo ya publicado la aserción pasaría aunque el hueco no se sustituyera— y sin
llevarse por delante la frase que dice quién presta la plataforma; que una empresa reciba **400
al intentar publicar cualquiera de los tres tipos** o uno inventado; y que lo que queda en
`consentimiento.texto_firmado` sea el texto con el nombre puesto, sin hueco.

⚠️ **El total de arriba no se recontó con estas ocho**; la cifra solo se sostiene recontando los
`<testcase>`, nunca sumando a ojo.

### Una prueba en verde que tapaba el fallo (17/09)

**La lección de esta fecha no es que falte una prueba: es que había una y miraba el sitio
equivocado.** El cambio de nombre del modelo de DeepSeek no añade casos nuevos; corrige los
dobles de los que ya existen, que llevaban una semana contestando nombres que el proveedor ya no
responde. Eran ellos los que dejaron pasar el fallo.

- **La prueba que exige tarifa para todo modelo configurado comprueba los nombres que la
  aplicación PIDE**, y el gasto se anota con el nombre que el proveedor RESPONDE. Mientras los
  dos coincidan da igual; el 10/09 dejaron de coincidir y la prueba siguió en verde mientras el
  costo salía vacío en producción. Lo que caza es que alguien cambie un modelo sin registrar su
  precio; lo que no puede cazar —y hay que decirlo donde se lea— es que el proveedor conteste
  otro nombre.
- **Ahora esa prueba recorre también los modelos del selector de agentes**, no solo los de la
  configuración. Así apareció que el modelo del orquestador nunca tuvo precio: no está escrito en
  `application.yaml`, y por eso nadie lo miraba.
- **El doble del modelo en el recorrido del tope devuelve un solo nombre para las dos pasadas**,
  que es lo que la API real hace desde el 10/09. Es una constante que hay que mover a mano cuando
  el proveedor vuelva a cambiar: ninguna prueba puede enterarse sola.

El porqué entero, en [El modelo cambió de nombre](EL-MODELO-CAMBIO-DE-NOMBRE.md).

---

## Las nueve reglas de arquitectura

Están en `ArquitecturaTest` y no inventan nada: son las reglas que el `CLAUDE.md` ya tenía
escritas en prosa. **Una regla en prosa se rompe sin que nadie se entere** —alguien añade un
import, el código compila, las pruebas pasan y la frontera ya no existe— y eso es lo que
estas nueve impiden.

| Regla | Por qué importa |
|---|---|
| La selección solo cruza la frontera del motor de agentes por las clases acordadas | Son dos mitades que mantienen dos personas. La lista está enumerada: añadir una décima clase falla hasta que alguien la escriba ahí, y escribirla obliga a mirar si la frontera sigue teniendo sentido |
| Ningún controlador habla directamente con un repositorio | Entre la petición y la base hay permisos con alcance, transiciones y auditoría, y viven en el servicio |
| Ningún repositorio sabe de un servicio | Un círculo entre capas obliga a abrir media aplicación para leer una consulta |
| **Solo la máquina de estados cambia el estado de una postulación** | La más cara de romper. Saltársela no da error: la postulación se mueve igual. Lo que desaparece es el registro de quién la movió y por qué, el correo al candidato y la auditoría |
| Cada clase está en el paquete que su nombre promete | Quien busca un endpoint mira en `controller` |
| Las entidades no salen por un endpoint | Una entidad publicada convierte cualquier columna nueva en un cambio de contrato |
| Todo controlador nuevo está en la lista del candado de Swagger | Un endpoint que nadie apuntó ahí queda fuera del candado, y se publica sin que nadie lo haya decidido |
| Nadie escribe en la consola a pelo | Lo que se imprime así no aparece en el registro, y el registro es lo único que queda cuando algo falla en producción |
| **Ningún servicio del panel busca por id suelto en un agregado con dueño** | La del multiempresa (25/08). Con una sola empresa un `findById` sin filtrar funciona idéntico y nadie lo nota; con dos, lee datos de la competencia. Las llamadas legítimas —casi todas «derivar al padre»— están enumeradas en `LLAMADAS_SIN_DUENO_ACORDADAS` con su porqué: añadir una nueva falla hasta que alguien la escriba ahí. Corrida contra el código anterior a los arreglos, denunció las fugas una por una |

**La lista de la novena encogió de 39 llamadas a 30** (27/08). No porque la regla se relajara,
sino porque los nueve guardianes que pedían la vacante para resolver el alcance se
concentraron en uno: `AlcanceSobreLaVacante#alcanzaA` entró, y las diez entradas que ya no
corresponden a ninguna llamada salieron. Una lista de excepciones que nadie poda deja de ser
una aduana y pasa a ser un montón: cada nombre que sobra es un sitio donde mañana se puede
colar algo sin que nadie lo decida.

⚠️ **La regla tiene un punto ciego que conviene saber antes de escribir el código, no
después**: recorre las **llamadas** de cada método (`getMethodCallsFromSelf()`), así que ve
`vacantes.findById(id)` pero **no ve `vacantes::findById`**. Una referencia a método se le
escapa entera, y el archivo pasa en verde sin que nadie haya acordado nada. Por eso el
guardián común escribe la llamada literal aunque la referencia fuera más corta: la forma que
la aduana no mira es la forma que no se usa.

### Las dos desviaciones que había, y ya no

Al poner las reglas aparecieron dos sitios que se las saltaban desde antes:
`CatalogoController` y `PanelAuthController` inyectaban repositorios y tocaban entidades.

Quedaron **nombrados uno por uno en la prueba, con su motivo escrito**, en vez de escondidos
tras un patrón genérico. Eso es lo que hizo que se arreglaran: una desviación a la vista se
decide, una escondida se olvida. Hoy los catálogos salen de `ServicioCatalogo` y el arranque
del primer usuario del equipo de `ServicioAccesoEquipo`.

**Las ocho primeras reglas no tienen excepciones.** La novena enumera las suyas una por
una, con su motivo escrito — que es distinto de no tenerlas: una excepción a la vista se
decide, una escondida se olvida.

---

## La seguridad: Semgrep y Gitleaks

Las pruebas comprueban que el sistema hace lo que debe; no que no haga lo que no debe. De eso
se encarga **Semgrep**, que lee el código buscando patrones peligrosos: consultas armadas
pegando cadenas, secretos escritos a mano, endpoints sin permiso, datos personales que acaban
en el registro.

**Desde el 19/08/2026 ya no hay que acordarse de lanzarlo**: corre solo en cada Pull Request y
en cada push a `main`, dentro del trabajo «análisis estático» de la tubería. A mano es:

```bash
semgrep scan --error --config p/java --config .semgrep/
```

Son las reglas de serie para Java más **tres propias**, escritas contra fallos que este
proyecto ya tuvo, en `.semgrep/reglas-renaser.yaml`:

| Regla | Qué impide |
|---|---|
| `ia-no-lee-el-texto-sin-anonimizar` | Que el currículum salga hacia el proveedor sin quitarle edad, sexo y estado civil |
| `permitall-solo-en-configuracion-seguridad` | Que aparezca una ruta pública nueva fuera de `ConfiguracionSeguridad` |
| `excepciones-no-se-tragan-por-consola` | Que un error se imprima por consola y se dé por atendido |

Al lado corre **Gitleaks**, que revisa la historia entera de git buscando claves filtradas. Va
con `--redact`: un secreto encontrado no se imprime en el registro público de la corrida, que
sería peor que no haberlo buscado.

**Cuándo mirarlo con atención**, además de cuando la tubería avise:

- Antes de una **auditoría de código** o de seguridad, propia o de un tercero.
- Cuando se toque algo que maneja **datos de candidatos**: currículums, correos, teléfonos.
  Este sistema mueve datos personales de gente real hacia dos proveedores externos.
- Al añadir un **endpoint nuevo**, para comprobar que lleva su permiso y su alcance.

Las **dependencias** las vigila **Dependabot**, aparte: una vez por semana revisa las de Maven
y las de GitHub Actions, y abre un Pull Request cuando alguna tiene versión nueva o una
vulnerabilidad conocida. No fusiona nada solo — su PR pasa por la misma tubería que cualquier
otro cambio.

---

## Enlaces

- [Fallos corregidos de la criba](FALLOS-CORREGIDOS-CRIBA.md) — los cinco que aparecieron al
  pasar 190 currículums reales, y por qué cuatro no daban error
- [La criba de currículums](CRIBA-DE-CURRICULUMS.md) — el recorrido entero
- [Requisitos no funcionales](02-REQUISITOS-NO-FUNCIONALES.md) — lo que el sistema tiene que
  cumplir además de funcionar

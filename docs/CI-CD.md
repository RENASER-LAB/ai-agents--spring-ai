# CI/CD: qué se comprueba solo, y cómo se despliega

Desde ahora cada cambio pasa por una tubería automática antes de llegar a nadie.
La regla es una sola: **si algo sale rojo, el cambio no se fusiona.**

## Qué corre en cada Pull Request

| Paso | Qué comprueba | Dónde está |
|---|---|---|
| Compilar y probar | Los tests unitarios y los de integración (levanta Postgres y RabbitMQ de verdad con Testcontainers) | `mvn verify` |
| Reglas de arquitectura | Que las fronteras acordadas se respeten: controladores sin repositorios, la frontera con el módulo de agentes, la lista del candado de Swagger | `ArquitecturaTest` |
| Patrones prohibidos | Que la IA no lea el currículum sin anonimizar, que no aparezcan rutas públicas nuevas fuera de `ConfiguracionSeguridad`, que ningún error se trague por consola | `.semgrep/` |
| Secretos filtrados | Que ninguna clave quede en el código ni en la historia de git | Gitleaks |
| La vuelta atrás del despliegue | Que la máquina vuelva sola a la versión de antes cuando la nueva no arranca. Sin servidor: Docker, `curl` y AWS son de mentira | `despliegue/probar-desplegar.sh` |
| Cobertura y duplicación de lo nuevo | Que lo que **este PR** añade o cambia tenga tests (al menos 80 %, contando líneas **y** ramas) y no repita código (como mucho 3 % de líneas duplicadas). No pide nada sobre el código viejo | SonarCloud |

La prueba que llama a DeepSeek de verdad (`CalificacionIaRealIT`) **no corre aquí**:
solo se enciende a mano con la variable `RENASER_IA_REAL`:

```bash
RENASER_IA_REAL=si ./mvnw verify -Dit.test=CalificacionIaRealIT
```

## Qué pasa al fusionar a main

1. La misma tubería corre otra vez.
2. Si todo queda en verde, se construye la imagen con el `Dockerfile`, se sube a ECR y
   se le dice a la máquina de EC2 que se actualice. El servidor baja la imagen él solo,
   con su propio rol: desde GitHub no sale ninguna credencial de la aplicación.
3. La máquina espera hasta 150 segundos a que la versión nueva conteste. **Si no contesta,
   vuelve sola a la de antes** y el despliegue queda en rojo: ver
   [Si la versión nueva no arranca](#si-la-versión-nueva-no-arranca).
4. Un *smoke test* comprueba que se llega desde internet. Si no contesta, el despliegue
   queda marcado en rojo, pero aquí ya no se vuelve atrás.

**Nada se despliega sin pasar la tubería**: el trabajo de despliegue lleva
`needs: [build, estatico]`, así que con cualquiera de los dos en rojo no llega a correr.

## Si la versión nueva no arranca

La máquina vuelve sola a lo que estaba sirviendo: la misma imagen **y** la misma configuración.
El servicio se corta entre tres y cuatro minutos. **El despliegue queda en rojo aunque la vuelta
salga bien**, porque lo nuevo no se publicó.

El final del paso «Desplegar en la máquina» dice cómo quedó:

| Dice | Qué hacer |
|---|---|
| `NO SE PUBLICO la version nueva. Sirve la de antes: commit …` | Hay servicio. Se arregla lo que falló y se fusiona otra vez |
| `HAY QUE ENTRAR A LA MAQUINA: …` | No se pudo volver, y dice por qué. No hay servicio: es urgente. Se entra como en el [paso 5](../despliegue/README.md#5-las-credenciales) |

Más arriba salen las últimas líneas del registro de la versión que falló. El registro entero queda
en la máquina, en `/opt/renaser/ultimo-fallo.log`, hasta el siguiente fallo. En GitHub se tapan los
«Detail:» de la base, porque llevan datos de personas y ese registro es público.

### La base de datos no vuelve atrás

La versión nueva aplica sus migraciones al arrancar, antes de contestar, y las que entran se
quedan. Que la de antes pueda volver depende de qué hicieron:

| Qué pasó con la migración | ¿Puede volver la de antes? |
|---|---|
| Falló a la mitad. La base la deshace entera; las anteriores del mismo despliegue se quedan | Sí |
| Entró, y solo **añade** (una tabla, una columna) | Sí |
| Entró, y **exige más** (`NOT NULL`, `CHECK`, un índice único) | Arranca, pero puede fallar al guardar |
| Entró, y **borró, renombró o cambió de tipo** algo que la de antes usa | **No** |
| Tardaba más de 150 segundos y se cortó. La base la deshace | Sí, aunque puede quedarse esperando a que la base termine la orden que estaba a medias |

De ahí salen tres reglas:

- **Lo que se borra o se renombra va en dos despliegues.** Primero la versión que deja de usarlo;
  en otro, la migración que lo quita. Juntos, si algo falla no hay a qué volver.
- **Una migración que entró no se edita**, aunque su versión no se publicara: se corrige con otra.
  Para saber cuáles entraron: `select version, success from flyway_schema_history order by
  installed_rank desc limit 5;`.
- **Una migración de más de 150 segundos no entra por el CI**: la corta y vuelve. Se lanza a mano
  en la máquina, con más espera: `cd /opt/renaser && ESPERA=1200 ./desplegar.sh`.

## Qué corre de noche (no bloquea a nadie)

| Trabajo | Qué hace |
|---|---|
| Fuzzing | Schemathesis lee el contrato OpenAPI y bombardea los endpoints con entradas raras. Un 500 es un bug: a la basura se contesta 400. Corre contra una aplicación local del runner con la IA apagada y claves de mentira — nunca contra el servidor de Pruebas |
| PIT | Mutation testing: mete fallos a propósito en los cuatro paquetes de reglas (`postulacion`, `perfilintegral`, `pesos`, `seguridad`) y comprueba que algún test los cace. Tarda ~40 segundos. El reporte queda como artefacto de la corrida |

Si el nocturno sale rojo, alguien lo revisa por la mañana. No bloquea PRs.

## Los secretos y variables (en GitHub → Settings → Secrets and variables → Actions)

| Nombre | Tipo | Qué es |
|---|---|---|
| `SONAR_TOKEN` | Secreto | Lo genera SonarCloud al importar el repositorio |
| ~~`RENDER_DEPLOY_HOOK`~~ | — | **Ya no hace falta.** El despliegue va a AWS |
| ~~`PRUEBAS_URL`~~ | — | **Ya no hace falta.** La dirección de Pruebas está escrita en el propio `ci.yml` |

**Y no hay ninguna clave de AWS guardada en GitHub**, a propósito. Se usa OIDC: GitHub firma
un token de un solo uso, AWS lo verifica y devuelve credenciales que caducan en minutos. Una
clave de acceso guardada como secreto no caduca nunca — si se filtra, sigue valiendo.

Lo que lo hace posible, ya creado en la cuenta:

| Qué | Cuál |
|---|---|
| Proveedor OIDC | `token.actions.githubusercontent.com` |
| Rol que asume GitHub | `github-despliegue` |
| Quién puede asumirlo | **Solo la rama `main`** de este repositorio, por la condición `sub` del token |
| Qué puede hacer | Subir a `ai-engine` en ECR, y `SendCommand` **solo** sobre `i-0451d14fb7bcc16f5` |

Ese `sub` **no** tiene la forma que dice la documentación de GitHub. Esta organización emite
*immutable subject claims*, con los identificadores numéricos pegados al nombre:

```
repo:RENASER-LAB@306311957/ai-agents--spring-ai@1339792194:ref:refs/heads/main
```

La condición de confianza del rol tiene que casar **esa** cadena. Una escrita contra el
formato clásico (`repo:RENASER-LAB/ai-agents--spring-ai:*`) parece correcta a simple vista y
no casa nunca. Engaña además que la API de GitHub conteste `use_immutable_subject: false`:
el campo que manda es `sub_claim_prefix`, de esa misma respuesta. Si alguna vez el despliegue
vuelve a morir en «Pedirle permiso a AWS» con *Not authorized to perform
sts:AssumeRoleWithWebIdentity*, el `sub` real se lee en CloudTrail, buscando el evento
`AssumeRoleWithWebIdentity`, en vez de deducirlo.

La imagen se sube con **dos etiquetas**: `latest`, que es la que despliega, y el SHA del
commit. Esa segunda es la que permite volver atrás **a mano**, por ejemplo cuando la versión nueva
arranca pero trae un fallo: sin ella «la versión anterior» no tiene nombre y revertir obliga a
reconstruir desde el código.

## Las variables de entorno de la aplicación

**Ya no se cargan en ninguna pantalla web**: viven en el archivo `.env` de la máquina, en
`/opt/renaser`, y no salen de ahí. GitHub nunca las ve — el runner solo sube una imagen y
lanza un comando; quien lee el `.env` es el propio servidor.

La lista completa, con de qué clave sale cada valor, está en
[`despliegue/.env.example`](../despliegue/.env.example). Las que más se copian mal:

| Variable | Cuidado |
|---|---|
| `SPRING_DATASOURCE_URL` | La cadena **directa** de Supabase, puerto **5432** — la del pooler de transacciones (6543) rompe las migraciones de Flyway |
| `RABBITMQ_HOST` | **`rabbitmq`**, el nombre del servicio del compose — el broker es otro contenedor de la misma máquina. Ni puerto ni TLS hacen falta aquí: `application-pruebas.yaml` ya trae 5672 en claro |
| `JWT_SECRETO` | Una clave nueva de 32+ caracteres, **distinta** de la local: si se reutiliza, un token emitido en la máquina de cualquiera vale en producción |
| `CORREO_TRANSPORTE` | **`smtp`**, junto con `CORREO_REMITENTE` y las credenciales del servidor de correo. Si falta, vale `log`: la aplicación arranca igual, nada sale y nada avisa. Desde el 22/09/2026 eso deja sin servicio «¿Olvidaste tu contraseña?»: la pantalla dice que el enlace salió y nadie lo recibe |
| `WHATSAPP_MODO` (`V73`) | **`apagado`** hasta que el número del bot pase a NUEVO en el CRM: así lo deja `despliegue/docker-compose.yml` si no se pone. `falso` es solo para desarrollo y pruebas —un bot en memoria—, nunca en el servidor. Con **`real`** la aplicación **no arranca** sin `WHATSAPP_URL_SERVICIO` (la dirección HTTPS del servicio de conversación) y `WHATSAPP_SECRETO_HACIA_EL_BOT` (32 caracteres o más) |
| `WHATSAPP_SECRETO_HACIA_EL_BOT` · `WHATSAPP_SECRETO_DESDE_EL_BOT` | Dos secretos, uno por dirección, que tienen que casar con los del bot (`CONVERSATION_EX_SECRETO_ENTRADA` y `…_SALIDA`). Sin el de «desde el bot», toda llamada a `/api/v1/integraciones/**` responde 401. `WHATSAPP_NUMERO_BOT` trae ya `51928439930`. Ver [el contrato](CONTRATO-NOVEDADES-POR-WHATSAPP.md), «Configuración de EX» |
| `WHATSAPP_PRODUCTOR_V2` · `WHATSAPP_ENLACE_MIS_PROCESOS` (`V76`) | `despliegue/docker-compose.yml` pasa **`WHATSAPP_PRODUCTOR_V2`**, **apagado** si no se pone —EX se comporta como v1—. Se enciende con `WHATSAPP_PRODUCTOR_V2=true` en el `.env` del servidor, y solo después de que el bot tenga `CONVERSATION_EX_VERSION=2` (C-10 del [contrato v2](CONTRATO-CONTEXTO-Y-RESULTADOS-POR-WHATSAPP-V2.md)): con el bot en v1 cada evento recibe un 404 y se da por fallido sin reintentar. El despliegue no copia `despliegue/` a la máquina, así que el compose nuevo hay que subirlo a mano antes de encenderlo. `WHATSAPP_ENLACE_MIS_PROCESOS` no se pasa a propósito: vale `PORTAL_URL` + `/procesos`, y una variable vacía lo dejaría en blanco. El enlace tiene que ser `https`, sin parámetros ni fragmento: si no, los avisos salen sin él y la consulta v2 lo manda vacío |
| `INVITACIONES_WHATSAPP_MODO` · `INVITACIONES_SECRETO_DESDE_DRIVE` (`V97`) | El WhatsApp de las 24 horas a los invitados de Drive que no postularon. `despliegue/docker-compose.yml` pasa las dos; el modo queda **`apagado`** si no se pone. Se prueba primero con `simulacro` —deja la lista en la base sin llamar al CRM— y solo después `real`, que además necesita `WHATSAPP_MODO=real`: con el bot apagado o falso no sale nada. El secreto es el que pone el usuario en las propiedades del script de Drive y **tiene que ser distinto** de `WHATSAPP_SECRETO_DESDE_EL_BOT`: vacío o igual, toda llamada a `/api/v1/integraciones/drive/**` responde 401. Como con el productor v2, el compose nuevo hay que subirlo a mano a la máquina antes de poner estas variables. Ver [el contrato](CONTRATO-RECORDATORIOS-A-INVITADOS.md), «Configuración de EX» |

## Configuración que se hace una sola vez

1. **SonarCloud**: entrar a sonarcloud.io con la cuenta de GitHub, importar el
   repositorio, apagar «Automatic Analysis» (el análisis lo manda el CI), generar un
   token y guardarlo como secreto `SONAR_TOKEN`. La organización y la clave del
   proyecto ya están en el `pom.xml`, y **son dos cosas distintas que se confunden
   muy fácil**:

   | Propiedad | Valor | Ojo |
   |---|---|---|
   | `sonar.organization` | `renaser-lab-1` | En minúsculas. «RENASER-LAB» es el nombre que se ve en pantalla, no la clave. Lleva `-1` porque existen dos organizaciones con ese nombre y el proyecto está en la segunda |
   | `sonar.projectKey` | `RENASER-LAB_ai-agents--spring-ai` | Esta sí conserva las mayúsculas |

   Si algún día hay que confirmarlos, se preguntan a SonarCloud en vez de adivinarlos:

   ```bash
   curl -s "https://sonarcloud.io/api/components/search_projects?organization=renaser-lab-1"
   ```
2. **Supabase** (el proyecto de Pruebas ya existe): en el SQL Editor, ejecutar
   `create extension if not exists vector;`. Copiar la cadena de conexión directa.
3. **La cola**: no hay nada que crear. RabbitMQ 4.2 es un contenedor más del compose de
   despliegue y se levanta con todo lo demás; el usuario y la contraseña salen del `.env`
   —los genera `despliegue/armar-env.sh`— y el broker crea ese usuario en su primer
   arranque. Hasta agosto de 2026 esto era un broker de Amazon MQ que costaba ~$119 al mes;
   el porqué del cambio está en [`despliegue/README.md`](../despliegue/README.md).
4. **AWS**: la instancia, el repositorio de imágenes y el rol `github-despliegue` ya existen.
   El paso a paso, con lo que cuesta al mes y por qué se eligió cada cosa, está en
   [`despliegue/README.md`](../despliegue/README.md).
5. **Protección de la rama main** (solo puede hacerlo el dueño del repositorio, con
   permisos de administrador): Settings → Branches → Add branch protection rule →
   rama `main`, marcar «Require a pull request before merging» y «Require status
   checks to pass» eligiendo `compilar y probar` y `análisis estático`. El check de
   SonarCloud se agrega como obligatorio dos semanas después, cuando el equipo ya
   conozca sus números.

## Después del primer despliegue, comprobar una cosa

En Supabase, correr `select version, type from flyway_schema_history order by installed_rank;`
y confirmar que la **V1 aparece ejecutada (tipo SQL), no como baseline**. Si aparece
como baseline, la tabla `agent_run` no existe y la aplicación no va a arrancar: borrar
el esquema y volver a desplegar.

## Limitaciones conocidas de esta fase

- **El disco de la máquina no guarda nada que importe**: los currículums viven en el
  bucket privado de Supabase (ver `docs/ARCHIVOS-EN-BUCKET.md`), así que un despliegue
  no pierde nada. Lo único que muere al recrear el contenedor es lo que nadie debería
  guardar en su disco.
- **Supabase gratuito se pausa a los 7 días sin uso** y despierta en ~30 segundos.
  El smoke test ya lo tolera. En cuanto entre el primer candidato real, Producción
  necesita plan de pago.
- **El correo sigue sin salir** (`EnviadorCorreoLog`): se registra en la base, no se envía. Con
  él tampoco sale el enlace de «¿Olvidaste tu contraseña?», y el envío real de ese enlace por
  SMTP no se ha probado todavía.

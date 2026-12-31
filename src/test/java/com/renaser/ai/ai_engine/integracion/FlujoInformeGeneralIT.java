package com.renaser.ai.ai_engine.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

import com.renaser.ai.ai_engine.ai.dto.RespuestaModelo;
import com.renaser.ai.ai_engine.ai.service.ClienteModelo;
import com.renaser.ai.ai_engine.integracion.soporte.ImagenesDeContenedores;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El informe general de punta a punta, con la base y la cola de verdad y la IA simulada: ver no
 * escribe, generar gasta dos llamadas —una escribe y otra revisa—, lo que viaja no lleva nombres, y se
 * borra con la persona.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("El informe general de la vacante")
public class FlujoInformeGeneralIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("pgvector/pgvector:pg16");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer(ImagenesDeContenedores.RABBITMQ);

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("spring.rabbitmq.ssl.enabled", () -> "false");
        registro.add("spring.rabbitmq.virtual-host", () -> "/");
        registro.add("app.archivos.tipo", () -> "memoria");
        registro.add("app.seguridad.jwt-secreto",
                () -> "clave-de-pruebas-suficientemente-larga-para-hmac-256-bits");
        registro.add("app.seguridad.dev-login-activo", () -> "true");
        registro.add("spring.ai.deepseek.api-key", () -> "clave-de-pruebas-no-se-usa");
        // Dos, para ver que al reintentar no se vuelve a pagar lo que ya salió bien.
        registro.add("renaser.ai.calificacion.max-intentos", () -> "2");
    }

    @TestConfiguration
    static class ConfiguracionDePrueba {
        @Bean
        @Primary
        ClienteModelo clienteModeloDePrueba() {
            return new ModeloDePrueba();
        }
    }

    /** Contesta lo justo para que el informe se pueda escribir y revisar, espera si se le pide, o falla. */
    static class ModeloDePrueba implements ClienteModelo {

        /** Lo que recibió en cada llamada, y cuántas fueron para escribir y para revisar. */
        static final List<String> RECIBIDO = new CopyOnWriteArrayList<>();
        static final AtomicInteger ESCRITURAS = new AtomicInteger();
        static final AtomicInteger REVISIONES = new AtomicInteger();
        static volatile boolean rota;
        static volatile boolean revisionRota;
        /** El veredicto que da sobre la línea de A; las demás respuestas aprueban todo. */
        static volatile String sobreLaLineaDeA = "no";
        static volatile CountDownLatch espera = new CountDownLatch(0);

        @Override
        public RespuestaModelo preguntar(String agente, String instruccion, String contenido) {
            return preguntar(agente, instruccion, contenido, true);
        }

        @Override
        public RespuestaModelo preguntar(String agente, String instruccion, String contenido, boolean razona) {
            if (!"INFORME_GENERAL".equals(agente)) {
                throw new IllegalStateException("agente inesperado: " + agente);
            }
            RECIBIDO.add(contenido);
            boolean revisa = instruccion.contains("\"veredictos\"");
            (revisa ? REVISIONES : ESCRITURAS).incrementAndGet();
            try {
                espera.await(20, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            if (rota || revisa && revisionRota) {
                throw new IllegalStateException("el proveedor no contesta");
            }
            return new RespuestaModelo(revisa ? veredictos(contenido) : """
                    {"porQueVaPrimero": {"texto": "Postulante A va antes por su prueba. Es la más alta del grupo.",
                                         "basadoEn": ["A.orden", "B.orden"]},
                     "postulantes": {"A": {"linea": {"texto": "Ordena bien los pasos.", "basadoEn": ["A.orden"]},
                                           "preguntas": []}},
                     "frenteAlSiguiente": [], "prioridades": [], "preguntasParaTodos": []}""",
                    "deepseek-flash", "deepseek", "prueba", 1500, 900);
        }

        private static String veredictos(String contenido) {
            ArrayNode salida = JsonNodeFactory.instance.arrayNode();
            try {
                for (JsonNode texto : new ObjectMapper().readTree(contenido).get("textos")) {
                    String id = texto.get("id").asText();
                    String dice = "A.linea".equals(id) ? sobreLaLineaDeA : "no";
                    salida.addObject().put("id", id).put("contradiceElOrden", "no").put("recomiendaODescarta", dice)
                            .put("datoPersonal", "no");
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return "{\"veredictos\": " + salida + "}";
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    final ObjectMapper json = new ObjectMapper();

    static String token;
    static long vacante;
    static long ana;
    static long bruno;
    static long carla;
    static long diego;

    @BeforeEach
    void laVacanteYSusCandidatos() throws Exception {
        ModeloDePrueba.rota = false;
        ModeloDePrueba.revisionRota = false;
        ModeloDePrueba.sobreLaLineaDeA = "no";
        ModeloDePrueba.espera = new CountDownLatch(0);
        if (token != null) {
            return;
        }
        token = entrar("dev-informe-general");
        long area = jdbc.queryForObject("INSERT INTO area (organizacion_id, nombre, es_activa) "
                + "VALUES (1, 'Gestión humana', true) RETURNING id", Long.class);
        long puesto = Long.parseLong(leer(conToken(post("/api/v1/panel/puestos"), """
                {"nombre": "Analista de Recursos Humanos", "nivelPuestoCodigo": "EJECUCION",
                 "familiaCodigo": "OPERACIONES"}""", 201), "id"));
        vacante = nuevaVacante(area, puesto, "Analista de Recursos Humanos");
        ana = candidata("Ana", "Torres Quispe", "PRUEBA_POR_CONFIRMAR", 90, 88);
        bruno = candidata("Bruno", "Díaz Vela", "PRUEBA_POR_CONFIRMAR", 70, 75);
        carla = candidata("Carla", "Núñez Rey", "PRUEBA_POR_CONFIRMAR", 60, null);
        diego = candidata("Diego", "Ríos Paz", "NO_CONTINUA", 95, 95);
    }

    // =============================================================== ver

    @Test
    @Order(1)
    @DisplayName("AC-01 · AC-02 · AC-07 · la entrada cuenta a quienes siguen; sin generar se ven las notas, sin escribir nada")
    void verNoEscribe() throws Exception {
        String antes = foto();

        JsonNode entrada = json.readTree(conToken(get(ruta("/entrada")), "", 200));
        assertThat(entrada.get("puedeVerlo").asBoolean()).isTrue();
        assertThat(entrada.get("calificados").asInt()).isEqualTo(3);
        JsonNode informe = ver("");
        assertThat(informe.get("estado").asText()).isEqualTo("SIN_GENERAR");
        assertThat(informe.get("textos").isNull()).isTrue();
        assertThat(informe.get("personas")).hasSize(3);
        assertThat(informe.get("personas").get(0).get("nombre").asText()).isEqualTo("Ana Torres Quispe");
        assertThat(informe.get("personas").get(2).get("etapasHechas").asText()).contains("1 de ");
        assertThat(informe.toString()).doesNotContain("Diego", "999888777");
        conToken(get(ruta("/pdf")), "", 409);

        assertThat(foto()).isEqualTo(antes);
    }

    @Test
    @Order(2)
    @DisplayName("AC-13 · de 2 a 5 personas calificadas de esta vacante; lo demás es un pedido mal hecho")
    void personasQueNoValen() throws Exception {
        assertThat(ver("?personas=" + carla + "," + ana).get("personas")).hasSize(2);
        for (String mal : List.of("" + ana, ana + "," + diego, ana + ",999999", ana + ",x", "," + ana,
                ana + ",," + carla)) {
            conToken(get(ruta("?personas=" + mal)), "", 400);
            conToken(get(ruta("/pdf?personas=" + mal)), "", 400);
        }
        for (String mal : List.of("" + ana, "null, " + ana, ana + ", " + carla + ", null")) {
            conToken(post(ruta("")), "{\"personas\": [" + mal + "]}", 400);
        }
        conToken(get(ruta("/pdf?contenido=otro")), "", 400);
    }

    // =============================================================== generar

    @Test
    @Order(3)
    @DisplayName("AC-08 · AC-09 · dos pedidos a la vez son un solo informe: una llamada escribe y otra revisa, sin nombres, y repetir no gasta")
    void generar() throws Exception {
        String notas = lasNotas();
        ModeloDePrueba.espera = new CountDownLatch(1);

        JsonNode pedido = json.readTree(conToken(post(ruta("")), "{}", 200));
        assertThat(pedido.get("estado").asText()).isEqualTo("ESCRIBIENDO");
        assertThat(json.readTree(conToken(post(ruta("")), "", 200)).get("estado").asText()).isEqualTo("ESCRIBIENDO");
        // Otro grupo tampoco abre otra mientras tanto: devuelve la que ya se está escribiendo.
        assertThat(json.readTree(conToken(post(ruta("")), "{\"personas\": [" + ana + "," + carla + "]}", 200))
                .get("personas")).hasSize(3);
        assertThat(ver("").get("estado").asText()).isEqualTo("ESCRIBIENDO");
        ModeloDePrueba.espera.countDown();
        JsonNode informe = hasta("GENERADO");

        assertThat(informe.get("textos").get("porQueVaPrimero").asText())
                .isEqualTo("Ana va antes por su prueba. Es la más alta del grupo.");
        assertThat(informe.get("generadoPor").asText()).isNotBlank();
        assertThat(llamadas()).isEqualTo(2);
        assertThat(ModeloDePrueba.RECIBIDO).hasSize(2).allSatisfy(recibido -> assertThat(recibido)
                .contains("Postulante A", "Postulante C").doesNotContainIgnoringCase("torres")
                .doesNotContainIgnoringCase("bruno").doesNotContainIgnoringCase("carla")
                .doesNotContain("correo.pe", "999888777", "4500", "PEN", "⟦"));
        assertThat(ModeloDePrueba.RECIBIDO.getFirst()).contains("[nombre] del Norte", "soy [nombre], de ventas");
        assertThat(ModeloDePrueba.RECIBIDO.getLast()).contains("textoPorRevisar", "Ordena bien los pasos.")
                .doesNotContain("del Norte");
        assertThat(jdbc.queryForObject("select datos || textos from informe_general", String.class))
                .doesNotContain("Torres", "Bruno", "Carla", "4500");
        // QA-04 · «Torres del Norte» no es Ana Torres: se lee como se escribió.
        assertThat(informe.get("criterios").toString()).contains("Con cifras de Torres del Norte; dijo «soy ana, de ventas».")
                .doesNotContain("Ana del Norte");

        conToken(post(ruta("")), "{}", 200);
        assertThat(llamadas()).isEqualTo(2);
        assertThat(lasNotas()).isEqualTo(notas);
    }

    @Test
    @Order(4)
    @DisplayName("AC-14 · AC-15 · AC-16 · los dos PDF se descargan, sin pretensión ni celular")
    void losPdf() throws Exception {
        MockHttpServletResponse completo = mvc.perform(get(ruta("/pdf")).header(HttpHeaders.AUTHORIZATION,
                "Bearer " + token)).andExpect(status().isOk()).andReturn().getResponse();
        assertThat(completo.getContentType()).isEqualTo("application/pdf");
        assertThat(completo.getHeader(HttpHeaders.CONTENT_DISPOSITION)).contains("Informe%20general");
        assertThat(texto(completo.getContentAsByteArray())).contains("Informe general", "Ana Torres Quispe",
                "Ordena bien los pasos.", "Puntos fuertes", "Torres del Norte", "Lo que pide ganar no se muestra")
                .doesNotContain("4500", "4 500", "999888777", "retensión");
        // QA-05 · El informe del CV por separado sigue diciendo lo que dice el CV.
        assertThat(texto(mvc.perform(get("/api/v1/panel/postulaciones/" + ana + "/informes/cv/pdf")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()))
                .contains("4500").doesNotContain("Lo que pide ganar no se muestra");

        MockHttpServletResponse comparacion = mvc.perform(get(ruta("/pdf?contenido=comparacion"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)).andExpect(status().isOk()).andReturn()
                .getResponse();
        assertThat(comparacion.getContentAsByteArray().length).isLessThan(completo.getContentAsByteArray().length);
    }

    @Test
    @Order(5)
    @DisplayName("AC-11 · AC-17 · al cambiar una nota dice qué cambió; si la IA falla se conserva el de antes, y volver a pedirlo lo actualiza")
    void desactualizado() throws Exception {
        jdbc.update("update nota_etapa set puntaje = 81 where postulacion_id = ? and etapa_codigo = 'PRUEBA_PUESTO'",
                ana);
        assertThat(ver("").get("cambios").toString()).contains("La prueba de Ana pasó de 88 a 81.");
        assertThat(ver("").get("estado").asText()).isEqualTo("GENERADO");

        ModeloDePrueba.rota = true;
        conToken(post(ruta("")), "{}", 200);
        esperar(() -> jdbc.queryForObject("select count(*) from trabajo_ia where agente_codigo = 'INFORME_GENERAL' "
                + "and estado = 'FALLIDO'", Long.class) == 1);
        JsonNode fallo = ver("");
        assertThat(fallo.get("estado").asText()).isEqualTo("GENERADO");
        assertThat(fallo.get("motivo").asText()).isEqualTo("La IA no pudo terminar.");

        ModeloDePrueba.rota = false;
        conToken(post(ruta("")), "{}", 200);
        esperar(() -> ver("").get("cambios").isEmpty());
        assertThat(ver("").get("motivo").isNull()).isTrue();
        assertThat(jdbc.queryForList("select estado from informe_general order by id", String.class))
                .containsExactly("GENERADO", "FALLIDO", "GENERADO");
    }

    @Test
    @Order(6)
    @DisplayName("D-1 · AC-10 · AC-17 · si la revisión falla no se guarda nada y no se vuelve a pagar lo escrito; lo que rechaza sale con los datos")
    void laSegundaRevision() throws Exception {
        String personas = "{\"personas\": [" + ana + "," + bruno + "]}";
        String deLosDos = "?personas=" + ana + "," + bruno;
        ModeloDePrueba.ESCRITURAS.set(0);
        ModeloDePrueba.REVISIONES.set(0);
        ModeloDePrueba.revisionRota = true;

        conToken(post(ruta("")), personas, 200);
        esperar(() -> !"ESCRIBIENDO".equals(ver(deLosDos).get("estado").asText()));

        JsonNode fallo = ver(deLosDos);
        assertThat(fallo.get("estado").asText()).isEqualTo("ERROR");
        assertThat(fallo.get("motivo").asText()).isEqualTo("La IA no pudo terminar.");
        assertThat(fallo.get("textos").isNull()).isTrue();
        assertThat(fallo.get("personas")).hasSize(2);
        assertThat(fallo.get("criterios")).isNotEmpty();
        assertThat(jdbc.queryForObject("select textos from informe_general order by id desc limit 1", String.class))
                .isNull();
        assertThat(ModeloDePrueba.ESCRITURAS).hasValue(1);
        assertThat(ModeloDePrueba.REVISIONES).hasValue(2);

        ModeloDePrueba.revisionRota = false;
        ModeloDePrueba.sobreLaLineaDeA = "duda";
        conToken(post(ruta("")), personas, 200);
        esperar(() -> "GENERADO".equals(ver(deLosDos).get("estado").asText()));

        assertThat(ver(deLosDos).get("textos").toString()).contains("Ana va antes por su prueba.")
                .doesNotContain("Ordena bien los pasos.");
        assertThat(ModeloDePrueba.ESCRITURAS).hasValue(2);
        assertThat(ModeloDePrueba.REVISIONES).hasValue(3);
        assertThat(jdbc.queryForObject("select objetivo from ejecucion_ia e join informe_general i on "
                + "i.ejecucion_ia_id = e.id order by i.id desc limit 1", String.class)).startsWith("Escribir");
    }

    @Test
    @Order(7)
    @DisplayName("la base no deja dos escribiéndose en la misma vacante, ni borrar una postulación deja su fila suelta")
    void laBaseLoCuida() {
        String abrir = "insert into informe_general (organizacion_id, vacante_id, clave_personas, eran_los_primeros, "
                + "estado, huella, datos) values (1, ?, '1-2', false, 'ESCRIBIENDO', 'x', '{}')";
        jdbc.update(abrir, vacante);
        assertThatThrownBy(() -> jdbc.update(abrir, vacante)).isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("delete from informe_general where estado = 'ESCRIBIENDO'");
    }

    // =============================================================== a quién

    @Test
    @Order(8)
    @DisplayName("AC-18 · sin uno de los cuatro permisos, 403; la vacante de otra empresa no existe")
    void permisos() throws Exception {
        for (String falta : List.of("ver_perfil_integral", "ver_respuestas_evaluacion", "abrir_ficha_candidato")) {
            String limitado = cuentaSin(falta);
            for (String resto : List.of("", "/pdf")) {
                mvc.perform(get(ruta(resto)).header(HttpHeaders.AUTHORIZATION, "Bearer " + limitado))
                        .andExpect(status().isForbidden());
            }
            mvc.perform(post(ruta("")).header(HttpHeaders.AUTHORIZATION, "Bearer " + limitado))
                    .andExpect(status().isForbidden());
            JsonNode entrada = json.readTree(mvc.perform(get(ruta("/entrada")).header(HttpHeaders.AUTHORIZATION,
                    "Bearer " + limitado)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
            assertThat(entrada.get("puedeVerlo").asBoolean()).isFalse();
            assertThat(entrada.get("calificados").asInt()).isZero();
        }

        long otra = jdbc.queryForObject("insert into organizacion (codigo, nombre) values ('QA_GENERAL_B', "
                + "'Otra S.A.C.') returning id", Long.class);
        jdbc.update("update vacante set organizacion_id = ? where id = ?", otra, vacante);
        try {
            for (String resto : List.of("", "/entrada", "/pdf")) {
                conToken(get(ruta(resto)), "", 404);
            }
            conToken(post(ruta("")), "{}", 404);
        } finally {
            jdbc.update("update vacante set organizacion_id = 1 where id = ?", vacante);
        }
    }

    // =============================================================== quien se va

    @Test
    @Order(9)
    @DisplayName("quien deja de continuar se queda y se avisa; al borrar sus datos, el informe desaparece")
    void quienSeVa() throws Exception {
        jdbc.update("update postulacion set estado_codigo = 'NO_CONTINUA' where id = ?", bruno);
        JsonNode informe = ver("?personas=" + ana + "," + bruno + "," + carla);
        assertThat(informe.get("cambios").toString()).contains("Bruno ya no continúa en el proceso.");
        assertThat(informe.get("personas")).hasSize(3);

        long solicitud = jdbc.queryForObject("insert into solicitud_borrado (persona_id, motivo, solicitado_en) select u.persona_id, "
                + "'Lo pidió', now() from postulacion p join usuario u on u.id = p.usuario_id where p.id = ? returning id",
                Long.class, bruno);
        conToken(post("/api/v1/panel/solicitudes-borrado/" + solicitud + "/ejecucion"), "", 200);

        assertThat(jdbc.queryForObject("select count(*) from informe_general", Long.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from informe_general_postulacion", Long.class)).isZero();
        assertThat(ver("").get("estado").asText()).isEqualTo("SIN_GENERAR");
    }

    // =============================================================== la siembra

    private long candidata(String nombre, String apellidos, String estado, Integer perfil, Integer prueba) {
        long persona = jdbc.queryForObject("insert into persona (nombre, apellidos) values (?, ?) returning id",
                Long.class, nombre, apellidos);
        long usuario = jdbc.queryForObject("insert into usuario (organizacion_id, persona_id, correo, es_equipo, "
                + "es_activo) values (1, ?, ?, false, true) returning id", Long.class, persona,
                nombre.toLowerCase(java.util.Locale.ROOT) + "@correo.pe");
        long postulacion = jdbc.queryForObject("insert into postulacion (organizacion_id, usuario_id, vacante_id, "
                + "estado_codigo, pretension_monto, pretension_moneda, pretension_declarada_en) values (1, ?, ?, ?, "
                + "4500, 'PEN', now()) returning id", Long.class, usuario, vacante, estado);
        long cv = jdbc.queryForObject("insert into cv (postulacion_id, texto_extraido) values (?, 'Cuatro años en "
                + "retail.') returning id", Long.class, postulacion);
        jdbc.update("insert into dato_cv (postulacion_id, nombre, email, telefono, experiencia_meses_total, "
                + "ultimo_puesto) values (?, ?, 'x@correo.pe', '999888777', 50, 'Analista de Selección')",
                postulacion, nombre + " " + apellidos);
        jdbc.update("insert into afirmacion_cv (cv_id, texto, clasificacion) values (?, ?, 'DEMOSTRADA')", cv,
                nombre + " redujo el tiempo de contratación a 18 días");
        jdbc.update("insert into afirmacion_cv (cv_id, texto, clasificacion) values (?, 'Su último sueldo fue de "
                + "S/ 4500 al mes', 'DEMOSTRADA')", cv);
        for (Long criterio : jdbc.queryForList("select id from criterio where etapa_codigo = 'PERFIL_INTEGRAL' and "
                + "version_plantilla_prueba_id is null", Long.class)) {
            jdbc.update("insert into nota_criterio (postulacion_id, criterio_id, puntaje, explicacion, origen) values "
                    + "(?, ?, ?, 'Con cifras de Torres del Norte; dijo «soy ana, de ventas».', 'AGENTE')", postulacion, criterio, perfil);
        }
        nota(postulacion, "PERFIL_INTEGRAL", perfil);
        if (prueba != null) {
            nota(postulacion, "PRUEBA_PUESTO", prueba);
        }
        return postulacion;
    }

    private void nota(long postulacion, String etapa, int puntaje) {
        jdbc.update("insert into nota_etapa (postulacion_id, etapa_codigo, puntaje, version_pesos_id) "
                + "select ?, ?, ?, version_pesos_id from vacante where id = ?", postulacion, etapa, puntaje, vacante);
    }

    /** Una cuenta de Talento a la que le falta un permiso. */
    private String cuentaSin(String permiso) throws Exception {
        long rol = jdbc.queryForObject("insert into rol (organizacion_id, codigo, nombre) values (1, ?, ?) returning id",
                Long.class, "QA_SIN_" + permiso.toUpperCase(java.util.Locale.ROOT), "QA sin " + permiso);
        jdbc.update("""
                insert into rol_permiso (rol_id, permiso_id, alcance)
                select ?, rp.permiso_id, rp.alcance from rol_permiso rp
                  join rol r on r.id = rp.rol_id join permiso p on p.id = rp.permiso_id
                 where r.organizacion_id = 1 and r.codigo = 'TALENTO' and p.codigo <> ?""", rol, permiso);
        long persona = jdbc.queryForObject("insert into persona (nombre, apellidos) values ('QA', 'General') "
                + "returning id", Long.class);
        long usuario = jdbc.queryForObject("insert into usuario (organizacion_id, persona_id, usuario_renaser_os_id, "
                + "es_equipo, es_activo) values (1, ?, ?, true, true) returning id", Long.class, persona,
                "dev-sin-" + permiso);
        jdbc.update("insert into usuario_rol (usuario_id, rol_id) values (?, ?)", usuario, rol);
        return entrar("dev-sin-" + permiso);
    }

    private String entrar(String quien) throws Exception {
        return leer(mvc.perform(post("/api/v1/panel/auth/dev-login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioRenaserOsId\":\"" + quien + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "token");
    }

    private long nuevaVacante(long area, long puesto, String titulo) throws Exception {
        long solicitud = Long.parseLong(leer(conToken(post("/api/v1/panel/solicitudes"), """
                {"areaId": %d, "puestoId": %d, "urgencia": "NORMAL",
                 "nivelPuestoCodigo": "EJECUCION", "familiaCodigo": "OPERACIONES",
                 "resultadoPrincipal": "Cubrir las tiendas", "motivo": "El equipo no llega",
                 "consecuenciaNoContratar": "Se retrasa la apertura",
                 "analisisCapacidad": "Se evaluó redistribuir y no alcanza",
                 "responsableUsuarioId": 1,
                 "resultadosEsperados": [
                   {"descripcion": "Cubrir tres tiendas", "indicador": "en marcha"},
                   {"descripcion": "Bajar la rotación", "indicador": "a 90 días"},
                   {"descripcion": "Formar al equipo", "indicador": "tres personas"}
                 ]}""".formatted(area, puesto), 201), "id"));
        conToken(post("/api/v1/panel/solicitudes/" + solicitud + "/aprobacion"),
                "{\"motivo\":\"Justificada: hay presupuesto\"}", 200);
        return Long.parseLong(leer(conToken(post("/api/v1/panel/vacantes"), """
                {"solicitudTalentoId": %d, "titulo": "%s", "descripcion": "Lleva la selección",
                 "tipoCierre": "PERMANENTE", "responsableUsuarioId": 1}""".formatted(solicitud, titulo), 201), "id"));
    }

    // =============================================================== leer

    private static String ruta(String resto) {
        return "/api/v1/panel/vacantes/" + vacante + "/informe-general" + resto;
    }

    private JsonNode ver(String consulta) {
        try {
            return json.readTree(conToken(get(ruta(consulta)), "", 200));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private JsonNode hasta(String estado) throws InterruptedException {
        esperar(() -> estado.equals(ver("").get("estado").asText()));
        return ver("");
    }

    private static void esperar(java.util.function.BooleanSupplier algo) throws InterruptedException {
        Instant limite = Instant.now().plus(Duration.ofSeconds(30));
        while (!algo.getAsBoolean()) {
            assertThat(Instant.now()).as("no llegó a tiempo").isBefore(limite);
            Thread.sleep(200);
        }
    }

    private long llamadas() {
        return jdbc.queryForObject("select count(*) from ejecucion_ia where agente_codigo = 'INFORME_GENERAL'",
                Long.class);
    }

    private String lasNotas() {
        return jdbc.queryForObject("select (select string_agg(id || ':' || puntaje, ',' order by id) from nota_etapa) "
                + "|| '/' || (select string_agg(id || ':' || puntaje, ',' order by id) from nota_criterio) || '/' || "
                + "(select string_agg(estado_codigo, ',' order by id) from postulacion)", String.class);
    }

    /** Todo lo que abrir el informe podría tocar. */
    private String foto() {
        return lasNotas() + jdbc.queryForObject("select '/' || (select count(*) from trabajo_ia) || '/' || "
                + "(select count(*) from texto_informe) || '/' || (select count(*) from seguimiento_pendiente) || '/' "
                + "|| (select count(*) from auditoria) || '/' || (select count(*) from informe_general)", String.class);
    }

    private String conToken(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder peticion,
                            String cuerpo, int estado) throws Exception {
        return mvc.perform(peticion.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().is(estado))
                .andReturn().getResponse().getContentAsString();
    }

    private String leer(String cuerpo, String campo) throws Exception {
        JsonNode nodo = json.readTree(cuerpo).get(campo);
        assertThat(nodo).as("campo %s en %s", campo, cuerpo).isNotNull();
        return nodo.asText();
    }

    private static String texto(byte[] pdf) throws IOException {
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(documento).replaceAll("\\s+", " ");
        }
    }
}

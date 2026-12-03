package com.renaser.ai.ai_engine.integracion;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.renaser.ai.ai_engine.integracion.soporte.ImagenesDeContenedores;
import com.renaser.ai.ai_engine.invitados.service.BarridoDeInvitaciones;
import com.renaser.ai.ai_engine.invitados.service.EnvioDeRecordatorios;
import com.renaser.ai.ai_engine.invitados.service.PropiedadesInvitaciones;
import com.renaser.ai.ai_engine.invitados.service.TachadoDeInvitaciones;
import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion;
import com.renaser.ai.ai_engine.whatsapp.service.FirmaWhatsapp;
import com.renaser.ai.ai_engine.whatsapp.service.impl.ClienteConversacionFalso;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * El WhatsApp a los invitados de Drive que no postularon, de punta a punta en EX
 * (specs/Ready/whatsapp-a-invitados-que-no-postularon.md, V97), con el bot falso en memoria.
 *
 * <p>Las firmas de Drive y del bot cruzadas, la idempotencia, el tachado al postular por correo y
 * por celular, la otra vacante que no se tacha, los modos, las históricas, los reintentos, la
 * última comprobación antes de mandar, dos barridos a la vez, el resultado del CRM, el borrado de
 * datos y la retención.
 *
 * <p>El horario va de 0 a 24 para que la prueba no dependa de la hora a la que corre: el horario
 * de 9 a 20 lo prueban las unitarias del barrido con un reloj fijo.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("El WhatsApp a los invitados de Drive, de punta a punta")
class FlujoInvitacionesDesdeDriveIT {

    private static final String SECRETO_DEL_BOT = "secreto-de-pruebas-desde-el-bot-de-whatsapp";
    private static final String SECRETO_DE_DRIVE = "secreto-de-pruebas-desde-el-script-de-drive";
    private static final String RUTA_DRIVE = "/api/v1/integraciones/drive/invitaciones";
    private static final String RUTA_RESULTADO = "/api/v1/integraciones/whatsapp/recordatorios/resultado";
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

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
        registro.add("renaser.ai.calificacion.habilitada", () -> "false");
        registro.add("app.whatsapp.modo", () -> "falso");
        registro.add("app.whatsapp.secreto-desde-el-bot", () -> SECRETO_DEL_BOT);
        registro.add("app.whatsapp.enlace-mis-procesos", () -> "https://portal.pruebas.renaser.pe/procesos");
        // Los sondeos los corre la prueba a mano: así sabe cuándo ha salido cada cosa.
        registro.add("app.whatsapp.sondeo-ms", () -> "3600000");
        registro.add("app.invitaciones.whatsapp.barrido-ms", () -> "3600000");
        registro.add("app.invitaciones.secreto-desde-drive", () -> SECRETO_DE_DRIVE);
        registro.add("app.invitaciones.whatsapp.modo", () -> "real");
        registro.add("app.invitaciones.whatsapp.hora-de-inicio", () -> "0");
        registro.add("app.invitaciones.whatsapp.hora-de-fin", () -> "24");
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ClienteConversacion cliente;
    @Autowired BarridoDeInvitaciones barrido;
    @Autowired EnvioDeRecordatorios envio;
    @Autowired PropiedadesInvitaciones configuracion;
    @Autowired TachadoDeInvitaciones tachado;
    @Autowired TransactionTemplate enUnaTransaccion;
    final ObjectMapper json = new ObjectMapper();

    static long vacante;
    static long otraVacante;
    static long vacanteCerrada;

    private ClienteConversacionFalso bot() {
        return (ClienteConversacionFalso) cliente;
    }

    @AfterEach
    void comoEstaba() {
        configuracion.getWhatsapp().setModo("real");
        configuracion.getWhatsapp().setTopeDiario(100);
        bot().fallar(false);
    }

    // ============ las vacantes ============

    @Test
    @Order(1)
    @DisplayName("Tres vacantes de RENASER publicadas, sin evaluación: se postula directo")
    void lasVacantes() throws Exception {
        mvc.perform(post("/api/v1/panel/auth/dev-login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuarioRenaserOsId\":\"dev-talento\"}")).andExpect(status().isOk());
        vacante = vacante("Asistente contable");
        otraVacante = vacante("Cajero de tienda");
        vacanteCerrada = vacante("Vendedor de campo");
    }

    // ============ las firmas ============

    @Test
    @Order(2)
    @DisplayName("AC-12 · sin firma, con firma mala, con la del bot en Drive o la de Drive en el bot: 401 y nada escrito")
    void lasFirmas() throws Exception {
        String cuerpo = tanda(invitacion("f-firma", vacante, "Firma", "firma@correo.pe", "966000001",
                Instant.now()));
        mvc.perform(post(RUTA_DRIVE).contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isUnauthorized());
        String marca = String.valueOf(Instant.now().getEpochSecond());
        mvc.perform(post(RUTA_DRIVE).contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header(FirmaWhatsapp.CABECERA_MARCA, marca)
                        .header(FirmaWhatsapp.CABECERA_FIRMA, "0".repeat(64)))
                .andExpect(status().isUnauthorized());
        firmado(SECRETO_DEL_BOT, RUTA_DRIVE, cuerpo).andExpect(status().isUnauthorized());
        // Una marca de hace diez minutos tampoco vale.
        String vieja = String.valueOf(Instant.now().minus(Duration.ofMinutes(10)).getEpochSecond());
        mvc.perform(post(RUTA_DRIVE).contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header(FirmaWhatsapp.CABECERA_MARCA, vieja)
                        .header(FirmaWhatsapp.CABECERA_FIRMA, FirmaWhatsapp.firmar(SECRETO_DE_DRIVE, vieja,
                                RUTA_DRIVE, cuerpo.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isUnauthorized());
        assertThat(contar("select count(*) from invitacion_drive")).isZero();

        // La de Drive no abre las del bot.
        String resultado = "{\"recordatorioId\":\"0199d5a2-0000-7000-8000-000000000097\","
                + "\"resultado\":\"ENTREGADO\",\"en\":\"" + Instant.now() + "\"}";
        firmado(SECRETO_DE_DRIVE, RUTA_RESULTADO, resultado).andExpect(status().isUnauthorized());
        firmado(SECRETO_DE_DRIVE, "/api/v1/integraciones/whatsapp/novedades",
                "{\"telefono\":\"+51966000001\"}").andExpect(status().isUnauthorized());
    }

    // ============ apuntar ============

    @Test
    @Order(3)
    @DisplayName("AC-1 y AC-13 · nueva queda PENDIENTE, repetida no crea otra, y la respuesta solo lleva el estado")
    void apuntar() throws Exception {
        Instant hace2h = Instant.now().minus(Duration.ofHours(2));
        String respuesta = drive(tanda(
                invitacion("f-ana", vacante, "ANA PÉREZ", " Ana.Perez@Correo.PE ", "966 000 101", hace2h),
                invitacion("f-malo", vacante, "Malo", "no-es-un-correo", null, hace2h),
                invitacion("f-nada", 999_999L, "Nadie", "nadie@correo.pe", null, hace2h)));

        JsonNode estados = json.readTree(respuesta).get("invitaciones");
        assertThat(estados).hasSize(3);
        assertThat(estados.get(0).get("estado").asText()).isEqualTo("PENDIENTE");
        assertThat(estados.get(0).has("codigo")).isFalse();
        assertThat(estados.get(1).get("estado").asText()).isEqualTo("RECHAZADA");
        assertThat(estados.get(1).get("codigo").asText()).isEqualTo("CORREO_INVALIDO");
        assertThat(estados.get(2).get("codigo").asText()).isEqualTo("VACANTE_INEXISTENTE");
        sinDatosDeLaPersona(respuesta, "ANA", "Ana", "perez", "966", "+51");

        Map<String, Object> fila = jdbc.queryForMap(
                "select correo, celular, estado from invitacion_drive where archivo_drive_id = 'f-ana'");
        assertThat(fila).containsEntry("correo", "ana.perez@correo.pe").containsEntry("celular", "+51966000101")
                .containsEntry("estado", "PENDIENTE");

        // Mismo archivo, y mismo correo con otro archivo: no crea otra.
        String repetida = drive(tanda(
                invitacion("f-ana", vacante, "Ana", "ana.perez@correo.pe", null, hace2h),
                invitacion("f-ana-2", vacante, "Ana", "ANA.PEREZ@correo.pe", null, hace2h)));
        assertThat(json.readTree(repetida).get("invitaciones")).extracting(n -> n.get("estado").asText())
                .containsExactly("PENDIENTE", "PENDIENTE");
        assertThat(contar("select count(*) from invitacion_drive where correo = 'ana.perez@correo.pe'"))
                .isEqualTo(1);
        // Un cuerpo vacío o de más de 200: 400.
        firmado(SECRETO_DE_DRIVE, RUTA_DRIVE, "{\"invitaciones\":[]}").andExpect(status().isBadRequest());
    }

    @Test
    @Order(4)
    @DisplayName("AC-2 · si ya había postulado a esa vacante, la invitación entra como POSTULO")
    void yaHabiaPostulado() throws Exception {
        long suPostulacion = cuentaYPostula("beto.drive@correo.pe", "Beto", "966 000 201", vacante);
        String respuesta = drive(tanda(invitacion("f-segunda", vacante, "Beto", "beto.drive@correo.pe", null,
                Instant.now().minus(Duration.ofHours(3)))));
        assertThat(json.readTree(respuesta).at("/invitaciones/0/estado").asText()).isEqualTo("POSTULO");
        sinDatosDeLaPersona(respuesta, "beto", "Beto", "postulacion");
        assertThat(jdbc.queryForObject("select postulacion_id from invitacion_drive where archivo_drive_id = 'f-segunda'",
                Long.class)).isEqualTo(suPostulacion);
    }

    // ============ el tachado ============

    @Test
    @Order(5)
    @DisplayName("AC-3 y AC-4 · al postular se tacha por correo o por celular, en cualquier estado; otra vacante y el nombre solo, no")
    void elTachado() throws Exception {
        Instant hace2h = Instant.now().minus(Duration.ofHours(2));
        drive(tanda(
                invitacion("f-carla", vacante, "Carla Prueba", "carla.drive@correo.pe", "966000301", hace2h),
                invitacion("f-carla-otra", otraVacante, "Carla Prueba", "carla.drive@correo.pe", null, hace2h),
                invitacion("f-dani", vacante, "Dani", "dani.indeed_x1@indeedemail.com", "966 000 401", hace2h),
                invitacion("f-solo-nombre", vacante, "Carla Prueba", "otra.carla@correo.pe", "966000302", hace2h)));
        // La de Carla ya había recibido el WhatsApp: al postular conserva su hora.
        jdbc.update("""
                update invitacion_drive set estado = 'ENVIADO', recordatorio_id = gen_random_uuid(),
                       encolada_en = now() - interval '2 hours', enviado_en = now() - interval '1 hour'
                 where archivo_drive_id = 'f-carla'""");
        // La de Dani estaba descartada: también se tacha.
        jdbc.update("update invitacion_drive set estado = 'DESCARTADA', motivo = 'BAJA' "
                + "where archivo_drive_id = 'f-dani'");

        long deCarla = cuentaYPostula("carla.drive@correo.pe", "Carla", "966 000 399", vacante);
        // Dani postula con otro correo: la reconoce su celular (el reenvío de Indeed nunca casa).
        long deDani = cuentaYPostula("dani.cuenta@correo.pe", "Dani", "966 000 401", vacante);

        Map<String, Object> carla = jdbc.queryForMap("select estado, postulacion_id, enviado_en, postulo_en "
                + "from invitacion_drive where archivo_drive_id = 'f-carla'");
        assertThat(carla).containsEntry("estado", "POSTULO").containsEntry("postulacion_id", deCarla);
        assertThat(carla.get("enviado_en")).isNotNull();
        assertThat(carla.get("postulo_en")).isNotNull();
        assertThat(estadoDe("f-dani")).isEqualTo("POSTULO");
        assertThat(jdbc.queryForObject("select postulacion_id from invitacion_drive where archivo_drive_id = 'f-dani'",
                Long.class)).isEqualTo(deDani);
        assertThat(estadoDe("f-carla-otra")).isEqualTo("PENDIENTE");
        assertThat(estadoDe("f-solo-nombre")).isEqualTo("PENDIENTE");
    }

    // ============ el barrido: modos, descartes e históricas ============

    @Test
    @Order(6)
    @DisplayName("AC-5, AC-6, AC-7 y AC-11 · apagado no mueve nada; simulacro deja SIMULADA sin llamar; descartes con motivo; históricas nunca")
    void modosYDescartes() throws Exception {
        Instant hace25h = Instant.now().minus(Duration.ofHours(25));
        jdbc.update("insert into whatsapp_baja (telefono, dada_en) values ('+51966000502', now())");
        drive(tanda(
                invitacion("f-fresca", vacante, "Fresca", "fresca@correo.pe", "966000501", Instant.now().minus(Duration.ofHours(23))),
                invitacion("f-lista", vacante, "Lista", "lista@correo.pe", "966000503", hace25h),
                invitacion("f-sin-celular", vacante, "Sin", "sin.celular@correo.pe", null, hace25h),
                invitacion("f-baja", vacante, "Baja", "baja@correo.pe", "966000502", hace25h),
                invitacion("f-vencida", vacante, "Vencida", "vencida@correo.pe", "966000504",
                        Instant.now().minus(Duration.ofHours(97))),
                invitacion("f-cerrada", vacanteCerrada, "Cerrada", "cerrada@correo.pe", "966000505", hace25h),
                """
                {"archivoId":"f-historica","vacanteId":%d,"nombre":"Histórica","correo":"historica@correo.pe",
                 "celular":"966000506","plataforma":"INDEED","invitadoEn":"%s","historica":true}"""
                        .formatted(vacante, hace25h)));
        jdbc.update("update vacante set estado = 'CERRADA', cerrada_en = now() where id = ?", vacanteCerrada);

        configuracion.getWhatsapp().setModo("apagado");
        assertThat(barrido.barrer()).isZero();
        assertThat(estadoDe("f-lista")).isEqualTo("PENDIENTE");

        configuracion.getWhatsapp().setModo("simulacro");
        barrido.barrer();
        assertThat(estadoDe("f-lista")).isEqualTo("SIMULADA");
        assertThat(jdbc.queryForObject("select encolada_en is not null and recordatorio_id is null "
                + "from invitacion_drive where archivo_drive_id = 'f-lista'", Boolean.class)).isTrue();
        assertThat(estadoDe("f-fresca")).isEqualTo("PENDIENTE");
        assertThat(estadoDe("f-historica")).isEqualTo("HISTORICA");
        assertThat(motivoDe("f-sin-celular")).isEqualTo("SIN_CELULAR");
        assertThat(motivoDe("f-baja")).isEqualTo("BAJA");
        assertThat(motivoDe("f-vencida")).isEqualTo("VENCIDA");
        assertThat(motivoDe("f-cerrada")).isEqualTo("VACANTE_CERRADA");
        assertThat(bot().recordatorios()).isEmpty();

        // La vacante se reabre: la descartada por cierre no se reactiva.
        jdbc.update("update vacante set estado = 'PUBLICADA', cerrada_en = null where id = ?", vacanteCerrada);
        configuracion.getWhatsapp().setModo("real");
        barrido.barrer();
        envio.enviarPendientes();
        assertThat(motivoDe("f-cerrada")).isEqualTo("VACANTE_CERRADA");
        assertThat(estadoDe("f-historica")).isEqualTo("HISTORICA");
        assertThat(estadoDe("f-lista")).isEqualTo("SIMULADA");
        assertThat(bot().recordatorios()).isEmpty();
        jdbc.update("update vacante set estado = 'CERRADA', cerrada_en = now() where id = ?", vacanteCerrada);
    }

    // ============ la cola hacia el CRM ============

    @Test
    @Order(7)
    @DisplayName("AC-14 · con el CRM caído espera con reintentos y la postulación del portal sigue; al volver, sale una vez")
    void reintentos() throws Exception {
        drive(tanda("""
                {"archivoId":"f-fiona","vacanteId":%d,"nombre":"FIONA GARCÍA","correo":"fiona@correo.pe",
                 "celular":"966 000 601","plataforma":"bumeran","invitadoEn":"%s"}"""
                .formatted(vacante, Instant.now().minus(Duration.ofHours(26)))));
        bot().fallar(true);
        barrido.barrer();
        assertThat(estadoDe("f-fiona")).isEqualTo("POR_ENVIAR");
        envio.enviarPendientes();
        Map<String, Object> esperando = jdbc.queryForMap("select estado, intentos, proximo_intento_en > now() "
                + "as despues, ultimo_error from invitacion_drive where archivo_drive_id = 'f-fiona'");
        assertThat(esperando).containsEntry("estado", "POR_ENVIAR").containsEntry("intentos", 1)
                .containsEntry("despues", true);
        assertThat((String) esperando.get("ultimo_error")).contains("caído");

        // Mientras tanto, el portal sigue recibiendo postulaciones.
        cuentaYPostula("helena.drive@correo.pe", "Helena", "966 000 699", otraVacante);

        bot().fallar(false);
        jdbc.update("update invitacion_drive set proximo_intento_en = now() where archivo_drive_id = 'f-fiona'");
        envio.enviarPendientes();
        envio.enviarPendientes();
        assertThat(estadoDe("f-fiona")).isEqualTo("ENVIADO");
        List<ClienteConversacionFalso.Llamada> suyos = bot().registroDe("+51966000601");
        assertThat(suyos).singleElement().satisfies(l -> {
            assertThat(l.tipo()).isEqualTo(ClienteConversacionFalso.RECORDATORIO);
            assertThat(l.cuerpo()).containsEntry("nombre", "Fiona").containsEntry("vacante", "Asistente contable")
                    .containsEntry("vacanteId", vacante).containsEntry("plataforma", "Bumeran")
                    .containsEntry("recordatorioId", jdbc.queryForObject("select recordatorio_id::text from "
                            + "invitacion_drive where archivo_drive_id = 'f-fiona'", String.class));
        });
    }

    @Test
    @Order(8)
    @DisplayName("AC-10 · si postula entre la cola y el envío, no se envía")
    void postulaEnLaCola() throws Exception {
        drive(tanda(invitacion("f-gabi", vacante, "Gabi", "gabi@correo.pe", "966000701",
                Instant.now().minus(Duration.ofHours(26)))));
        barrido.barrer();
        assertThat(estadoDe("f-gabi")).isEqualTo("POR_ENVIAR");

        cuentaYPostula("gabi@correo.pe", "Gabi", "966 000 799", vacante);
        assertThat(estadoDe("f-gabi")).isEqualTo("POSTULO");

        // Y si el tachado hubiera fallado, la última comprobación antes de mandar la frena igual.
        jdbc.update("update invitacion_drive set estado = 'POR_ENVIAR', proximo_intento_en = now() "
                + "where archivo_drive_id = 'f-gabi'");
        envio.enviarPendientes();
        assertThat(estadoDe("f-gabi")).isEqualTo("POSTULO");
        assertThat(bot().registroDe("+51966000701")).isEmpty();
    }

    @Test
    @Order(9)
    @DisplayName("AC-8 y AC-9 · dos barridos y dos envíos a la vez: el tope se respeta y nadie recibe dos")
    void dosALaVez() throws Exception {
        Instant hace26h = Instant.now().minus(Duration.ofHours(26));
        StringBuilder seis = new StringBuilder();
        for (int i = 1; i <= 6; i++) {
            if (i > 1) {
                seis.append(',');
            }
            seis.append(invitacion("f-par-" + i, vacante, "Par " + i, "par" + i + "@correo.pe",
                    "9660008" + String.format("%02d", i), hace26h));
        }
        drive("{\"invitaciones\":[" + seis + "]}");
        // El tope deja entrar solo a cuatro más hoy.
        Instant hoy = Instant.now().atZone(LIMA).toLocalDate().atStartOfDay(LIMA).toInstant();
        int yaHoy = jdbc.queryForObject("select count(*) from invitacion_drive where encolada_en >= ?",
                Integer.class, java.sql.Timestamp.from(hoy));
        configuracion.getWhatsapp().setTopeDiario(yaHoy + 4);

        aLaVez(barrido::barrer);
        assertThat(contar("select count(*) from invitacion_drive where archivo_drive_id like 'f-par-%' "
                + "and estado = 'POR_ENVIAR'")).isEqualTo(4);
        assertThat(contar("select count(*) from invitacion_drive where archivo_drive_id like 'f-par-%' "
                + "and estado = 'PENDIENTE'")).isEqualTo(2);

        aLaVez(envio::enviarPendientes);
        configuracion.getWhatsapp().setTopeDiario(100);
        barrido.barrer();
        aLaVez(envio::enviarPendientes);

        assertThat(contar("select count(*) from invitacion_drive where archivo_drive_id like 'f-par-%' "
                + "and estado = 'ENVIADO'")).isEqualTo(6);
        for (int i = 1; i <= 6; i++) {
            assertThat(bot().registroDe("+519660008" + String.format("%02d", i)))
                    .as("el par %d", i).hasSize(1);
        }
        assertThat(contar("select count(distinct recordatorio_id) from invitacion_drive "
                + "where archivo_drive_id like 'f-par-%'")).isEqualTo(6);
    }

    @Test
    @Order(10)
    @DisplayName("Dos CV de la misma persona en la misma vacante: el segundo queda DUPLICADA")
    void duplicada() throws Exception {
        Instant hace26h = Instant.now().minus(Duration.ofHours(26));
        drive(tanda(invitacion("f-ines-1", otraVacante, "Inés", "ines@correo.pe", "966000901", hace26h),
                invitacion("f-ines-2", otraVacante, "Inés", "ines.otro@correo.pe", "966000901", hace26h)));
        assertThat(estadoDe("f-ines-1")).isEqualTo("PENDIENTE");
        assertThat(motivoDe("f-ines-2")).isEqualTo("DUPLICADA");
        barrido.barrer();
        envio.enviarPendientes();
        assertThat(bot().registroDe("+51966000901")).hasSize(1);
    }

    // ============ el resultado del CRM ============

    @Test
    @Order(11)
    @DisplayName("El resultado de Meta se guarda; un recordatorioId desconocido también es 204; uno que no vale, 400")
    void resultadoDelCrm() throws Exception {
        String suId = jdbc.queryForObject("select recordatorio_id::text from invitacion_drive "
                + "where archivo_drive_id = 'f-fiona'", String.class);
        firmado(SECRETO_DEL_BOT, RUTA_RESULTADO, "{\"recordatorioId\":\"%s\",\"resultado\":\"ENTREGADO\",\"en\":\"%s\"}"
                .formatted(suId, Instant.now().minusSeconds(60))).andExpect(status().isNoContent());
        firmado(SECRETO_DEL_BOT, RUTA_RESULTADO, "{\"recordatorioId\":\"%s\",\"resultado\":\"LEIDO\",\"en\":\"%s\"}"
                .formatted(suId, Instant.now())).andExpect(status().isNoContent());
        // Uno más viejo que llega tarde no pisa al último.
        firmado(SECRETO_DEL_BOT, RUTA_RESULTADO, "{\"recordatorioId\":\"%s\",\"resultado\":\"ENTREGADO\",\"en\":\"%s\"}"
                .formatted(suId, Instant.now().minusSeconds(120))).andExpect(status().isNoContent());
        Map<String, Object> fila = jdbc.queryForMap("select estado, resultado_crm from invitacion_drive "
                + "where archivo_drive_id = 'f-fiona'");
        assertThat(fila).containsEntry("estado", "ENVIADO").containsEntry("resultado_crm", "LEIDO");

        firmado(SECRETO_DEL_BOT, RUTA_RESULTADO, "{\"recordatorioId\":\"0199d5a2-0000-7000-8000-000000000097\","
                + "\"resultado\":\"RECHAZADO\",\"codigo\":\"131049\",\"en\":\"" + Instant.now() + "\"}")
                .andExpect(status().isNoContent());
        firmado(SECRETO_DEL_BOT, RUTA_RESULTADO, "{\"recordatorioId\":\"%s\",\"resultado\":\"ABIERTO\",\"en\":\"%s\"}"
                .formatted(suId, Instant.now())).andExpect(status().isBadRequest());
    }

    // ============ el borrado de datos y la retención ============

    @Test
    @Order(12)
    @DisplayName("El borrado de datos se lleva sus invitaciones; la retención, las de vacantes cerradas hace más de 90 días")
    void borradoYRetencion() {
        List<Long> deCarla = jdbc.queryForList("select p.id from postulacion p join usuario u on u.id = p.usuario_id "
                + "where u.correo = 'carla.drive@correo.pe'", Long.class);
        Integer borradas = enUnaTransaccion.execute(t ->
                tachado.alBorrarLosDatos(deCarla, "carla.drive@correo.pe", "+51966000399"));
        assertThat(borradas).isEqualTo(2);
        assertThat(contar("select count(*) from invitacion_drive where correo = 'carla.drive@correo.pe'")).isZero();

        int deLaCerrada = contar("select count(*) from invitacion_drive where vacante_id = " + vacanteCerrada);
        assertThat(deLaCerrada).isPositive();
        jdbc.update("update vacante set cerrada_en = now() - interval '89 days' where id = ?", vacanteCerrada);
        barrido.borrarLasViejas();
        assertThat(contar("select count(*) from invitacion_drive where vacante_id = " + vacanteCerrada))
                .isEqualTo(deLaCerrada);
        jdbc.update("update vacante set cerrada_en = now() - interval '91 days' where id = ?", vacanteCerrada);
        barrido.borrarLasViejas();
        assertThat(contar("select count(*) from invitacion_drive where vacante_id = " + vacanteCerrada)).isZero();
        assertThat(contar("select count(*) from invitacion_drive where vacante_id = " + vacante)).isPositive();
    }

    // ============ QA: el reconocimiento por celular ============

    /**
     * QA (02/12/2026): para Indeed el correo de la invitación es un reenvío que nunca casa con el de
     * la cuenta, así que lo único que reconoce a quien ya postuló es su celular. El tachado al
     * postular ya lo cubre {@link #elTachado}; esto cubre los otros tres momentos en que se pregunta
     * —al apuntar, en el barrido y justo antes de mandar—, que van por otra consulta.
     */
    @Test
    @Order(13)
    @DisplayName("QA · AC-2 y AC-10 por celular: con el reenvío de Indeed, quien ya postuló se reconoce por su celular al apuntar, en el barrido y antes de mandar")
    void reconocidoPorCelular() throws Exception {
        // Beto postuló a la vacante (Order 4) con su cuenta beto.drive@correo.pe y el celular 966 000 201.
        Long deBeto = jdbc.queryForObject("select p.id from postulacion p join usuario u on u.id = p.usuario_id "
                + "where u.correo = 'beto.drive@correo.pe' and p.vacante_id = ?", Long.class, vacante);

        String respuesta = drive(tanda(invitacion("f-reenvio-1", vacante, "Beto", "beto.x1@indeedemail.com",
                "+51 966 000 201", Instant.now().minus(Duration.ofHours(2)))));
        assertThat(json.readTree(respuesta).at("/invitaciones/0/estado").asText()).isEqualTo("POSTULO");
        sinDatosDeLaPersona(respuesta, "beto", "Beto", "966");
        assertThat(jdbc.queryForObject("select postulacion_id from invitacion_drive where archivo_drive_id = 'f-reenvio-1'",
                Long.class)).isEqualTo(deBeto);

        // Una que entró antes de que postulara y que el tachado no alcanzó: la reconoce el barrido.
        jdbc.update("""
                insert into invitacion_drive (vacante_id, organizacion_id, archivo_drive_id, nombre, correo, celular,
                                              plataforma, invitado_en, estado)
                select id, organizacion_id, 'f-reenvio-2', 'Beto', 'beto.x2@indeedemail.com', '+51966000201',
                       'INDEED', now() - interval '26 hours', 'PENDIENTE'
                  from vacante where id = ?""", vacante);
        barrido.barrer();
        assertThat(estadoDe("f-reenvio-2")).isEqualTo("POSTULO");

        // Y una que ya estaba en la cola: la frena la última comprobación antes de mandar.
        jdbc.update("""
                insert into invitacion_drive (vacante_id, organizacion_id, archivo_drive_id, nombre, correo, celular,
                                              plataforma, invitado_en, estado, recordatorio_id, titulo_vacante,
                                              encolada_en, proximo_intento_en)
                select id, organizacion_id, 'f-reenvio-3', 'Beto', 'beto.x3@indeedemail.com', '+51966000201',
                       'INDEED', now() - interval '26 hours', 'POR_ENVIAR', gen_random_uuid(), titulo, now(), now()
                  from vacante where id = ?""", vacante);
        envio.enviarPendientes();
        assertThat(estadoDe("f-reenvio-3")).isEqualTo("POSTULO");
        assertThat(jdbc.queryForList("select postulacion_id from invitacion_drive where archivo_drive_id in "
                + "('f-reenvio-2', 'f-reenvio-3')", Long.class)).containsOnly(deBeto);
        assertThat(bot().registroDe("+51966000201"))
                .noneMatch(l -> ClienteConversacionFalso.RECORDATORIO.equals(l.tipo()));
    }

    // ============ ayudas ============

    /** Una vacante publicada, sembrada por la base: lo que se prueba aquí no es publicarla. */
    private long vacante(String titulo) {
        Long responsable = jdbc.queryForObject(
                "select id from usuario where usuario_renaser_os_id = 'dev-talento'", Long.class);
        Long area = jdbc.queryForObject("insert into area (organizacion_id, nombre) values (1, ?) returning id",
                Long.class, "Área " + titulo);
        Long puesto = jdbc.queryForObject("insert into puesto (organizacion_id, codigo, nombre, "
                + "nivel_puesto_codigo, familia_codigo) values (1, ?, ?, 'EJECUCION', 'OPERACIONES') returning id",
                Long.class, "P_V97_" + titulo.replace(' ', '_').toUpperCase(), titulo);
        Long solicitud = jdbc.queryForObject("insert into solicitud_talento (organizacion_id, origen, urgencia, "
                + "estado, area_id, resultado_principal, motivo, consecuencia_no_contratar, analisis_capacidad, "
                + "puesto_id) values (1, 'DIRECTA', 'NORMAL', 'CON_VACANTE', ?, 'r', 'm', 'c', 'a', ?) returning id",
                Long.class, area, puesto);
        Long pesos = jdbc.queryForObject("select min(id) from version_pesos", Long.class);
        return jdbc.queryForObject("insert into vacante (organizacion_id, solicitud_talento_id, puesto_id, titulo, "
                + "descripcion, tipo_cierre, estado, version_pesos_id, responsable_usuario_id, publicada_en, "
                + "aplica_evaluacion) values (1, ?, ?, ?, 'Descripción', 'PERMANENTE', 'PUBLICADA', ?, ?, now(), "
                + "false) returning id", Long.class, solicitud, puesto, titulo, pesos, responsable);
    }

    private static String invitacion(String archivo, long vacanteId, String nombre, String correo,
                                     String celular, Instant invitadoEn) {
        return """
                {"archivoId":"%s","vacanteId":%d,"nombre":"%s","correo":"%s",%s"plataforma":"INDEED","invitadoEn":"%s"}"""
                .formatted(archivo, vacanteId, nombre, correo,
                        celular == null ? "" : "\"celular\":\"" + celular + "\",", invitadoEn);
    }

    private static String tanda(String... invitaciones) {
        return "{\"invitaciones\":[" + String.join(",", invitaciones) + "]}";
    }

    /** Lo que manda el script de Drive, firmado con su secreto: 200 y su cuerpo. */
    private String drive(String cuerpo) throws Exception {
        return firmado(SECRETO_DE_DRIVE, RUTA_DRIVE, cuerpo).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private ResultActions firmado(String secreto, String ruta, String cuerpo) throws Exception {
        String marca = String.valueOf(Instant.now().getEpochSecond());
        return mvc.perform(post(ruta).contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                .header(FirmaWhatsapp.CABECERA_MARCA, marca)
                .header(FirmaWhatsapp.CABECERA_FIRMA,
                        FirmaWhatsapp.firmar(secreto, marca, ruta, cuerpo.getBytes(StandardCharsets.UTF_8))));
    }

    /** Crea la cuenta, entra y postula a esa vacante; devuelve el id de la postulación. */
    private long cuentaYPostula(String correo, String nombre, String telefono, long aVacante) throws Exception {
        mvc.perform(post("/api/v1/portal/cuentas").contentType(MediaType.APPLICATION_JSON).content("""
                        {"nombre":"%s","apellidos":"Prueba","correo":"%s","telefono":"%s",
                         "contrasena":"unaClaveLarga123","ciudadUbigeo":"1501","aceptaPlataforma":true,
                         "aceptaFuturosContactos":false}""".formatted(nombre, correo, telefono)))
                .andExpect(status().isCreated());
        String token = json.readTree(mvc.perform(post("/api/v1/portal/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"%s\",\"contrasena\":\"unaClaveLarga123\"}".formatted(correo)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();
        String codigo = json.readTree(mvc.perform(multipart("/api/v1/portal/postulaciones")
                        .file(new MockMultipartFile("cv", "cv.pdf", "application/pdf", "contenido".getBytes()))
                        .param("vacanteId", String.valueOf(aVacante))
                        .param("resultadoOrgulloso", "Cuadré la caja de tres sedes")
                        .param("aceptaTratamiento", "true")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("codigo").asText();
        return jdbc.queryForObject("select id from postulacion where uuid = ?::uuid", Long.class, codigo);
    }

    private static void sinDatosDeLaPersona(String respuesta, String... prohibidos) {
        for (String dato : prohibidos) {
            assertThat(respuesta).as("la respuesta no lleva «%s»", dato).doesNotContain(dato);
        }
        assertThat(respuesta).doesNotContain("nombre").doesNotContain("correo").doesNotContain("celular")
                .doesNotContain("postulacionId");
    }

    /** Lo mismo desde dos hilos que arrancan a la vez. */
    private static void aLaVez(Runnable tarea) throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        try {
            List<Future<?>> dos = List.of(
                    hilos.submit(() -> { esperar(salida); tarea.run(); }),
                    hilos.submit(() -> { esperar(salida); tarea.run(); }));
            salida.countDown();
            for (Future<?> uno : dos) {
                uno.get(60, TimeUnit.SECONDS);
            }
        } finally {
            hilos.shutdownNow();
        }
    }

    private static void esperar(CountDownLatch salida) {
        try {
            salida.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String estadoDe(String archivo) {
        return jdbc.queryForObject("select estado from invitacion_drive where archivo_drive_id = ?", String.class,
                archivo);
    }

    private String motivoDe(String archivo) {
        return jdbc.queryForObject("select motivo from invitacion_drive where archivo_drive_id = ?", String.class,
                archivo);
    }

    private int contar(String sql) {
        Integer valor = jdbc.queryForObject(sql, Integer.class);
        return valor == null ? 0 : valor;
    }
}

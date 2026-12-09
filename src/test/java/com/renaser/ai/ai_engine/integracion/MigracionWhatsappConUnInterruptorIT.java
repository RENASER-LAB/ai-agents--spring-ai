package com.renaser.ai.ai_engine.integracion;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * La V100 deja apagado a quien se quedó esperando su mensaje con el camino de antes
 * (specs/Ready/whatsapp-con-un-interruptor.md, «Datos y compatibilidad», AC-13).
 *
 * <p>Como {@link MigracionPerfilHastaElCierreIT}: migra hasta la V99, siembra lo que había —vínculos
 * PENDIENTE caducados y vigentes, con postulación y sin ella, de gente con y sin vínculos
 * ACTIVO— y solo entonces aplica la V100. Sobre una base vacía la migración no tendría nada que
 * cerrar, y una regla equivocada pasaría en verde.
 */
@Testcontainers
@DisplayName("La V100 deja apagado a quien esperaba su mensaje, sin tocar a quien ya lo tenía activo")
class MigracionWhatsappConUnInterruptorIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("pgvector/pgvector:pg16");

    @Test
    @DisplayName("cada regla de «Datos y compatibilidad» se cumple sobre los datos de antes")
    void quienEsperabaQuedaApagado() throws SQLException {
        migrarHasta("99");

        long caducado;
        long vigenteSinPostulacion;
        long sinFila;
        long pendienteDeUnActivo;
        long activo;
        long dejado;
        long personaCaducado;
        long personaVigente;
        long personaSinFila;
        long personaActiva;
        long personaDejada;
        try (Connection c = fuente().getConnection()) {
            long renaser = unId(c, "select id from organizacion where es_plataforma");
            long pesos = unId(c, "select id from version_pesos where estado = 'PUBLICADA' order by id limit 1");
            long texto = unId(c, "select id from texto_consentimiento where tipo = 'WHATSAPP_CUENTA' "
                    + "order by id limit 1");
            long vacante = vacante(c, renaser, pesos, "P_V100_A");
            long otraVacante = vacante(c, renaser, pesos, "P_V100_B");

            // Pulsó «activar», se le abrió el chat y nunca escribió: el anuncio caducó hace días.
            personaCaducado = persona(c, "+51987600001");
            preferencia(c, personaCaducado, false);
            caducado = vinculo(c, personaCaducado, postulacion(c, renaser, personaCaducado, vacante),
                    "+51987600001", "PENDIENTE", firma(c, personaCaducado, texto),
                    "now() - interval '5 days'", "now() - interval '4 days'", null);

            // Sin procesos vivos, anunció el número solo, y el anuncio sigue vigente. Su preferencia
            // estaba encendida: el texto de la spec manda apagarla igual (no tiene ningún ACTIVO).
            personaVigente = persona(c, "+51987600002");
            preferencia(c, personaVigente, true);
            vigenteSinPostulacion = vinculo(c, personaVigente, null, "+51987600002", "PENDIENTE",
                    firma(c, personaVigente, texto), "now() - interval '1 hour'", "now() + interval '23 hours'",
                    "now() + interval '1 minute'");

            // Sin fila de preferencias: sin fila WhatsApp ya está apagado, y no se le crea ninguna.
            personaSinFila = persona(c, "+51987600003");
            sinFila = vinculo(c, personaSinFila, postulacion(c, renaser, personaSinFila, vacante), "+51987600003",
                    "PENDIENTE", firma(c, personaSinFila, texto), "now() - interval '2 days'",
                    "now() - interval '1 day'", null);

            // Activa, con una postulación nueva que el bot aún no confirmó: no se toca nada.
            personaActiva = persona(c, "+51987600004");
            preferencia(c, personaActiva, true);
            long firmaActiva = firma(c, personaActiva, texto);
            activo = vinculo(c, personaActiva, postulacion(c, renaser, personaActiva, vacante), "+51987600004",
                    "ACTIVO", firmaActiva, "now() - interval '9 days'", "now() - interval '9 days'", null);
            pendienteDeUnActivo = vinculo(c, personaActiva, postulacion(c, renaser, personaActiva, otraVacante),
                    "+51987600004", "PENDIENTE", firmaActiva, "now() - interval '10 minutes'",
                    "now() + interval '23 hours'", "now() + interval '1 minute'");

            // Lo apagó él mismo hace tiempo: ya estaba cerrado y se queda como estaba.
            personaDejada = persona(c, "+51987600005");
            preferencia(c, personaDejada, false);
            dejado = vinculo(c, personaDejada, postulacion(c, renaser, personaDejada, vacante), "+51987600005",
                    "ACTIVO", firma(c, personaDejada, texto), "now() - interval '20 days'",
                    "now() - interval '20 days'", null);
            ejecutar(c, "update vinculo_whatsapp set estado = 'REVOCADO', motivo_cierre = 'DEJAR_DE_RECIBIR', "
                    + "cerrado_en = now() - interval '3 days', revocacion_enviada_en = now() - interval '3 days' "
                    + "where id = " + dejado);

            // Antes de la V100 el motivo nuevo no existe.
            assertThatThrownBy(() -> ejecutar(c, "update vinculo_whatsapp set estado = 'REVOCADO', "
                    + "motivo_cierre = 'CADUCO_SIN_MENSAJE', cerrado_en = now() where id = " + caducado))
                    .isInstanceOf(SQLException.class);
        }

        migrarHasta("100");

        try (Connection c = fuente().getConnection()) {
            // Los PENDIENTE de quien no tenía ningún ACTIVO: cerrados, caducados o no, con o sin postulación.
            for (long cerrado : new long[] {caducado, vigenteSinPostulacion, sinFila}) {
                assertThat(texto(c, "select estado || ' ' || motivo_cierre from vinculo_whatsapp where id = " + cerrado))
                        .isEqualTo("REVOCADO CADUCO_SIN_MENSAJE");
                assertThat(texto(c, "select cerrado_en::text from vinculo_whatsapp where id = " + cerrado)).isNotNull();
                // No se le cuenta al bot: la revocación queda dada por enviada y el sondeo no la ve.
                assertThat(texto(c, "select revocacion_enviada_en::text from vinculo_whatsapp where id = " + cerrado))
                        .isNotNull();
                assertThat(texto(c, "select coalesce(revocacion_proximo_intento_en::text, 'nada') || ' ' || "
                        + "coalesce(anuncio_proximo_intento_en::text, 'nada') from vinculo_whatsapp where id = "
                        + cerrado)).isEqualTo("nada nada");
            }
            // Su preferencia, apagada; sin fila, sigue sin fila.
            assertThat(texto(c, "select whatsapp_activo::text from preferencia_aviso where persona_id = "
                    + personaCaducado)).isEqualTo("false");
            assertThat(texto(c, "select whatsapp_activo::text from preferencia_aviso where persona_id = "
                    + personaVigente)).isEqualTo("false");
            assertThat(cuantas(c, "select count(*) from preferencia_aviso where persona_id = " + personaSinFila))
                    .isZero();

            // Quien tiene algún ACTIVO: su PENDIENTE sigue su curso y su interruptor, encendido.
            assertThat(texto(c, "select estado from vinculo_whatsapp where id = " + activo)).isEqualTo("ACTIVO");
            assertThat(texto(c, "select estado || ' ' || coalesce(motivo_cierre, 'sin cierre') "
                    + "from vinculo_whatsapp where id = " + pendienteDeUnActivo)).isEqualTo("PENDIENTE sin cierre");
            assertThat(texto(c, "select whatsapp_activo::text from preferencia_aviso where persona_id = "
                    + personaActiva)).isEqualTo("true");

            // Lo ya cerrado no cambia.
            assertThat(texto(c, "select estado || ' ' || motivo_cierre from vinculo_whatsapp where id = " + dejado))
                    .isEqualTo("REVOCADO DEJAR_DE_RECIBIR");
            assertThat(texto(c, "select whatsapp_activo::text from preferencia_aviso where persona_id = "
                    + personaDejada)).isEqualTo("false");

            // No queda ningún PENDIENTE de gente sin ACTIVO, y el CHECK sigue cerrando la puerta a otros motivos.
            assertThat(cuantas(c, """
                    select count(*) from vinculo_whatsapp v
                     where v.estado = 'PENDIENTE'
                       and not exists (select 1 from vinculo_whatsapp a
                                        where a.persona_id = v.persona_id and a.estado = 'ACTIVO')""")).isZero();
            assertThatThrownBy(() -> ejecutar(c, "update vinculo_whatsapp set motivo_cierre = 'OTRO' where id = "
                    + caducado)).isInstanceOf(SQLException.class);
        }
    }

    // ============ ayudas ============

    private static long persona(Connection c, String telefono) throws SQLException {
        return unId(c, "insert into persona (nombre, telefono) values ('Candidata', '%s') returning id"
                .formatted(telefono));
    }

    private static void preferencia(Connection c, long persona, boolean whatsapp) throws SQLException {
        ejecutar(c, "insert into preferencia_aviso (persona_id, whatsapp_activo) values (%d, %b)"
                .formatted(persona, whatsapp));
    }

    private static long firma(Connection c, long persona, long texto) throws SQLException {
        return unId(c, """
                insert into consentimiento (persona_id, texto_consentimiento_id, aceptado_en)
                values (%d, %d, now() - interval '10 days') returning id""".formatted(persona, texto));
    }

    /** Su postulación a esa vacante, con su usuario (uno por persona: se reutiliza si ya lo tiene). */
    private static long postulacion(Connection c, long organizacion, long persona, long vacante)
            throws SQLException {
        long usuario = unId(c, """
                with ya as (select id from usuario where persona_id = %2$d),
                     nuevo as (insert into usuario (organizacion_id, persona_id)
                               select %1$d, %2$d where not exists (select 1 from ya) returning id)
                select id from ya union all select id from nuevo""".formatted(organizacion, persona));
        return unId(c, """
                insert into postulacion (organizacion_id, usuario_id, vacante_id, estado_codigo)
                values (%d, %d, %d, 'PERFIL_TURNO_CANDIDATO') returning id"""
                .formatted(organizacion, usuario, vacante));
    }

    private static long vinculo(Connection c, long persona, Long postulacion, String telefono, String estado,
                                long firma, String anunciadoEn, String caducaEn, String proximoIntento)
            throws SQLException {
        boolean activo = "ACTIVO".equals(estado);
        return unId(c, """
                insert into vinculo_whatsapp (postulacion_id, persona_id, referencia, telefono, estado,
                                              consentimiento_id, anunciado_en, anuncio_caduca_en,
                                              anuncio_proximo_intento_en, vinculado_en)
                values (%s, %d, 'pw_' || md5(random()::text), '%s', '%s', %d, %s, %s, %s, %s) returning id"""
                .formatted(postulacion == null ? "null" : postulacion.toString(), persona, telefono, estado, firma,
                        anunciadoEn, caducaEn, proximoIntento == null ? "null" : proximoIntento,
                        activo ? anunciadoEn : "null"));
    }

    private static long vacante(Connection c, long organizacion, long pesos, String codigo) throws SQLException {
        long area = unId(c, "insert into area (organizacion_id, nombre) values (%d, 'Área %s') returning id"
                .formatted(organizacion, codigo));
        long persona = unId(c, "insert into persona (nombre) values ('Responsable') returning id");
        long responsable = unId(c, "insert into usuario (organizacion_id, persona_id) values (%d, %d) returning id"
                .formatted(organizacion, persona));
        long puesto = unId(c, """
                insert into puesto (organizacion_id, codigo, nombre, nivel_puesto_codigo, familia_codigo)
                values (%d, '%s', 'Analista', 'EJECUCION', 'OPERACIONES') returning id"""
                .formatted(organizacion, codigo));
        long solicitud = unId(c, """
                insert into solicitud_talento
                    (organizacion_id, origen, urgencia, estado, area_id, resultado_principal,
                     motivo, consecuencia_no_contratar, analisis_capacidad)
                values (%d, 'DIRECTA', 'NORMAL', 'CON_VACANTE', %d, 'Ordenar los datos',
                        'El equipo no llega', 'Se retrasa', 'Se evaluó redistribuir')
                returning id""".formatted(organizacion, area));
        return unId(c, """
                insert into vacante
                    (organizacion_id, solicitud_talento_id, puesto_id, titulo, descripcion,
                     tipo_cierre, estado, version_pesos_id, responsable_usuario_id)
                values (%d, %d, %d, 'Analista', 'Ordena los datos', 'PERMANENTE', 'PUBLICADA', %d, %d)
                returning id""".formatted(organizacion, solicitud, puesto, pesos, responsable));
    }

    private static void migrarHasta(String version) {
        Flyway.configure()
                .dataSource(fuente())
                .locations("classpath:db/migration")
                .target(version)
                .load()
                .migrate();
    }

    private static DataSource fuente() {
        PGSimpleDataSource fuente = new PGSimpleDataSource();
        fuente.setUrl(postgres.getJdbcUrl());
        fuente.setUser(postgres.getUsername());
        fuente.setPassword(postgres.getPassword());
        return fuente;
    }

    private static void ejecutar(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.executeUpdate(sql);
        }
    }

    private static long unId(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            assertThat(r.next()).as("la consulta no devolvió ninguna fila: " + sql).isTrue();
            return r.getLong(1);
        }
    }

    private static long cuantas(Connection c, String sql) throws SQLException {
        return unId(c, sql);
    }

    private static String texto(Connection c, String sql) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            assertThat(r.next()).as("la consulta no devolvió ninguna fila: " + sql).isTrue();
            return r.getString(1);
        }
    }
}

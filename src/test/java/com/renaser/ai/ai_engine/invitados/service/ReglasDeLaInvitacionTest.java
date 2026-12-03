package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.ResultadoDelRecordatorio;
import com.renaser.ai.ai_engine.invitados.service.ModoDeLasInvitaciones.Modo;
import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Cómo se escribe lo que llega de Drive y lo que sale hacia el CRM (V97). */
@DisplayName("Las reglas de las invitaciones de Drive")
class ReglasDeLaInvitacionTest {

    @Nested
    @DisplayName("El correo")
    class ElCorreo {

        @Test
        @DisplayName("Se guarda en minúsculas y sin ningún espacio")
        void normaliza() {
            assertThat(ReglasDeLaInvitacion.correo("  Ana.Perez @Correo.PE \t")).isEqualTo("ana.perez@correo.pe");
            assertThat(ReglasDeLaInvitacion.correo(null)).isNull();
        }

        @ParameterizedTest
        @ValueSource(strings = {"ana@correo.pe", "x_1@indeedemail.com", "a.b+c@sub.dominio.com.pe"})
        @DisplayName("Tiene forma de correo")
        void vale(String correo) {
            assertThat(ReglasDeLaInvitacion.esCorreo(correo)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", "ana", "@correo.pe", "ana@", "ana@correo", "ana@@correo.pe",
                "ana@correo.", "ana@.correo.pe", "ana@correo..pe", "ana@b@correo.pe"})
        @DisplayName("Mal formado no vale")
        void noVale(String correo) {
            assertThat(ReglasDeLaInvitacion.esCorreo(correo)).isFalse();
        }
    }

    @Nested
    @DisplayName("La plataforma y el nombre del mensaje")
    class LaPlataforma {

        @ParameterizedTest(name = "«{0}» se guarda como {1}")
        @CsvSource({"INDEED, INDEED", "indeed, INDEED", " Bumeran , BUMERAN", "OTRA, OTRA",
                "Computrabajo, OTRA"})
        @DisplayName("Se guarda con su código; una que EX no conoce, como OTRA")
        void codigo(String escrita, String guardada) {
            assertThat(ReglasDeLaInvitacion.plataforma(escrita)).isEqualTo(guardada);
        }

        @Test
        @DisplayName("Sin plataforma se guarda vacía")
        void vacia() {
            assertThat(ReglasDeLaInvitacion.plataforma(null)).isNull();
            assertThat(ReglasDeLaInvitacion.plataforma("  ")).isNull();
        }

        @Test
        @DisplayName("En el mensaje: «Indeed», «Bumeran» o «una plataforma de empleo»")
        void enElMensaje() {
            assertThat(ReglasDeLaInvitacion.plataformaParaElMensaje("INDEED")).isEqualTo("Indeed");
            assertThat(ReglasDeLaInvitacion.plataformaParaElMensaje("BUMERAN")).isEqualTo("Bumeran");
            assertThat(ReglasDeLaInvitacion.plataformaParaElMensaje("OTRA")).isEqualTo("una plataforma de empleo");
            assertThat(ReglasDeLaInvitacion.plataformaParaElMensaje(null)).isEqualTo("una plataforma de empleo");
        }

        @ParameterizedTest(name = "«{0}» → «{1}»")
        @CsvSource({"ANA MARÍA PÉREZ, Ana", "  josé luis  , José", "McArthur Ruiz, McArthur", "Lucía, Lucía"})
        @DisplayName("El nombre de pila: la primera palabra, con mayúscula inicial si venía toda igual")
        void nombreDePila(String nombre, String dePila) {
            assertThat(ReglasDeLaInvitacion.nombreDePila(nombre)).isEqualTo(dePila);
        }

        @Test
        @DisplayName("El título de la vacante viaja con hasta 60 caracteres")
        void titulo() {
            assertThat(ReglasDeLaInvitacion.tituloParaElMensaje("x".repeat(80))).hasSize(60).endsWith("…");
        }
    }

    @Nested
    @DisplayName("La hora del correo")
    class LaHora {

        @Test
        @DisplayName("Se lee en UTC o con su zona; lo que no se entiende queda vacío")
        void hora() {
            assertThat(ReglasDeLaInvitacion.instante("2026-12-02T10:15:00-05:00"))
                    .contains(Instant.parse("2026-12-02T15:15:00Z"));
            assertThat(ReglasDeLaInvitacion.instante("2026-12-02T15:15:00Z"))
                    .contains(Instant.parse("2026-12-02T15:15:00Z"));
            assertThat(ReglasDeLaInvitacion.instante("02/12/2026 10:15")).isEmpty();
            assertThat(ReglasDeLaInvitacion.instante(null)).isEmpty();
        }
    }

    @Nested
    @DisplayName("El horario de envío")
    class ElHorario {

        @Test
        @DisplayName("Una configuración que no tiene sentido cuenta como 9–20 de Lima")
        void configuracionRara() {
            PropiedadesInvitaciones.Whatsapp rara = new PropiedadesInvitaciones.Whatsapp();
            rara.setHoraDeInicio(21);
            rara.setHoraDeFin(8);
            rara.setZonaHoraria("Marte/Olympus");
            assertThat(HorarioDeEnvio.de(rara)).isEqualTo(new HorarioDeEnvio(ZoneId.of("America/Lima"), 9, 20));
        }

        @Test
        @DisplayName("De 0 a 24 es todo el día")
        void todoElDia() {
            PropiedadesInvitaciones.Whatsapp siempre = new PropiedadesInvitaciones.Whatsapp();
            siempre.setHoraDeInicio(0);
            siempre.setHoraDeFin(24);
            HorarioDeEnvio horario = HorarioDeEnvio.de(siempre);
            assertThat(horario.permite(Instant.parse("2026-12-04T04:59:59Z"))).isTrue(); // 23:59:59
            assertThat(horario.permite(Instant.parse("2026-12-04T05:00:00Z"))).isTrue(); // 00:00
        }
    }

    @Nested
    @DisplayName("El interruptor")
    class ElInterruptor {

        private Modo con(String modo, boolean botEncendido) {
            PropiedadesInvitaciones propiedades = new PropiedadesInvitaciones();
            propiedades.getWhatsapp().setModo(modo);
            ClienteConversacion cliente = mock(ClienteConversacion.class);
            when(cliente.estaEncendido()).thenReturn(botEncendido);
            return new ModoDeLasInvitaciones(propiedades, cliente).efectivo();
        }

        @Test
        @DisplayName("Apagado por defecto; real con el bot apagado cuenta como apagado")
        void modos() {
            assertThat(new PropiedadesInvitaciones().getWhatsapp().getModo()).isEqualTo("apagado");
            assertThat(con("real", true)).isEqualTo(Modo.REAL);
            assertThat(con(" REAL ", true)).isEqualTo(Modo.REAL);
            assertThat(con("real", false)).isEqualTo(Modo.APAGADO);
            assertThat(con("simulacro", false)).isEqualTo(Modo.SIMULACRO);
            assertThat(con("encendido", true)).isEqualTo(Modo.APAGADO);
            assertThat(con(null, true)).isEqualTo(Modo.APAGADO);
        }
    }

    @Nested
    @DisplayName("El resultado que cuenta el CRM")
    class ElResultado {

        @Test
        @DisplayName("Vale con recordatorioId, uno de los tres resultados y su hora")
        void valida() {
            assertThat(ResultadosDeRecordatorios.loQueNoVale(new ResultadoDelRecordatorio(
                    "0199d5a2-0000-7000-8000-000000000097", "leido", null, "2026-12-03T15:00:00Z"))).isEmpty();
            assertThat(ResultadosDeRecordatorios.loQueNoVale(new ResultadoDelRecordatorio(
                    "x", "ABIERTO", null, "2026-12-03T15:00:00Z"))).isPresent();
            assertThat(ResultadosDeRecordatorios.loQueNoVale(new ResultadoDelRecordatorio(
                    "x", "LEIDO", null, null))).isPresent();
            assertThat(ResultadosDeRecordatorios.loQueNoVale(new ResultadoDelRecordatorio(
                    " ", "LEIDO", null, "2026-12-03T15:00:00Z"))).isPresent();
            assertThat(ResultadosDeRecordatorios.loQueNoVale(null)).isPresent();
        }
    }
}

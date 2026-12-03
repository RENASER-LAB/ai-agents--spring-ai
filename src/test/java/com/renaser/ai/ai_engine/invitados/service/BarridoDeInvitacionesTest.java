package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;
import com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado;
import com.renaser.ai.ai_engine.invitados.service.ModoDeLasInvitaciones.Modo;
import com.renaser.ai.ai_engine.portal.service.ServicioTablonPortal;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.whatsapp.repository.BajaWhatsappRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * El barrido de las 24 horas (V97): cada motivo de descarte, el horario, el tope, las 24 h, las
 * 72 h y las históricas. Con un reloj fijo: Lima es UTC−5 y no cambia de hora.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("El barrido de las invitaciones de Drive")
class BarridoDeInvitacionesTest {

    /** Las 10:00 de Lima: dentro del horario. */
    private static final Instant A_LAS_DIEZ = Instant.parse("2026-12-03T15:00:00Z");

    @Mock private InvitacionDriveRepository invitaciones;
    @Mock private VacanteRepository vacantes;
    @Mock private BajaWhatsappRepository bajas;
    @Mock private ServicioTablonPortal tablon;
    @Mock private QuienYaPostulo quienYaPostulo;
    @Mock private ModoDeLasInvitaciones modo;
    @Mock private PlatformTransactionManager transacciones;

    private final PropiedadesInvitaciones propiedades = new PropiedadesInvitaciones();

    @BeforeEach
    void montar() {
        lenient().when(transacciones.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        lenient().when(tablon.aceptaPostulaciones(any(), any())).thenReturn(true);
        lenient().when(quienYaPostulo.de(any(InvitacionDrive.class))).thenReturn(Optional.empty());
        lenient().when(vacantes.findById(29L)).thenReturn(Optional.of(
                Vacante.builder().id(29L).titulo("Asistente contable").build()));
    }

    private BarridoDeInvitaciones barridoA(Instant ahora) {
        return new BarridoDeInvitaciones(invitaciones, vacantes, bajas, tablon, quienYaPostulo, modo,
                propiedades, transacciones, Clock.fixed(ahora, ZoneOffset.UTC));
    }

    private static InvitacionDrive pendiente(Instant invitadoEn) {
        return InvitacionDrive.builder().id(1L).vacanteId(29L).organizacionId(1L).archivoDriveId("f-1")
                .nombre("ANA PÉREZ").correo("ana@correo.pe").celular("+51987654321").plataforma("INDEED")
                .invitadoEn(invitadoEn).estado(InvitacionDrive.PENDIENTE).intentos(0).build();
    }

    /** La invitación en la base, bloqueable, y nada más en el día. */
    private void enLaBase(InvitacionDrive invitacion) {
        lenient().when(invitaciones.paraEscribir(invitacion.getId())).thenReturn(Optional.of(invitacion));
        lenient().when(invitaciones.encoladasEntre(any(), any())).thenReturn(0L);
        lenient().when(invitaciones.otrasAntes(any(), any(), any(), any())).thenReturn(0L);
    }

    private InvitacionDrive decidir(Instant ahora, Instant invitadoEn, Modo conModo) {
        InvitacionDrive invitacion = pendiente(invitadoEn);
        enLaBase(invitacion);
        barridoA(ahora).decidir(invitacion.getId(), conModo);
        return invitacion;
    }

    @Nested
    @DisplayName("Las 24 horas y lo que pasa a la cola")
    class LasVeinticuatroHoras {

        @Test
        @DisplayName("AC-5 · con menos de 24 horas no pasa a la cola ni se mira nada más")
        void menosDeVeinticuatroHoras() {
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(23)).minusSeconds(59),
                    Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.PENDIENTE);
            assertThat(invitacion.getEncoladaEn()).isNull();
            verify(invitaciones, never()).save(any());
            verifyNoInteractions(quienYaPostulo);
        }

        @Test
        @DisplayName("Con 24 horas justas y todo en orden, en modo real queda POR_ENVIAR con su recordatorioId")
        void pasaALaCola() {
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(24)), Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.POR_ENVIAR);
            assertThat(invitacion.getRecordatorioId()).isNotNull();
            assertThat(invitacion.getRecordatorioId().version()).isEqualTo(7);
            assertThat(invitacion.getEncoladaEn()).isEqualTo(A_LAS_DIEZ);
            assertThat(invitacion.getProximoIntentoEn()).isEqualTo(A_LAS_DIEZ);
            assertThat(invitacion.getTituloVacante()).isEqualTo("Asistente contable");
            verify(invitaciones).esperarTurno(BarridoDeInvitaciones.CLAVE_DEL_TOPE);
            verify(invitaciones).save(invitacion);
        }

        @Test
        @DisplayName("AC-6 · en simulacro queda SIMULADA con la hora en que se habría enviado, sin recordatorio")
        void simulacro() {
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(30)), Modo.SIMULACRO);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.SIMULADA);
            assertThat(invitacion.getEncoladaEn()).isEqualTo(A_LAS_DIEZ);
            assertThat(invitacion.getRecordatorioId()).isNull();
            assertThat(invitacion.getProximoIntentoEn()).isNull();
        }

        @Test
        @DisplayName("AC-6 · con el modo apagado el barrido no mira ninguna invitación")
        void apagado() {
            when(modo.efectivo()).thenReturn(Modo.APAGADO);
            assertThat(barridoA(A_LAS_DIEZ).barrer()).isZero();
            verifyNoInteractions(invitaciones);
        }

        @Test
        @DisplayName("Pide las pendientes cuyo correo salió hace 24 horas o más, las más antiguas primero")
        void pideLasQueCumplieron() {
            when(modo.efectivo()).thenReturn(Modo.REAL);
            InvitacionDrive vieja = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(40)));
            InvitacionDrive otra = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            otra.setId(2L);
            otra.setCelular("+51987654322");
            enLaBase(vieja);
            enLaBase(otra);
            when(invitaciones.pendientesQueCumplieron(any(), any())).thenReturn(List.of(1L, 2L));

            assertThat(barridoA(A_LAS_DIEZ).barrer()).isEqualTo(2);

            verify(invitaciones).pendientesQueCumplieron(
                    org.mockito.ArgumentMatchers.eq(A_LAS_DIEZ.minus(Duration.ofHours(24))), any());
            assertThat(vieja.getEstado()).isEqualTo(InvitacionDrive.POR_ENVIAR);
            assertThat(otra.getEstado()).isEqualTo(InvitacionDrive.POR_ENVIAR);
            assertThat(vieja.getRecordatorioId()).isNotEqualTo(otra.getRecordatorioId());
        }

        @Test
        @DisplayName("Una que ya no está PENDIENTE (otro barrido la decidió) no se toca")
        void yaNoPendiente() {
            InvitacionDrive invitacion = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            invitacion.setEstado(InvitacionDrive.POR_ENVIAR);
            enLaBase(invitacion);
            assertThat(barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL)).isFalse();
            verify(invitaciones, never()).save(any());
        }

        @Test
        @DisplayName("La que otro barrido tiene bloqueada se salta")
        void bloqueada() {
            when(invitaciones.paraEscribir(1L)).thenReturn(Optional.empty());
            assertThat(barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL)).isFalse();
            verify(invitaciones, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Ya postuló y los descartes")
    class LosDescartes {

        @Test
        @DisplayName("AC-2/AC-10 · si ya postuló pasa a POSTULO con su postulación y su hora")
        void yaPostulo() {
            Instant postuloEn = A_LAS_DIEZ.minus(Duration.ofHours(2));
            when(quienYaPostulo.de(any(InvitacionDrive.class)))
                    .thenReturn(Optional.of(new PostulacionDelInvitado(500L, postuloEn)));
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(30)), Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.POSTULO);
            assertThat(invitacion.getPostulacionId()).isEqualTo(500L);
            assertThat(invitacion.getPostuloEn()).isEqualTo(postuloEn);
            assertThat(invitacion.getRecordatorioId()).isNull();
        }

        @Test
        @DisplayName("AC-7 · la vacante ya no acepta postulaciones: DESCARTADA por VACANTE_CERRADA")
        void vacanteCerrada() {
            when(tablon.aceptaPostulaciones(29L, A_LAS_DIEZ)).thenReturn(false);
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(30)), Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.DESCARTADA);
            assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.VACANTE_CERRADA);
        }

        @Test
        @DisplayName("AC-7 · sin celular: DESCARTADA por SIN_CELULAR")
        void sinCelular() {
            InvitacionDrive invitacion = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            invitacion.setCelular(null);
            enLaBase(invitacion);
            barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.DESCARTADA);
            assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.SIN_CELULAR);
        }

        @Test
        @DisplayName("AC-7 · el número dado de baja: DESCARTADA por BAJA")
        void baja() {
            when(bajas.existsById("+51987654321")).thenReturn(true);
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(30)), Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.DESCARTADA);
            assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.BAJA);
        }

        @Test
        @DisplayName("AC-7 · su hora de envío pasó hace más de 72 horas: DESCARTADA por VENCIDA")
        void vencida() {
            // Correo hace 96 h y 1 s: su hora de envío (24 h) quedó atrás 72 h y 1 s.
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ,
                    A_LAS_DIEZ.minus(Duration.ofHours(96)).minusSeconds(1), Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.DESCARTADA);
            assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.VENCIDA);
        }

        @Test
        @DisplayName("Con 72 horas justas desde su hora de envío todavía sale")
        void setentaYDosJustas() {
            InvitacionDrive invitacion = decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(96)), Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.POR_ENVIAR);
        }

        @Test
        @DisplayName("Otra de la misma vacante con el mismo celular ya en la cola: DESCARTADA por DUPLICADA")
        void duplicada() {
            InvitacionDrive invitacion = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            enLaBase(invitacion);
            when(invitaciones.otrasAntes(29L, "+51987654321", 1L, invitacion.getInvitadoEn())).thenReturn(1L);
            barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.DESCARTADA);
            assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.DUPLICADA);
            assertThat(invitacion.getRecordatorioId()).isNull();
        }

        @Test
        @DisplayName("Los descartes no esperan al horario: a las 23:00 una vacante cerrada ya se descarta")
        void descartaFueraDeHorario() {
            when(tablon.aceptaPostulaciones(any(), any())).thenReturn(false);
            Instant aLasOnce = Instant.parse("2026-12-04T04:00:00Z");
            InvitacionDrive invitacion = decidir(aLasOnce, aLasOnce.minus(Duration.ofHours(30)), Modo.REAL);
            assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.VACANTE_CERRADA);
        }
    }

    @Nested
    @DisplayName("Las históricas")
    class LasHistoricas {

        @Test
        @DisplayName("AC-11 · una histórica nunca pasa a la cola, aunque cumpla las 24 horas")
        void historica() {
            InvitacionDrive invitacion = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            invitacion.setDeHistorial(true);
            invitacion.setEstado(InvitacionDrive.HISTORICA);
            enLaBase(invitacion);
            assertThat(barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL)).isFalse();
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.HISTORICA);
            verify(invitaciones, never()).save(any());
        }

        @Test
        @DisplayName("AC-11 · aunque una histórica quedara PENDIENTE por error, tampoco sale")
        void historicaPendiente() {
            InvitacionDrive invitacion = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            invitacion.setDeHistorial(true);
            enLaBase(invitacion);
            assertThat(barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL)).isFalse();
            assertThat(invitacion.getRecordatorioId()).isNull();
        }
    }

    @Nested
    @DisplayName("El horario y el tope diario")
    class ElHorarioYElTope {

        @ParameterizedTest(name = "{0} de Lima → {1}")
        @CsvSource({
                "2026-12-04T13:59:59Z, PENDIENTE",   // 08:59:59
                "2026-12-04T14:00:00Z, POR_ENVIAR",  // 09:00
                "2026-12-04T00:59:59Z, POR_ENVIAR",  // 19:59:59 del día 3
                "2026-12-04T01:00:00Z, PENDIENTE",   // 20:00 del día 3
                "2026-12-04T04:00:00Z, PENDIENTE"})  // 23:00 del día 3
        @DisplayName("AC-8 · de 9:00 a 20:00 de Lima; fuera, espera pendiente")
        void horario(String ahora, String queda) {
            Instant momento = Instant.parse(ahora);
            InvitacionDrive invitacion = decidir(momento, momento.minus(Duration.ofHours(25)), Modo.REAL);
            assertThat(invitacion.getEstado()).isEqualTo(queda);
        }

        @Test
        @DisplayName("AC-8 · lo que cumplió sus 24 h a las 23:00 sale en el primer barrido desde las 9:00")
        void loDeLaNoche() {
            Instant aLasOnceDeLaNoche = Instant.parse("2026-12-03T04:00:00Z"); // 23:00 del día 2
            Instant aLasNueve = Instant.parse("2026-12-04T14:00:00Z");      // 09:00 del día 4
            InvitacionDrive invitacion = pendiente(aLasOnceDeLaNoche);
            enLaBase(invitacion);
            Instant cumple = aLasOnceDeLaNoche.plus(Duration.ofHours(24));     // 23:00 del día 3
            assertThat(barridoA(cumple).decidir(1L, Modo.REAL)).isFalse();
            assertThat(barridoA(Instant.parse("2026-12-04T13:55:00Z")).decidir(1L, Modo.REAL)).isFalse();
            assertThat(barridoA(aLasNueve).decidir(1L, Modo.REAL)).isTrue();
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.POR_ENVIAR);
        }

        @Test
        @DisplayName("AC-8 · con 100 ya en la cola hoy, espera a mañana; con 99, entra")
        void tope() {
            InvitacionDrive llena = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            enLaBase(llena);
            when(invitaciones.encoladasEntre(any(), any())).thenReturn(100L);
            assertThat(barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL)).isFalse();
            assertThat(llena.getEstado()).isEqualTo(InvitacionDrive.PENDIENTE);

            when(invitaciones.encoladasEntre(any(), any())).thenReturn(99L);
            assertThat(barridoA(A_LAS_DIEZ).decidir(1L, Modo.REAL)).isTrue();
            assertThat(llena.getEstado()).isEqualTo(InvitacionDrive.POR_ENVIAR);
        }

        @Test
        @DisplayName("AC-8 · el día del tope es el de Lima, de medianoche a medianoche")
        void diaDeLima() {
            decidir(A_LAS_DIEZ, A_LAS_DIEZ.minus(Duration.ofHours(30)), Modo.REAL);
            verify(invitaciones).encoladasEntre(Instant.parse("2026-12-03T05:00:00Z"),
                    Instant.parse("2026-12-04T05:00:00Z"));
        }

        @Test
        @DisplayName("El simulacro cuenta para el tope como si hubiera salido")
        void simulacroConTope() {
            InvitacionDrive invitacion = pendiente(A_LAS_DIEZ.minus(Duration.ofHours(30)));
            enLaBase(invitacion);
            when(invitaciones.encoladasEntre(any(), any())).thenReturn(100L);
            assertThat(barridoA(A_LAS_DIEZ).decidir(1L, Modo.SIMULACRO)).isFalse();
            assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.PENDIENTE);
        }

        @Test
        @DisplayName("Fuera del horario no pide turno ni cuenta el tope")
        void fueraDeHorarioNoPideTurno() {
            Instant aLasOnce = Instant.parse("2026-12-04T04:00:00Z");
            decidir(aLasOnce, aLasOnce.minus(Duration.ofHours(30)), Modo.REAL);
            verify(invitaciones, never()).esperarTurno(anyLong());
            verify(invitaciones, never()).encoladasEntre(any(), any());
        }
    }

    @Test
    @DisplayName("La retención borra las de vacantes cerradas hace más de 90 días")
    void retencion() {
        when(invitaciones.borrarDeVacantesCerradasAntesDe(any())).thenReturn(3);
        assertThat(barridoA(A_LAS_DIEZ).borrarLasViejas()).isEqualTo(3);
        verify(invitaciones).borrarDeVacantesCerradasAntesDe(A_LAS_DIEZ.minus(Duration.ofDays(90)));
    }
}

package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.EstadoDeLaInvitacion;
import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.InvitacionRecibida;
import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;
import com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Cómo entra cada invitación que manda el script de Drive (V97). */
@ExtendWith(MockitoExtension.class)
@DisplayName("Apuntar las invitaciones de Drive")
class InvitacionesDesdeDriveTest {

    @Mock private InvitacionDriveRepository invitaciones;
    @Mock private VacanteRepository vacantes;
    @Mock private QuienYaPostulo quienYaPostulo;
    @Mock private PlatformTransactionManager transacciones;

    private InvitacionesDesdeDrive servicio;

    @BeforeEach
    void montar() {
        lenient().when(transacciones.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        lenient().when(vacantes.findById(29L)).thenReturn(Optional.of(
                Vacante.builder().id(29L).organizacionId(1L).titulo("Asistente contable").build()));
        lenient().when(invitaciones.findByVacanteIdAndArchivoDriveId(any(), any())).thenReturn(Optional.empty());
        lenient().when(invitaciones.findByVacanteIdAndCorreo(any(), any())).thenReturn(Optional.empty());
        lenient().when(quienYaPostulo.de(any(), any(), any())).thenReturn(Optional.empty());
        lenient().when(invitaciones.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        servicio = new InvitacionesDesdeDrive(invitaciones, vacantes, quienYaPostulo, transacciones);
    }

    private static InvitacionRecibida una(String archivo, String correo, String celular) {
        return new InvitacionRecibida(archivo, 29L, "Ana Pérez", correo, celular, "INDEED",
                "2026-12-02T10:15:00-05:00", null);
    }

    private InvitacionDrive guardada() {
        ArgumentCaptor<InvitacionDrive> captor = ArgumentCaptor.forClass(InvitacionDrive.class);
        verify(invitaciones).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("AC-1 · una nueva queda PENDIENTE, con el correo limpio y el celular en E.164")
    void nueva() {
        List<EstadoDeLaInvitacion> estados = servicio.apuntar(List.of(una("f-1", " Ana@Correo.PE ", "987 654 321")));

        assertThat(estados).containsExactly(EstadoDeLaInvitacion.de("f-1", InvitacionDrive.PENDIENTE));
        InvitacionDrive invitacion = guardada();
        assertThat(invitacion.getCorreo()).isEqualTo("ana@correo.pe");
        assertThat(invitacion.getCelular()).isEqualTo("+51987654321");
        assertThat(invitacion.getOrganizacionId()).isEqualTo(1L);
        assertThat(invitacion.getInvitadoEn()).isEqualTo(Instant.parse("2026-12-02T15:15:00Z"));
        assertThat(invitacion.getPlataforma()).isEqualTo("INDEED");
    }

    @Test
    @DisplayName("Un celular que no se puede normalizar se guarda vacío y la invitación vale igual")
    void celularQueNoVale() {
        servicio.apuntar(List.of(una("f-1", "ana@correo.pe", "12345")));
        assertThat(guardada().getCelular()).isNull();
    }

    @Test
    @DisplayName("AC-1 · repetida (mismo archivo o mismo correo en la vacante) responde lo que ya había")
    void repetida() {
        InvitacionDrive yaEstaba = InvitacionDrive.builder().id(9L).estado(InvitacionDrive.ENVIADO).build();
        when(invitaciones.findByVacanteIdAndCorreo(29L, "ana@correo.pe")).thenReturn(Optional.of(yaEstaba));

        assertThat(servicio.apuntar(List.of(una("f-2", "ana@correo.pe", null))))
                .containsExactly(EstadoDeLaInvitacion.de("f-2", InvitacionDrive.ENVIADO));
        verify(invitaciones, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("AC-2 · si ya postuló a esa vacante, entra como POSTULO")
    void yaPostulo() {
        when(quienYaPostulo.de(29L, "ana@correo.pe", "+51987654321"))
                .thenReturn(Optional.of(new PostulacionDelInvitado(500L, Instant.parse("2026-12-01T12:00:00Z"))));
        assertThat(servicio.apuntar(List.of(una("f-1", "ana@correo.pe", "987654321"))))
                .extracting(EstadoDeLaInvitacion::estado).containsExactly(InvitacionDrive.POSTULO);
        assertThat(guardada().getPostulacionId()).isEqualTo(500L);
    }

    @Test
    @DisplayName("AC-11 · la del historial entra como HISTORICA")
    void historica() {
        InvitacionRecibida delHistorial = new InvitacionRecibida("f-1", 29L, "Ana", "ana@correo.pe",
                "987654321", null, "2026-12-02T15:15:00Z", true);
        assertThat(servicio.apuntar(List.of(delHistorial)))
                .extracting(EstadoDeLaInvitacion::estado).containsExactly(InvitacionDrive.HISTORICA);
        assertThat(guardada().isDeHistorial()).isTrue();
    }

    @Test
    @DisplayName("Otro CV con el mismo celular en la misma vacante queda DESCARTADA por DUPLICADA")
    void duplicada() {
        when(invitaciones.existsByVacanteIdAndCelularAndDeHistorialFalse(29L, "+51987654321")).thenReturn(true);
        assertThat(servicio.apuntar(List.of(una("f-2", "otro@correo.pe", "987654321"))))
                .extracting(EstadoDeLaInvitacion::estado).containsExactly(InvitacionDrive.DESCARTADA);
        assertThat(guardada().getMotivo()).isEqualTo(InvitacionDrive.DUPLICADA);
    }

    @Test
    @DisplayName("Las que no valen vuelven RECHAZADA con su código y no tumban a las demás")
    void rechazadas() {
        when(vacantes.findById(404L)).thenReturn(Optional.empty());
        List<EstadoDeLaInvitacion> estados = servicio.apuntar(Arrays.asList(
                una("f-1", "no-es-un-correo", null),
                new InvitacionRecibida("f-2", 404L, "Ana", "ana@correo.pe", null, null, "2026-12-02T15:15:00Z", null),
                new InvitacionRecibida("f-3", 29L, "Ana", "ana@correo.pe", null, null, "ayer", null),
                new InvitacionRecibida("f-4", 29L, " ", "ana@correo.pe", null, null, "2026-12-02T15:15:00Z", null),
                new InvitacionRecibida("x".repeat(201), 29L, "Ana", "ana@correo.pe", null, null,
                        "2026-12-02T15:15:00Z", null),
                null,
                una("f-7", "bien@correo.pe", null)));

        assertThat(estados).extracting(EstadoDeLaInvitacion::codigo).containsExactly(
                InvitacionesDesdeDrive.CORREO_INVALIDO, InvitacionesDesdeDrive.VACANTE_INEXISTENTE,
                InvitacionesDesdeDrive.FECHA_INVALIDA, InvitacionesDesdeDrive.FALTAN_DATOS,
                InvitacionesDesdeDrive.ARCHIVO_INVALIDO, InvitacionesDesdeDrive.FALTAN_DATOS, null);
        assertThat(estados.get(6).estado()).isEqualTo(InvitacionDrive.PENDIENTE);
        assertThat(estados.get(0).estado()).isEqualTo(EstadoDeLaInvitacion.RECHAZADA);
    }

    @Test
    @DisplayName("Si otra llamada la apuntó a la vez, responde lo que dejó la primera")
    void carrera() {
        when(invitaciones.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("único"));
        InvitacionDrive laOtra = InvitacionDrive.builder().id(9L).estado(InvitacionDrive.PENDIENTE).build();
        when(invitaciones.findByVacanteIdAndArchivoDriveId(eq(29L), anyString()))
                .thenReturn(Optional.empty(), Optional.of(laOtra));

        assertThat(servicio.apuntar(List.of(una("f-1", "ana@correo.pe", null))))
                .containsExactly(EstadoDeLaInvitacion.de("f-1", InvitacionDrive.PENDIENTE));
    }
}

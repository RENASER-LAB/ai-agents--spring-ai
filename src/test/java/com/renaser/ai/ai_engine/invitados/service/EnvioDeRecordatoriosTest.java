package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.consentimiento.repository.ConsentimientoRepository;
import com.renaser.ai.ai_engine.consentimiento.repository.TextoConsentimientoRepository;
import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;
import com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado;
import com.renaser.ai.ai_engine.invitados.service.ModoDeLasInvitaciones.Modo;
import com.renaser.ai.ai_engine.whatsapp.repository.AvisoWhatsappRepository;
import com.renaser.ai.ai_engine.whatsapp.repository.BajaWhatsappRepository;
import com.renaser.ai.ai_engine.whatsapp.repository.VinculoWhatsappRepository;
import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion;
import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion.FalloDelBot;
import com.renaser.ai.ai_engine.whatsapp.service.EnvioAlBot;
import com.renaser.ai.ai_engine.whatsapp.service.PropiedadesWhatsapp;
import com.renaser.ai.ai_engine.whatsapp.service.impl.ClienteConversacionFalso;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * La cola hacia el CRM (V97) contra el bot falso, que valida como el de verdad: lo que viaja, la
 * última comprobación antes de mandar, los reintentos y los fallos definitivos.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Los recordatorios a los invitados, hacia el CRM")
class EnvioDeRecordatoriosTest {

    /** Las 10:00 de Lima. */
    private static final Instant A_LAS_DIEZ = Instant.parse("2026-12-03T15:00:00Z");
    private static final UUID RECORDATORIO = UUID.fromString("0199d5a2-0000-7000-8000-000000000097");

    @Mock private InvitacionDriveRepository invitaciones;
    @Mock private QuienYaPostulo quienYaPostulo;
    @Mock private ModoDeLasInvitaciones modo;
    @Mock private PlatformTransactionManager transacciones;
    @Mock private AvisoWhatsappRepository avisos;
    @Mock private VinculoWhatsappRepository vinculos;
    @Mock private BajaWhatsappRepository bajas;
    @Mock private ConsentimientoRepository consentimientos;
    @Mock private TextoConsentimientoRepository textos;

    private final ClienteConversacionFalso bot = new ClienteConversacionFalso();
    private final PropiedadesInvitaciones propiedades = new PropiedadesInvitaciones();
    private final PropiedadesWhatsapp whatsapp = new PropiedadesWhatsapp();
    private EnvioAlBot envioAlBot;

    @BeforeEach
    void montar() {
        lenient().when(transacciones.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        lenient().when(modo.efectivo()).thenReturn(Modo.REAL);
        lenient().when(quienYaPostulo.de(any(InvitacionDrive.class))).thenReturn(Optional.empty());
        envioAlBot = new EnvioAlBot(avisos, vinculos, bajas, consentimientos, textos, bot, whatsapp, transacciones);
    }

    private EnvioDeRecordatorios envioA(Instant ahora, ClienteConversacion cliente) {
        return new EnvioDeRecordatorios(invitaciones, quienYaPostulo, cliente, envioAlBot, modo, propiedades,
                transacciones, Clock.fixed(ahora, ZoneOffset.UTC));
    }

    private static InvitacionDrive enCola(int intentosHechos) {
        return InvitacionDrive.builder().id(1L).vacanteId(29L).organizacionId(1L).archivoDriveId("f-1")
                .nombre("ANA MARÍA PÉREZ").correo("ana@correo.pe").celular("+51987654321")
                .plataforma("INDEED").invitadoEn(A_LAS_DIEZ.minus(Duration.ofHours(25)))
                .estado(InvitacionDrive.POR_ENVIAR).recordatorioId(RECORDATORIO)
                .tituloVacante("Asistente contable").encoladaEn(A_LAS_DIEZ.minus(Duration.ofHours(1)))
                .intentos(intentosHechos).proximoIntentoEn(A_LAS_DIEZ).build();
    }

    private void enLaBase(InvitacionDrive invitacion) {
        when(invitaciones.porEnviar(any(), any())).thenReturn(List.of(invitacion.getId()));
        when(invitaciones.paraEscribir(invitacion.getId())).thenReturn(Optional.of(invitacion));
    }

    @Test
    @DisplayName("Sale con su recordatorioId y el contenido del contrato, y queda ENVIADO")
    void sale() {
        InvitacionDrive invitacion = enCola(0);
        enLaBase(invitacion);

        envioA(A_LAS_DIEZ, bot).enviarPendientes();

        assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.ENVIADO);
        assertThat(invitacion.getEnviadoEn()).isEqualTo(A_LAS_DIEZ);
        assertThat(invitacion.getIntentos()).isEqualTo(1);
        assertThat(invitacion.getProximoIntentoEn()).isNull();
        assertThat(bot.recordatorios()).singleElement().extracting(ClienteConversacionFalso.Llamada::cuerpo)
                .isEqualTo(Map.of("recordatorioId", RECORDATORIO.toString(), "telefono", "+51987654321",
                        "nombre", "Ana", "vacante", "Asistente contable", "vacanteId", 29L,
                        "plataforma", "Indeed"));
    }

    @Test
    @DisplayName("Sin plataforma conocida, el mensaje dice «una plataforma de empleo»")
    void sinPlataforma() {
        InvitacionDrive invitacion = enCola(0);
        invitacion.setPlataforma(null);
        enLaBase(invitacion);
        envioA(A_LAS_DIEZ, bot).enviarPendientes();
        assertThat(bot.recordatorios().get(0).cuerpo()).containsEntry("plataforma", "una plataforma de empleo");
    }

    @Test
    @DisplayName("AC-10 · si postuló mientras esperaba en la cola, pasa a POSTULO y no se manda")
    void postuloEnLaCola() {
        InvitacionDrive invitacion = enCola(0);
        enLaBase(invitacion);
        when(quienYaPostulo.de(invitacion)).thenReturn(Optional.of(new PostulacionDelInvitado(500L, A_LAS_DIEZ)));

        envioA(A_LAS_DIEZ, bot).enviarPendientes();

        assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.POSTULO);
        assertThat(invitacion.getPostulacionId()).isEqualTo(500L);
        assertThat(invitacion.getIntentos()).isZero();
        assertThat(bot.recordatorios()).isEmpty();
    }

    @Test
    @DisplayName("AC-14 · con el CRM caído, reintenta con espera creciente y la misma clave")
    void reintenta() {
        InvitacionDrive invitacion = enCola(0);
        enLaBase(invitacion);
        bot.fallar(true);

        envioA(A_LAS_DIEZ, bot).enviarPendientes();

        assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.POR_ENVIAR);
        assertThat(invitacion.getIntentos()).isEqualTo(1);
        assertThat(invitacion.getProximoIntentoEn()).isEqualTo(A_LAS_DIEZ.plusSeconds(30));
        assertThat(invitacion.getUltimoError()).contains("caído");
        assertThat(invitacion.getRecordatorioId()).isEqualTo(RECORDATORIO);
    }

    @Test
    @DisplayName("Agotados los reintentos, FALLIDO por SIN_RESPUESTA")
    void agotados() {
        InvitacionDrive invitacion = enCola(4);
        enLaBase(invitacion);
        bot.fallar(true);

        envioA(A_LAS_DIEZ, bot).enviarPendientes();

        assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.FALLIDO);
        assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.SIN_RESPUESTA);
        assertThat(invitacion.getProximoIntentoEn()).isNull();
    }

    @Test
    @DisplayName("Un 409 RECORDATORIO_DISTINTO es definitivo: FALLIDO con ese código a la primera")
    void distinto(@Mock ClienteConversacion crm) {
        InvitacionDrive invitacion = enCola(0);
        enLaBase(invitacion);
        org.mockito.Mockito.doThrow(new FalloDelBot("409", false, "recordatorio_distinto"))
                .when(crm).recordar(any());

        envioA(A_LAS_DIEZ, crm).enviarPendientes();

        assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.FALLIDO);
        assertThat(invitacion.getMotivo()).isEqualTo("RECORDATORIO_DISTINTO");
    }

    @Test
    @DisplayName("Si su hora de envío quedó atrás más de 72 horas, FALLIDO por VENCIDA sin llamar")
    void vencidaEnLaCola() {
        InvitacionDrive invitacion = enCola(2);
        invitacion.setInvitadoEn(A_LAS_DIEZ.minus(Duration.ofHours(97)));
        enLaBase(invitacion);

        envioA(A_LAS_DIEZ, bot).enviarPendientes();

        assertThat(invitacion.getEstado()).isEqualTo(InvitacionDrive.FALLIDO);
        assertThat(invitacion.getMotivo()).isEqualTo(InvitacionDrive.VENCIDA);
        assertThat(bot.recordatorios()).isEmpty();
    }

    @Test
    @DisplayName("Fuera del horario no sale nada, ni siquiera un reintento")
    void fueraDeHorario() {
        envioA(Instant.parse("2026-12-04T02:00:00Z"), bot).enviarPendientes(); // 21:00 de Lima
        verify(invitaciones, never()).porEnviar(any(), any());
    }

    @Test
    @DisplayName("AC-6 · con el modo apagado o en simulacro no se llama al CRM")
    void soloEnReal() {
        when(modo.efectivo()).thenReturn(Modo.SIMULACRO);
        envioA(A_LAS_DIEZ, bot).enviarPendientes();
        when(modo.efectivo()).thenReturn(Modo.APAGADO);
        envioA(A_LAS_DIEZ, bot).enviarPendientes();
        verify(invitaciones, never()).porEnviar(any(), any());
        assertThat(bot.recordatorios()).isEmpty();
    }

    @Test
    @DisplayName("AC-9 · una que ya no está POR_ENVIAR (otra vuelta la mandó) no sale otra vez")
    void yaSalio() {
        InvitacionDrive invitacion = enCola(1);
        invitacion.setEstado(InvitacionDrive.ENVIADO);
        enLaBase(invitacion);
        envioA(A_LAS_DIEZ, bot).enviarPendientes();
        assertThat(bot.recordatorios()).isEmpty();
        verify(invitaciones, never()).save(any());
    }
}

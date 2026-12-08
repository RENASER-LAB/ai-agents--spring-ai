package com.renaser.ai.ai_engine.postulacion.service;

import com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException;
import com.renaser.ai.ai_engine.postulacion.entity.EstadoPostulacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.EstadoPostulacionRepository;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.seguridad.dto.FiltroAlcance;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;
import com.renaser.ai.ai_engine.usuario.entity.Usuario;
import com.renaser.ai.ai_engine.usuario.repository.UsuarioRepository;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;
import com.renaser.ai.ai_engine.vacante.service.AlcanceSobreLaVacante;
import com.renaser.ai.ai_engine.whatsapp.service.InterruptorWhatsapp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * El endpoint de la reapertura por requisito, por dentro: quién puede, sobre qué vacante y en qué
 * orden pasan las cosas. La máquina y lo que sigue tienen sus pruebas propias; aquí van dobladas.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("La reapertura por requisito desde el panel")
class ReaperturaPorRequisitoTest {

    @Mock private PostulacionRepository postulaciones;
    @Mock private VacanteRepository vacantes;
    @Mock private EstadoPostulacionRepository estados;
    @Mock private UsuarioRepository usuarios;
    @Mock private AlcanceSobreLaVacante alcance;
    @Mock private Permisos permisos;
    @Mock private MaquinaEstados maquina;
    @Mock private TrasLosRequisitos trasLosRequisitos;
    @Mock private InterruptorWhatsapp interruptor;

    private ReaperturaPorRequisito reapertura;

    private static final ContextoUsuario TALENTO = new ContextoUsuario(10L, 20L, 1L, "EQUIPO",
            List.of(3L), Map.of("mover_postulacion", "TODO"));

    private Postulacion postulacion;
    private Vacante vacante;

    @BeforeEach
    void montar() {
        reapertura = new ReaperturaPorRequisito(postulaciones, vacantes, estados, usuarios,
                alcance, permisos, maquina, trasLosRequisitos, interruptor);
        postulacion = Postulacion.builder().id(1437L).organizacionId(1L).usuarioId(7L)
                .vacanteId(40L).estadoCodigo("NO_CONTINUA").motivoCierre("REQUISITO_OBJETIVO").build();
        vacante = Vacante.builder().id(40L).organizacionId(1L).estado("PUBLICADA").build();
        when(postulaciones.findByIdAndOrganizacionId(1437L, 1L)).thenReturn(Optional.of(postulacion));
        when(vacantes.bloquear(40L, 1L)).thenReturn(Optional.of(vacante));
        FiltroAlcance todo = new FiltroAlcance(FiltroAlcance.Tipo.TODO, 10L);
        when(permisos.alcanceDe("mover_postulacion")).thenReturn(todo);
        when(alcance.alcanzaALaVacante(TALENTO, todo, vacante)).thenReturn(true);
        when(trasLosRequisitos.seguir(postulacion, vacante)).thenReturn("PERFIL_TURNO_CANDIDATO");
        when(estados.findById("PERFIL_TURNO_CANDIDATO")).thenReturn(Optional.of(
                EstadoPostulacion.builder().codigo("PERFIL_TURNO_CANDIDATO")
                        .nombre("Perfil Integral · turno del candidato").build()));
        Usuario usuario = new Usuario();
        usuario.setId(7L);
        usuario.setPersonaId(70L);
        when(usuarios.findById(7L)).thenReturn(Optional.of(usuario));
    }

    @Test
    @DisplayName("Reabre, sigue como si hubiera cumplido, avisa y la vincula a su WhatsApp, en ese orden")
    void reabre() {
        var r = reapertura.reabrir(TALENTO, 1437L, "Marcó mal la secundaria");

        assertThat(r.id()).isEqualTo(1437L);
        assertThat(r.estado()).isEqualTo("PERFIL_TURNO_CANDIDATO");
        assertThat(r.estadoNombre()).isEqualTo("Perfil Integral · turno del candidato");

        InOrder orden = inOrder(maquina, trasLosRequisitos, interruptor);
        orden.verify(maquina).reabrirPorRequisito(postulacion, TALENTO, "Marcó mal la secundaria");
        orden.verify(trasLosRequisitos).seguir(postulacion, vacante);
        orden.verify(maquina).avisarQueSigue(postulacion);
        orden.verify(interruptor).alPostular(70L, postulacion);
    }

    @Test
    @DisplayName("Sin motivo: 400 antes de mirar nada")
    void sinMotivo() {
        assertThatThrownBy(() -> reapertura.reabrir(TALENTO, 1437L, " "))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(postulaciones, maquina);
    }

    @Test
    @DisplayName("Fuera de su alcance es un 404, no un 403")
    void fueraDeAlcance() {
        when(alcance.alcanzaALaVacante(any(), any(), any())).thenReturn(false);

        assertThatThrownBy(() -> reapertura.reabrir(TALENTO, 1437L, "x"))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(maquina, trasLosRequisitos);
    }

    @Test
    @DisplayName("Con la vacante eliminada es un 404")
    void vacanteEliminada() {
        when(vacantes.bloquear(40L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reapertura.reabrir(TALENTO, 1437L, "x"))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(maquina);
    }

    @Test
    @DisplayName("Con la vacante cerrada no se reabre: 409")
    void vacanteCerrada() {
        vacante.setEstado("CERRADA");

        assertThatThrownBy(() -> reapertura.reabrir(TALENTO, 1437L, "x"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ya no está publicada");
        verify(maquina, never()).reabrirPorRequisito(any(), any(), any());
    }

    @Test
    @DisplayName("Con la vacante archivada no se reabre: 409")
    void vacanteArchivada() {
        vacante.setArchivadaEn(Instant.now());

        assertThatThrownBy(() -> reapertura.reabrir(TALENTO, 1437L, "x"))
                .isInstanceOf(IllegalStateException.class);
        verify(maquina, never()).reabrirPorRequisito(any(), any(), any());
    }

    @Test
    @DisplayName("Cerrada por otro motivo: el 409 dice eso, aunque la vacante también esté cerrada")
    void otroMotivo() {
        postulacion.setMotivoCierre("DECISION_PERSONA");
        vacante.setEstado("CERRADA");

        assertThatThrownBy(() -> reapertura.reabrir(TALENTO, 1437L, "x"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("otro motivo");
        verifyNoInteractions(trasLosRequisitos);
    }

    @Test
    @DisplayName("«Cabe» solo con el cierre por requisito y la vacante publicada")
    void cabe() {
        assertThat(ReaperturaPorRequisito.cabe(postulacion, vacante)).isTrue();
        assertThat(ReaperturaPorRequisito.cabe(postulacion, null)).isFalse();

        vacante.setEstado("CERRADA");
        assertThat(ReaperturaPorRequisito.cabe(postulacion, vacante)).isFalse();

        vacante.setEstado("PUBLICADA");
        postulacion.setMotivoCierre("CIERRE_MANUAL");
        assertThat(ReaperturaPorRequisito.cabe(postulacion, vacante)).isFalse();
    }
}

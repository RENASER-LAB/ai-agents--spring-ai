package com.renaser.ai.ai_engine.postulacion.controller;

import com.renaser.ai.ai_engine.perfilintegral.service.ServicioDesgloseEvaluacion;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioPerfilIntegralPanel;
import com.renaser.ai.ai_engine.postulacion.dto.DtosPostulacion.PostulacionReabierta;
import com.renaser.ai.ai_engine.postulacion.dto.DtosPostulacion.ReabrirPorRequisito;
import com.renaser.ai.ai_engine.postulacion.service.ReaperturaPorRequisito;
import com.renaser.ai.ai_engine.postulacion.service.ServicioPostulacionesPanel;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.seguridad.service.Permisos;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * La ruta de la reapertura por requisito.
 *
 * <p>Sin MockMvc, como el resto de pruebas de controlador del proyecto: lo que importa es que la
 * ruta pida el mismo permiso que mover a mano, que el motivo sea obligatorio y que delegue con
 * quien pregunta. Lo demás es del servicio, que tiene sus pruebas.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("La ruta para reabrir por requisito")
class PostulacionesPanelControllerReaperturaTest {

    @Mock private ServicioPostulacionesPanel servicio;
    @Mock private ServicioPerfilIntegralPanel perfilIntegral;
    @Mock private ServicioDesgloseEvaluacion desglose;
    @Mock private Permisos permisos;
    @Mock private ReaperturaPorRequisito reapertura;

    private static final ContextoUsuario TALENTO = new ContextoUsuario(10L, 20L, 1L, "EQUIPO",
            List.of(3L), Map.of("mover_postulacion", "TODO"));

    @Test
    @DisplayName("Delega con quien pregunta y devuelve dónde quedó")
    void delega() {
        var controlador = new PostulacionesPanelController(servicio, perfilIntegral, desglose,
                permisos, reapertura);
        when(permisos.actual()).thenReturn(TALENTO);
        var reabierta = new PostulacionReabierta(1437L, "PERFIL_TURNO_CANDIDATO", "Perfil Integral · turno del candidato");
        when(reapertura.reabrir(TALENTO, 1437L, "Marcó mal")).thenReturn(reabierta);

        assertThat(controlador.reabrir(1437L, new ReabrirPorRequisito("Marcó mal"))).isEqualTo(reabierta);
        verify(reapertura).reabrir(TALENTO, 1437L, "Marcó mal");
    }

    @Test
    @DisplayName("Pide el mismo permiso que mover a mano y vive en /postulaciones/{id}/reapertura")
    void mismoPermisoQueMover() throws NoSuchMethodException {
        var metodo = PostulacionesPanelController.class.getMethod("reabrir", Long.class,
                ReabrirPorRequisito.class);

        assertThat(metodo.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("@permisos.tiene('mover_postulacion')");
        assertThat(metodo.getAnnotation(PostMapping.class).value())
                .containsExactly("/postulaciones/{id}/reapertura");
        assertThat(ReaperturaPorRequisito.PERMISO).isEqualTo("mover_postulacion");
    }

    @Test
    @DisplayName("El motivo es obligatorio: vacío no pasa la validación (400)")
    void motivoObligatorio() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            var validador = fabrica.getValidator();
            assertThat(validador.validate(new ReabrirPorRequisito(" "))).isNotEmpty();
            assertThat(validador.validate(new ReabrirPorRequisito(null))).isNotEmpty();
            assertThat(validador.validate(new ReabrirPorRequisito("Marcó mal"))).isEmpty();
        }
    }
}

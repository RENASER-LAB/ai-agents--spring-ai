package com.renaser.ai.ai_engine.postulacion.service;

import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioEvaluacion;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.vacante.entity.Puesto;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.PuestoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Lo que sigue a cumplir los requisitos, que comparten postular y la reapertura por requisito.
 *
 * <p>Las pruebas de postular siguen mirando esto desde fuera; aquí se mira la pieza sola, y sobre
 * todo lo que solo le pasa a quien reabre: que ya tuviera evaluación y no se le cree otra.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("Tras cumplir los requisitos")
class TrasLosRequisitosTest {

    @Mock private MaquinaEstados maquina;
    @Mock private ServicioEvaluacion evaluaciones;
    @Mock private PuestoRepository puestos;
    @Mock private PostulacionRepository postulaciones;
    @Mock private ColaCalificacionIa colaIa;

    private TrasLosRequisitos tras;

    @BeforeEach
    void montar() {
        tras = new TrasLosRequisitos(maquina, evaluaciones, puestos, postulaciones, colaIa);
    }

    private static Postulacion postulada() {
        return Postulacion.builder().id(1437L).organizacionId(1L).usuarioId(7L).vacanteId(40L)
                .estadoCodigo("POSTULADA").build();
    }

    @Test
    @DisplayName("Sin evaluación: a «por confirmar», y con la criba del CV si la vacante califica sola")
    void sinEvaluacion() {
        Vacante v = Vacante.builder().id(40L).aplicaEvaluacion(false).calificacionAutomatica(true).build();
        Postulacion p = postulada();

        assertThat(tras.seguir(p, v)).isEqualTo("PERFIL_POR_CONFIRMAR");

        verify(maquina).transicionar(p, "PERFIL_POR_CONFIRMAR", null, null, true, false, null);
        verify(colaIa).encolarCribaCv(1437L);
        verifyNoInteractions(evaluaciones);
    }

    @Test
    @DisplayName("Sin evaluación y sin calificar sola: no se paga ninguna criba")
    void sinEvaluacionNiCriba() {
        Vacante v = Vacante.builder().id(40L).aplicaEvaluacion(false).build();

        tras.seguir(postulada(), v);

        verifyNoInteractions(colaIa);
    }

    @Test
    @DisplayName("Con el banco del nivel: se crea su evaluación con la versión fija de la vacante y le toca a ella")
    void conElBancoDelNivel() {
        Vacante v = Vacante.builder().id(40L).puestoId(5L).plantillaEvaluacionId(8L)
                .versionBancoFijaId(9L).build();
        when(puestos.findById(5L)).thenReturn(Optional.of(
                Puesto.builder().id(5L).nivelPuestoCodigo("OPERATIVO").build()));
        when(evaluaciones.crearAlPostular(1L, 7L, 8L, "OPERATIVO", 9L)).thenReturn(300L);
        Postulacion p = postulada();

        assertThat(tras.seguir(p, v)).isEqualTo("PERFIL_TURNO_CANDIDATO");

        assertThat(p.getEvaluacionId()).isEqualTo(300L);
        verify(postulaciones).save(p);
        verify(maquina).transicionar(p, "PERFIL_TURNO_CANDIDATO", null, null, true, false, null);
        verifyNoInteractions(colaIa);
    }

    @Test
    @DisplayName("Con preguntas propias: la evaluación sale de la versión publicada de la vacante")
    void conPreguntasPropias() {
        Vacante v = Vacante.builder().id(40L).origenPreguntas(Vacante.ORIGEN_VACANTE).build();
        when(evaluaciones.crearDePreguntasPropias(1L, 7L, 40L)).thenReturn(301L);
        Postulacion p = postulada();

        tras.seguir(p, v);

        assertThat(p.getEvaluacionId()).isEqualTo(301L);
        verify(evaluaciones, never()).crearAlPostular(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Si ya tenía evaluación no se le crea otra: la primera no puede quedar huérfana")
    void noDuplicaLaEvaluacion() {
        Vacante v = Vacante.builder().id(40L).puestoId(5L).build();
        Postulacion p = postulada();
        p.setEvaluacionId(299L);

        tras.seguir(p, v);

        assertThat(p.getEvaluacionId()).isEqualTo(299L);
        verifyNoInteractions(evaluaciones, puestos);
        verify(maquina).transicionar(eq(p), eq("PERFIL_TURNO_CANDIDATO"), isNull(), isNull(),
                eq(true), eq(false), isNull());
    }
}

package com.renaser.ai.ai_engine.ai.service.impl;

import com.renaser.ai.ai_engine.ai.messaging.TrabajoIaPublisher;
import com.renaser.ai.ai_engine.ai.model.TrabajoIa;
import com.renaser.ai.ai_engine.ai.repository.TrabajoIaRepository;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa.Seguimiento;
import com.renaser.ai.ai_engine.informe.service.SeguimientoTrasCalificar;
import com.renaser.ai.ai_engine.organizacion.entity.Organizacion;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfil.service.PuenteLecturaCvPerfil;
import com.renaser.ai.ai_engine.perfilintegral.service.PuenteCalificacionIa;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** El informe general en la cola (V101): un trabajo que cuelga de su fila y no de una postulación. */
@ExtendWith(MockitoExtension.class)
@DisplayName("La cola: el informe general")
class ColaInformeGeneralTest {

    private static final long ORGANIZACION = 1L;
    private static final long INFORME = 70L;
    private static final String AGENTE = ColaCalificacionIa.AGENTE_INFORME_GENERAL;
    private static final String TABLA = ColaCalificacionIaImpl.REFERENCIA_INFORME_GENERAL;

    @Mock private TrabajoIaRepository trabajos;
    @Mock private RegistroTrabajosIa registro;
    @Mock private TrabajoIaPublisher publicador;
    @Mock private PuenteCalificacionIa puente;
    @Mock private PuenteLecturaCvPerfil puenteDelPerfil;
    @Mock private TopeMensualIa tope;
    @Mock private OrganizacionRepository organizaciones;
    @Mock private SeguimientoTrasCalificar seguimiento;

    private ColaCalificacionIaImpl cola(boolean habilitada) {
        return new ColaCalificacionIaImpl(trabajos, registro, publicador, puente, puenteDelPerfil, tope,
                organizaciones, List.of(), seguimiento, habilitada, 3, 15);
    }

    private static TrabajoIa trabajo(String estado) {
        return TrabajoIa.builder().id(12L).organizacionId(ORGANIZACION).agenteCodigo(AGENTE).estado(estado)
                .modo("FINA").referenciaTabla(TABLA).referenciaId(INFORME).intentos(0).creadoEn(Instant.now()).build();
    }

    @Test
    @DisplayName("se publica una vez, colgado del informe")
    void sePublica() {
        when(registro.crearParaReferencia(ORGANIZACION, AGENTE, TABLA, INFORME, ColaCalificacionIaImpl.FINA))
                .thenReturn(Optional.of(trabajo("PENDIENTE")));
        when(organizaciones.findById(ORGANIZACION)).thenReturn(Optional.of(
                Organizacion.builder().id(ORGANIZACION).esActiva(true).build()));

        assertThat(cola(true).encolarInformeGeneral(ORGANIZACION, INFORME)).isTrue();
        verify(publicador).publicar(12L);
    }

    @Test
    @DisplayName("apagada la IA, o con uno vivo, no se encola otro")
    void noSePublica() {
        assertThat(cola(false).encolarInformeGeneral(ORGANIZACION, INFORME)).isFalse();
        verifyNoInteractions(registro);

        when(registro.crearParaReferencia(ORGANIZACION, AGENTE, TABLA, INFORME, ColaCalificacionIaImpl.FINA))
                .thenReturn(Optional.empty()).thenThrow(new DataIntegrityViolationException("uno vivo"));
        assertThat(cola(true).encolarInformeGeneral(ORGANIZACION, INFORME)).isFalse();
        assertThat(cola(true).encolarInformeGeneral(ORGANIZACION, INFORME)).isFalse();
        verify(publicador, never()).publicar(anyLong());
    }

    @Test
    @DisplayName("dice cómo va: sin pedir, en curso o terminado")
    void comoVa() {
        when(trabajos.findFirstByReferenciaTablaAndReferenciaIdAndAgenteCodigoOrderByIdDesc(TABLA, INFORME, AGENTE))
                .thenReturn(Optional.empty(), Optional.of(trabajo("EN_CURSO")), Optional.of(trabajo("TERMINADO")));

        assertThat(cola(true).comoVaElInformeGeneral(INFORME)).isEqualTo(new Seguimiento("SIN_PEDIR", null));
        assertThat(cola(true).comoVaElInformeGeneral(INFORME)).isEqualTo(new Seguimiento("EN_CURSO", null));
        assertThat(cola(true).comoVaElInformeGeneral(INFORME)).isEqualTo(new Seguimiento("TERMINADA", null));
    }
}

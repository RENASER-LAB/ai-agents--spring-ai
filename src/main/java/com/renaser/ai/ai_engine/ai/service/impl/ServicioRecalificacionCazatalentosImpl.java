package com.renaser.ai.ai_engine.ai.service.impl;

import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.CandidataCazatalentos;
import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ListaCazatalentos;
import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ResultadoRecalificacion;
import com.renaser.ai.ai_engine.ai.model.TrabajoIa;
import com.renaser.ai.ai_engine.ai.repository.TrabajoIaRepository;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.ai.service.EjecutorAgenteIa;
import com.renaser.ai.ai_engine.ai.service.ServicioRecalificacionCazatalentos;
import com.renaser.ai.ai_engine.auditoria.service.ServicioAuditoria;
import com.renaser.ai.ai_engine.organizacion.entity.Organizacion;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.CandidataPorCriterios;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.InsumoRespuestas;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.RecalificacionAplicada;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.ResultadoEvaluador;
import com.renaser.ai.ai_engine.perfilintegral.service.PuenteCalificacionIa;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.AL_DIA;
import static com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.EN_MARCHA;
import static com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.POR_RECALIFICAR;

/**
 * Ver {@link ServicioRecalificacionCazatalentos}.
 *
 * <p><b>Sin {@code @Transactional} a propósito.</b> La llamada al modelo tarda decenas de segundos
 * y no puede retener una conexión. Lo que se escribe va después, en una transacción corta que esta
 * clase abre a mano: es la que la simulación deshace.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ServicioRecalificacionCazatalentosImpl implements ServicioRecalificacionCazatalentos {

    /** Dónde cuelga el trabajo de cada llamada: {@code referencia_id} es la postulación. */
    static final String REFERENCIA = "recalificacion_cazatalentos";
    private static final String OBJETIVO = "Recalificar con el formato vigente las respuestas "
            + "abiertas de un banco CAZATALENTOS";
    private static final String OBJETIVO_SIMULADO = OBJETIVO + " (simulación: no se guarda nada)";
    private static final String MOTIVO = "Recalificación de los bancos CAZATALENTOS con el formato "
            + "de C1 sin fecha ni lugar (08/12/2026)";
    /** Los agentes que, vivos, escriben estas mismas notas: con uno en marcha se espera. */
    private static final Set<String> CALIFICAN_EL_PERFIL = Set.of(
            AgenteEvaluador.CODIGO_AGENTE, AgentePotencialRiesgo.CODIGO_AGENTE);

    private final PuenteCalificacionIa puente;
    private final EjecutorAgenteIa ejecutor;
    private final RegistroTrabajosIa registro;
    private final TrabajoIaRepository trabajos;
    private final ColaCalificacionIa cola;
    private final OrganizacionRepository organizaciones;
    private final ServicioAuditoria auditoria;
    private final PlatformTransactionManager transacciones;

    @Override
    public ListaCazatalentos candidatas(ContextoUsuario quien, Set<Long> soloVacantes) {
        exigirPlataforma(quien);
        List<CandidataPorCriterios> todas = puente.candidatasPorCriterios(soloVacantes);
        Set<Long> ejecuciones = new HashSet<>();
        todas.forEach(c -> ejecuciones.addAll(c.ejecucionesDeLaIa()));
        Set<Long> conElVigente = registro.conElFormatoDeCriteriosVigente(ejecuciones);

        List<CandidataCazatalentos> salida = new ArrayList<>();
        int porRecalificar = 0;
        int alDia = 0;
        int enMarcha = 0;
        for (CandidataPorCriterios c : todas) {
            String situacion = situacionDe(c, conElVigente);
            switch (situacion) {
                case POR_RECALIFICAR -> porRecalificar++;
                case AL_DIA -> alDia++;
                default -> enMarcha++;
            }
            salida.add(new CandidataCazatalentos(c.postulacionId(), c.vacanteId(), c.vacante(),
                    c.estado(), c.sigueEnElPerfil(), c.notaPerfil(), c.grupo(), c.abiertas(),
                    situacion));
        }
        return new ListaCazatalentos(porRecalificar, alDia, enMarcha, porRecalificar, salida);
    }

    @Override
    public ResultadoRecalificacion recalificar(ContextoUsuario quien, Long postulacionId,
                                               boolean simular) {
        exigirPlataforma(quien);
        Optional<CandidataPorCriterios> laCandidata = puente.candidataPorCriterios(postulacionId);
        if (laCandidata.isEmpty()) {
            return sinLlamar(postulacionId, "NO_APLICA", "Hoy no entra: no sigue en curso en una "
                    + "vacante abierta con el banco de su nivel, o no tiene la evaluación entregada "
                    + "y calificada.");
        }
        CandidataPorCriterios candidata = laCandidata.get();
        String situacion = situacionDe(candidata,
                registro.conElFormatoDeCriteriosVigente(candidata.ejecucionesDeLaIa()));
        if (AL_DIA.equals(situacion)) {
            return sinLlamar(postulacionId, AL_DIA, "Ya está calificada con el formato vigente.");
        }
        if (EN_MARCHA.equals(situacion)) {
            return sinLlamar(postulacionId, EN_MARCHA, "Tiene una calificación en marcha: se "
                    + "vuelve a pedir cuando termine.");
        }
        String porQue = cola.porQueNoSePuedeUsarLaIa(candidata.organizacionId());
        if (porQue != null) {
            return sinLlamar(postulacionId, "SIN_IA", porQue);
        }

        TrabajoIa trabajo = registro.anotarLlamadaSuelta(candidata.organizacionId(),
                AgenteEvaluador.CODIGO_AGENTE, REFERENCIA, postulacionId,
                ColaCalificacionIaImpl.RECALIFICA);
        EjecutorAgenteIa.Ejecutado<ResultadoEvaluador> salida;
        try {
            InsumoRespuestas insumo = puente.insumoRespuestas(postulacionId);
            salida = ejecutor.ejecutar(trabajo, simular ? OBJETIVO_SIMULADO : OBJETIVO,
                    AgenteEvaluador.FORMATO_CRITERIOS, insumo, ResultadoEvaluador.class);
        } catch (RuntimeException e) {
            registro.marcarLlamadaSueltaFallida(trabajo.getId());
            log.warn("Recalificación CAZATALENTOS de la postulación {}: la IA no respondió: {}",
                    postulacionId, e.toString());
            return sinLlamar(postulacionId, "FALLIDA", "La IA no respondió: " + mensaje(e));
        }

        try {
            RecalificacionAplicada hecha = enUnaTransaccion().execute(estado -> {
                RecalificacionAplicada r = puente.recalificarPorCriterios(postulacionId,
                        salida.ejecucionIaId(), salida.resultado());
                if (simular) {
                    // La misma cuenta que se aplicaría, deshecha entera: lo que se enseña como
                    // «después» es exactamente lo que quedaría, no una imitación.
                    estado.setRollbackOnly();
                } else {
                    auditoria.registrar(candidata.organizacionId(), quien,
                            "recalificar_cazatalentos", "postulacion", postulacionId,
                            Map.of("notaPerfil", String.valueOf(r.antes().notaPerfil())),
                            Map.of("notaPerfil", String.valueOf(r.despues().notaPerfil())), MOTIVO);
                }
                return r;
            });
            log.info("Recalificación CAZATALENTOS {} de la postulación {}: nota {} → {}",
                    simular ? "simulada" : "aplicada", postulacionId,
                    hecha.antes().notaPerfil(), hecha.despues().notaPerfil());
            return new ResultadoRecalificacion(postulacionId, simular ? "SIMULADA" : "APLICADA",
                    null, hecha.antes(), hecha.despues());
        } catch (RuntimeException e) {
            // Conserva lo que tenía: la transacción se deshizo entera. Vuelve a salir en la lista.
            log.warn("Recalificación CAZATALENTOS de la postulación {}: no se aplicó: {}",
                    postulacionId, e.toString());
            return sinLlamar(postulacionId, "FALLIDA", mensaje(e));
        }
    }

    /**
     * En qué está: con una calificación viva en la cola, en marcha; con todas sus notas de la IA
     * hechas con el formato vigente, al día; si no, por recalificar.
     */
    private String situacionDe(CandidataPorCriterios c, Set<Long> conElVigente) {
        boolean viva = trabajos.findByPostulacionIdOrderByIdAsc(c.postulacionId()).stream()
                .anyMatch(t -> CALIFICAN_EL_PERFIL.contains(t.getAgenteCodigo())
                        && esVivo(t.getEstado()));
        if (viva) {
            return EN_MARCHA;
        }
        return conElVigente.containsAll(c.ejecucionesDeLaIa()) ? AL_DIA : POR_RECALIFICAR;
    }

    private TransactionTemplate enUnaTransaccion() {
        return new TransactionTemplate(transacciones);
    }

    private static boolean esVivo(String estado) {
        return "PENDIENTE".equals(estado) || "EN_CURSO".equals(estado) || "EN_ESPERA".equals(estado);
    }

    private static ResultadoRecalificacion sinLlamar(Long postulacionId, String resultado,
                                                     String motivo) {
        return new ResultadoRecalificacion(postulacionId, resultado, motivo, null, null);
    }

    private static String mensaje(RuntimeException e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    /** 403: es una capacidad de la dueña de la plataforma, como la recalificación por la fecha. */
    private void exigirPlataforma(ContextoUsuario quien) {
        Long plataforma = organizaciones.findByEsPlataformaTrue()
                .map(Organizacion::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Ninguna organización está marcada como plataforma"));
        if (quien == null || !plataforma.equals(quien.organizacionId())) {
            throw new AccessDeniedException(
                    "La recalificación de los bancos CAZATALENTOS la pide la plataforma");
        }
    }
}

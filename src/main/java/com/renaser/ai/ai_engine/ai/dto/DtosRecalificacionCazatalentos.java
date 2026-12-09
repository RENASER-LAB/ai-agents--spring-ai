package com.renaser.ai.ai_engine.ai.dto;

import com.renaser.ai.ai_engine.perfilintegral.dto.DtosCalificacionIa.FotoPorCriterios;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lo que devuelve la recalificación de los bancos CAZATALENTOS con el formato vigente
 * (08/12/2026). Ver {@code ServicioRecalificacionCazatalentos}.
 */
public final class DtosRecalificacionCazatalentos {

    private DtosRecalificacionCazatalentos() {
    }

    /** Ni pedida todavía, o calificada con un formato anterior: se le puede pedir. */
    public static final String POR_RECALIFICAR = "POR_RECALIFICAR";
    /** Todas sus notas de la IA ya salieron con el formato vigente: no se vuelve a pagar. */
    public static final String AL_DIA = "AL_DIA";
    /** Tiene un trabajo de calificación vivo en la cola: se espera a que termine. */
    public static final String EN_MARCHA = "EN_MARCHA";

    /**
     * Una postulación que la recalificación alcanza.
     *
     * @param situacion {@link #POR_RECALIFICAR} · {@link #AL_DIA} · {@link #EN_MARCHA}
     */
    public record CandidataCazatalentos(Long postulacionId, Long vacanteId, String vacante,
                                        String estado, boolean sigueEnElPerfil,
                                        BigDecimal notaPerfil, String grupo, int abiertas,
                                        String situacion) {
    }

    /**
     * El modo de prueba sin IA: a quién alcanza y cuántas llamadas costaría. Una llamada por
     * persona: el evaluador califica todas sus abiertas de una vez.
     */
    public record ListaCazatalentos(int porRecalificar, int alDia, int enMarcha,
                                    int llamadasEstimadas, List<CandidataCazatalentos> candidatas) {
    }

    /**
     * Lo que pasó con una persona.
     *
     * @param resultado SIMULADA (se llamó a la IA y no se guardó nada) · APLICADA · AL_DIA ·
     *                  EN_MARCHA · NO_APLICA (hoy no entra en la regla) · SIN_IA (apagada, sin
     *                  saldo o empresa suspendida) · FALLIDA (conserva lo que tenía)
     * @param antes     cómo estaba; nulo si no se llegó a llamar a la IA
     * @param despues   cómo queda (o quedaría, si se simula); nulo si no se llegó a aplicar
     */
    public record ResultadoRecalificacion(Long postulacionId, String resultado, String motivo,
                                          FotoPorCriterios antes, FotoPorCriterios despues) {
    }
}

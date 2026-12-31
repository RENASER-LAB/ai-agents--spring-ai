package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.FormatoDelInforme.limpio;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Criterio;
import com.renaser.ai.ai_engine.informe.service.FormatoDelInforme;
import com.renaser.ai.ai_engine.informe.service.MotivosDelInforme;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaCriterio;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaCriterioRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.CalificacionPorCriterio;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Las notas por criterio de una etapa que no tiene informe propio —la Simulación y la Validación—,
 * con la misma forma que en los informes por etapa.
 *
 * <p>⚠️ La tabla de notas es la misma para todas las etapas: {@link CalificacionPorCriterio} mira
 * solo los criterios de la rúbrica que se le da, y con la de otra etapa saldrían notas ajenas.
 */
final class NotasPorCriterio {

    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private NotasPorCriterio() {
    }

    static List<Criterio> de(Long postulacionId, String etapa, CalificacionPorCriterio porCriterio,
                             NotaCriterioRepository notas) {
        var rubrica = porCriterio.rubricaGlobalDe(etapa);
        if (rubrica.isEmpty()) {
            return List.of();
        }
        Map<Long, NotaCriterio> filas = notas.findByPostulacionId(postulacionId).stream()
                .collect(Collectors.toMap(NotaCriterio::getCriterioId, Function.identity(), (a, b) -> a));
        return porCriterio.verNotas(postulacionId, rubrica).stream().map(v -> {
            NotaCriterio fila = filas.get(v.criterioId());
            BigDecimal nota = v.puntaje() == null ? null : BigDecimal.valueOf(v.puntaje());
            BigDecimal maximo = v.puntosMaximos() == null ? null : BigDecimal.valueOf(v.puntosMaximos());
            boolean ajustada = fila != null && fila.getAjustadaPorUsuarioId() != null;
            String explicacion = FormatoDelInforme.sinMarca(v.explicacion());
            return new Criterio(v.nombre(), nota, maximo, FormatoDelInforme.nota(nota),
                    maximo == null || maximo.compareTo(CIEN) == 0 ? null : "/ " + FormatoDelInforme.nota(maximo),
                    FormatoDelInforme.porcentaje(nota, maximo == null ? CIEN : maximo),
                    nota == null ? null : MotivosDelInforme.quien(v.origen(), ajustada), ajustada,
                    ajustada ? limpio(fila.getMotivoAjuste()) : null, explicacion, explicacion, null,
                    nota == null ? "Falta calificarlo" : null);
        }).toList();
    }
}

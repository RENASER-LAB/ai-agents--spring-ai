package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.service.RedaccionDelInforme;

import java.math.BigDecimal;
import java.util.Comparator;

/**
 * Un resumen estable de lo que se compara: quiénes son, en qué lugar van, cuánto pesa cada etapa y
 * todas sus notas. Con la misma huella no se vuelve a pagar a la IA, y es también lo que decide si un
 * informe guardado sigue al día.
 *
 * <p>No cuentan los textos que llegan después de calificar —la línea del redactor, el seguimiento de
 * pendientes—: que lleguen no cambia la comparación.
 */
final class HuellaDeLaComparacion {

    private HuellaDeLaComparacion() {
    }

    static String de(Comparacion c) {
        StringBuilder s = new StringBuilder();
        for (EtapaComparada e : c.etapas()) {
            s.append(e.codigo()).append('=').append(simple(e.peso())).append('|');
        }
        for (Persona p : c.personas()) {
            s.append(p.postulacionId()).append('#').append(p.lugar()).append('=').append(simple(p.ponderada()));
            p.notas().forEach((etapa, nota) -> s.append(',').append(etapa).append(':').append(simple(nota)));
            s.append('|');
        }
        c.criterios().stream()
                .sorted(Comparator.comparing(CriterioComparado::etapa).thenComparing(CriterioComparado::clave))
                .forEach(x -> {
                    s.append(x.etapa()).append('.').append(x.clave());
                    x.notas().forEach((letra, n) -> s.append(',').append(letra).append(':').append(n.nota()));
                    s.append('|');
                });
        return RedaccionDelInforme.sha256(s.toString());
    }

    /** Sin ceros de más: 84 y 84,00 son la misma nota. */
    static String simple(BigDecimal valor) {
        return valor == null ? "" : valor.stripTrailingZeros().toPlainString();
    }
}

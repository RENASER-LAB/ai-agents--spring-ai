package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Enlace;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Informe;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PersonaVista;
import com.renaser.ai.ai_engine.informe.service.EtapaDelInforme;
import com.renaser.ai.ai_engine.informe.service.PdfDelInforme;
import com.renaser.ai.ai_engine.informe.service.ServicioInformes;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * El capítulo de cada persona en el PDF completo: sus enlaces y el detalle de sus etapas, que son los
 * mismos informes que ya se descargan sueltos, armados en este momento y sin lo que cada una pide ganar.
 */
@Component
@RequiredArgsConstructor
public class CapitulosDelInformeGeneral {

    private final ServicioInformes informes;
    private final PdfDelInforme pdf;

    /**
     * El detalle de una etapa.
     *
     * @param informe el PDF de su informe; nulo en las etapas que no tienen uno (Simulación y
     *                Validación), que van con sus notas por criterio
     */
    public record Detalle(String etapa, byte[] informe) {

        @Override
        public boolean equals(Object otro) {
            return otro instanceof Detalle d && Objects.equals(etapa, d.etapa) && Arrays.equals(informe, d.informe);
        }

        @Override
        public int hashCode() {
            return 31 * Objects.hashCode(etapa) + Arrays.hashCode(informe);
        }

        @Override
        public String toString() {
            return "Detalle[etapa=" + etapa + ", informe="
                    + (informe == null ? "ausente" : informe.length + " bytes") + "]";
        }
    }

    public record Capitulo(PersonaVista persona, List<Enlace> enlaces, List<Detalle> detalles) {
    }

    public List<Capitulo> de(ContextoUsuario quien, InformeGeneral informe) {
        return informe.personas().stream().map(p -> capitulo(quien, informe, p)).toList();
    }

    private Capitulo capitulo(ContextoUsuario quien, InformeGeneral informe, PersonaVista p) {
        List<Enlace> enlaces = List.of();
        List<Detalle> detalles = new ArrayList<>();
        for (int i = 0; i < informe.etapas().size(); i++) {
            EtapaVista etapa = informe.etapas().get(i);
            if (p.notas().get(i) == null) {
                continue;
            }
            EtapaDelInforme conInforme = ArmadoDeLaComparacion.conInforme(etapa.codigo(), informe.soloCv());
            if (conInforme == null) {
                detalles.add(new Detalle(etapa.codigo(), null));
                continue;
            }
            // Los enlaces de su capítulo salen del informe ya limpio, como el detalle.
            Optional<Informe> suyo = elInforme(quien, p.postulacionId(), conInforme).map(InformeSinPretension::de);
            if (suyo.isPresent()) {
                detalles.add(new Detalle(etapa.codigo(), pdf.generar(suyo.get())));
                enlaces = conInforme == EtapaDelInforme.CV ? suyo.get().enlaces() : enlaces;
            }
        }
        return new Capitulo(p, enlaces, detalles);
    }

    /** Vacío si esa etapa hoy no tiene informe: su nota se está volviendo a calcular, por ejemplo. */
    private Optional<Informe> elInforme(ContextoUsuario quien, Long postulacionId, EtapaDelInforme etapa) {
        try {
            return Optional.of(informes.informe(quien, postulacionId, etapa.name()));
        } catch (IllegalStateException todaviaNo) {
            return Optional.empty();
        }
    }
}

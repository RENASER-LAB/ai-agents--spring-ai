package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.ai.exception.ResourceNotFoundException;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.perfilintegral.service.DatosDeLaVacanteParaIa;
import com.renaser.ai.ai_engine.postulacion.service.impl.AnonimizadorCv;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.repository.VacanteRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Prepara lo que recibe el agente del informe general y comprueba lo que devuelve. */
@Component
@RequiredArgsConstructor
public class EscrituraDelInformeGeneral {

    private final VacanteRepository vacantes;
    private final DatosDeLaVacanteParaIa puestos;
    private final AnonimizadorCv anonimizador;

    /** Un encargo a la IA: los datos que lee y, con ellos mismos, la comprobación de su respuesta. */
    public static final class Encargo {

        private final Comparacion comparacion;
        private final DatosParaLaIa datos;

        private Encargo(Comparacion comparacion, DatosParaLaIa datos) {
            this.comparacion = comparacion;
            this.datos = datos;
        }

        /** Lo que viaja a la IA, sin nombres. */
        public Object insumo() {
            return datos.insumo();
        }

        /** Los textos que pasan la comprobación del código, a la espera de la segunda revisión; vacío si ninguno. */
        public Optional<BorradorDelInforme> comprobar(RespuestaDeLaIa respuesta) {
            return RevisionDeTextos.comprobar(comparacion, datos, respuesta);
        }
    }

    @Transactional(readOnly = true)
    public Encargo encargo(Long vacanteId, Comparacion comparacion) {
        Vacante vacante = vacantes.findById(vacanteId)
                .orElseThrow(() -> new ResourceNotFoundException("Vacante", "id", vacanteId));
        return new Encargo(comparacion, new DatosParaLaIa(comparacion, puestos.de(vacante), anonimizador));
    }
}

package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Textos;
import com.renaser.ai.ai_engine.informe.entity.InformeGeneralGuardado;
import com.renaser.ai.ai_engine.informe.entity.InformeGeneralPostulacion;
import com.renaser.ai.ai_engine.informe.repository.InformeGeneralPostulacionRepository;
import com.renaser.ai.ai_engine.informe.repository.InformeGeneralRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

/**
 * Las generaciones guardadas del informe general: abrir una, cerrarla con sus textos o con su fallo,
 * y borrar las de una persona. Todo lo que se guarda va sin nombres.
 */
@Component
@RequiredArgsConstructor
public class GuardadoDelInformeGeneral {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final InformeGeneralRepository informes;
    private final InformeGeneralPostulacionRepository personas;

    /**
     * Abre una generación. Corre en su propia transacción para que, si otra persona pulsó a la vez,
     * el índice de «una sola por vacante» frene solo esto.
     *
     * @param parada la anterior de la vacante, si se quedó a medias: se cierra antes de abrir otra
     * @throws org.springframework.dao.DataIntegrityViolationException si ya hay una escribiéndose
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public InformeGeneralGuardado abrir(InformeGeneralGuardado nuevo, Comparacion datos, InformeGeneralGuardado parada) {
        if (parada != null) {
            fallar(parada.getId(), "No terminó de escribirse.");
        }
        Instant ahora = Instant.now();
        nuevo.setEstado(InformeGeneralGuardado.ESCRIBIENDO);
        nuevo.setHuella(huella(datos));
        nuevo.setDatos(JSON.writeValueAsString(datos));
        nuevo.setDescartados(0);
        nuevo.setPedidoEn(ahora);
        nuevo.setCreadoEn(ahora);
        // Con flush: la anterior tiene que haber dejado de estar «escribiéndose» en la base.
        InformeGeneralGuardado abierto = informes.saveAndFlush(nuevo);
        personas.saveAll(datos.personas().stream().map(p -> deLaPersona(abierto.getId(), p)).toList());
        return abierto;
    }

    private static InformeGeneralPostulacion deLaPersona(Long informeId, Persona p) {
        return InformeGeneralPostulacion.builder().informeGeneralId(informeId)
                .postulacionId(p.postulacionId()).lugar(p.lugar()).build();
    }

    // ================================================================== leer

    /** La que se está escribiendo en la vacante. */
    @Transactional(readOnly = true)
    public Optional<InformeGeneralGuardado> enCurso(Long vacanteId) {
        return informes.findFirstByVacanteIdAndEstadoOrderByIdDesc(vacanteId, InformeGeneralGuardado.ESCRIBIENDO);
    }

    /** La última escrita de ese grupo con esos mismos datos: sus textos valen sin volver a pagar. */
    @Transactional(readOnly = true)
    public Optional<InformeGeneralGuardado> escritaCon(Long vacanteId, String clave, Comparacion datos) {
        return informes.findFirstByVacanteIdAndClavePersonasAndHuellaAndEstadoOrderByIdDesc(vacanteId, clave,
                huella(datos), InformeGeneralGuardado.GENERADO);
    }

    /** La última escrita de ese grupo o, si eran los primeros, la última que comparó a los de entonces. */
    @Transactional(readOnly = true)
    public Optional<InformeGeneralGuardado> ultimaEscrita(Long vacanteId, String clave, boolean losPrimeros) {
        Optional<InformeGeneralGuardado> suya = informes.findFirstByVacanteIdAndClavePersonasAndEstadoOrderByIdDesc(
                vacanteId, clave, InformeGeneralGuardado.GENERADO);
        return suya.isPresent() || !losPrimeros ? suya
                : informes.findFirstByVacanteIdAndEranLosPrimerosTrueAndEstadoOrderByIdDesc(vacanteId,
                        InformeGeneralGuardado.GENERADO);
    }

    /** El último intento con ese grupo, acabara como acabara. */
    @Transactional(readOnly = true)
    public Optional<InformeGeneralGuardado> ultimoIntento(Long vacanteId, String clave) {
        return informes.findFirstByVacanteIdAndClavePersonasOrderByIdDesc(vacanteId, clave);
    }

    // ================================================================== escribir

    /** La generación, si todavía se está escribiendo. Una cerrada o borrada ya no espera textos. */
    @Transactional(readOnly = true)
    public Optional<InformeGeneralGuardado> porEscribir(Long id) {
        return informes.findById(id).filter(i -> InformeGeneralGuardado.ESCRIBIENDO.equals(i.getEstado()));
    }

    /** Guarda los textos. No hace nada si mientras tanto se cerró o se borró. */
    @Transactional
    public void escribir(Long id, Textos textos, Long ejecucionIaId) {
        porEscribir(id).ifPresent(i -> {
            i.setEstado(InformeGeneralGuardado.GENERADO);
            i.setTextos(JSON.writeValueAsString(textos));
            i.setDescartados(textos.descartados());
            i.setEjecucionIaId(ejecucionIaId);
            i.setGeneradoEn(Instant.now());
            informes.save(i);
        });
    }

    /** Cierra una generación que no va a terminar. */
    @Transactional
    public void fallar(Long id, String motivo) {
        porEscribir(id).ifPresent(i -> {
            i.setEstado(InformeGeneralGuardado.FALLIDO);
            i.setMotivo(motivo);
            informes.saveAndFlush(i);
        });
    }

    /** Borra los informes generales donde aparece alguna de esas postulaciones. */
    @Transactional
    public int borrarLosDe(Collection<Long> postulaciones) {
        return postulaciones.isEmpty() ? 0 : informes.borrarLosDe(postulaciones);
    }

    // ================================================================== lo que se guarda

    /** El resumen de unos datos: ver {@link HuellaDeLaComparacion}. */
    public static String huella(Comparacion datos) {
        return HuellaDeLaComparacion.de(datos);
    }

    public static Comparacion datosDe(InformeGeneralGuardado i) {
        return JSON.readValue(i.getDatos(), Comparacion.class);
    }

    /** Nulo si todavía no se escribieron. */
    public static Textos textosDe(InformeGeneralGuardado i) {
        return i.getTextos() == null ? null : JSON.readValue(i.getTextos(), Textos.class);
    }
}

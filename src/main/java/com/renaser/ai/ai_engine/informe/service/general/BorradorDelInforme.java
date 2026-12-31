package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Textos;
import com.renaser.ai.ai_engine.informe.service.general.DatosParaLaIa.LugarInsumo;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Los textos de la IA que ya pasaron la comprobación del código ({@link RevisionDeTextos}) y esperan la
 * segunda revisión, que hace la IA. <b>Ninguno se guarda sin que esa revisión lo apruebe.</b>
 */
public final class BorradorDelInforme {

    /**
     * Un texto que se manda a revisar.
     *
     * @param id    dónde va en el informe: «A.linea», «A-B.porque»
     * @param sobre de quién y de qué habla, para quien lo lee suelto
     */
    record PorRevisar(String id, String sobre, String textoPorRevisar) {
    }

    /** Lo que viaja en la segunda llamada: el orden ya calculado y los textos, todo sin nombres. */
    record Insumo(List<LugarInsumo> orden, List<PorRevisar> textos) {
    }

    private final Comparacion comparacion;
    private final DatosParaLaIa datos;
    private final RespuestaDeLaIa respuesta;
    private final List<PorRevisar> porRevisar;

    BorradorDelInforme(Comparacion comparacion, DatosParaLaIa datos, RespuestaDeLaIa respuesta,
                       List<PorRevisar> porRevisar) {
        this.comparacion = comparacion;
        this.datos = datos;
        this.respuesta = respuesta;
        this.porRevisar = List.copyOf(porRevisar);
    }

    public Object insumo() {
        return new Insumo(datos.insumo().orden(), porRevisar);
    }

    List<PorRevisar> porRevisar() {
        return porRevisar;
    }

    /**
     * Los textos que se guardan: los aprobados y, en el lugar de los demás, la frase hecha con los datos.
     * Vacío si no se aprobó ninguno. Un veredicto sobre un texto que no se mandó a revisar no cuenta.
     */
    public Optional<Textos> aprobados(RevisionDeLaIa revision) {
        if (revision == null) {
            return Optional.empty();
        }
        Set<String> dichos = revision.aprobados();
        Set<String> aprobados = porRevisar.stream().map(PorRevisar::id).filter(dichos::contains)
                .collect(Collectors.toUnmodifiableSet());
        return RevisionDeTextos.conLosAprobados(comparacion, datos, respuesta, aprobados);
    }
}

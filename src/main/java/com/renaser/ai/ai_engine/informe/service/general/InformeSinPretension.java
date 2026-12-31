package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Anexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Bloque;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Criterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Detalle;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Enlace;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.EntregableAnexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Evaluado;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Experiencia;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Informe;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.PreguntaAnexo;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Punto;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Resumen;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * El informe de una etapa como va dentro del PDF completo: igual que suelto, salvo que donde alguien dice
 * lo que gana o pide ganar sale {@link #AVISO}, y que un celular o un correo escritos en cualquier texto
 * —la respuesta, la cita con que se calificó, una explicación, el perfil— van tapados. Tampoco va el enlace
 * que lleva uno de los dos en su dirección ({@link DireccionConContacto}).
 *
 * <p>Nada de eso va en los archivos del informe general. El PDF suelto de cada etapa y el visor de Informes
 * no pasan por aquí: no cambian.
 */
final class InformeSinPretension {

    static final String AVISO = "Lo que pide ganar no se muestra en este archivo.";
    /** El enlace firmado a su currículum: lo pone el sistema. */
    private static final String DEL_CV = "CV";

    private InformeSinPretension() {
    }

    static Informe de(Informe i) {
        // El correo de su cuenta viaja en estos datos, pero el PDF no lo escribe.
        return new Informe(i.etapa(), i.titulo(), i.empresa(), i.vacante(), i.postulacionId(), i.candidato(),
                i.correo(), i.generadoEn(), i.nota(), i.grupo(), i.datosClave(), i.recuentos(),
                experiencia(i.experiencia()), resumen(i.resumen()), evaluado(i.evaluado()),
                i.bloques().stream().map(InformeSinPretension::bloque).toList(), enlaces(i.enlaces()),
                i.detalleTitulo(),
                cadaUno(i.detalle(), InformeSinPretension::detalle),
                i.detallePie(), anexo(i.anexo()), sinContacto(i.aviso()), i.textosEnCamino(), i.nombreArchivo());
    }

    /** El texto sin correos ni celulares. */
    private static String sinContacto(String texto) {
        return texto == null ? null : SinNombres.sinCorreosNiCelulares(texto);
    }

    /** Los que se pueden abrir sin que su dirección diga un celular o un correo. */
    private static List<Enlace> enlaces(List<Enlace> enlaces) {
        return enlaces.stream()
                .filter(e -> DEL_CV.equals(e.tipo()) || !DireccionConContacto.lleva(e.url())).toList();
    }

    /** El texto, o el aviso si dice lo que pide ganar. */
    private static String oAviso(String texto) {
        return LoQuePideGanar.loDice(texto) ? AVISO : sinContacto(texto);
    }

    /** El texto, o nada: para lo que acompaña a algo que ya se entiende sin ello. */
    private static String oNada(String texto) {
        return LoQuePideGanar.loDice(texto) ? null : sinContacto(texto);
    }

    private static Experiencia experiencia(Experiencia e) {
        return e == null ? null : new Experiencia(sinContacto(e.total()), sinContacto(e.totalDetalle()),
                sinContacto(e.ultimoPuesto()), oNada(e.ultimoDetalle()), sinContacto(e.formacion()),
                cadaUno(e.habilidades(), InformeSinPretension::sinContacto), oAviso(e.perfil()));
    }

    private static Resumen resumen(Resumen r) {
        return r == null ? null : new Resumen(r.titulo(), oAviso(r.texto()));
    }

    private static Evaluado evaluado(Evaluado e) {
        List<Criterio> criterios = e == null ? List.of() : e.criterios().stream().map(c -> new Criterio(c.nombre(),
                c.nota(), c.maximo(), c.notaTexto(), c.maximoTexto(), c.porcentaje(), c.quien(), c.ajustada(),
                oAviso(c.motivoAjuste()), oAviso(c.texto()), oAviso(c.explicacion()), c.preguntas(),
                sinContacto(c.pendiente())))
                .toList();
        return e == null ? null : new Evaluado(e.titulo(), e.escala(), criterios, e.pie());
    }

    private static Bloque bloque(Bloque b) {
        return new Bloque(b.codigo(), b.titulo(), b.tono(), b.vacio(), b.puntos().stream()
                .map(p -> new Punto(oAviso(p.texto()), LoQuePideGanar.loDice(p.texto()) ? null : oNada(p.detalle()),
                        p.origen(), p.etiqueta(), p.grupo())).toList());
    }

    /** El porqué de la nota de una pregunta: su título es lo que se preguntó, y la cita, lo que respondió. */
    private static Detalle detalle(Detalle d) {
        String explicacion = loDice(d.titulo(), d.explicacion()) ? AVISO : sinContacto(d.explicacion());
        return new Detalle(d.numero(), sinContacto(d.titulo()), d.meta(), d.notaTexto(), d.ajustada(),
                oAviso(d.motivoAjuste()), explicacion,
                loDice(d.titulo(), d.evidencia()) ? null : sinContacto(d.evidencia()), d.senales(),
                sinContacto(d.pendiente()));
    }

    /** Si algo escrito sobre una pregunta dice lo que pide ganar, o si era justo lo que se preguntaba. */
    private static boolean loDice(String pregunta, String texto) {
        return texto != null && LoQuePideGanar.loDice(pregunta, texto);
    }

    private static Anexo anexo(Anexo a) {
        return a == null ? null : new Anexo(a.titulo(), a.subtitulo(), sinContacto(a.caso()),
                cadaUno(a.preguntas(), InformeSinPretension::pregunta), a.entregablesResumen(),
                cadaUno(a.entregables(), InformeSinPretension::entregable));
    }

    /** La misma lista con cada elemento limpio; nula si no la había. */
    private static <T> List<T> cadaUno(List<T> lista, UnaryOperator<T> limpio) {
        return lista == null ? null : lista.stream().map(limpio).toList();
    }

    /**
     * Su nombre puede ser el del archivo. El enlace firmado de un archivo no se toca; el que pegó la persona
     * se va si dice un celular o un correo, y el entregable sigue como entregado.
     */
    private static EntregableAnexo entregable(EntregableAnexo e) {
        boolean seAbre = e.archivoId() != null || !DireccionConContacto.lleva(e.url());
        return new EntregableAnexo(sinContacto(e.nombre()), sinContacto(e.detalle()), e.entregado(), e.archivoId(),
                seAbre ? e.url() : null);
    }

    /** La pregunta se queda, con su nota: lo que se cambia es lo que respondió. */
    private static PreguntaAnexo pregunta(PreguntaAnexo p) {
        String enunciado = sinContacto(p.enunciado());
        if (loDice(p.enunciado(), p.respuesta())) {
            return new PreguntaAnexo(p.numero(), enunciado, p.meta(), AVISO, null, null);
        }
        return new PreguntaAnexo(p.numero(), enunciado, p.meta(), sinContacto(p.respuesta()),
                oNada(p.loQueDemostro()), oNada(p.explicacion()));
    }
}

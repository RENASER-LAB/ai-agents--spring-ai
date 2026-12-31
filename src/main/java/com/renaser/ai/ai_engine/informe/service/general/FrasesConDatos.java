package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Duelo;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaComparada;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Pregunta;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Las frases del informe general que salen de los datos y no de la IA: el titular, la ventaja entre
 * dos personas seguidas, los avisos, y la frase que reemplaza a un texto de la IA que no pasó la
 * comprobación. Van sin nombres («Postulante A»), como todo lo que se guarda.
 */
public final class FrasesConDatos {

    /** Con tres puntos o menos entre dos seguidas, van casi empatadas. */
    static final BigDecimal CASI_EMPATADOS = BigDecimal.valueOf(3);
    static final int DOS_PREGUNTAS = 2;

    private FrasesConDatos() {
    }

    /** @param parejos si van casi empatadas */
    public record Ventaja(String texto, boolean parejos) {
    }

    public static String nombre(Persona p) {
        return SinNombres.POSTULANTE + p.letra();
    }

    // ================================================================== el titular y la ventaja

    /** Quién va primero y con qué ventaja, sin fingir una que no hay. */
    public static String titular(Comparacion c) {
        Persona a = c.personas().get(0);
        Persona b = c.personas().get(1);
        String va = nombre(a) + " va en primer lugar";
        if (a.hechas() != b.hechas()) {
            return b.hechas() < a.hechas() && !b.faltan().isEmpty()
                    ? va + ". A " + nombre(b) + " " + leFalta(b, c) : va;
        }
        BigDecimal d = diferencia(a, b);
        if (d == null || d.signum() < 0) {
            return va;
        }
        if (d.signum() == 0) {
            return nombre(a) + " y " + nombre(b) + " tienen la misma nota";
        }
        String conPuntos = va + ", con " + puntos(d) + " sobre " + nombre(b);
        return c.personas().size() > 2 && todosParejos(c) ? "Van muy parejos: " + conPuntos : conPuntos;
    }

    private static boolean todosParejos(Comparacion c) {
        for (int i = 1; i < c.personas().size(); i++) {
            if (!ventaja(c.personas().get(i - 1), c.personas().get(i), c).parejos()) {
                return false;
            }
        }
        return true;
    }

    /** Qué tan clara es la ventaja de una persona sobre la que le sigue. */
    public static Ventaja ventaja(Persona a, Persona b, Comparacion c) {
        if (a.hechas() != b.hechas()) {
            return new Ventaja(b.hechas() < a.hechas() && !b.faltan().isEmpty()
                    ? "A " + nombre(b) + " " + leFalta(b, c) + "; su lugar puede cambiar"
                    : nombre(b) + " tiene más etapas calificadas", false);
        }
        BigDecimal d = diferencia(a, b);
        if (d == null) {
            return new Ventaja("En el orden del ranking", false);
        }
        if (d.signum() < 0) {
            // Pasa entre quienes van en el orden del ranking, que mira antes el grupo de prioridad.
            return new Ventaja(nombre(b) + " tiene " + puntos(d.negate())
                    + " más, pero va después en el ranking", false);
        }
        boolean parejos = d.compareTo(CASI_EMPATADOS) <= 0;
        return new Ventaja((parejos ? "Casi empatados · " : "") + puntos(d), parejos);
    }

    /** Cómo va una persona respecto a la que tiene justo delante. */
    public static String frente(Persona a, Persona b, Comparacion c) {
        BigDecimal d = a.hechas() == b.hechas() ? diferencia(a, b) : null;
        if (d == null || d.signum() < 0) {
            return ventaja(a, b, c).texto();
        }
        return ventaja(a, b, c).parejos() ? "Casi empata con " + nombre(a) + ", a " + puntos(d)
                : "A " + puntos(d) + " de " + nombre(a);
    }

    /** Lo que cambia la lectura: a quién le falta una etapa que otra persona del grupo sí tiene. */
    public static List<String> avisos(Comparacion c) {
        int masHechas = c.personas().stream().mapToInt(Persona::hechas).max().orElse(0);
        return c.personas().stream()
                .filter(p -> p.hechas() < masHechas && !p.faltan().isEmpty())
                .map(p -> "A " + nombre(p) + " " + leFalta(p, c) + "; su lugar puede cambiar")
                .toList();
    }

    static String leFalta(Persona p, Comparacion c) {
        Map<String, String> nombres = new LinkedHashMap<>();
        for (EtapaComparada e : c.etapas()) {
            nombres.put(e.codigo(), e.nombre());
        }
        return EtapasDelInformeGeneral.leFalta(p.faltan(), c.soloCv(), nombres);
    }

    // ================================================================== lo que reemplaza a la IA

    /** Lo más fuerte y la principal duda, con lo que ya estaba guardado. Nulo si no hay ninguna. */
    static String linea(Persona p) {
        List<String> partes = new ArrayList<>();
        if (p.masFuerte() != null) {
            partes.add("Lo más fuerte: " + conPunto(p.masFuerte()));
        }
        if (p.masRiesgoso() != null) {
            partes.add("La principal duda: " + conPunto(p.masRiesgoso()));
        }
        return partes.isEmpty() ? null : String.join(" ", partes);
    }

    /** Por qué va primero, con las notas: lo mismo que se diría frente al segundo. */
    static String porQueVaPrimero(Comparacion c) {
        Duelo d = duelo(c.personas().get(0), c.personas().get(1), c);
        return d.porque() + " " + d.mejorDelOtro();
    }

    static Duelo duelo(Persona a, Persona b, Comparacion c) {
        List<CriterioComparado> comunes = c.criterios().stream()
                .filter(x -> x.notas().containsKey(a.letra()) && x.notas().containsKey(b.letra()))
                .sorted(Comparator.comparing((CriterioComparado x) -> aFavor(x, a, b)).reversed())
                .toList();
        CriterioComparado deA = comunes.isEmpty() ? null : comunes.getFirst();
        CriterioComparado deB = comunes.isEmpty() ? null : comunes.getLast();
        String porque;
        if (a.hechas() != b.hechas()) {
            porque = nombre(a) + " tiene " + etapas(a.hechas()) + " y " + nombre(b) + ", " + b.hechas() + ".";
        } else if (a.ponderada() == null || b.ponderada() == null) {
            porque = nombre(a) + " va antes en el ranking de la vacante.";
        } else {
            porque = nombre(a) + " tiene " + unDecimal(a.ponderada()) + " y " + nombre(b) + ", "
                    + unDecimal(b.ponderada()) + ".";
        }
        if (deA != null && aFavor(deA, a, b) > 0) {
            porque += " Su mayor ventaja está en «" + deA.nombre() + "».";
        }
        String mejor = deB != null && aFavor(deB, a, b) < 0
                ? nombre(b) + " tiene mejor nota en «" + deB.nombre() + "»: "
                        + deB.notas().get(b.letra()).porcentaje() + " frente a "
                        + deB.notas().get(a.letra()).porcentaje() + "."
                : "No hay un criterio en el que " + nombre(b) + " tenga mejor nota.";
        String cambiaria = b.faltan().isEmpty()
                ? "Que " + nombre(b) + " aclare lo que tiene por verificar."
                : "Lo que saque " + nombre(b) + " en lo que todavía le falta.";
        return new Duelo(a.letra(), b.letra(), porque, mejor, cambiaria);
    }

    private static int aFavor(CriterioComparado x, Persona a, Persona b) {
        return x.notas().get(a.letra()).porcentaje() - x.notas().get(b.letra()).porcentaje();
    }

    /** Las dos preguntas para todos, sobre los criterios donde más se diferencian. */
    static List<Pregunta> paraTodos(Comparacion c) {
        List<Pregunta> salida = new ArrayList<>();
        List<CriterioComparado> porDiferencia = c.criterios().stream()
                .filter(x -> x.diferencia() > 0)
                .sorted(Comparator.comparing(CriterioComparado::diferencia).reversed())
                .toList();
        for (CriterioComparado x : porDiferencia) {
            if (salida.size() == DOS_PREGUNTAS) {
                break;
            }
            salida.add(new Pregunta("Cuéntame un caso de tu trabajo que muestre tu nivel en «" + x.nombre() + "».",
                    "Es uno de los criterios donde más se diferencian: " + x.diferencia()
                            + " puntos entre la nota más alta y la más baja.",
                    "Un caso propio: qué pasaba, qué hizo y qué resultado tuvo."));
        }
        return salida;
    }

    /** Las preguntas de una persona, sobre lo que quedó por verificar y sus riesgos. */
    static List<Pregunta> porPersona(Persona p, int cuantas) {
        List<PuntoComparado> dudas = new ArrayList<>(p.criticos());
        dudas.addAll(p.porVerificar());
        dudas.addAll(p.fortalecer());
        List<Pregunta> salida = new ArrayList<>();
        for (PuntoComparado duda : dudas) {
            if (salida.size() == cuantas) {
                break;
            }
            boolean yaTrae = duda.detalle() != null && duda.detalle().strip().endsWith("?");
            salida.add(new Pregunta(yaTrae ? duda.detalle().strip()
                    : "¿Puedes contarme un caso concreto sobre este punto?", conPunto(duda.texto()),
                    "Un hecho concreto que se pueda comprobar."));
        }
        return salida;
    }

    // ================================================================== las cifras

    /**
     * Los puntos entre dos ponderadas, restadas ya redondeadas a un decimal: la cuenta tiene que
     * cuadrar con lo que se ve. Nula si alguna no la tiene.
     */
    static BigDecimal diferencia(Persona a, Persona b) {
        if (a.ponderada() == null || b.ponderada() == null) {
            return null;
        }
        return redonda(a.ponderada()).subtract(redonda(b.ponderada()));
    }

    private static BigDecimal redonda(BigDecimal nota) {
        return nota.setScale(1, RoundingMode.HALF_UP);
    }

    /** «86,1». */
    public static String unDecimal(BigDecimal nota) {
        return conComa(redonda(nota).toPlainString());
    }

    /** «17.5» → «17,5»: en el informe general todas las cifras se escriben igual. */
    static String conComa(String nota) {
        return nota == null ? null : nota.replace('.', ',');
    }

    /** «2,3 puntos», «8 puntos», «1 punto». */
    static String puntos(BigDecimal d) {
        String texto = redonda(d).stripTrailingZeros().toPlainString();
        return "1".equals(texto) ? "1 punto" : conComa(texto) + " puntos";
    }

    private static String etapas(int cuantas) {
        return cuantas == 1 ? "1 etapa calificada" : cuantas + " etapas calificadas";
    }

    /** La frase acabada en punto, si no acababa ya en algún signo. */
    static String conPunto(String texto) {
        String limpio = texto.strip();
        return limpio.isEmpty() || ".?!»".indexOf(limpio.charAt(limpio.length() - 1)) >= 0 ? limpio : limpio + ".";
    }
}

package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.service.FormatoDelInforme;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Qué cambió desde que se escribió un informe general, dicho para quien lo lee: «La prueba de Ana
 * pasó de 84 a 79.» Vacío si sigue al día.
 */
public final class CambiosDelInforme {

    private final Comparacion antes;
    private final Comparacion ahora;
    private final Function<Long, String> nombre;
    private final List<String> cambios = new ArrayList<>();

    /**
     * @param antes  lo que se guardó
     * @param ahora  lo mismo con los datos de hoy, de quienes siguen en el proceso
     * @param nombre el nombre corto de una postulación
     */
    private CambiosDelInforme(Comparacion antes, Comparacion ahora, Function<Long, String> nombre) {
        this.antes = antes;
        this.ahora = ahora;
        this.nombre = nombre;
    }

    /**
     * @param ahora    nula si de aquel grupo quedan menos de dos en el proceso
     * @param primeros los primeros de la vacante hoy, si el informe era de los primeros; nulo si no
     * @param siguen   quiénes de aquel grupo siguen en el proceso
     */
    public static List<String> entre(Comparacion antes, Comparacion ahora, List<Long> primeros, Set<Long> siguen,
                              Function<Long, String> nombre) {
        CambiosDelInforme c = new CambiosDelInforme(antes, ahora, nombre);
        c.yaNoSiguen(siguen);
        if (primeros != null) {
            c.otrosPrimeros(primeros, siguen);
        }
        if (ahora != null) {
            c.pesos();
            Map<Long, Persona> hoy = ahora.personas().stream()
                    .collect(Collectors.toMap(Persona::postulacionId, Function.identity()));
            for (Persona p : antes.personas()) {
                if (hoy.containsKey(p.postulacionId())) {
                    c.notas(p, hoy.get(p.postulacionId()));
                }
            }
            c.orden(primeros == null, hoy);
        }
        return c.cambios;
    }

    private void yaNoSiguen(Set<Long> siguen) {
        antes.personas().stream().map(Persona::postulacionId).filter(id -> !siguen.contains(id))
                .forEach(id -> cambios.add(nombre.apply(id) + " ya no continúa en el proceso."));
    }

    private void otrosPrimeros(List<Long> primeros, Set<Long> siguen) {
        List<Long> eran = antes.personas().stream().map(Persona::postulacionId).toList();
        List<String> entran = primeros.stream().filter(id -> !eran.contains(id)).map(nombre).toList();
        List<String> salen = eran.stream().filter(id -> !primeros.contains(id) && siguen.contains(id))
                .map(nombre).toList();
        if (entran.isEmpty() && salen.isEmpty()) {
            return;
        }
        String losPrimeros = "los " + primeros.size() + " primeros";
        if (entran.isEmpty()) {
            cambios.add(juntos(salen) + (salen.size() == 1 ? " ya no está" : " ya no están") + " entre "
                    + losPrimeros + ".");
        } else {
            cambios.add("Ahora " + juntos(entran) + (entran.size() == 1 ? " está" : " están") + " entre "
                    + losPrimeros + (salen.isEmpty() ? "." : ", y " + juntos(salen) + " no."));
        }
    }

    private void pesos() {
        if (!pesosDe(antes).equals(pesosDe(ahora))) {
            cambios.add("Cambió cuánto pesa cada etapa en la vacante.");
        }
    }

    private static Map<String, String> pesosDe(Comparacion c) {
        Map<String, String> salida = new LinkedHashMap<>();
        c.etapas().stream().filter(e -> e.peso() != null)
                .forEach(e -> salida.put(e.codigo(), HuellaDeLaComparacion.simple(e.peso())));
        return salida;
    }

    // ================================================================== las notas

    private void notas(Persona antesP, Persona ahoraP) {
        Map<String, String> etapas = new LinkedHashMap<>();
        antes.etapas().forEach(e -> etapas.put(e.codigo(), e.nombre()));
        ahora.etapas().forEach(e -> etapas.put(e.codigo(), e.nombre()));
        for (Map.Entry<String, String> e : etapas.entrySet()) {
            String codigo = e.getKey();
            BigDecimal vieja = antesP.notas().get(codigo);
            BigDecimal nueva = ahoraP.notas().get(codigo);
            if (!HuellaDeLaComparacion.simple(vieja).equals(HuellaDeLaComparacion.simple(nueva))) {
                cambios.add(deLaEtapa(EtapasDelInformeGeneral.conArticulo(codigo, antes.soloCv(), e.getValue()),
                        nombre.apply(antesP.postulacionId()), vieja, nueva));
            } else {
                criterios(codigo, antesP, ahoraP);
            }
        }
    }

    private static String deLaEtapa(String etapa, String quien, BigDecimal vieja, BigDecimal nueva) {
        if (vieja == null) {
            return quien + " ya tiene nota en " + etapa + ": " + FormatoDelInforme.notaRedonda(nueva) + ".";
        }
        String deQuien = Character.toUpperCase(etapa.charAt(0)) + etapa.substring(1) + " de " + quien;
        if (nueva == null) {
            return deQuien + " ya no tiene nota.";
        }
        boolean seVe = !FormatoDelInforme.notaRedonda(vieja).equals(FormatoDelInforme.notaRedonda(nueva));
        Function<BigDecimal, String> escrita = seVe ? FormatoDelInforme::notaRedonda
                : nota -> FrasesConDatos.conComa(FormatoDelInforme.nota(nota));
        return deQuien + " pasó de " + escrita.apply(vieja) + " a " + escrita.apply(nueva) + ".";
    }

    /** Un criterio que cambió sin mover la nota de su etapa. */
    private void criterios(String etapa, Persona antesP, Persona ahoraP) {
        Map<String, NotaDeCriterio> viejas = criteriosDe(antes, etapa, antesP.letra());
        Map<String, NotaDeCriterio> nuevas = criteriosDe(ahora, etapa, ahoraP.letra());
        Set<String> todos = new LinkedHashSet<>(viejas.keySet());
        todos.addAll(nuevas.keySet());
        for (String criterio : todos) {
            NotaDeCriterio vieja = viejas.get(criterio);
            NotaDeCriterio nueva = nuevas.get(criterio);
            if (vieja != null && nueva != null && !vieja.nota().equals(nueva.nota())) {
                cambios.add("La nota de " + nombre.apply(antesP.postulacionId()) + " en «" + criterio
                        + "» pasó de " + vieja.nota() + " a " + nueva.nota() + ".");
            } else if (vieja == null || nueva == null) {
                cambios.add("Cambió «" + criterio + "» de " + nombre.apply(antesP.postulacionId()) + ".");
            }
        }
    }

    private static Map<String, NotaDeCriterio> criteriosDe(Comparacion c, String etapa, String letra) {
        Map<String, NotaDeCriterio> salida = new LinkedHashMap<>();
        for (CriterioComparado x : c.criterios()) {
            if (x.etapa().equals(etapa) && x.notas().containsKey(letra)) {
                salida.put(x.nombre(), x.notas().get(letra));
            }
        }
        return salida;
    }

    // ================================================================== el orden

    private void orden(boolean conLugares, Map<Long, Persona> hoy) {
        List<Persona> siguen = antes.personas().stream().filter(p -> hoy.containsKey(p.postulacionId())).toList();
        for (int i = 1; i < siguen.size(); i++) {
            Persona a = siguen.get(i - 1);
            Persona b = siguen.get(i);
            if (hoy.get(b.postulacionId()).lugar() < hoy.get(a.postulacionId()).lugar()) {
                cambios.add("Ahora " + nombre.apply(b.postulacionId()) + " va antes que "
                        + nombre.apply(a.postulacionId()) + ".");
            }
        }
        if (!conLugares) {
            return;
        }
        for (Persona p : siguen) {
            int nuevo = hoy.get(p.postulacionId()).lugar();
            if (nuevo != p.lugar()) {
                cambios.add(nombre.apply(p.postulacionId()) + " pasó del " + p.lugar() + ".º al " + nuevo
                        + ".º lugar.");
            }
        }
    }

    private static String juntos(List<String> nombres) {
        return nombres.size() < 2 ? String.join("", nombres)
                : String.join(", ", nombres.subList(0, nombres.size() - 1)) + " y " + nombres.getLast();
    }
}

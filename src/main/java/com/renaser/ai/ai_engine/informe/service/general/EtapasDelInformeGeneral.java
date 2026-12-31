package com.renaser.ai.ai_engine.informe.service.general;

import java.util.List;
import java.util.Map;

/** Cómo se llama cada etapa en el informe general y cómo se dice que falta. */
public final class EtapasDelInformeGeneral {

    /** El CV no es una etapa del recorrido: su nota ya va dentro del Perfil Integral. */
    public static final String CV = "CV";
    public static final String PERFIL = "PERFIL_INTEGRAL";
    public static final String PRUEBA = "PRUEBA_PUESTO";
    public static final String SIMULACION = "SIMULACION";
    public static final String VALIDACION = "VALIDACION";
    /** La decisión no lleva nota: no se compara. */
    static final String DECISION = "DECISION";

    private record Nombres(String nombre, String corto, String conArticulo) {
    }

    private static final Map<String, Nombres> CONOCIDAS = Map.of(
            CV, new Nombres("CV", "CV", "el CV"),
            PERFIL, new Nombres("Perfil Integral", "Perfil", "el Perfil Integral"),
            PRUEBA, new Nombres("Prueba del puesto", "Prueba", "la prueba"),
            SIMULACION, new Nombres("Simulación", "Simul.", "la Simulación"),
            VALIDACION, new Nombres("Validación", "Valid.", "la Validación"));

    private EtapasDelInformeGeneral() {
    }

    /**
     * El nombre de la etapa.
     *
     * @param soloCv    si el Perfil Integral de la vacante es solo el CV: entonces se llama «CV»
     * @param delPanel  el nombre del catálogo, para una etapa que se agregue después
     */
    public static String nombre(String codigo, boolean soloCv, String delPanel) {
        Nombres n = CONOCIDAS.get(efectiva(codigo, soloCv));
        if (n != null) {
            return n.nombre();
        }
        return delPanel == null || delPanel.isBlank() ? codigo : delPanel;
    }

    /** «Prueba», «Simul.»: para la barra de cada etapa. */
    public static String corto(String codigo, boolean soloCv, String nombre) {
        Nombres n = CONOCIDAS.get(efectiva(codigo, soloCv));
        return n == null ? nombre : n.corto();
    }

    /** «la prueba», «el Perfil Integral»: para decir que falta o que cambió. */
    public static String conArticulo(String codigo, boolean soloCv, String nombre) {
        Nombres n = CONOCIDAS.get(efectiva(codigo, soloCv));
        return n == null ? "la etapa " + nombre : n.conArticulo();
    }

    /** «le falta la prueba», «le faltan 2 etapas». */
    static String leFalta(List<String> faltan, boolean soloCv, Map<String, String> nombres) {
        if (faltan.size() == 1) {
            String codigo = faltan.getFirst();
            return "le falta " + conArticulo(codigo, soloCv, nombres.getOrDefault(codigo, codigo));
        }
        return "le faltan " + faltan.size() + " etapas";
    }

    /** Lo mismo como frase suelta: «Le falta la prueba». */
    public static String leFaltaEntero(List<String> faltan, boolean soloCv, Map<String, String> nombres) {
        String texto = leFalta(faltan, soloCv, nombres);
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    private static String efectiva(String codigo, boolean soloCv) {
        return soloCv && PERFIL.equals(codigo) ? CV : codigo;
    }
}

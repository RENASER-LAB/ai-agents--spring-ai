package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Orden;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Puesto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Quiénes se comparan en el informe general: los primeros de la vacante o los que alguien eligió.
 *
 * <p>Cuentan los postulantes con alguna nota que siguen en el proceso. Quien ya terminó con «No
 * continúa» o tiene la postulación cerrada no entra ni ocupa lugar.
 */
public final class ElegidosDeLaVacante {

    public static final int MAXIMO = 5;
    public static final int MINIMO = 2;
    public static final String NO_ESTAN = "Alguna de las personas elegidas no está calificada en esta vacante "
            + "o ya no continúa en el proceso.";

    static final String HAY_VACIAS = "Una de las personas elegidas viene vacía.";

    /** Los dos finales que sacan a alguien de la comparación. Quien fue contratado sí se compara. */
    static final Set<String> YA_NO_SIGUEN = Set.of("NO_CONTINUA", "CERRADA");

    private ElegidosDeLaVacante() {
    }

    /** Un postulante calificado que sigue en el proceso, con su puesto en la vacante. */
    public record Calificado(Puesto puesto, int lugar) {

        public Long id() {
            return puesto.fila().postulacionId();
        }
    }

    /** Uno de los que se comparan, con la letra de su sitio en el grupo. */
    public record Elegido(String letra, Puesto puesto, int lugar) {

        public Long id() {
            return puesto.fila().postulacionId();
        }
    }

    /**
     * @param pesos cuánto pesa cada etapa que cuenta en la vacante, sin repartir
     */
    public record Elegidos(List<Elegido> lista, Map<String, BigDecimal> pesos, int calificados) {

        public List<Long> ids() {
            return lista.stream().map(Elegido::id).toList();
        }

        public <T> Map<String, T> porLetra(Function<Elegido, T> dato) {
            Map<String, T> salida = new LinkedHashMap<>();
            lista.forEach(e -> salida.put(e.letra(), dato.apply(e)));
            return salida;
        }

        public String clave() {
            return claveDe(ids());
        }
    }

    /** Si una postulación en ese estado sigue en el proceso. */
    public static boolean sigue(String estado) {
        return !YA_NO_SIGUEN.contains(estado);
    }

    /** Identifica a un grupo, sea cual sea su orden. */
    public static String claveDe(Collection<Long> ids) {
        return ids.stream().distinct().sorted().map(String::valueOf).collect(Collectors.joining("-"));
    }

    /** Los calificados que siguen, en su orden y numerados. */
    public static List<Calificado> calificados(Orden orden) {
        List<Calificado> salida = new ArrayList<>();
        for (Puesto p : orden.filas()) {
            if (p.hechas() > 0 && sigue(p.fila().estado())) {
                salida.add(new Calificado(p, salida.size() + 1));
            }
        }
        return salida;
    }

    /** Los primeros de la vacante: cinco, o los que haya. */
    public static Elegidos primeros(Orden orden) {
        List<Calificado> todos = calificados(orden);
        return elegidos(todos.subList(0, Math.min(MAXIMO, todos.size())), orden, todos.size());
    }

    /** @throws IllegalArgumentException si son menos de dos, más de cinco, o alguna viene vacía */
    public static void exigirCuantos(Collection<Long> ids) {
        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(HAY_VACIAS);
        }
        long cuantos = ids.stream().distinct().count();
        if (cuantos < MINIMO || cuantos > MAXIMO) {
            throw new IllegalArgumentException("El informe general compara de " + MINIMO + " a " + MAXIMO
                    + " postulantes, y se pidieron " + cuantos + ".");
        }
    }

    /**
     * Las personas pedidas, en el orden de la vacante.
     *
     * @throws IllegalArgumentException si son menos de dos, más de cinco, o alguna no es un
     *                                  postulante calificado que siga en esta vacante
     */
    public static Elegidos estos(Orden orden, List<Long> ids) {
        exigirCuantos(ids);
        Set<Long> pedidos = Set.copyOf(ids);
        List<Calificado> todos = calificados(orden);
        List<Calificado> suyos = todos.stream().filter(c -> pedidos.contains(c.id())).toList();
        if (suyos.size() < pedidos.size()) {
            throw new IllegalArgumentException(NO_ESTAN);
        }
        return elegidos(suyos, orden, todos.size());
    }

    private static Elegidos elegidos(List<Calificado> suyos, Orden orden, int calificados) {
        List<Elegido> lista = new ArrayList<>();
        for (Calificado c : suyos) {
            lista.add(new Elegido(String.valueOf((char) ('A' + lista.size())), c.puesto(), c.lugar()));
        }
        return new Elegidos(lista, orden.pesos(), calificados);
    }
}

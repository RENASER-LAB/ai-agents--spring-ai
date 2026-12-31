package com.renaser.ai.ai_engine.informe.service.general;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lo que devuelve la segunda llamada del informe general, tal cual: un veredicto por texto revisado.
 *
 * <p>Cada veredicto se lee suelto y a mano: uno que no se entiende deja fuera <b>su</b> texto, no los
 * demás.
 */
public record RevisionDeLaIa(List<Object> veredictos) {

    /** Lo que se pregunta de cada texto. Solo «no» en las tres lo aprueba. */
    private static final List<String> SE_PREGUNTA = List.of("contradiceElOrden", "recomiendaODescarta",
            "datoPersonal");

    /**
     * Los identificadores de los textos aprobados expresamente. Un «sí», un «duda», una respuesta que
     * falta u otra cosa cualquiera no aprueban; dos veredictos para el mismo texto, tampoco.
     */
    Set<String> aprobados() {
        Map<String, Boolean> porTexto = new HashMap<>();
        for (Object veredicto : veredictos == null ? List.of() : veredictos) {
            if (veredicto instanceof Map<?, ?> suyo && suyo.get("id") instanceof String id) {
                porTexto.merge(id.strip(), aprueba(suyo), (uno, otro) -> false);
            }
        }
        return porTexto.entrySet().stream().filter(Map.Entry::getValue).map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static boolean aprueba(Map<?, ?> veredicto) {
        return SE_PREGUNTA.stream()
                .allMatch(p -> veredicto.get(p) instanceof String dice && "no".equalsIgnoreCase(dice.strip()));
    }
}

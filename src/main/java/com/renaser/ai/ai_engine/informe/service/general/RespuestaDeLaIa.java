package com.renaser.ai.ai_engine.informe.service.general;

import java.util.List;
import java.util.Map;

/**
 * Lo que devuelve el agente del informe general, tal cual y sin comprobar.
 *
 * @param postulantes por letra («A»)
 */
public record RespuestaDeLaIa(TextoIa porQueVaPrimero, Map<String, PostulanteIa> postulantes,
                              List<DueloIa> frenteAlSiguiente, List<PrioridadIa> prioridades,
                              List<PreguntaIa> preguntasParaTodos) {

    /** @param basadoEn los identificadores de los datos que usó */
    public record TextoIa(String texto, List<String> basadoEn) {
    }

    public record PostulanteIa(TextoIa linea, List<PreguntaIa> preguntas) {
    }

    public record DueloIa(String va, String sigue, String porque, String mejorDelOtro, String cambiaria,
                          List<String> basadoEn) {
    }

    public record PrioridadIa(String necesitas, String quien, String motivo, List<String> basadoEn) {
    }

    /** @param basadoEn nulo en las preguntas para todos, que no son de nadie */
    public record PreguntaIa(String pregunta, String aclara, String buenaRespuesta, List<String> basadoEn) {
    }
}

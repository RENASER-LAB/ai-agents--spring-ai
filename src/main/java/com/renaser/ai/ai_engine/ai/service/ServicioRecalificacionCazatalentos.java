package com.renaser.ai.ai_engine.ai.service;

import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ListaCazatalentos;
import com.renaser.ai.ai_engine.ai.dto.DtosRecalificacionCazatalentos.ResultadoRecalificacion;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;

import java.util.Set;

/**
 * Volver a calificar las respuestas abiertas de los bancos CAZATALENTOS (método CRITERIOS) con el
 * formato vigente, el de C1 sin fecha ni lugar (08/12/2026). Es un comando de administración, como
 * la recalificación por la fecha: lo pide la plataforma con {@code scripts/recalificar-cazatalentos.py}.
 *
 * <p><b>A quién.</b> Lo que dice {@code PuenteCalificacionIa#candidatasPorCriterios}: en curso, en
 * vacantes abiertas que rinden el banco de su nivel y donde no se contrató a nadie, con la evaluación
 * entregada y ya calificada. Las vacantes cerradas quedan como historia.
 *
 * <p><b>Persona a persona y en la misma petición</b>, no por la cola: así la simulación puede
 * enseñar el «después» sin escribirlo. Una llamada al modelo por persona (unos 45 s).
 *
 * <p><b>Nadie cambia de etapa</b>, ni por el pase automático: se guardan las notas, la nota del
 * Perfil Integral y el grupo, y nada más. Lo ajustado a mano no se pisa.
 *
 * <p><b>Idempotente.</b> Quien ya se calificó con el formato vigente sale {@code AL_DIA} sin llamar
 * a la IA; quien falló conserva lo que tenía y vuelve a salir para reintentarse.
 */
public interface ServicioRecalificacionCazatalentos {

    /** El modo de prueba sin IA: la lista, en qué está cada uno y las llamadas que costaría. */
    ListaCazatalentos candidatas(ContextoUsuario quien, Set<Long> soloVacantes);

    /**
     * Recalifica a una persona: llama a la IA con el formato vigente y aplica el resultado. Con
     * {@code simular} la cuenta se hace igual y se deshace entera: solo queda escrita la llamada en
     * la bitácora de la IA ({@code trabajo_ia} y {@code ejecucion_ia}, RF-146), que cuenta para el
     * tope mensual.
     */
    ResultadoRecalificacion recalificar(ContextoUsuario quien, Long postulacionId, boolean simular);
}

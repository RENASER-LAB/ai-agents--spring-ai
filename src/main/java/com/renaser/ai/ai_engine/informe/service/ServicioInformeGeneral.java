package com.renaser.ai.ai_engine.informe.service;

import com.renaser.ai.ai_engine.informe.dto.DtosInforme.ArchivoArmado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EntradaAlInforme;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;

import java.util.List;

/**
 * El informe general de una vacante: de 2 a 5 postulantes comparados, con los 5 primeros de partida.
 *
 * <p>Pide los cuatro permisos de lo que enseña —el ranking y los tres informes—: sin alguno, 403; una
 * vacante de otra empresa o fuera del alcance, 404.
 *
 * <p><b>Verlo no escribe nada ni usa la IA</b>, tampoco al cambiar de personas. Solo {@link #generar}
 * gasta, y solo si los datos de esas personas no tienen ya sus textos.
 */
public interface ServicioInformeGeneral {

    /** Lo que decide el botón de entrada: si quien pregunta puede abrirlo y si hay a quién comparar. */
    EntradaAlInforme entrada(ContextoUsuario quien, Long vacanteId);

    /**
     * El informe de esas personas: el guardado, si lo hay, o la comparación de hoy sin textos.
     *
     * @param personas las postulaciones, de 2 a 5; vacío o nulo, las primeras de la vacante
     */
    InformeGeneral ver(ContextoUsuario quien, Long vacanteId, List<Long> personas);

    /**
     * Pide a la IA los textos de esas personas. Si ya están escritos con los mismos datos, los
     * devuelve sin gastar; si en la vacante ya se está escribiendo uno, devuelve ese.
     *
     * @throws IllegalStateException si la IA está apagada o la empresa no tiene cupo, con el motivo
     */
    InformeGeneral generar(ContextoUsuario quien, Long vacanteId, List<Long> personas);

    /**
     * El PDF de un informe ya generado. No se guarda.
     *
     * @param completo con el capítulo de cada persona; si no, solo la comparación
     */
    ArchivoArmado pdf(ContextoUsuario quien, Long vacanteId, List<Long> personas, boolean completo);
}

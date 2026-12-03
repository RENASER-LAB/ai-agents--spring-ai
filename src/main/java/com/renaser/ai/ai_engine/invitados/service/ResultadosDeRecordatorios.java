package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.ResultadoDelRecordatorio;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Lo que el CRM cuenta después de cada recordatorio: lo que dijo Meta (V97).
 *
 * <p>Solo se guarda —entregado, leído o rechazado, con su código y su hora— y no cambia nada más:
 * ni el estado de la invitación ni la postulación. Un {@code recordatorioId} que EX no conoce no
 * es un error para el CRM: no tiene nada que reintentar. Uno más viejo no pisa a uno más nuevo.
 */
@Service
@Slf4j
public class ResultadosDeRecordatorios {

    public static final Set<String> RESULTADOS = Set.of("ENTREGADO", "LEIDO", "RECHAZADO");

    private static final int LARGO_DEL_CODIGO = 100;

    private final InvitacionDriveRepository invitaciones;

    public ResultadosDeRecordatorios(InvitacionDriveRepository invitaciones) {
        this.invitaciones = invitaciones;
    }

    /** Lo que no cumple el contrato, con el porqué; vacío si vale. */
    public static Optional<String> loQueNoVale(ResultadoDelRecordatorio resultado) {
        if (resultado == null || resultado.recordatorioId() == null || resultado.recordatorioId().isBlank()) {
            return Optional.of("Falta el recordatorioId");
        }
        if (resultado.resultado() == null
                || !RESULTADOS.contains(resultado.resultado().trim().toUpperCase(Locale.ROOT))) {
            return Optional.of("El resultado tiene que ser ENTREGADO, LEIDO o RECHAZADO");
        }
        if (ReglasDeLaInvitacion.instante(resultado.en()).isEmpty()) {
            return Optional.of("Falta la hora del resultado (en), en ISO 8601");
        }
        return Optional.empty();
    }

    /**
     * Lo guarda si el recordatorio existe. Un resultado que no vale ya lo frenó quien llama
     * con {@link #loQueNoVale}.
     *
     * @return si había un recordatorio con ese id
     */
    @Transactional
    public boolean guardar(ResultadoDelRecordatorio resultado) {
        UUID id;
        try {
            id = UUID.fromString(resultado.recordatorioId().trim());
        } catch (IllegalArgumentException noEsUnId) {
            log.warn("El CRM contó el resultado de un recordatorioId que no es de EX");
            return false;
        }
        Instant en = ReglasDeLaInvitacion.instante(resultado.en()).orElseThrow();
        String codigo = resultado.codigo() == null || resultado.codigo().isBlank() ? null
                : recortar(resultado.codigo().trim());
        int guardados = invitaciones.guardarResultado(id,
                resultado.resultado().trim().toUpperCase(Locale.ROOT), codigo, en);
        if (guardados == 0 && invitaciones.findByRecordatorioId(id).isEmpty()) {
            log.info("El CRM contó el resultado del recordatorio {}, que EX no conoce", id);
            return false;
        }
        return true;
    }

    private static String recortar(String texto) {
        return texto.length() > LARGO_DEL_CODIGO ? texto.substring(0, LARGO_DEL_CODIGO) : texto;
    }
}

package com.renaser.ai.ai_engine.invitados.repository;

import java.time.Instant;

/**
 * La postulación con que se reconoce a un invitado en su vacante (V97): cuál es y cuándo postuló.
 * Solo viaja dentro de EX: ninguna ruta la devuelve.
 */
public record PostulacionDelInvitado(Long id, Instant creadoEn) {}

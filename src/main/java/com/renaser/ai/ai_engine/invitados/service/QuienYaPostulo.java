package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.invitados.entity.InvitacionDrive;
import com.renaser.ai.ai_engine.invitados.repository.InvitacionDriveRepository;
import com.renaser.ai.ai_engine.invitados.repository.PostulacionDelInvitado;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Si un invitado ya postuló a su vacante (V97): una postulación a esa vacante de una cuenta con
 * ese correo o de una persona con ese celular. El nombre solo no cuenta.
 *
 * <p>Una sola regla para los tres momentos en que se pregunta: al apuntar la invitación, en el
 * barrido de las 24 horas y justo antes de mandar el WhatsApp.
 */
@Component
public class QuienYaPostulo {

    private final InvitacionDriveRepository invitaciones;

    public QuienYaPostulo(InvitacionDriveRepository invitaciones) {
        this.invitaciones = invitaciones;
    }

    /** Su primera postulación a esa vacante, o vacío si no postuló. */
    public Optional<PostulacionDelInvitado> de(Long vacanteId, String correo, String celular) {
        return invitaciones.postulacionesDelInvitado(vacanteId, correo == null ? "" : correo,
                        celular == null ? InvitacionDriveRepository.NINGUN_CELULAR : celular,
                        PageRequest.of(0, 1))
                .stream().findFirst();
    }

    public Optional<PostulacionDelInvitado> de(InvitacionDrive invitacion) {
        return de(invitacion.getVacanteId(), invitacion.getCorreo(), invitacion.getCelular());
    }
}

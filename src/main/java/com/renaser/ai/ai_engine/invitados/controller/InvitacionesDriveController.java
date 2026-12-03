package com.renaser.ai.ai_engine.invitados.controller;

import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.PeticionInvitaciones;
import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.Rechazo;
import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.RespuestaInvitaciones;
import com.renaser.ai.ai_engine.invitados.service.InvitacionesDesdeDrive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * La puerta del script de Drive (V97): las invitaciones por correo que acaba de mandar.
 *
 * <p>No lleva token: lleva la firma HMAC del script ({@code X-Renaser-Marca} y
 * {@code X-Renaser-Firma}), con <b>su propio secreto</b> ({@code app.invitaciones.secreto-desde-drive}),
 * que comprueba su cadena de seguridad antes de llegar aquí. La firma del bot no abre esta ruta.
 * Sin firma, con firma mala o con una marca de más de cinco minutos, 401 y no se escribe nada.
 * Ver docs/CONTRATO-RECORDATORIOS-A-INVITADOS.md.
 *
 * <p>La respuesta lleva solo el estado de cada una: nunca datos de la persona ni de su postulación.
 */
@RestController
@RequestMapping("/api/v1/integraciones/drive")
@Slf4j
@Tag(name = "Integración: script de Drive",
        description = "Las invitaciones que manda el script de Drive. Firmado con HMAC y su propio secreto, sin token")
public class InvitacionesDriveController {

    private final InvitacionesDesdeDrive invitaciones;

    public InvitacionesDriveController(InvitacionesDesdeDrive invitaciones) {
        this.invitaciones = invitaciones;
    }

    @PostMapping("/invitaciones")
    @Operation(summary = "Apunta de 1 a 200 invitaciones recién enviadas (o del historial, con "
            + "historica=true). Idempotente por archivo y por correo en la misma vacante. Devuelve solo "
            + "el estado de cada una; una que no vale vuelve RECHAZADA con su código sin tumbar a las demás")
    public ResponseEntity<Object> apuntar(@RequestBody PeticionInvitaciones peticion) {
        if (peticion == null || peticion.invitaciones() == null || peticion.invitaciones().isEmpty()
                || peticion.invitaciones().size() > InvitacionesDesdeDrive.MAXIMO_POR_LLAMADA) {
            return ResponseEntity.badRequest().body(new Rechazo("VALIDACION",
                    "Manda de 1 a " + InvitacionesDesdeDrive.MAXIMO_POR_LLAMADA
                            + " invitaciones en «invitaciones»"));
        }
        return ResponseEntity.ok(new RespuestaInvitaciones(invitaciones.apuntar(peticion.invitaciones())));
    }

    /** Un cuerpo que ni siquiera es el JSON del contrato: 400, definitivo para el script. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Rechazo> peticionQueNoVale(HttpMessageNotReadableException error) {
        log.warn("Llamada del script de Drive que no cumple el contrato: {}", error.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Rechazo("VALIDACION", "El cuerpo no es el JSON del contrato"));
    }
}

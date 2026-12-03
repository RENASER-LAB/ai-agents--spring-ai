package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * El interruptor del WhatsApp de las 24 horas ({@code app.invitaciones.whatsapp.modo}), tal como
 * queda con el bot que hay detrás (V97).
 *
 * <p>Se lee en cada vuelta: cambiar la propiedad en caliente (las pruebas lo hacen) vale en el
 * barrido siguiente. Un valor que no existe cuenta como apagado: un error al escribirlo no puede
 * encender nada. Y {@code real} con el bot apagado ({@code app.whatsapp.modo}) también cuenta como
 * apagado: no se pasa a la cola algo que nadie va a mandar.
 */
@Component
@Slf4j
public class ModoDeLasInvitaciones {

    /** Lo que de verdad hace el barrido. */
    public enum Modo { APAGADO, SIMULACRO, REAL }

    private final PropiedadesInvitaciones propiedades;
    private final ClienteConversacion cliente;

    public ModoDeLasInvitaciones(PropiedadesInvitaciones propiedades, ClienteConversacion cliente) {
        this.propiedades = propiedades;
        this.cliente = cliente;
    }

    public Modo efectivo() {
        String escrito = propiedades.getWhatsapp().getModo();
        String modo = escrito == null ? "" : escrito.trim().toLowerCase(Locale.ROOT);
        return switch (modo) {
            case PropiedadesInvitaciones.Whatsapp.SIMULACRO -> Modo.SIMULACRO;
            case PropiedadesInvitaciones.Whatsapp.REAL -> cliente.estaEncendido() ? Modo.REAL : Modo.APAGADO;
            case PropiedadesInvitaciones.Whatsapp.APAGADO -> Modo.APAGADO;
            default -> {
                log.warn("app.invitaciones.whatsapp.modo={} no existe (apagado, simulacro o real): "
                        + "queda apagado", escrito);
                yield Modo.APAGADO;
            }
        };
    }
}

package com.renaser.ai.ai_engine.comun.programado;

import com.renaser.ai.ai_engine.invitados.service.BarridoDeInvitaciones;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * El barrido de las invitaciones de Drive (V97), cada 5 minutos: decide a quién le toca el
 * WhatsApp de las 24 horas ({@link BarridoDeInvitaciones#barrer}) y borra las de vacantes cerradas
 * hace más de 90 días ({@link BarridoDeInvitaciones#borrarLasViejas}).
 *
 * <p>Aparte de {@link SondeoWhatsapp}, que manda lo que este deja en la cola: decidir no tiene
 * prisa —el horario y el tope son por horas y por día—, y mandar sí, por los reintentos. Con el
 * modo apagado el barrido no decide nada, pero la retención corre igual.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SondeoInvitaciones {

    private final BarridoDeInvitaciones barrido;

    @Scheduled(fixedDelayString = "${app.invitaciones.whatsapp.barrido-ms:300000}",
            initialDelayString = "${app.invitaciones.whatsapp.barrido-ms:300000}")
    public void ejecutar() {
        try {
            barrido.barrer();
        } catch (Exception e) {
            log.error("El barrido de las invitaciones de Drive falló, se reintenta en el próximo ciclo", e);
        }
        // Aparte: un fallo del barrido no frena la retención, ni al revés.
        try {
            barrido.borrarLasViejas();
        } catch (Exception e) {
            log.error("La retención de las invitaciones de Drive falló, se reintenta en el próximo ciclo", e);
        }
    }
}

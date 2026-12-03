package com.renaser.ai.ai_engine.invitados.controller;

import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.Rechazo;
import com.renaser.ai.ai_engine.invitados.dto.DtosInvitaciones.ResultadoDelRecordatorio;
import com.renaser.ai.ai_engine.invitados.service.ResultadosDeRecordatorios;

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
 * Lo que el CRM cuenta de cada recordatorio a los invitados de Drive (V97): lo que dijo Meta.
 *
 * <p>Entra por la puerta del bot: firmada con su secreto ({@code app.whatsapp.secreto-desde-el-bot}),
 * sin token. La firma de Drive no abre esta ruta. Responde 204 también con un
 * {@code recordatorioId} desconocido, para que el CRM no reintente; solo un cuerpo que no cumple
 * el contrato es 400. Ver docs/CONTRATO-RECORDATORIOS-A-INVITADOS.md.
 */
@RestController
@RequestMapping("/api/v1/integraciones/whatsapp/recordatorios")
@Slf4j
@Tag(name = "Integración: bot de WhatsApp", description = "Lo que el bot le pide a EX. Firmado con HMAC, sin token")
public class RecordatoriosWhatsappController {

    private final ResultadosDeRecordatorios resultados;

    public RecordatoriosWhatsappController(ResultadosDeRecordatorios resultados) {
        this.resultados = resultados;
    }

    @PostMapping("/resultado")
    @Operation(summary = "El resultado de Meta de un recordatorio (ENTREGADO, LEIDO o RECHAZADO). "
            + "Solo se guarda. 204, también si el recordatorioId no es de EX")
    public ResponseEntity<Object> resultado(@RequestBody ResultadoDelRecordatorio resultado) {
        var noVale = ResultadosDeRecordatorios.loQueNoVale(resultado);
        if (noVale.isPresent()) {
            return ResponseEntity.badRequest().body(new Rechazo("VALIDACION", noVale.get()));
        }
        resultados.guardar(resultado);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Rechazo> peticionQueNoVale(HttpMessageNotReadableException error) {
        log.warn("Resultado de recordatorio del CRM que no cumple el contrato: {}", error.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new Rechazo("VALIDACION", "El cuerpo no es el JSON del contrato"));
    }
}

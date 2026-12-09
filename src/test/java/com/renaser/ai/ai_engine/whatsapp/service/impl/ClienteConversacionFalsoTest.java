package com.renaser.ai.ai_engine.whatsapp.service.impl;

import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion;
import com.renaser.ai.ai_engine.whatsapp.service.ClienteConversacion.FalloDelBot;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * El bot falso contesta {@code /v1/ex/vinculaciones} como el de verdad (V92): valida el cuerpo,
 * apunta la llamada en su registro, sabe contestar {@code 404 SIN_CONVERSACION} o caído y dice si
 * confirmó, como mucho una vez cada 24 h por número (spec 045 del CRM).
 */
@DisplayName("El bot falso y las vinculaciones")
class ClienteConversacionFalsoTest {

    private final ClienteConversacionFalso bot = new ClienteConversacionFalso();

    private static ClienteConversacion.Vinculacion vinculacion(String telefono, String motivo,
                                                               List<ClienteConversacion.PostulacionAVincular> lista) {
        return new ClienteConversacion.Vinculacion(telefono, "Lucía", motivo, lista,
                new ClienteConversacion.ConsentimientoDeLaVinculacion("Al activarlo aceptas…", "1.0", Instant.now()));
    }

    private static List<ClienteConversacion.PostulacionAVincular> dos() {
        return List.of(new ClienteConversacion.PostulacionAVincular("pw_1", "Analista de Datos"),
                new ClienteConversacion.PostulacionAVincular("pw_2", "Analista"));
    }

    @Test
    @DisplayName("Vincula todas las que recibe, las devuelve y lo apunta en el registro del número")
    void vincula() {
        ClienteConversacion.VinculacionAceptada aceptada = bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos()));

        assertThat(aceptada.postulaciones()).containsExactly("pw_1", "pw_2");
        assertThat(aceptada.confirmacionEnviada()).isTrue();
        assertThat(bot.registroDe("+51987654321")).singleElement().satisfies(l -> {
            assertThat(l.tipo()).isEqualTo(ClienteConversacionFalso.VINCULACION);
            assertThat(l.cuerpo()).containsEntry("motivo", "ACTIVACION");
        });
    }

    @Test
    @DisplayName("Un cuerpo que no cumple el contrato es un 400 validacion: sin postulaciones, motivo raro o mal teléfono")
    void validaElCuerpo() {
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "ACTIVACION", List.of())))
                .isInstanceOfSatisfying(FalloDelBot.class, f -> assertThat(f.codigo()).isEqualTo("validacion"));
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "OTRA_COSA", dos())))
                .isInstanceOf(FalloDelBot.class);
        assertThatThrownBy(() -> bot.vincular(vinculacion("987654321", "ACTIVACION", dos())))
                .isInstanceOf(FalloDelBot.class);
        assertThat(bot.registro()).isEmpty();
    }

    @Test
    @DisplayName("Un número que el bot no conoce: 404 SIN_CONVERSACION; caído: reintentable")
    void sinConversacionYCaido() {
        bot.sinConversacion("+51987654321", true);
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())))
                .isInstanceOfSatisfying(FalloDelBot.class, f -> {
                    assertThat(f.esSinConversacion()).isTrue();
                    assertThat(f.esReintentable()).isFalse();
                });
        bot.sinConversacion("+51987654321", false);

        bot.fallar(true);
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())))
                .isInstanceOfSatisfying(FalloDelBot.class, f -> assertThat(f.esReintentable()).isTrue());
        bot.fallar(false);
        assertThat(bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())).postulaciones()).hasSize(2);
    }

    @Test
    @DisplayName("Con el número dado de baja: NUEVA_POSTULACION es 409 SUPRIMIDO; ACTIVACION la levanta y vincula")
    void suprimido() {
        bot.suprimido("+51987654321", true);
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())))
                .isInstanceOfSatisfying(FalloDelBot.class, f -> {
                    assertThat(f.esSuprimido()).isTrue();
                    assertThat(f.codigo()).isEqualTo("SUPRIMIDO");
                });

        assertThat(bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())).postulaciones()).hasSize(2);
        assertThat(bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())).postulaciones()).hasSize(2);
    }

    // ============ la confirmación: una cada 24 h por número (spec 045 del CRM) ============

    @Test
    @DisplayName("AC-07 · ACTIVACION confirma una vez; repetida antes de 24 h vincula igual sin confirmar, y pasadas las 24 h confirma otra vez")
    void unaConfirmacionCada24Horas() {
        assertThat(bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())).confirmacionEnviada()).isTrue();

        ClienteConversacion.VinculacionAceptada otraVez = bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos()));
        assertThat(otraVez.postulaciones()).containsExactly("pw_1", "pw_2");
        assertThat(otraVez.confirmacionEnviada()).isFalse();
        // Otro número lleva su propia cuenta.
        assertThat(bot.vincular(vinculacion("+51987654322", "ACTIVACION", dos())).confirmacionEnviada()).isTrue();

        bot.confirmacionVieja("+51987654321");
        assertThat(bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())).confirmacionEnviada()).isTrue();
        assertThat(bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())).confirmacionEnviada()).isFalse();
    }

    @Test
    @DisplayName("NUEVA_POSTULACION confirma solo a un número que nunca tuvo su confirmación; tras ella, ACTIVACION no repite en 24 h")
    void laNuevaPostulacionConfirmaSoloAlNumeroNuevo() {
        assertThat(bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())).confirmacionEnviada()).isTrue();
        assertThat(bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())).confirmacionEnviada()).isFalse();
        assertThat(bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())).confirmacionEnviada()).isFalse();

        // Ya tuvo la suya, aunque sea de hace más de 24 h: una postulación nueva no confirma.
        bot.confirmacionVieja("+51987654321");
        assertThat(bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())).confirmacionEnviada()).isFalse();
    }

    @Test
    @DisplayName("Lo que falla no cuenta como confirmación: caído, 404 SIN_CONVERSACION o 409 SUPRIMIDO")
    void loQueFallaNoConfirma() {
        bot.fallar(true);
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())))
                .isInstanceOf(FalloDelBot.class);
        bot.fallar(false);
        bot.sinConversacion("+51987654321", true);
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())))
                .isInstanceOf(FalloDelBot.class);
        bot.sinConversacion("+51987654321", false);
        bot.suprimido("+51987654321", true);
        assertThatThrownBy(() -> bot.vincular(vinculacion("+51987654321", "NUEVA_POSTULACION", dos())))
                .isInstanceOf(FalloDelBot.class);

        assertThat(bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())).confirmacionEnviada()).isTrue();
    }

    @Test
    @DisplayName("olvidar() también olvida las confirmaciones")
    void olvidarLasConfirmaciones() {
        bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos()));
        bot.olvidar();
        assertThat(bot.vincular(vinculacion("+51987654321", "ACTIVACION", dos())).confirmacionEnviada()).isTrue();
    }

    // ============ los recordatorios a invitados de Drive (V97) ============

    private static ClienteConversacion.Recordatorio recordatorio(java.util.UUID id, String vacante) {
        return new ClienteConversacion.Recordatorio(id, "+51987654321", "Ana", vacante, 29L, "Indeed");
    }

    @Test
    @DisplayName("V97 · un recordatorio se apunta con el cuerpo del contrato y se filtra por número")
    void recordatorio() {
        java.util.UUID id = java.util.UUID.randomUUID();
        bot.recordar(recordatorio(id, "Asistente contable"));

        assertThat(bot.recordatorios()).singleElement().satisfies(l -> {
            assertThat(l.tipo()).isEqualTo(ClienteConversacionFalso.RECORDATORIO);
            assertThat(l.cuerpo()).containsEntry("recordatorioId", id.toString())
                    .containsEntry("vacanteId", 29L).containsEntry("plataforma", "Indeed")
                    .containsOnlyKeys("recordatorioId", "telefono", "nombre", "vacante", "vacanteId", "plataforma");
        });
        assertThat(bot.registroDe("+51987654321")).hasSize(1);
    }

    @Test
    @DisplayName("V97 · el mismo recordatorioId con otro contenido es 409 RECORDATORIO_DISTINTO, definitivo")
    void recordatorioDistinto() {
        java.util.UUID id = java.util.UUID.randomUUID();
        bot.recordar(recordatorio(id, "Asistente contable"));
        bot.recordar(recordatorio(id, "Asistente contable"));
        assertThatThrownBy(() -> bot.recordar(recordatorio(id, "Otra vacante")))
                .isInstanceOfSatisfying(FalloDelBot.class, f -> {
                    assertThat(f.codigo()).isEqualTo(ClienteConversacion.RECORDATORIO_DISTINTO);
                    assertThat(f.esReintentable()).isFalse();
                });
        assertThat(bot.recordatorios()).hasSize(2)
                .allSatisfy(l -> assertThat(l.cuerpo()).containsEntry("vacante", "Asistente contable"));
    }

    @Test
    @DisplayName("V97 · un recordatorio sin nombre, con un título de más de 60 o un teléfono mal escrito es 400")
    void recordatorioQueNoVale() {
        assertThatThrownBy(() -> bot.recordar(new ClienteConversacion.Recordatorio(java.util.UUID.randomUUID(),
                "+51987654321", "", "Contador", 29L, "Indeed"))).isInstanceOf(FalloDelBot.class);
        assertThatThrownBy(() -> bot.recordar(recordatorio(java.util.UUID.randomUUID(), "x".repeat(61))))
                .isInstanceOf(FalloDelBot.class);
        assertThatThrownBy(() -> bot.recordar(new ClienteConversacion.Recordatorio(java.util.UUID.randomUUID(),
                "987654321", "Ana", "Contador", 29L, "Indeed"))).isInstanceOf(FalloDelBot.class);
        assertThat(bot.recordatorios()).isEmpty();
    }
}

package com.renaser.ai.ai_engine.informe.service.general;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("QA-12 · AC-16 · Qué enlaces llevan un celular o un correo en su dirección")
class DireccionConContactoTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "https://wa.me/51987654321",
            "https://wa.me/987654321?text=Hola",
            "HTTPS://WA.ME/51987654321",
            "https://wa.me/573001234567",
            "https://api.whatsapp.com/send?phone=51987654321&text=Hola%20Ana",
            "https://api.whatsapp.com/send/?phone=%2B51%20987%20654%20321",
            "https://web.whatsapp.com/send?phone=51-987-654-321",
            "whatsapp://send?phone=+51987654321",
            "tel:+51987654321",
            "tel:987654321",
            "sms:+51 987 654 321",
            "mailto:ana.torres@correo.pe",
            "mailto:ana%40correo.pe?subject=Hola",
            "https://t.me/+51987654321",
            "https://ana.pe/contacto?correo=ana.t%2Bcv%40correo.com.pe",
            "https://ana.pe/?a=100%&c=ana%2540correo.pe",
            "https://ana:clave@correo.pe/cv",
            "https://l.facebook.com/l.php?u=https%3A%2F%2Fwa.me%2F51987654321&h=AT0",
            "https://www.google.com/url?q=https%3A%2F%2Fwa.me%2F987654321",
            "https://ana.pe/?tel=987654321",
            "https://ana.pe/cel987654321",
            "https://ana.pe/tel%C3%A9fono/987.654.321",
            "https://ana.pe/?texto=Escribe+al+987+654+321",
            "https://ana.pe/987654321",
            "987654321",
            "urn:ana:987654321",
            "https://ana.pe/cv ana/987654321",
            "https://ana.pe/ana@correo.pe-cv.pdf",
            "https://ana.pe/ana-987-654-321",
            "https://www.linkedin.com/in/ana-51987654321",
            "https://www.linkedin.com/in/ana?phone=987654321",
            "https://ana.pe/0051987654321",
            "https://ana.pe/(51)987654321"})
    @DisplayName("lo lleva, escrito como sea")
    void loLleva(String direccion) {
        assertThat(DireccionConContacto.lleva(direccion)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "https://www.linkedin.com/in/ana-torres-quispe",
            "https://www.linkedin.com/in/ana-torres-987654321/",
            "https://www.linkedin.com/feed/update/urn:li:activity:7198765432101234567/",
            "https://github.com/ana987654321",
            "https://github.com/ana/plan/releases/tag/paquete@1.2.3",
            "https://www.behance.net/gallery/987654321/Plan-de-marca",
            "https://vimeo.com/987654321",
            "https://drive.google.com/file/d/1A987654321bcDEfghIJklmnOPqrstUVwx/view?usp=sharing",
            "https://drive.google.com/drive/folders/1-987654321_xYz?ouid=109876543210987654321&rtpof=true",
            "https://docs.google.com/spreadsheets/d/1aBcD/edit#gid=987654321",
            "https://miportafolio.pe/trabajos?id=987654321",
            "https://miportafolio.pe/foto?fbid=987654321&set=a.9",
            "https://miportafolio.pe/id/987654321",
            "https://miportafolio.pe/informe-9-12-2025-10.pdf",
            "https://miportafolio.pe/2026/12/31/plan-20261231",
            "https://miportafolio.pe/plan?t=1798723426772&expira=1798723426",
            "https://caso.supabase.co/storage/v1/object/sign/cv/3/550e8400-e29b-41d4-a716-446655440000.pdf?token=nada-nada987654321nada-nada",
            "https://almacen.example/cv.pdf?X-Amz-Date=20261231T101500Z&X-Amz-Signature=a987654321f0c",
            "https://medium.com/@ana.torres",
            "https://www.google.com/maps/place/Lima/@-12.0463,-77.0427,15z",
            "https://www.flickr.com/photos/12345678@N02/",
            "https://chat.whatsapp.com/HkQ2b7XyZ12abC",
            "https://hotel:8080/plan",
            "https://ana.pe/100%/plan",
            "https://ana.pe/?q=12345678",
            ""})
    @DisplayName("no lo lleva: LinkedIn, GitHub, Drive, un portafolio o una firma se quedan, aunque traigan números largos")
    void noLoLleva(String direccion) {
        assertThat(DireccionConContacto.lleva(direccion)).isFalse();
    }

    @Test
    @DisplayName("sin dirección no hay nada que mirar")
    void sinDireccion() {
        assertThat(DireccionConContacto.lleva(null)).isFalse();
    }
}

package com.renaser.ai.ai_engine.comun.pdf;

import com.renaser.ai.ai_engine.comun.pdf.FlujoPdf.Renglon;
import com.renaser.ai.ai_engine.comun.pdf.LienzoPdf.Marcador;
import com.renaser.ai.ai_engine.comun.pdf.ParrafoPdf.Trozo;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Los párrafos con varios estilos y moverse por el documento")
class ParrafoPdfTest {

    private static final EstiloPdf NORMAL = EstiloPdf.texto(10f, Color.BLACK);

    @Test
    @DisplayName("parte por palabras, une los trozos en el mismo renglón y no pierde nada")
    void parte() throws IOException {
        AtomicInteger dibujos = new AtomicInteger();
        String leido = leer(l -> {
            List<Renglon> r = ParrafoPdf.partir(l.tipografia(), 120f, 1.4f,
                    Trozo.dibujo(8f, NORMAL, (lienzo, x, y) -> dibujos.incrementAndGet()),
                    Trozo.de("Va antes.", NORMAL.medio()), Trozo.de(null, NORMAL), Trozo.de("  ", NORMAL),
                    Trozo.de("Ordena los pasos del plan con fechas\ny responsables", NORMAL),
                    Trozo.dibujo(118f, NORMAL, (lienzo, x, y) -> dibujos.incrementAndGet()));
            assertThat(r).hasSizeGreaterThan(3).allMatch(x -> Math.abs(x.alto() - 14f) < 0.01f);
            pintar(l, r, 120f);
        });

        assertThat(leido).isEqualTo("Va antes. Ordena los pasos del plan con fechas y responsables");
        assertThat(dibujos).hasValue(2);
    }

    @Test
    @DisplayName("una palabra que no cabe ni sola se parte en su guion y, si no tiene, por letras")
    void palabraLarga() throws IOException {
        String leido = leer(l -> {
            List<Renglon> r = ParrafoPdf.partir(l.tipografia(), 60f, 1.2f,
                    Trozo.de("de Fernández-Maldonado Supercalifragilístico", NORMAL));
            assertThat(r).hasSizeGreaterThan(3);
            pintar(l, r, 60f);
        });

        assertThat(leido).contains("Fernández- Maldonado");
        assertThat(leido.replace(" ", "")).endsWith("Supercalifragilístico");
    }

    @Test
    @DisplayName("un enlace interno va a su destino aunque se ponga después; sin destino no lleva a nada, y los marcadores se anidan")
    void enlacesYMarcadores() throws IOException {
        byte[] archivo;
        try (LienzoPdf l = new LienzoPdf()) {
            l.nuevaPagina(true);
            assertThat(l.ancho()).isGreaterThan(l.alto());
            l.enlaceInterno(10, 10, 50, 20, "despues");
            l.enlaceInterno(10, 40, 50, 20, "nunca");
            assertThat(l.paginaDe("despues")).isZero();
            l.nuevaPagina();
            assertThat(l.ancho()).isLessThan(l.alto());
            l.destino("despues");
            l.nuevaPagina();
            // El primero que lo pone manda.
            l.destino("despues");
            assertThat(l.paginaDe("despues")).isEqualTo(2);
            l.marcadores(List.of(new Marcador("Uno", "despues", List.of(new Marcador("Dentro", "despues", List.of())))));
            archivo = l.guardar();
        }
        try (PDDocument d = Loader.loadPDF(archivo)) {
            PDAnnotationLink bueno = (PDAnnotationLink) d.getPage(0).getAnnotations().get(0);
            PDAnnotationLink suelto = (PDAnnotationLink) d.getPage(0).getAnnotations().get(1);
            assertThat(bueno.getDestination()).isNotNull();
            assertThat(suelto.getDestination()).isNull();
            assertThat(d.getDocumentCatalog().getDocumentOutline().getFirstChild().getFirstChild().getTitle())
                    .isEqualTo("Dentro");
        }
    }

    @Test
    @DisplayName("importar lo que no es un PDF falla y lo dice")
    void importarOtraCosa() {
        try (LienzoPdf l = new LienzoPdf()) {
            byte[] nada = "no soy un pdf".getBytes();
            assertThatThrownBy(() -> l.importar(nada, 0f, 0f, 1f)).isInstanceOf(UncheckedIOException.class)
                    .hasMessageContaining("otro PDF");
        }
    }

    private static void pintar(LienzoPdf l, List<Renglon> renglones, float ancho) {
        float y = 20f;
        for (Renglon r : renglones) {
            r.dibujar(l, 20f, y, ancho);
            y += r.alto();
        }
    }

    private static String leer(java.util.function.Consumer<LienzoPdf> dibujo) throws IOException {
        byte[] archivo;
        try (LienzoPdf l = new LienzoPdf()) {
            l.nuevaPagina();
            dibujo.accept(l);
            archivo = l.guardar();
        }
        try (PDDocument d = Loader.loadPDF(archivo)) {
            return new PDFTextStripper().getText(d).replaceAll("\\s+", " ").strip();
        }
    }
}

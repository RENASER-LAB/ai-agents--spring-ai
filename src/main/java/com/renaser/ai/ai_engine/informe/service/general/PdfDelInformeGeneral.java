package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.comun.pdf.ColoresPdf;
import com.renaser.ai.ai_engine.comun.pdf.EstiloPdf;
import com.renaser.ai.ai_engine.comun.pdf.LienzoPdf;
import com.renaser.ai.ai_engine.comun.pdf.LienzoPdf.Marcador;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PersonaVista;
import com.renaser.ai.ai_engine.informe.service.FormatoDelInforme;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Capitulo;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Detalle;
import com.renaser.ai.ai_engine.informe.service.general.HojasDelPdf.Hoja;

import org.springframework.stereotype.Component;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * El informe general en PDF: primero la comparación, en hojas apaisadas, y después un capítulo por
 * persona, en hojas verticales, con su resumen y los informes completos de sus etapas.
 *
 * <p><b>Se puede recorrer pulsando.</b> La primera hoja es también el índice; las demás llevan arriba
 * una barra que vuelve al inicio y salta a cualquier parte; las notas y los nombres llevan a su
 * detalle; y el lector de PDF enseña el mismo índice en su panel lateral. Impreso se entiende igual:
 * los números de página siguen ahí.
 *
 * <p>La portada, las barras y los pies se dibujan al final, cuando ya se sabe en qué página cayó cada
 * parte. Nunca lleva la pretensión salarial, aunque quien lo baja pueda verla en la página.
 */
@Component
public class PdfDelInformeGeneral {

    static final String PORTADA = "portada";
    private static final Color ACTIVO = new Color(0xDBE3FB);
    private static final Color BARRA = new Color(0xDFE2E8);
    private static final Color SEPARADOR = new Color(0xC4CAD6);
    private static final Color ENLACE = new Color(0x33393A);
    private static final float LETRA_MINIMA = 5.5f;

    /**
     * Una parte de la comparación.
     *
     * @param corto cómo se llama en la barra
     */
    record Parte(String destino, String titulo, String corto) {
    }

    /**
     * @param capitulos los de cada persona, en su orden; vacío para «Solo la comparación»
     */
    public byte[] generar(InformeGeneral informe, List<Capitulo> capitulos) {
        try (LienzoPdf lienzo = new LienzoPdf()) {
            lienzo.titulo("Informe general · " + informe.vacante(), informe.empresa());
            lienzo.nuevaPagina(true);
            lienzo.destino(PORTADA);
            HojasDelPdf hojas = new HojasDelPdf(lienzo);
            PartesDelPdf partes = new PartesDelPdf(hojas, informe, capitulos);
            List<Parte> comparacion = partes.comparacion();
            partes.capitulos();

            lienzo.enPagina(1);
            new PortadaDelPdf(lienzo, informe, capitulos, comparacion).dibujar();
            pie(lienzo, "Este informe compara y explica. La decisión la toma una persona.", 1);
            String abajo = informe.vacante() + ". Informe general, " + FormatoDelInforme.fecha(informe.generadoEn());
            for (Hoja hoja : hojas.hojas()) {
                lienzo.enPagina(hoja.numero());
                barra(lienzo, hoja, comparacion, informe, capitulos);
                pie(lienzo, abajo, hoja.numero());
            }
            lienzo.marcadores(marcadores(comparacion, informe, capitulos));
            return lienzo.guardar();
        }
    }

    /** El destino del resumen de una persona. */
    static String dePersona(int cual) {
        return "persona-" + (cual + 1);
    }

    /** El destino de una etapa de una persona. */
    static String deEtapa(int cual, String etapa) {
        return dePersona(cual) + "-" + etapa;
    }

    static boolean tieneDetalle(List<Capitulo> capitulos, int cual, String etapa) {
        return cual < capitulos.size()
                && capitulos.get(cual).detalles().stream().anyMatch(d -> d.etapa().equals(etapa));
    }

    static String nombreDe(InformeGeneral informe, String etapa) {
        return informe.etapas().stream().filter(e -> e.codigo().equals(etapa)).map(EtapaVista::nombre)
                .findFirst().orElse(etapa);
    }

    // ================================================================== el pie

    private static void pie(LienzoPdf l, String texto, int numero) {
        float margen = l.ancho() > l.alto() ? HojasDelPdf.MARGEN : HojasDelPdf.MARGEN_VERTICAL;
        float y = l.alto() - 25f;
        String pagina = "Página " + numero + " de " + l.paginas();
        EstiloPdf estilo = EstiloPdf.texto(7.5f, HojasDelPdf.GRIS);
        float libre = l.ancho() - 2 * margen - l.tipografia().ancho(pagina, estilo) - 12f;
        l.textoDerecha(l.ancho() - margen, y, estilo, pagina);
        // Un título de vacante muy largo se escribe más pequeño: ni se corta ni pisa el número.
        l.texto(margen, y, queQuepa(l, texto, estilo, libre), texto);
    }

    private static EstiloPdf queQuepa(LienzoPdf l, String texto, EstiloPdf estilo, float libre) {
        float mide = l.tipografia().ancho(texto, estilo);
        return mide <= libre ? estilo : estilo.conTamano(estilo.tamano() * libre / mide);
    }

    // ================================================================== la barra

    /** Un botón de la barra. */
    private record Boton(String texto, String destino, boolean activo) {
    }

    private static void barra(LienzoPdf l, Hoja hoja, List<Parte> comparacion, InformeGeneral informe,
                              List<Capitulo> capitulos) {
        boolean dePersona = hoja.persona() >= 0;
        float alto = dePersona ? HojasDelPdf.BARRA_VERTICAL : HojasDelPdf.BARRA;
        float fila = dePersona ? alto / 2f : alto;
        float margen = dePersona ? HojasDelPdf.MARGEN_VERTICAL : HojasDelPdf.MARGEN;
        l.rectangulo(0f, 0f, l.ancho(), alto, ColoresPdf.BRUMA);
        l.linea(0f, alto, l.ancho(), alto, BARRA, 0.75f);

        List<Boton> partes = dePersona ? List.of(new Boton("Comparación", comparacion.getFirst().destino(), false))
                : comparacion.stream().map(p -> new Boton(p.corto(), p.destino(), p.destino().equals(hoja.parte())))
                        .toList();
        List<Boton> personas = personas(informe, capitulos, hoja, PersonaVista::corto);
        float letra = dePersona ? 9.4f : 8.6f;
        float libre = l.ancho() - 2 * margen;
        if (ancho(l, partes, personas, LETRA_MINIMA) > libre) {
            // Cinco nombres cortos larguísimos: se nombran por su lugar.
            personas = personas(informe, capitulos, hoja, p -> p.lugar() + ".º");
        }
        while (letra > LETRA_MINIMA && ancho(l, partes, personas, letra) > libre) {
            letra -= 0.25f;
        }
        float x = inicio(l, margen, fila, letra);
        x = botones(l, partes, x, 0f, fila, letra);
        if (!personas.isEmpty()) {
            x += letra * 0.7f;
            l.linea(x, fila * 0.26f, x, fila * 0.74f, SEPARADOR, 0.75f);
            botones(l, personas, x + letra * 0.7f, 0f, fila, letra);
        }
        if (dePersona) {
            l.linea(margen, fila, l.ancho() - margen, fila, BARRA, 0.75f);
            segundaFila(l, hoja, informe, capitulos.get(hoja.persona()), margen, fila);
        }
    }

    private static List<Boton> personas(InformeGeneral informe, List<Capitulo> capitulos, Hoja hoja,
                                        Function<PersonaVista, String> nombre) {
        List<Boton> salida = new ArrayList<>();
        for (int i = 0; i < capitulos.size(); i++) {
            salida.add(new Boton(nombre.apply(informe.personas().get(i)), dePersona(i), i == hoja.persona()));
        }
        return salida;
    }

    /** El resumen y las etapas de esa persona. */
    private static void segundaFila(LienzoPdf l, Hoja hoja, InformeGeneral informe, Capitulo capitulo,
                                    float margen, float fila) {
        List<Boton> suyos = new ArrayList<>();
        suyos.add(new Boton("Resumen", dePersona(hoja.persona()), hoja.etapa() == null));
        for (Detalle d : capitulo.detalles()) {
            suyos.add(new Boton(nombreDe(informe, d.etapa()), deEtapa(hoja.persona(), d.etapa()),
                    d.etapa().equals(hoja.etapa())));
        }
        float letra = 9.4f;
        while (letra > LETRA_MINIMA && ancho(l, suyos, letra) > l.ancho() - 2 * margen) {
            letra -= 0.25f;
        }
        botones(l, suyos, margen, fila, fila, letra);
    }

    private static float ancho(LienzoPdf l, List<Boton> partes, List<Boton> personas, float letra) {
        float inicio = l.tipografia().ancho("Inicio", EstiloPdf.texto(letra, Color.WHITE)) + letra * 3.8f;
        return inicio + ancho(l, partes, letra) + ancho(l, personas, letra) + letra * 1.4f;
    }

    private static float ancho(LienzoPdf l, List<Boton> botones, float letra) {
        return (float) botones.stream().mapToDouble(b -> anchoDe(l, b, letra) + 1.5f).sum();
    }

    private static float anchoDe(LienzoPdf l, Boton b, float letra) {
        return l.tipografia().ancho(b.texto(), EstiloPdf.texto(letra, ENLACE).medio()) + letra * 1.7f;
    }

    private static float inicio(LienzoPdf l, float x, float fila, float letra) {
        EstiloPdf estilo = EstiloPdf.texto(letra, Color.WHITE);
        float ancho = l.tipografia().ancho("Inicio", estilo) + letra * 3f;
        float alto = letra * 2f;
        float y = (fila - alto) / 2f;
        l.rectanguloRedondeado(x, y, ancho, alto, 3f, ColoresPdf.AZUL, null, 0f);
        float cx = x + letra * 1.25f;
        float cy = fila / 2f;
        float brazo = letra * 0.27f;
        l.linea(cx, cy + brazo * 1.4f, cx, cy - brazo * 1.4f, Color.WHITE, 0.9f);
        l.polilinea(Color.WHITE, 0.9f, cx - brazo, cy - brazo * 0.4f, cx, cy - brazo * 1.4f, cx + brazo,
                cy - brazo * 0.4f);
        l.texto(x + letra * 2.1f, cy - letra / 2f, estilo, "Inicio");
        l.enlaceInterno(x, y, ancho, alto, PORTADA);
        return x + ancho + letra * 0.8f;
    }

    private static float botones(LienzoPdf l, List<Boton> botones, float desde, float arriba, float fila,
                                 float letra) {
        float x = desde;
        float alto = letra * 2f;
        float y = arriba + (fila - alto) / 2f;
        for (Boton b : botones) {
            float ancho = anchoDe(l, b, letra);
            if (b.activo()) {
                l.rectanguloRedondeado(x, y, ancho, alto, 3f, ACTIVO, null, 0f);
            }
            EstiloPdf estilo = b.activo() ? EstiloPdf.texto(letra, ColoresPdf.AZUL).medio()
                    : EstiloPdf.texto(letra, ENLACE);
            l.textoCentrado(x + ancho / 2f, arriba + (fila - letra) / 2f, estilo, b.texto());
            l.enlaceInterno(x, y, ancho, alto, b.destino());
            x += ancho + 1.5f;
        }
        return x;
    }

    // ================================================================== los marcadores

    private static List<Marcador> marcadores(List<Parte> comparacion, InformeGeneral informe,
                                             List<Capitulo> capitulos) {
        List<Marcador> salida = new ArrayList<>();
        salida.add(new Marcador("Para decidir", PORTADA, List.of()));
        comparacion.forEach(p -> salida.add(new Marcador(p.titulo(), p.destino(), List.of())));
        for (int i = 0; i < capitulos.size(); i++) {
            int cual = i;
            List<Marcador> suyos = new ArrayList<>();
            suyos.add(new Marcador("Resumen", dePersona(i), List.of()));
            suyos.addAll(capitulos.get(i).detalles().stream()
                    .map(d -> new Marcador(nombreDe(informe, d.etapa()), deEtapa(cual, d.etapa()), List.of()))
                    .collect(Collectors.toList()));
            PersonaVista p = informe.personas().get(i);
            salida.add(new Marcador(p.lugar() + ".º " + p.nombre(), dePersona(i), suyos));
        }
        return salida;
    }
}

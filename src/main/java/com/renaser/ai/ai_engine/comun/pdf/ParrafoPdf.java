package com.renaser.ai.ai_engine.comun.pdf;

import com.renaser.ai.ai_engine.comun.pdf.FlujoPdf.Renglon;

import java.util.ArrayList;
import java.util.List;

/**
 * Un párrafo con varios estilos seguidos —«<b>92</b> Entregó todo a tiempo»—, partido en renglones
 * que caben en un ancho. Como en {@link RenglonesPdf}, nada se recorta.
 */
public final class ParrafoPdf {

    /** Un dibujo dentro del texto, del alto de la letra: el lápiz de una nota ajustada. */
    public interface Dibujo {
        void dibujar(LienzoPdf lienzo, float x, float y);
    }

    /**
     * Un trozo del párrafo: un texto con su estilo o, si {@code dibujo} no es nulo, un dibujo de ese
     * ancho.
     */
    public record Trozo(String texto, EstiloPdf estilo, Dibujo dibujo, float ancho) {

        public static Trozo de(String texto, EstiloPdf estilo) {
            return new Trozo(texto, estilo, null, 0f);
        }

        public static Trozo dibujo(float ancho, EstiloPdf estilo, Dibujo dibujo) {
            return new Trozo(null, estilo, dibujo, ancho);
        }
    }

    /** Un pedazo ya colocado en su renglón. */
    private record Pedazo(float x, String texto, EstiloPdf estilo, Dibujo dibujo) {
    }

    private final TipografiaPdf tipografia;
    private final float ancho;
    private final float interlineado;
    private final List<Renglon> renglones = new ArrayList<>();
    private List<Pedazo> actual = new ArrayList<>();
    private float x;

    private ParrafoPdf(TipografiaPdf tipografia, float ancho, float interlineado) {
        this.tipografia = tipografia;
        this.ancho = ancho;
        this.interlineado = interlineado;
    }

    /**
     * @param interlineado el alto del renglón, en veces el tamaño de la letra
     * @param trozos       van separados por un espacio; los que no traen texto se saltan
     */
    public static List<Renglon> partir(TipografiaPdf tipografia, float ancho, float interlineado,
                                       List<Trozo> trozos) {
        ParrafoPdf p = new ParrafoPdf(tipografia, ancho, interlineado);
        for (Trozo t : trozos) {
            if (t.dibujo() != null) {
                p.ponerDibujo(t);
            } else if (t.texto() != null && !t.texto().isBlank()) {
                p.ponerTexto(t);
            }
        }
        p.cerrar();
        return p.renglones;
    }

    public static List<Renglon> partir(TipografiaPdf tipografia, float ancho, float interlineado,
                                       Trozo... trozos) {
        return partir(tipografia, ancho, interlineado, List.of(trozos));
    }

    private void ponerDibujo(Trozo t) {
        if (x > 0f && x + t.ancho() > ancho) {
            cerrar();
        }
        actual.add(new Pedazo(x, null, t.estilo(), t.dibujo()));
        x += t.ancho() + tipografia.ancho(" ", t.estilo());
    }

    private void ponerTexto(Trozo t) {
        String[] parrafos = t.texto().replace("\r\n", "\n").replace('\r', '\n').strip().split("\n", -1);
        for (int i = 0; i < parrafos.length; i++) {
            if (i > 0) {
                cerrar();
            }
            StringBuilder linea = new StringBuilder();
            for (String palabra : parrafos[i].split("\\s")) {
                if (!palabra.isEmpty()) {
                    ponerPalabra(linea, palabra, t.estilo());
                }
            }
            soltar(linea, t.estilo());
        }
    }

    /** Añade la palabra a lo que lleva el renglón o, si no cabe, abre otro. */
    private void ponerPalabra(StringBuilder linea, String palabra, EstiloPdf estilo) {
        String candidata = linea.isEmpty() ? palabra : linea + " " + palabra;
        if (x + tipografia.ancho(candidata, estilo) <= ancho) {
            linea.setLength(0);
            linea.append(candidata);
            return;
        }
        soltar(linea, estilo);
        if (x > 0f) {
            cerrar();
        }
        int guion = palabra.lastIndexOf('-', palabra.length() - 2);
        if (guion > 0 && tipografia.ancho(palabra, estilo) > ancho) {
            // «Fernández-Maldonado» se parte en el guion.
            ponerPalabra(linea, palabra.substring(0, guion + 1), estilo);
            soltar(linea, estilo);
            cerrar();
            ponerPalabra(linea, palabra.substring(guion + 1), estilo);
            return;
        }
        // La que no cabe ni sola en un renglón se parte por letras.
        List<String> partes = RenglonesPdf.partir(tipografia, palabra, estilo, ancho);
        for (int i = 0; i < partes.size(); i++) {
            linea.setLength(0);
            linea.append(partes.get(i));
            if (i + 1 < partes.size()) {
                soltar(linea, estilo);
                cerrar();
            }
        }
    }

    private void soltar(StringBuilder linea, EstiloPdf estilo) {
        if (linea.isEmpty()) {
            return;
        }
        String texto = linea.toString();
        actual.add(new Pedazo(x, texto, estilo, null));
        x += tipografia.ancho(texto + " ", estilo);
        linea.setLength(0);
    }

    /** Cierra el renglón. Todos sus pedazos se apoyan en la misma línea, aunque midan distinto. */
    private void cerrar() {
        if (!actual.isEmpty()) {
            float mayor = (float) actual.stream().mapToDouble(p -> p.estilo().tamano()).max().orElse(0);
            renglones.add(new Linea(List.copyOf(actual), mayor, mayor * interlineado));
        }
        actual = new ArrayList<>();
        x = 0f;
    }

    private record Linea(List<Pedazo> pedazos, float letra, float alto) implements Renglon {

        @Override
        public void dibujar(LienzoPdf l, float x, float y, float ancho) {
            float arriba = y + (alto - letra) / 2f;
            for (Pedazo p : pedazos) {
                float suyo = arriba + (letra - p.estilo().tamano()) * TipografiaPdf.ASCENSO;
                if (p.dibujo() != null) {
                    p.dibujo().dibujar(l, x + p.x(), suyo);
                } else {
                    l.texto(x + p.x(), suyo, p.estilo(), p.texto());
                }
            }
        }
    }
}

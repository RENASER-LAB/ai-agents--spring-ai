package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.comun.pdf.ColoresPdf;
import com.renaser.ai.ai_engine.comun.pdf.EstiloPdf;
import com.renaser.ai.ai_engine.comun.pdf.FlujoPdf.Renglon;
import com.renaser.ai.ai_engine.comun.pdf.LienzoPdf;
import com.renaser.ai.ai_engine.comun.pdf.ParrafoPdf;
import com.renaser.ai.ai_engine.comun.pdf.ParrafoPdf.Trozo;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Las hojas del PDF del informe general: abre cada parte con su título, coloca filas de columnas una
 * debajo de otra y apunta qué hay en cada hoja, para ponerle después su barra y su pie.
 *
 * <p><b>Nada se recorta.</b> Una fila que no cabe en lo que queda pasa entera a la hoja siguiente;
 * si no cabe ni en una hoja vacía —una respuesta de tres folios—, cada columna sigue donde se quedó.
 */
final class HojasDelPdf {

    static final Color FILETE = new Color(0xE1E4EA);
    static final Color GRIS = new Color(0x5A6362);

    static final float MARGEN = 36.9f;
    static final float MARGEN_VERTICAL = 48.2f;
    /** La barra de arriba: una fila en las apaisadas, dos en las de una persona. */
    static final float BARRA = 23.25f;
    static final float BARRA_VERTICAL = 54f;
    /** Donde acaba lo escrito, contado desde abajo: detrás va el pie. */
    static final float PIE = 36f;
    /** Con menos sitio que esto, una fila que se va a partir empieza en la hoja siguiente. */
    private static final float MINIMO_PARA_EMPEZAR = 90f;
    /** Una hoja con más sitio libre que esta parte no se abandona: se vería vacía. */
    private static final float CASI_VACIA = 0.75f;

    /**
     * Una hoja, con lo que hay en ella.
     *
     * @param parte   el destino de la parte a la que pertenece
     * @param persona de quién es, o -1 si es de la comparación
     * @param etapa   de qué etapa de esa persona, o nula si es su resumen
     */
    record Hoja(int numero, String parte, int persona, String etapa) {
    }

    /** Lo que va en una columna. {@code x} se cuenta desde el margen. */
    record Celda(float x, float ancho, List<Renglon> renglones) {

        float alto() {
            return (float) renglones.stream().mapToDouble(Renglon::alto).sum();
        }
    }

    private final LienzoPdf lienzo;
    private final List<Hoja> hojas = new ArrayList<>();
    private Hoja actual;
    private String titulo;
    private String encima;
    private boolean apaisada;
    private List<Celda> cabecera = List.of();
    private float y;
    /** Dónde empieza lo escrito en la hoja actual: debajo del título y de los nombres de las columnas. */
    private float inicio;
    /** Lo mismo sin contar esos nombres: solo debajo del título. */
    private float bajoElTitulo;

    HojasDelPdf(LienzoPdf lienzo) {
        this.lienzo = lienzo;
    }

    LienzoPdf lienzo() {
        return lienzo;
    }

    List<Hoja> hojas() {
        return hojas;
    }

    float margen() {
        return apaisada ? MARGEN : MARGEN_VERTICAL;
    }

    float ancho() {
        return lienzo.ancho() - 2 * margen();
    }

    // ================================================================== abrir hojas

    /** Una parte de la comparación, en hoja apaisada. */
    void parte(String destino, String conTitulo) {
        abrir(destino, conTitulo, null, -1, null, true);
    }

    /**
     * Una parte del capítulo de una persona, en hoja vertical.
     *
     * @param nombre va encima del título, en las hojas de una etapa; nulo en su resumen
     */
    void dePersona(String destino, String conTitulo, String nombre, int persona, String etapa) {
        abrir(destino, conTitulo, nombre, persona, etapa, false);
    }

    private void abrir(String destino, String conTitulo, String sobreElTitulo, int persona, String etapa,
                       boolean enApaisado) {
        apaisada = enApaisado;
        titulo = conTitulo;
        encima = sobreElTitulo;
        cabecera = List.of();
        actual = new Hoja(0, destino, persona, etapa);
        nuevaHoja(false);
        lienzo.destino(destino);
    }

    private void nuevaHoja(boolean continua) {
        int numero = lienzo.nuevaPagina(apaisada);
        hojas.add(new Hoja(numero, actual.parte(), actual.persona(), actual.etapa()));
        y = apaisada ? BARRA + 17f : BARRA_VERTICAL + 30f;
        if (encima != null) {
            y = escribir(y, EstiloPdf.texto(11.25f, ColoresPdf.AZUL), encima) + 3f;
        }
        y = escribir(y, EstiloPdf.texto(apaisada ? 20.25f : 27f, ColoresPdf.TINTA).espaciado(-0.04f),
                continua ? titulo + ", continuación" : titulo) + 12f;
        bajoElTitulo = y;
        if (!cabecera.isEmpty()) {
            pintar(cabecera);
        }
        inicio = y;
    }

    private float escribir(float desde, EstiloPdf estilo, String texto) {
        float donde = desde;
        for (Renglon r : ParrafoPdf.partir(lienzo.tipografia(), ancho(), 1.12f, Trozo.de(texto, estilo))) {
            r.dibujar(lienzo, margen(), donde, ancho());
            donde += r.alto();
        }
        return donde;
    }

    /** Las hojas de otro PDF, reducidas para dejar sitio a la barra y al pie. */
    void importar(String destino, byte[] pdf, int persona, String etapa) {
        float libre = LienzoPdf.ALTO - BARRA_VERTICAL - 8f - 31f;
        float escala = libre / LienzoPdf.ALTO;
        float x = (LienzoPdf.ANCHO - LienzoPdf.ANCHO * escala) / 2f;
        List<Integer> nuevas = lienzo.importar(pdf, x, BARRA_VERTICAL + 8f, escala);
        lienzo.enPagina(nuevas.getFirst());
        lienzo.destino(destino);
        nuevas.forEach(n -> hojas.add(new Hoja(n, destino, persona, etapa)));
    }

    // ================================================================== escribir

    private float queda() {
        return lienzo.alto() - PIE - y;
    }

    private float hojaVacia() {
        return lienzo.alto() - PIE - inicio;
    }

    /** Si conviene pasar a otra hoja para algo de ese alto que no se quiere partir. */
    private boolean mejorEnOtra(float alto) {
        return alto > queda() && queda() < hojaVacia() * CASI_VACIA;
    }

    /** Un espacio en blanco, si no se está empezando la hoja. */
    void separar(float puntos) {
        if (y > inicio) {
            y += puntos;
        }
    }

    /** Cambia de hoja si no queda ese sitio: para no dejar un título solo al final. */
    void asegurar(float alto) {
        if (mejorEnOtra(alto)) {
            nuevaHoja(true);
        }
    }

    /** Lo que se repite arriba en cada hoja nueva mientras no se quite: los nombres de las columnas. */
    void cabecera(List<Celda> celdas) {
        cabecera = celdas;
        if (!celdas.isEmpty()) {
            asegurar(alto(celdas) + 30f);
            boolean empieza = y <= inicio;
            pintar(celdas);
            inicio = empieza ? y : inicio;
        }
    }

    /**
     * Una fila bajo su propia cabecera: van siempre juntas. Si caben enteras en una hoja no se parten,
     * salvo que la actual esté casi vacía; si no, la fila sigue en la otra hoja.
     *
     * @param siSigue lo que va arriba en las hojas siguientes, en lugar de la cabecera
     */
    void filaConCabecera(List<Celda> suya, List<Celda> siSigue, List<Celda> celdas) {
        cabecera = List.of();
        float todo = alto(suya) + alto(celdas);
        float hoja = lienzo.alto() - PIE - bajoElTitulo;
        boolean noEmpieza = queda() < alto(suya) + Math.min(alto(celdas), MINIMO_PARA_EMPEZAR);
        boolean mejorEntera = todo > queda() && todo <= hoja && queda() < hoja * CASI_VACIA;
        if (y > bajoElTitulo && (noEmpieza || mejorEntera)) {
            nuevaHoja(true);
        }
        cabecera = siSigue;
        pintar(suya);
        poner(0f, null, celdas);
        cabecera = List.of();
    }

    /** Si algo de ese alto ocuparía buena parte de una hoja: no se puede repetir en cada una. */
    boolean ocupaMucho(float alto) {
        return alto > (lienzo.alto() - PIE - bajoElTitulo) / 3f;
    }

    /** Un párrafo de lado a lado. */
    void parrafo(float interlineado, Trozo... trozos) {
        fila(0f, null, List.of(celda(0f, ancho(), interlineado, trozos)));
    }

    Celda celda(float x, float ancho, float interlineado, Trozo... trozos) {
        return new Celda(x, ancho, ParrafoPdf.partir(lienzo.tipografia(), ancho, interlineado, trozos));
    }

    /**
     * Una fila de columnas.
     *
     * @param aire   el espacio antes y después
     * @param filete la línea de arriba; nulo, sin ella
     */
    void fila(float aire, Color filete, List<Celda> celdas) {
        float alto = alto(celdas) + 2 * aire;
        if (mejorEnOtra(alto) && (alto <= hojaVacia() || queda() < MINIMO_PARA_EMPEZAR)) {
            nuevaHoja(true);
        }
        poner(aire, filete, celdas);
    }

    /** Columnas de texto seguido: empiezan aquí si hay sitio para empezar y siguen en la otra hoja. */
    void seguido(List<Celda> celdas) {
        asegurar(Math.min(alto(celdas), MINIMO_PARA_EMPEZAR));
        poner(0f, null, celdas);
    }

    private void poner(float aire, Color filete, List<Celda> celdas) {
        if (filete != null) {
            lienzo.linea(margen(), y, margen() + ancho(), y, filete, 0.75f);
        }
        y += aire;
        if (alto(celdas) <= queda()) {
            pintar(celdas);
        } else {
            repartir(celdas);
        }
        y += aire;
    }

    private void pintar(List<Celda> celdas) {
        for (Celda c : celdas) {
            float donde = y;
            for (Renglon r : c.renglones()) {
                r.dibujar(lienzo, margen() + c.x(), donde, c.ancho());
                donde += r.alto();
            }
        }
        y += alto(celdas);
    }

    /** Más alta que una hoja: en cada una va lo que cabe de cada columna. */
    private void repartir(List<Celda> celdas) {
        int[] van = new int[celdas.size()];
        boolean falta = true;
        while (falta) {
            falta = false;
            float masBajo = y;
            for (int i = 0; i < van.length; i++) {
                Celda c = celdas.get(i);
                float donde = y;
                // Al menos un renglón por hoja: si no, uno más alto que la hoja no acabaría nunca.
                boolean primero = true;
                while (van[i] < c.renglones().size()
                        && (primero || donde + c.renglones().get(van[i]).alto() <= lienzo.alto() - PIE)) {
                    Renglon r = c.renglones().get(van[i]++);
                    r.dibujar(lienzo, margen() + c.x(), donde, c.ancho());
                    donde += r.alto();
                    primero = false;
                }
                masBajo = Math.max(masBajo, donde);
                falta |= van[i] < c.renglones().size();
            }
            y = masBajo;
            if (falta) {
                nuevaHoja(true);
            }
        }
    }

    static float alto(List<Celda> celdas) {
        return (float) celdas.stream().mapToDouble(Celda::alto).max().orElse(0);
    }
}

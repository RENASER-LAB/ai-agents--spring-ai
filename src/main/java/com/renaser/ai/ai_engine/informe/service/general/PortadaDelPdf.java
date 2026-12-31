package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.comun.pdf.ColoresPdf;
import com.renaser.ai.ai_engine.comun.pdf.EstiloPdf;
import com.renaser.ai.ai_engine.comun.pdf.FlujoPdf.Renglon;
import com.renaser.ai.ai_engine.comun.pdf.LienzoPdf;
import com.renaser.ai.ai_engine.comun.pdf.ParrafoPdf;
import com.renaser.ai.ai_engine.comun.pdf.ParrafoPdf.Trozo;
import com.renaser.ai.ai_engine.comun.pdf.TipografiaPdf;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PersonaVista;
import com.renaser.ai.ai_engine.informe.service.FormatoDelInforme;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Capitulo;
import com.renaser.ai.ai_engine.informe.service.general.PdfDelInformeGeneral.Parte;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * La primera hoja del informe general, «Para decidir», que es también el índice: quién va primero y
 * por qué, las partes de la comparación, y una columna por persona con sus etapas y su página.
 *
 * <p>Es siempre una sola hoja. Si los textos son largos, se escriben más pequeños; nunca se cortan.
 */
final class PortadaDelPdf {

    private static final Color BORDE = new Color(0xDFE2E8);
    private static final Color BORDE_ENLACE = new Color(0xC9D3F3);
    private static final Color PRIMERA = new Color(0xF1F4FF);
    private static final Color PISTA = new Color(0xE6E9F2);
    private static final Color LLENO = new Color(0x92AAE6);
    private static final float HUECO = 6f;
    private static final float DENTRO = 9.5f;
    private static final float LETRA = 9.75f;
    private static final float LETRA_MINIMA = 6f;
    private static final float FILA_JUNTA = 19f;
    /** El blanco que puede quedar entre lo escrito y las etapas cuando sobra sitio. */
    private static final float SIN_USAR = 90f;
    private static final int CAMBIOS_MAXIMOS = 3;

    private final LienzoPdf l;
    private final TipografiaPdf t;
    private final InformeGeneral informe;
    private final List<Capitulo> capitulos;
    private final List<Parte> partes;
    private final float x = HojasDelPdf.MARGEN;
    private final float ancho;
    private float y = 25.5f;

    PortadaDelPdf(LienzoPdf lienzo, InformeGeneral informe, List<Capitulo> capitulos, List<Parte> partes) {
        this.l = lienzo;
        this.t = lienzo.tipografia();
        this.informe = informe;
        this.capitulos = capitulos;
        this.partes = partes;
        this.ancho = lienzo.ancho() - 2 * x;
    }

    void dibujar() {
        cabecera();
        if (informe.cambios().isEmpty()) {
            y += 7f;
        } else {
            desactualizado();
        }
        tesis();
        indice();
        personas();
    }

    // ================================================================== arriba

    private void cabecera() {
        EstiloPdf gris = EstiloPdf.texto(8.6f, HojasDelPdf.GRIS);
        l.rectanguloRedondeado(x, y - 1.5f, 15.5f, 12.5f, 2.5f, ColoresPdf.TINTA, null, 0f);
        l.texto(x + 3f, y + 1.2f, EstiloPdf.texto(7.5f, Color.WHITE).medio(), "EX");
        String generado = "Generado el " + FormatoDelInforme.fechaHora(informe.generadoEn()).replace(" ·", ",");
        l.textoDerecha(x + ancho, y, gris, generado);
        if (informe.empresa() != null) {
            l.texto(x + 21f, y, gris, informe.empresa());
        }
        y += 20f;
        y = parrafo(x, y, ancho, 1.25f, Trozo.de("Informe general", EstiloPdf.texto(11.25f, ColoresPdf.TINTA).medio()),
                Trozo.de(informe.vacante(), EstiloPdf.texto(11.25f, ColoresPdf.GRIS_MEDIO))) + 5f;
    }

    private void desactualizado() {
        List<String> cambios = new ArrayList<>(informe.cambios());
        if (cambios.size() > CAMBIOS_MAXIMOS) {
            int mas = cambios.size() - CAMBIOS_MAXIMOS + 1;
            cambios = new ArrayList<>(cambios.subList(0, CAMBIOS_MAXIMOS - 1));
            cambios.add("Y " + mas + " cambios más.");
        }
        EstiloPdf estilo = EstiloPdf.texto(8.6f, ColoresPdf.AZUL_OSCURO);
        List<Renglon> texto = ParrafoPdf.partir(t, ancho - 15f, 1.35f, Trozo.de("Desactualizado.", estilo.medio()),
                Trozo.de(String.join(" ", cambios) + " Los textos siguen siendo los de antes.", estilo));
        float alto = alto(texto) + 9f;
        l.rectanguloRedondeado(x, y, ancho, alto, 3f, ColoresPdf.HALO, null, 0f);
        pintar(texto, x + 7.5f, y + 4.5f, ancho);
        y += alto + 6f;
    }

    /** El titular, hecho con los datos, y al lado el porqué. */
    private void tesis() {
        float izquierda = (ancho - 24f) * 5f / 12f;
        float derecha = ancho - 24f - izquierda;
        List<Renglon> titular = ParrafoPdf.partir(t, izquierda, 1.1f, Trozo.de(informe.titular(),
                EstiloPdf.texto(informe.titular().length() > 70 ? 17f : 21.75f, ColoresPdf.TINTA).espaciado(-0.04f)));
        String porque = informe.textos().porQueVaPrimero();
        List<Renglon> texto = new ArrayList<>(ParrafoPdf.partir(t, derecha, 1.45f, Trozo.de(porque,
                EstiloPdf.texto(porque != null && porque.length() > 420 ? 9f : 10.1f, ColoresPdf.TINTA))));
        if (!informe.avisos().isEmpty()) {
            texto.addAll(ParrafoPdf.partir(t, derecha, 1.45f, Trozo.de(String.join(". ", informe.avisos()) + ".",
                    EstiloPdf.texto(8.6f, HojasDelPdf.GRIS))));
        }
        pintar(titular, x, y, izquierda);
        pintar(texto, x + izquierda + 24f, y, derecha);
        y += Math.max(alto(titular), alto(texto)) + 11f;
    }

    /** Las partes de la comparación, con su página. */
    private void indice() {
        EstiloPdf estilo = EstiloPdf.texto(8.6f, ColoresPdf.AZUL);
        float hueco = 4.5f;
        float suyo = (ancho - hueco * (partes.size() - 1)) / partes.size();
        float alto = 0f;
        List<List<Renglon>> textos = new ArrayList<>();
        for (Parte p : partes) {
            List<Renglon> r = ParrafoPdf.partir(t, suyo - 34f, 1.25f, Trozo.de(p.titulo(), estilo));
            textos.add(r);
            alto = Math.max(alto, alto(r) + 9f);
        }
        for (int i = 0; i < partes.size(); i++) {
            float donde = x + i * (suyo + hueco);
            l.rectanguloRedondeado(donde, y, suyo, alto, 3.75f, null, BORDE_ENLACE, 0.75f);
            pintar(textos.get(i), donde + 7.5f, y + (alto - alto(textos.get(i))) / 2f, suyo);
            l.textoDerecha(donde + suyo - 7.5f, y + (alto - 8.6f) / 2f, estilo.medio(),
                    String.valueOf(l.paginaDe(partes.get(i).destino())));
            l.enlaceInterno(donde, y, suyo, alto, partes.get(i).destino());
        }
        y += alto + 10f;
    }

    // ================================================================== las personas

    /** Lo de cada columna, medido con un tamaño de letra. */
    private record Columna(List<Renglon> nombre, List<Renglon> situacion, List<Renglon> linea) {
    }

    /**
     * Con qué medidas se dibujan las columnas.
     *
     * @param conDetalle si el riesgo crítico y los requisitos van escritos enteros
     */
    private record Medidas(float letra, float fila, boolean conDetalle) {
    }

    private void personas() {
        int cuantas = informe.personas().size();
        float suyo = (ancho - HUECO * (cuantas - 1)) / cuantas;
        float libre = l.alto() - HojasDelPdf.PIE + 2f - y;
        int filas = informe.etapas().size() + (capitulos.isEmpty() ? 0 : 1);
        Medidas m = medidas(suyo - 2 * DENTRO, libre, filas);
        List<Columna> columnas = columnas(suyo - 2 * DENTRO, m);
        float nombre = mayor(columnas.stream().map(Columna::nombre).toList());
        float situacion = mayor(columnas.stream().map(Columna::situacion).toList());
        // Con dos personas y una etapa sobra media hoja: las columnas no se estiran hasta abajo.
        float alto = Math.min(libre, altoDeArriba(columnas) + filas * m.fila() + SIN_USAR);
        for (int i = 0; i < cuantas; i++) {
            float donde = x + i * (suyo + HUECO);
            boolean primera = i == 0;
            l.rectanguloRedondeado(donde, y, suyo, alto, 4.5f, primera ? PRIMERA : Color.WHITE,
                    primera ? ColoresPdf.AZUL : BORDE, 0.75f);
            columna(i, columnas.get(i), donde + DENTRO, suyo - 2 * DENTRO, nombre, situacion);
            etapas(i, donde + DENTRO, y + alto - 5f - filas * m.fila(), suyo - 2 * DENTRO, m.fila());
        }
    }

    /**
     * Las más grandes con las que todo cabe. Antes de callarse el detalle de un riesgo se junta todo y
     * se baja la letra; si ni así cabe, ese detalle está en «Lado a lado» y en el resumen de la persona.
     */
    private Medidas medidas(float suyo, float libre, int filas) {
        float comoda = Math.min(30f, Math.max(FILA_JUNTA, libre * 0.46f / filas));
        List<Medidas> posibles = new ArrayList<>();
        posibles.addAll(bajando(8.5f, comoda, true));
        posibles.addAll(bajando(7f, FILA_JUNTA, true));
        posibles.addAll(bajando(LETRA_MINIMA, FILA_JUNTA, false));
        return posibles.stream()
                .filter(m -> altoDeArriba(columnas(suyo, m)) + filas * m.fila() + 9f <= libre)
                .findFirst().orElse(posibles.getLast());
    }

    private static List<Medidas> bajando(float hasta, float fila, boolean conDetalle) {
        List<Medidas> salida = new ArrayList<>();
        for (float letra = LETRA; letra >= hasta; letra -= 0.25f) {
            salida.add(new Medidas(letra, fila, conDetalle));
        }
        return salida;
    }

    private List<Columna> columnas(float suyo, Medidas m) {
        float letra = m.letra();
        boolean conDetalle = m.conDetalle();
        List<Columna> salida = new ArrayList<>();
        for (int i = 0; i < informe.personas().size(); i++) {
            PersonaVista p = informe.personas().get(i);
            EstiloPdf nombre = EstiloPdf.texto(10.5f, ColoresPdf.TINTA);
            String bajo = p.completa() ? p.frente() : p.etapasHechas();
            List<Trozo> linea = new ArrayList<>();
            EstiloPdf rojo = EstiloPdf.texto(letra, ColoresPdf.ROJO);
            linea.add(Trozo.de(informe.textos().lineas().get(i), EstiloPdf.texto(letra, ColoresPdf.TINTA)));
            p.requisitos().forEach(r -> linea.add(Trozo.de(conDetalle ? "No cumple: "
                    + FrasesConDatos.conPunto(r) : "No cumple un requisito.", rojo)));
            if (!p.criticos().isEmpty()) {
                linea.add(Trozo.de(conDetalle ? "Riesgo crítico: "
                        + enMinuscula(FrasesConDatos.conPunto(p.criticos().getFirst().texto()))
                        : "Tiene un riesgo crítico.", rojo));
            }
            salida.add(new Columna(
                    ParrafoPdf.partir(t, suyo, 1.25f, Trozo.de(p.lugar() + ".º", nombre.conColor(HojasDelPdf.GRIS)),
                            Trozo.de(p.nombre(), nombre.medio())),
                    ParrafoPdf.partir(t, suyo, 1.3f, Trozo.de(bajo, EstiloPdf.texto(8.25f, ColoresPdf.GRIS_MEDIO))),
                    ParrafoPdf.partir(t, suyo, 1.42f, linea)));
        }
        return salida;
    }

    /** Como en la maqueta: tras los dos puntos sigue en minúscula, salvo una sigla o una cita. */
    private static String enMinuscula(String texto) {
        boolean sigla = texto.length() > 1 && Character.isUpperCase(texto.charAt(1));
        return sigla ? texto : texto.substring(0, 1).toLowerCase(Locale.ROOT) + texto.substring(1);
    }

    private static float altoDeArriba(List<Columna> columnas) {
        return 10f + mayor(columnas.stream().map(Columna::nombre).toList()) + 31f
                + mayor(columnas.stream().map(Columna::situacion).toList()) + 6f
                + mayor(columnas.stream().map(Columna::linea).toList());
    }

    private void columna(int cual, Columna c, float donde, float suyo, float altoNombre, float altoSituacion) {
        float yy = y + 10f;
        pintar(c.nombre(), donde, yy, suyo);
        if (!capitulos.isEmpty()) {
            l.enlaceInterno(donde, yy, suyo, alto(c.nombre()), PdfDelInformeGeneral.dePersona(cual));
        }
        yy += altoNombre + 3f;
        PersonaVista p = informe.personas().get(cual);
        // Sin pesos en la vacante no hay ponderada: no se inventa una.
        l.texto(donde, yy, EstiloPdf.texto(27f, cual == 0 ? ColoresPdf.AZUL : ColoresPdf.TINTA).espaciado(-0.05f),
                p.ponderada() == null ? FormatoDelInforme.HUECO : p.ponderada());
        yy += 28f;
        pintar(c.situacion(), donde, yy, suyo);
        yy += altoSituacion + 6f;
        pintar(c.linea(), donde, yy, suyo);
    }

    /** El resumen y cada etapa, con su nota, su barra y su página. */
    private void etapas(int cual, float donde, float desde, float suyo, float fila) {
        float yy = desde;
        EstiloPdf texto = EstiloPdf.texto(9f, ColoresPdf.TINTA);
        if (!capitulos.isEmpty()) {
            l.linea(donde, yy, donde + suyo, yy, BORDE, 0.75f);
            l.texto(donde, yy + (fila - 9f) / 2f, texto.medio(), "Resumen");
            pagina(donde, yy, suyo, fila, PdfDelInformeGeneral.dePersona(cual), (fila - 9f) / 2f);
            yy += fila;
        }
        List<EtapaVista> etapas = informe.etapas();
        for (int i = 0; i < etapas.size(); i++) {
            EtapaVista e = etapas.get(i);
            Integer nota = informe.personas().get(cual).notas().get(i);
            l.linea(donde, yy, donde + suyo, yy, BORDE, 0.75f);
            float baja = (fila - 9f - 5.5f) / 2f;
            String nombre = EtapasDelInformeGeneral.PRUEBA.equals(e.codigo()) ? "Prueba" : e.nombre();
            if (nota == null) {
                EstiloPdf gris = texto.conColor(HojasDelPdf.GRIS);
                float libre = suyo - t.ancho("Aún sin nota", gris) - 6f;
                l.texto(donde, yy + (fila - 9f) / 2f, queQuepa(nombre, gris, libre), nombre);
                l.textoDerecha(donde + suyo, yy + (fila - 9f) / 2f, gris, "Aún sin nota");
            } else {
                boolean conPagina = PdfDelInformeGeneral.tieneDetalle(capitulos, cual, e.codigo());
                float finDeNota = donde + suyo - (capitulos.isEmpty() ? 0f : 36f);
                String cifra = String.valueOf(nota);
                l.textoDerecha(finDeNota, yy + baja, texto.medio(), cifra);
                float libre = finDeNota - donde - t.ancho(cifra, texto.medio()) - 4f;
                l.texto(donde, yy + baja, queQuepa(nombre, texto, libre), nombre);
                barra(donde, yy + baja + 11.5f, suyo, nota, cual == 0);
                if (conPagina) {
                    pagina(donde, yy, suyo, fila, PdfDelInformeGeneral.deEtapa(cual, e.codigo()), baja);
                }
            }
            yy += fila;
        }
    }

    private EstiloPdf queQuepa(String texto, EstiloPdf estilo, float libre) {
        float mide = t.ancho(texto, estilo);
        return mide <= libre ? estilo : estilo.conTamano(estilo.tamano() * libre / mide);
    }

    private void barra(float donde, float yy, float suyo, int nota, boolean primera) {
        l.rectanguloRedondeado(donde, yy, suyo, 3f, 1.5f, PISTA, null, 0f);
        if (nota > 0) {
            l.rectanguloRedondeado(donde, yy, Math.max(3f, suyo * Math.min(100, nota) / 100f), 3f, 1.5f,
                    primera ? ColoresPdf.AZUL : LLENO, null, 0f);
        }
    }

    private void pagina(float donde, float yy, float suyo, float fila, String destino, float baja) {
        EstiloPdf estilo = EstiloPdf.texto(9f, ColoresPdf.AZUL);
        String texto = "pág. " + l.paginaDe(destino);
        float mide = t.ancho(texto, estilo);
        l.textoDerecha(donde + suyo, yy + baja, estilo, texto);
        l.linea(donde + suyo - mide, yy + baja + 10f, donde + suyo, yy + baja + 10f, ColoresPdf.AZUL, 0.5f);
        l.enlaceInterno(donde, yy, suyo, fila, destino);
    }

    // ================================================================== piezas

    private float parrafo(float donde, float desde, float suyo, float interlineado, Trozo... trozos) {
        List<Renglon> r = ParrafoPdf.partir(t, suyo, interlineado, trozos);
        pintar(r, donde, desde, suyo);
        return desde + alto(r);
    }

    private void pintar(List<Renglon> renglones, float donde, float desde, float suyo) {
        float yy = desde;
        for (Renglon r : renglones) {
            r.dibujar(l, donde, yy, suyo);
            yy += r.alto();
        }
    }

    private static float alto(List<Renglon> renglones) {
        return (float) renglones.stream().mapToDouble(Renglon::alto).sum();
    }

    private static float mayor(List<List<Renglon>> columnas) {
        return (float) columnas.stream().mapToDouble(PortadaDelPdf::alto).max().orElse(0);
    }
}

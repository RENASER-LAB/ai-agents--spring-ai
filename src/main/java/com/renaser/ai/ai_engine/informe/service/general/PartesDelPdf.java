package com.renaser.ai.ai_engine.informe.service.general;

import static com.renaser.ai.ai_engine.informe.service.FormatoDelInforme.hay;

import com.renaser.ai.ai_engine.comun.pdf.ColoresPdf;
import com.renaser.ai.ai_engine.comun.pdf.EstiloPdf;
import com.renaser.ai.ai_engine.comun.pdf.FlujoPdf.Renglon;
import com.renaser.ai.ai_engine.comun.pdf.LienzoPdf;
import com.renaser.ai.ai_engine.comun.pdf.ParrafoPdf;
import com.renaser.ai.ai_engine.comun.pdf.ParrafoPdf.Trozo;
import com.renaser.ai.ai_engine.comun.pdf.TipografiaPdf;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.Enlace;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CriterioVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.DueloVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EtapaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.NotaDeCriterio;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PersonaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Pregunta;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PreguntaVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PrioridadVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.PuntoComparado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.RespuestaComun;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.TextosVista;
import com.renaser.ai.ai_engine.informe.service.PdfDelInforme;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Capitulo;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral.Detalle;
import com.renaser.ai.ai_engine.informe.service.general.HojasDelPdf.Celda;
import com.renaser.ai.ai_engine.informe.service.general.PdfDelInformeGeneral.Parte;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

/** Las partes del PDF del informe general que van detrás de la portada: la comparación y las personas. */
final class PartesDelPdf {

    private static final String SIN_NOTA = "Aún sin nota";
    private static final float CON_AIRE = 1.45f;
    private static final float HUECO = 9f;
    private static final Color PISTA = new Color(0xE6E9F2);
    private static final Color LLENO = new Color(0x92AAE6);
    private static final Color CIFRAS = new Color(0xEEF2FF);
    private static final Color CIFRAS_TEXTO = new Color(0x3B4F8F);

    private static final EstiloPdf TABLA = EstiloPdf.texto(8.6f, ColoresPdf.TINTA);
    private static final EstiloPdf TABLA_GRIS = EstiloPdf.texto(8.25f, HojasDelPdf.GRIS);
    private static final EstiloPdf NOMBRE = EstiloPdf.texto(9.75f, ColoresPdf.TINTA).medio();
    private static final EstiloPdf LEIDO = EstiloPdf.texto(10.5f, ColoresPdf.TINTA);
    private static final EstiloPdf LEIDO_AZUL = LEIDO.conColor(ColoresPdf.AZUL);
    private static final EstiloPdf SUBTITULO = EstiloPdf.texto(11.25f, ColoresPdf.TINTA).medio();

    private final HojasDelPdf hojas;
    private final LienzoPdf l;
    private final TipografiaPdf t;
    private final InformeGeneral informe;
    private final List<PersonaVista> personas;
    private final TextosVista textos;
    private final List<Capitulo> capitulos;

    PartesDelPdf(HojasDelPdf hojas, InformeGeneral informe, List<Capitulo> capitulos) {
        this.hojas = hojas;
        this.l = hojas.lienzo();
        this.t = l.tipografia();
        this.informe = informe;
        this.personas = informe.personas();
        this.textos = informe.textos();
        this.capitulos = capitulos;
    }

    /** Dibuja la comparación y dice qué partes salieron: la que no tiene nada que decir no sale. */
    List<Parte> comparacion() {
        List<Parte> salida = new ArrayList<>();
        salida.add(abrir("lado", "Lado a lado", "Lado a lado"));
        ladoALado();
        if (!informe.criterios().isEmpty()) {
            salida.add(abrir("criterios", "Criterio por criterio", "Criterios"));
            criterios();
        }
        salida.add(abrir("frente", "Uno frente al siguiente", "Uno a uno"));
        duelos();
        if (!textos.prioridades().isEmpty()) {
            salida.add(abrir("importa", "Según lo que más te importe", "Prioridades"));
            prioridades();
            if (!textos.paraTodos().isEmpty()) {
                hojas.separar(21f);
                List<Celda> titulo = List.of(conEspacio(0f, hojas.ancho(), ParrafoPdf.partir(t, hojas.ancho(), 1.3f,
                        Trozo.de("Preguntas de entrevista para todos",
                                EstiloPdf.texto(18f, ColoresPdf.TINTA).espaciado(-0.03f))), 8f));
                hojas.filaConCabecera(titulo, titulo, paraTodos());
            }
        } else if (!textos.paraTodos().isEmpty()) {
            salida.add(abrir("importa", "Preguntas de entrevista para todos", "Para todos"));
            hojas.fila(8f, null, paraTodos());
        }
        if (!informe.preguntas().isEmpty()) {
            salida.add(abrir("respuestas", "La misma pregunta, distintas respuestas", "Respuestas"));
            respuestas();
        }
        if (textos.porPersona().stream().anyMatch(p -> !p.isEmpty())) {
            salida.add(abrir("entrevista", "Qué preguntar a cada persona", "Entrevista"));
            entrevista();
        }
        return salida;
    }

    private Parte abrir(String destino, String titulo, String corto) {
        hojas.parte(destino, titulo);
        return new Parte(destino, titulo, corto);
    }

    // ================================================================== una columna por persona

    /** El ancho de la primera columna, la de los rótulos. */
    private static final float ROTULOS = 104f;

    private float anchoDeColumna(float rotulos, int cuantas) {
        return (hojas.ancho() - rotulos - (rotulos > 0f ? HUECO : 0f) - HUECO * (cuantas - 1)) / cuantas;
    }

    private float columna(float rotulos, int cuantas, int i) {
        return rotulos + (rotulos > 0f ? HUECO : 0f) + i * (anchoDeColumna(rotulos, cuantas) + HUECO);
    }

    /** Los nombres de las personas, que se repiten arriba en cada hoja de una tabla. */
    private void nombresDeColumna(boolean conLugar) {
        float suyo = anchoDeColumna(ROTULOS, personas.size());
        List<Celda> celdas = new ArrayList<>();
        for (int i = 0; i < personas.size(); i++) {
            PersonaVista p = personas.get(i);
            Trozo nombre = Trozo.de(p.corto(), NOMBRE);
            List<Renglon> texto = conLugar
                    ? ParrafoPdf.partir(t, suyo, 1.35f, Trozo.de(p.lugar() + ".º", TABLA_GRIS), nombre)
                    : ParrafoPdf.partir(t, suyo, 1.35f, nombre);
            List<Renglon> conAire = new ArrayList<>(conEnlace(texto, destinoDe(i)));
            conAire.add(vacio(5f));
            celdas.add(new Celda(columna(ROTULOS, personas.size(), i), suyo, conAire));
        }
        hojas.cabecera(celdas);
    }

    /** El resumen de esa persona, o nulo si en este archivo no está. */
    private String destinoDe(int i) {
        return capitulos.isEmpty() ? null : PdfDelInformeGeneral.dePersona(i);
    }

    private String destinoDe(int i, String etapa) {
        return PdfDelInformeGeneral.tieneDetalle(capitulos, i, etapa) ? PdfDelInformeGeneral.deEtapa(i, etapa)
                : destinoDe(i);
    }

    private List<Renglon> conEnlace(List<Renglon> renglones, String destino) {
        if (destino == null) {
            return renglones;
        }
        return renglones.stream().<Renglon>map(r -> new Renglon() {
            @Override
            public float alto() {
                return r.alto();
            }

            @Override
            public void dibujar(LienzoPdf lienzo, float x, float y, float ancho) {
                r.dibujar(lienzo, x, y, ancho);
                lienzo.enlaceInterno(x, y, ancho, r.alto(), destino);
            }
        }).toList();
    }

    private static Renglon vacio(float alto) {
        return dibujo(alto, (lienzo, x, y, ancho) -> { });
    }

    /** Lo que dibuja un renglón que no es de texto. */
    private interface Pincel {
        void dibujar(LienzoPdf lienzo, float x, float y, float ancho);
    }

    private static Renglon dibujo(float alto, Pincel pincel) {
        return new Renglon() {
            @Override
            public float alto() {
                return alto;
            }

            @Override
            public void dibujar(LienzoPdf lienzo, float x, float y, float ancho) {
                pincel.dibujar(lienzo, x, y, ancho);
            }
        };
    }

    // ================================================================== lado a lado

    private void ladoALado() {
        nombresDeColumna(true);
        List<EtapaVista> etapas = informe.etapas();
        if (etapas.size() > 1 && personas.stream().anyMatch(p -> p.ponderada() != null)) {
            ponderada();
        }
        // La etapa más avanzada, arriba.
        for (int e = etapas.size() - 1; e >= 0; e--) {
            etapa(e, etapas.get(e));
        }
        dato("Experiencia", p -> List.of(Trozo.de(p.experiencia(), TABLA)));
        dato("Último puesto", p -> List.of(Trozo.de(p.ultimoPuesto(), TABLA), Trozo.de(p.ultimoDetalle(), TABLA_GRIS)));
        dato("Formación", p -> List.of(Trozo.de(p.formacion(), TABLA)));
        dato("Lo más fuerte", p -> List.of(Trozo.de(oSinDato(p.masFuerte()), TABLA)));
        dato("Lo más riesgoso", PartesDelPdf::riesgo);
        if (personas.stream().anyMatch(p -> !p.requisitos().isEmpty())) {
            dato("Requisitos", p -> p.requisitos().isEmpty() ? List.of(Trozo.de("Los marcó todos", TABLA))
                    : p.requisitos().stream().map(r -> Trozo.de("No cumple: " + FrasesConDatos.conPunto(r),
                            TABLA.conColor(ColoresPdf.ROJO))).toList());
        }
        dato("Por verificar", p -> List.of(Trozo.de(
                p.porVerificar().size() == 1 ? "1 punto" : p.porVerificar().size() + " puntos", TABLA)));
    }

    private static String oSinDato(String texto) {
        return hay(texto) ? texto : ArmadoDeLaComparacion.SIN_DATO;
    }

    private static List<Trozo> riesgo(PersonaVista p) {
        if (p.masRiesgoso() == null) {
            return List.of(Trozo.de("Ninguno encontrado", TABLA));
        }
        EstiloPdf rojo = TABLA.conColor(ColoresPdf.ROJO);
        return p.criticos().isEmpty() ? List.of(Trozo.de(p.masRiesgoso(), TABLA))
                : List.of(Trozo.de("Riesgo crítico.", rojo.medio()), Trozo.de(p.masRiesgoso(), rojo));
    }

    /** Solo se marca la mejor entre quienes tienen todas las etapas: con menos, no es comparable. */
    private void ponderada() {
        double mejor = personas.stream().filter(p -> p.completa() && p.ponderadaValor() != null)
                .mapToDouble(p -> p.ponderadaValor().doubleValue()).max().orElse(-1);
        filaDeNotas("Nota ponderada", "con las etapas a las que llegó", i -> {
            PersonaVista p = personas.get(i);
            if (p.ponderada() == null) {
                return sinNota();
            }
            double suya = p.ponderadaValor().doubleValue();
            return nota(p.ponderada(), 17.25f, (float) suya, p.completa() && suya == mejor, p.etapasHechas(),
                    destinoDe(i));
        });
    }

    private void etapa(int cual, EtapaVista etapa) {
        int mejor = personas.stream().map(p -> p.notas().get(cual)).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(-1);
        filaDeNotas(etapa.nombre(), etapa.peso(), i -> {
            Integer suya = personas.get(i).notas().get(cual);
            return suya == null ? sinNota() : nota(String.valueOf(suya), 12.75f, suya, suya == mejor, null,
                    destinoDe(i, etapa.codigo()));
        });
    }

    private void filaDeNotas(String rotulo, String bajo, IntFunction<List<Renglon>> deCadaUna) {
        List<Renglon> primero = new ArrayList<>(ParrafoPdf.partir(t, ROTULOS, 1.3f,
                Trozo.de(rotulo, EstiloPdf.texto(9.75f, ColoresPdf.TINTA).medio())));
        primero.addAll(ParrafoPdf.partir(t, ROTULOS, 1.3f, Trozo.de(bajo, TABLA_GRIS)));
        fila(primero, deCadaUna);
    }

    private void dato(String rotulo, java.util.function.Function<PersonaVista, List<Trozo>> valor) {
        float suyo = anchoDeColumna(ROTULOS, personas.size());
        fila(ParrafoPdf.partir(t, ROTULOS, 1.3f, Trozo.de(rotulo, EstiloPdf.texto(9.75f, ColoresPdf.TINTA).medio())),
                i -> ParrafoPdf.partir(t, suyo, 1.38f, valor.apply(personas.get(i))));
    }

    private void fila(List<Renglon> rotulo, IntFunction<List<Renglon>> deCadaUna) {
        float suyo = anchoDeColumna(ROTULOS, personas.size());
        List<Celda> celdas = new ArrayList<>();
        celdas.add(new Celda(0f, ROTULOS, rotulo));
        for (int i = 0; i < personas.size(); i++) {
            celdas.add(new Celda(columna(ROTULOS, personas.size(), i), suyo, deCadaUna.apply(i)));
        }
        hojas.fila(4f, HojasDelPdf.FILETE, celdas);
    }

    private List<Renglon> sinNota() {
        return ParrafoPdf.partir(t, ROTULOS, 1.5f, Trozo.de(SIN_NOTA, TABLA_GRIS));
    }

    /** La cifra, que lleva a su detalle, lo que haya que decir de ella y su barra. */
    private List<Renglon> nota(String cifra, float letra, float valor, boolean mejor, String bajo, String destino) {
        EstiloPdf estilo = EstiloPdf.texto(letra, mejor ? ColoresPdf.AZUL : ColoresPdf.TINTA).espaciado(-0.03f);
        List<Renglon> salida = new ArrayList<>(conEnlace(List.of(dibujo(letra * 1.12f,
                (lienzo, x, y, ancho) -> lienzo.texto(x, y, mejor ? estilo.medio() : estilo, cifra))), destino));
        if (bajo != null) {
            salida.addAll(ParrafoPdf.partir(t, ROTULOS, 1.3f, Trozo.de(bajo, TABLA_GRIS)));
        }
        salida.add(dibujo(6.5f, (lienzo, x, y, ancho) -> {
            float largo = ancho * 0.82f;
            lienzo.rectanguloRedondeado(x, y + 2f, largo, 3f, 1.5f, PISTA, null, 0f);
            if (valor > 0f) {
                lienzo.rectanguloRedondeado(x, y + 2f, Math.max(3f, largo * Math.min(100f, valor) / 100f), 3f, 1.5f,
                        mejor ? ColoresPdf.AZUL : LLENO, null, 0f);
            }
        }));
        return salida;
    }

    // ================================================================== criterio por criterio

    private void criterios() {
        nombresDeColumna(false);
        for (int e = informe.etapas().size() - 1; e >= 0; e--) {
            EtapaVista etapa = informe.etapas().get(e);
            List<CriterioVista> suyos = informe.criterios().stream()
                    .filter(c -> c.etapa().equals(etapa.codigo())).toList();
            if (suyos.isEmpty()) {
                continue;
            }
            hojas.separar(5f);
            hojas.asegurar(18f + HojasDelPdf.alto(celdas(suyos.getFirst())));
            hojas.parrafo(1.5f, Trozo.de(etapa.nombre(), TABLA.conColor(ColoresPdf.AZUL).medio()));
            suyos.forEach(c -> hojas.fila(4f, HojasDelPdf.FILETE, celdas(c)));
        }
    }

    private List<Celda> celdas(CriterioVista c) {
        float suyo = anchoDeColumna(ROTULOS, personas.size());
        int mejor = c.notas().stream().filter(Objects::nonNull).mapToInt(NotaDeCriterio::porcentaje).max().orElse(-1);
        List<Celda> celdas = new ArrayList<>();
        celdas.add(hojas.celda(0f, ROTULOS, 1.36f, Trozo.de(c.nombre(), TABLA.medio()),
                Trozo.de(c.version(), TABLA_GRIS)));
        for (int i = 0; i < personas.size(); i++) {
            NotaDeCriterio n = c.notas().get(i);
            List<Trozo> trozos = n == null ? List.of(Trozo.de(c.sinNota().get(i), TABLA_GRIS))
                    : conNota(n, n.porcentaje() == mejor);
            celdas.add(new Celda(columna(ROTULOS, personas.size(), i), suyo,
                    ParrafoPdf.partir(t, suyo, 1.36f, trozos)));
        }
        return celdas;
    }

    private static List<Trozo> conNota(NotaDeCriterio n, boolean mejor) {
        List<Trozo> trozos = new ArrayList<>();
        trozos.add(Trozo.de(n.nota(), EstiloPdf.texto(9.75f, mejor ? ColoresPdf.AZUL : ColoresPdf.TINTA).medio()));
        trozos.add(Trozo.de(n.sobre(), TABLA_GRIS));
        trozos.addAll(delAjuste(n, TABLA, TABLA_GRIS));
        trozos.add(Trozo.de(n.porque(), TABLA));
        return trozos;
    }

    /** El lápiz de una nota que alguien del equipo ajustó, y su motivo. */
    private static List<Trozo> delAjuste(NotaDeCriterio n, EstiloPdf estilo, EstiloPdf gris) {
        if (!n.ajustada()) {
            return List.of();
        }
        return List.of(Trozo.dibujo(9f, estilo, (lienzo, x, y) -> PdfDelInforme.lapiz(lienzo, x, y - 1f, ColoresPdf.AZUL)),
                Trozo.de(hay(n.motivoAjuste()) ? "Ajustada: " + FrasesConDatos.conPunto(n.motivoAjuste())
                        : "Ajustada a mano.", gris));
    }

    // ================================================================== uno frente al siguiente

    private void duelos() {
        float hueco = 33f;
        float suyo = (hojas.ancho() - hueco) / 2f;
        List<DueloVista> duelos = textos.duelos();
        for (int i = 0; i < duelos.size(); i += 2) {
            List<Celda> par = new ArrayList<>();
            par.add(new Celda(0f, suyo, duelo(duelos.get(i), suyo)));
            if (i + 1 < duelos.size()) {
                par.add(new Celda(suyo + hueco, suyo, duelo(duelos.get(i + 1), suyo)));
            }
            hojas.fila(0f, null, par);
            hojas.separar(22f);
        }
    }

    private List<Renglon> duelo(DueloVista d, float ancho) {
        List<Renglon> salida = new ArrayList<>();
        salida.add(raya());
        String quienes = d.nombreVa() + " y " + d.nombreSigue();
        EstiloPdf titulo = EstiloPdf.texto(14f, ColoresPdf.TINTA).medio();
        EstiloPdf chico = EstiloPdf.texto(9f, HojasDelPdf.GRIS);
        boolean caben = t.ancho(quienes, titulo) + t.ancho(d.ventaja(), chico) + 14f <= ancho;
        if (caben) {
            salida.add(dibujo(21f, (lienzo, x, y, w) -> {
                lienzo.texto(x, y, titulo, quienes);
                lienzo.textoDerecha(x + w, y + 4f, chico, d.ventaja());
            }));
        } else {
            salida.addAll(ParrafoPdf.partir(t, ancho, 1.3f, Trozo.de(quienes, titulo)));
            salida.addAll(ParrafoPdf.partir(t, ancho, 1.4f, Trozo.de(d.ventaja(), chico)));
        }
        salida.add(vacio(3f));
        parrafoCon(salida, ancho, d.nombreVa() + " va antes.", d.porque(), LEIDO);
        parrafoCon(salida, ancho, "En qué es mejor " + d.nombreSigue() + ".", d.mejorDelOtro(), LEIDO);
        parrafoCon(salida, ancho, "Qué cambiaría el orden.", d.cambiaria(), LEIDO_AZUL);
        return salida;
    }

    private void parrafoCon(List<Renglon> salida, float ancho, String rotulo, String texto, EstiloPdf estilo) {
        if (hay(texto)) {
            salida.addAll(ParrafoPdf.partir(t, ancho, CON_AIRE, Trozo.de(rotulo, estilo.medio()), Trozo.de(texto, estilo)));
            salida.add(vacio(5f));
        }
    }

    private static Renglon raya() {
        return dibujo(9f, (lienzo, x, y, ancho) -> lienzo.linea(x, y, x + ancho, y, ColoresPdf.TINTA, 1.5f));
    }

    // ================================================================== según lo que más te importe

    private void prioridades() {
        float libre = hojas.ancho() - 30f;
        float necesitas = libre * 5f / 13f;
        float quien = libre * 2f / 13f;
        for (PrioridadVista p : textos.prioridades()) {
            hojas.fila(10f, HojasDelPdf.FILETE, List.of(
                    hojas.celda(0f, necesitas, 1.3f, Trozo.de("Si necesitas " + p.necesitas(),
                            EstiloPdf.texto(13f, ColoresPdf.TINTA))),
                    hojas.celda(necesitas + 15f, quien, 1.2f, Trozo.de(p.nombre(),
                                    EstiloPdf.texto(14f, ColoresPdf.AZUL).medio()),
                            Trozo.de("va " + p.lugar() + ".º", TABLA_GRIS)),
                    hojas.celda(necesitas + quien + 30f, libre * 6f / 13f, CON_AIRE, Trozo.de(p.motivo(), LEIDO))));
        }
    }

    private List<Celda> paraTodos() {
        float hueco = 30f;
        float suyo = (hojas.ancho() - hueco) / 2f;
        List<Celda> celdas = new ArrayList<>();
        for (int i = 0; i < textos.paraTodos().size(); i++) {
            celdas.add(new Celda(i * (suyo + hueco), suyo, pregunta(textos.paraTodos().get(i), suyo, 11.25f)));
        }
        return celdas;
    }

    /** Una columna con un espacio en blanco al final. */
    private static Celda conEspacio(float x, float ancho, List<Renglon> renglones, float espacio) {
        List<Renglon> salida = new ArrayList<>(renglones);
        salida.add(vacio(espacio));
        return new Celda(x, ancho, salida);
    }

    private List<Renglon> pregunta(Pregunta p, float ancho, float letra) {
        List<Renglon> salida = new ArrayList<>(ParrafoPdf.partir(t, ancho, 1.35f,
                Trozo.de(p.pregunta(), EstiloPdf.texto(letra, ColoresPdf.TINTA).medio())));
        salida.add(vacio(4f));
        aclaracion(salida, ancho, "Aclara", p.aclara());
        aclaracion(salida, ancho, "Buena respuesta", p.buenaRespuesta());
        return salida;
    }

    private void aclaracion(List<Renglon> salida, float ancho, String rotulo, String texto) {
        EstiloPdf estilo = EstiloPdf.texto(9.2f, ColoresPdf.TINTA);
        salida.addAll(ParrafoPdf.partir(t, ancho, 1.4f, Trozo.de(rotulo, estilo.conColor(HojasDelPdf.GRIS))));
        salida.addAll(ParrafoPdf.partir(t, ancho, 1.4f, Trozo.de(texto, estilo)));
        salida.add(vacio(3f));
    }

    // ================================================================== la misma pregunta

    private void respuestas() {
        for (int i = 0; i < informe.preguntas().size(); i++) {
            PreguntaVista p = informe.preguntas().get(i);
            Celda pregunta = conEspacio(0f, hojas.ancho(), ParrafoPdf.partir(t, hojas.ancho(), 1.35f,
                    Trozo.de(p.enunciado(), EstiloPdf.texto(13f, ColoresPdf.TINTA).medio())), 6f);
            // La pregunta sale entera una vez; donde sus respuestas siguen en otra hoja, con su número.
            List<Celda> siSigue = conLosNombres(conEspacio(0f, hojas.ancho(), ParrafoPdf.partir(t, hojas.ancho(),
                    1.35f, Trozo.de("Respuestas a la pregunta " + (i + 1),
                            EstiloPdf.texto(11f, ColoresPdf.TINTA).medio())), 4f), p);
            boolean aparte = hojas.ocupaMucho(pregunta.alto());
            if (aparte) {
                hojas.seguido(List.of(pregunta));
            }
            hojas.filaConCabecera(aparte ? siSigue : conLosNombres(pregunta, p), siSigue, lasRespuestas(p));
            hojas.separar(20f);
        }
    }

    /** Quiénes respondieron esa pregunta, por su sitio en el informe. */
    private List<Integer> quienesRespondieron(PreguntaVista p) {
        return IntStream.range(0, personas.size()).filter(i -> p.respuestas().get(i) != null).boxed().toList();
    }

    /** La pregunta, o su número, de lado a lado y, debajo, el nombre de cada columna. */
    private List<Celda> conLosNombres(Celda pregunta, PreguntaVista p) {
        List<Integer> quienes = quienesRespondieron(p);
        float suyo = anchoDeColumna(0f, quienes.size());
        List<Celda> salida = new ArrayList<>(List.of(pregunta));
        for (int c = 0; c < quienes.size(); c++) {
            List<Renglon> nombre = new ArrayList<>(List.of(vacio(pregunta.alto()), raya()));
            nombre.addAll(ParrafoPdf.partir(t, suyo, 1.4f, Trozo.de(personas.get(quienes.get(c)).corto(), NOMBRE)));
            salida.add(conEspacio(columna(0f, quienes.size(), c), suyo, nombre, 3f));
        }
        return salida;
    }

    private List<Celda> lasRespuestas(PreguntaVista p) {
        List<Integer> quienes = quienesRespondieron(p);
        float suyo = anchoDeColumna(0f, quienes.size());
        List<Celda> salida = new ArrayList<>();
        for (int c = 0; c < quienes.size(); c++) {
            RespuestaComun r = p.respuestas().get(quienes.get(c));
            List<Renglon> texto = new ArrayList<>(ParrafoPdf.partir(t, suyo, CON_AIRE,
                    Trozo.de(r.respuesta(), EstiloPdf.texto(9.75f, ColoresPdf.TINTA))));
            if (hay(r.demostro())) {
                texto.add(vacio(5f));
                texto.addAll(ParrafoPdf.partir(t, suyo, CON_AIRE,
                        Trozo.de(r.demostro(), EstiloPdf.texto(9.75f, ColoresPdf.AZUL))));
            }
            salida.add(new Celda(columna(0f, quienes.size(), c), suyo, texto));
        }
        return salida;
    }

    // ================================================================== qué preguntar a cada persona

    private void entrevista() {
        int cuantas = personas.size();
        float suyo = anchoDeColumna(0f, cuantas);
        List<Celda> nombres = new ArrayList<>();
        List<Celda> celdas = new ArrayList<>();
        for (int i = 0; i < cuantas; i++) {
            float x = columna(0f, cuantas, i);
            List<Renglon> nombre = new ArrayList<>(List.of(raya()));
            nombre.addAll(ParrafoPdf.partir(t, suyo, 1.35f, Trozo.de(personas.get(i).corto(),
                    EstiloPdf.texto(13.5f, ColoresPdf.TINTA).medio())));
            nombre.add(vacio(6f));
            nombres.add(new Celda(x, suyo, nombre));
            List<Renglon> suyas = new ArrayList<>();
            for (Pregunta p : textos.porPersona().get(i)) {
                suyas.addAll(pregunta(p, suyo, 10.1f));
                suyas.add(vacio(9f));
            }
            if (suyas.isEmpty()) {
                suyas.addAll(ParrafoPdf.partir(t, suyo, CON_AIRE, Trozo.de("Sin dudas pendientes.", TABLA_GRIS)));
            }
            celdas.add(new Celda(x, suyo, suyas));
        }
        hojas.cabecera(nombres);
        hojas.fila(0f, null, celdas);
    }

    // ================================================================== el capítulo de cada persona

    void capitulos() {
        for (int i = 0; i < capitulos.size(); i++) {
            Capitulo c = capitulos.get(i);
            resumen(i, c);
            for (Detalle d : c.detalles()) {
                String destino = PdfDelInformeGeneral.deEtapa(i, d.etapa());
                if (d.informe() != null) {
                    hojas.importar(destino, d.informe(), i, d.etapa());
                } else {
                    sinInforme(i, c.persona(), d.etapa(), destino);
                }
            }
        }
    }

    private void resumen(int cual, Capitulo c) {
        PersonaVista p = c.persona();
        hojas.dePersona(PdfDelInformeGeneral.dePersona(cual), p.nombre(), null, cual, null);
        String linea = textos.lineas().get(cual);
        if (hay(linea)) {
            hojas.parrafo(1.4f, Trozo.de(linea, EstiloPdf.texto(13.5f, new Color(0x33393A))));
            hojas.separar(14f);
        }
        cifras(cual, p);
        hojas.separar(18f);
        ficha("Experiencia", Trozo.de(p.experiencia(), LEIDO));
        ficha("Último puesto", Trozo.de(p.ultimoPuesto(), LEIDO),
                Trozo.de(p.ultimoDetalle(), LEIDO.conColor(HojasDelPdf.GRIS)));
        ficha("Formación", Trozo.de(p.formacion(), LEIDO));
        if (!c.enlaces().isEmpty()) {
            enlaces(c.enlaces());
        }
        hojas.separar(16f);
        fuertesYDebiles(p);
        if (!p.requisitos().isEmpty()) {
            lista("Requisitos que no cumple", p.requisitos().stream()
                    .map(r -> new PuntoComparado(r, null, null)).toList(), ColoresPdf.ROJO);
        }
        lista(p.criticos().size() == 1 ? "Riesgo crítico" : "Riesgos críticos", p.criticos(), ColoresPdf.ROJO);
        lista("Por verificar en la entrevista", p.porVerificar(), ColoresPdf.TINTA);
    }

    /** Su puesto, su ponderada y cada etapa: pulsar una nota abre su detalle. */
    private void cifras(int cual, PersonaVista p) {
        List<Cifra> cifras = new ArrayList<>();
        cifras.add(new Cifra(p.lugar() + ".º", "puesto", null));
        if (informe.etapas().size() > 1 && p.ponderada() != null) {
            cifras.add(new Cifra(p.ponderada(), p.completa() ? "ponderada" : "ponderada, " + p.etapasHechas(), null));
        }
        for (int e = 0; e < informe.etapas().size(); e++) {
            EtapaVista etapa = informe.etapas().get(e);
            Integer nota = p.notas().get(e);
            cifras.add(nota == null ? new Cifra("—", etapa.nombre() + ", aún sin nota", null)
                    : new Cifra(String.valueOf(nota), etapa.nombre(), destinoDe(cual, etapa.codigo())));
        }
        int porFila = 4;
        int filas = (cifras.size() + porFila - 1) / porFila;
        float dentro = 15f;
        float suyo = (hojas.ancho() - 2 * dentro - 9f * (porFila - 1)) / porFila;
        float altoFila = 0f;
        List<List<Renglon>> rotulos = new ArrayList<>();
        for (Cifra c : cifras) {
            List<Renglon> r = ParrafoPdf.partir(t, suyo, 1.3f, Trozo.de(c.rotulo(), EstiloPdf.texto(8.6f, CIFRAS_TEXTO)));
            rotulos.add(r);
            altoFila = Math.max(altoFila, 25f + (float) r.stream().mapToDouble(Renglon::alto).sum());
        }
        float deCadaFila = altoFila + 9f;
        hojas.fila(0f, null, List.of(new Celda(0f, hojas.ancho(), List.of(
                dibujo(filas * deCadaFila + 15f, (lienzo, x, y, ancho) -> {
                    lienzo.rectanguloRedondeado(x, y, ancho, filas * deCadaFila + 15f, 4.5f, CIFRAS, null, 0f);
                    for (int i = 0; i < cifras.size(); i++) {
                        float cx = x + dentro + (i % porFila) * (suyo + 9f);
                        float cy = y + 12f + (i / porFila) * deCadaFila;
                        lienzo.texto(cx, cy, EstiloPdf.texto(21f, ColoresPdf.AZUL).espaciado(-0.04f), cifras.get(i).valor());
                        float yy = cy + 25f;
                        for (Renglon r : rotulos.get(i)) {
                            r.dibujar(lienzo, cx, yy, suyo);
                            yy += r.alto();
                        }
                        if (cifras.get(i).destino() != null) {
                            lienzo.enlaceInterno(cx, cy, suyo, yy - cy, cifras.get(i).destino());
                        }
                    }
                })))));
    }

    private record Cifra(String valor, String rotulo, String destino) {
    }

    private void ficha(String rotulo, Trozo... valor) {
        hojas.fila(5.5f, HojasDelPdf.FILETE, List.of(
                hojas.celda(0f, 78f, 1.4f, Trozo.de(rotulo, LEIDO.conColor(HojasDelPdf.GRIS))),
                hojas.celda(82f, hojas.ancho() - 82f, 1.4f, valor)));
    }

    /** El CV y las redes, cada uno con su enlace; si no caben en una línea, siguen en otra. */
    private void enlaces(List<Enlace> enlaces) {
        float ancho = hojas.ancho() - 82f;
        List<Renglon> renglones = new ArrayList<>();
        List<Enlace> enLinea = new ArrayList<>();
        float van = 0f;
        for (Enlace e : enlaces) {
            float mide = t.ancho(e.rotulo(), LEIDO_AZUL) + 14f;
            if (!enLinea.isEmpty() && van + mide > ancho) {
                renglones.add(lineaDeEnlaces(List.copyOf(enLinea)));
                enLinea.clear();
                van = 0f;
            }
            enLinea.add(e);
            van += mide;
        }
        renglones.add(lineaDeEnlaces(List.copyOf(enLinea)));
        hojas.fila(5.5f, HojasDelPdf.FILETE, List.of(
                hojas.celda(0f, 78f, 1.4f, Trozo.de("Enlaces", LEIDO.conColor(HojasDelPdf.GRIS))),
                new Celda(82f, ancho, renglones)));
    }

    private static Renglon lineaDeEnlaces(List<Enlace> enlaces) {
        return dibujo(15f, (lienzo, x, y, ancho) -> {
            float donde = x;
            for (Enlace e : enlaces) {
                float mide = lienzo.texto(donde, y + 2f, LEIDO_AZUL, e.rotulo());
                lienzo.linea(donde, y + 13f, donde + mide, y + 13f, ColoresPdf.AZUL, 0.5f);
                lienzo.enlace(donde, y, mide, 14f, e.url());
                donde += mide + 14f;
            }
        });
    }

    private void fuertesYDebiles(PersonaVista p) {
        if (p.fuertes().isEmpty() && p.fortalecer().isEmpty()) {
            return;
        }
        float hueco = 21f;
        float suyo = (hojas.ancho() - hueco) / 2f;
        hojas.seguido(List.of(
                new Celda(0f, suyo, conTitulo("Puntos fuertes", p.fuertes(), suyo, ColoresPdf.TINTA)),
                new Celda(suyo + hueco, suyo, conTitulo("Puntos a fortalecer", p.fortalecer(), suyo, ColoresPdf.TINTA))));
        hojas.separar(14f);
    }

    private void lista(String titulo, List<PuntoComparado> puntos, Color color) {
        if (puntos.isEmpty()) {
            return;
        }
        hojas.seguido(List.of(new Celda(0f, hojas.ancho(), conTitulo(titulo, puntos, hojas.ancho(), color))));
        hojas.separar(14f);
    }

    private List<Renglon> conTitulo(String titulo, List<PuntoComparado> puntos, float ancho, Color color) {
        List<Renglon> salida = new ArrayList<>(ParrafoPdf.partir(t, ancho, 1.5f,
                Trozo.de(titulo, SUBTITULO.conColor(color))));
        salida.add(vacio(3f));
        if (puntos.isEmpty()) {
            salida.addAll(ParrafoPdf.partir(t, ancho, CON_AIRE, Trozo.de(ArmadoDeLaComparacion.SIN_DATO,
                    LEIDO.conColor(HojasDelPdf.GRIS))));
        }
        EstiloPdf estilo = LEIDO.conColor(color);
        for (PuntoComparado p : puntos) {
            List<Renglon> texto = ParrafoPdf.partir(t, ancho - 12f, CON_AIRE, Trozo.de(p.texto(), estilo),
                    Trozo.de(p.detalle(), LEIDO_AZUL),
                    Trozo.de("Demostrado".equals(p.estado()) ? null : p.estado(), TABLA_GRIS));
            for (int i = 0; i < texto.size(); i++) {
                Renglon r = texto.get(i);
                boolean primero = i == 0;
                salida.add(dibujo(r.alto(), (lienzo, x, y, w) -> {
                    if (primero) {
                        lienzo.circulo(x + 3f, y + r.alto() / 2f, 1.7f, color, null, 0f);
                    }
                    r.dibujar(lienzo, x + 12f, y, w - 12f);
                }));
            }
            salida.add(vacio(3f));
        }
        return salida;
    }

    /** La Simulación y la Validación no tienen informe propio: van sus notas y el porqué de cada una. */
    private void sinInforme(int cual, PersonaVista p, String etapa, String destino) {
        String nombre = PdfDelInformeGeneral.nombreDe(informe, etapa);
        hojas.dePersona(destino, nombre, p.nombre(), cual, etapa);
        int donde = informe.etapas().stream().map(EtapaVista::codigo).toList().indexOf(etapa);
        hojas.parrafo(1.4f, Trozo.de(p.notas().get(donde) + " de 100", EstiloPdf.texto(13.5f, new Color(0x33393A))));
        hojas.separar(14f);
        List<CriterioVista> suyos = informe.criterios().stream()
                .filter(c -> c.etapa().equals(etapa) && c.notas().get(cual) != null).toList();
        if (suyos.isEmpty()) {
            return;
        }
        hojas.parrafo(1.6f, Trozo.de("El porqué de cada nota", SUBTITULO));
        hojas.separar(3f);
        for (CriterioVista c : suyos) {
            NotaDeCriterio n = c.notas().get(cual);
            List<Trozo> texto = new ArrayList<>(Arrays.asList(
                    Trozo.de(c.nombre() + ", " + n.nota() + (n.sobre() == null ? "" : " " + n.sobre()) + ".",
                            LEIDO.medio())));
            texto.addAll(delAjuste(n, LEIDO, LEIDO.conColor(HojasDelPdf.GRIS)));
            texto.add(Trozo.de(hay(n.porque()) ? n.porque() : "Sin explicación escrita.", LEIDO));
            hojas.fila(6f, HojasDelPdf.FILETE, List.of(new Celda(0f, hojas.ancho(),
                    ParrafoPdf.partir(t, hojas.ancho(), CON_AIRE, texto))));
        }
    }
}

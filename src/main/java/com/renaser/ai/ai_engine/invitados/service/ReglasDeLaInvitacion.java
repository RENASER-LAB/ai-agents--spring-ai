package com.renaser.ai.ai_engine.invitados.service;

import com.renaser.ai.ai_engine.whatsapp.service.TextosDeWhatsapp;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Cómo se escribe lo que llega del script de Drive y lo que sale hacia el CRM (V97). Sin base de
 * datos ni Spring: una regla por dato, en un solo sitio.
 */
public final class ReglasDeLaInvitacion {

    /** Lo que va en {@code {{3}}} de la plantilla cuando no se sabe por dónde postuló. */
    public static final String PLATAFORMA_DESCONOCIDA = "una plataforma de empleo";

    public static final String INDEED = "INDEED";
    public static final String BUMERAN = "BUMERAN";
    public static final String OTRA = "OTRA";

    /** Las plataformas que entiende EX y cómo se nombran en el mensaje. OTRA no tiene nombre. */
    private static final Map<String, String> NOMBRES = Map.of(INDEED, "Indeed", BUMERAN, "Bumeran");

    static final int LARGO_DEL_ARCHIVO = 200;
    static final int LARGO_DEL_NOMBRE = 200;
    static final int LARGO_DEL_CORREO = 254;

    private static final Locale ES = Locale.forLanguageTag("es");

    private ReglasDeLaInvitacion() {}

    /** El correo en minúsculas y sin ningún espacio; nulo si no hay. */
    public static String correo(String escrito) {
        if (escrito == null) {
            return null;
        }
        StringBuilder limpio = new StringBuilder(escrito.length());
        escrito.codePoints()
                .filter(c -> !Character.isWhitespace(c) && !Character.isSpaceChar(c))
                .forEach(limpio::appendCodePoint);
        return limpio.toString().toLowerCase(Locale.ROOT);
    }

    /**
     * Si un correo ya limpio tiene forma de correo: algo, una sola arroba y un dominio con punto,
     * sin que el punto quede al principio ni al final. No pretende validar el buzón: el correo ya
     * salió desde Drive.
     */
    public static boolean esCorreo(String limpio) {
        if (limpio == null || limpio.isEmpty() || limpio.length() > LARGO_DEL_CORREO) {
            return false;
        }
        int arroba = limpio.indexOf('@');
        if (arroba <= 0 || arroba != limpio.lastIndexOf('@')) {
            return false;
        }
        String dominio = limpio.substring(arroba + 1);
        int punto = dominio.lastIndexOf('.');
        return punto > 0 && punto < dominio.length() - 1 && !dominio.startsWith(".")
                && !dominio.contains("..");
    }

    /**
     * La plataforma como se guarda: {@code INDEED}, {@code BUMERAN} u {@code OTRA}; nula si no vino.
     * Una que EX no conoce se guarda como {@code OTRA}: es un dato de cortesía para el mensaje y
     * no merece perder la invitación.
     */
    public static String plataforma(String escrita) {
        if (escrita == null || escrita.isBlank()) {
            return null;
        }
        String codigo = escrita.trim().toUpperCase(Locale.ROOT);
        return NOMBRES.containsKey(codigo) ? codigo : OTRA;
    }

    /** Cómo se nombra en el mensaje: «Indeed», «Bumeran» o {@value #PLATAFORMA_DESCONOCIDA}. */
    public static String plataformaParaElMensaje(String guardada) {
        return guardada == null ? PLATAFORMA_DESCONOCIDA
                : NOMBRES.getOrDefault(guardada, PLATAFORMA_DESCONOCIDA);
    }

    /**
     * El nombre de pila para el saludo: la primera palabra, con mayúscula inicial si llegó todo en
     * mayúsculas o todo en minúsculas («JUAN PÉREZ» → «Juan»). Hasta 60 caracteres.
     */
    public static String nombreDePila(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "";
        }
        String limpio = nombre.strip();
        int espacio = 0;
        while (espacio < limpio.length() && !Character.isWhitespace(limpio.charAt(espacio))) {
            espacio++;
        }
        String primero = limpio.substring(0, espacio);
        if (primero.equals(primero.toUpperCase(ES)) || primero.equals(primero.toLowerCase(ES))) {
            primero = primero.substring(0, 1).toUpperCase(ES) + primero.substring(1).toLowerCase(ES);
        }
        return TextosDeWhatsapp.cortar(primero, TextosDeWhatsapp.LARGO_DEL_NOMBRE);
    }

    /** El nombre completo como se guarda: sin espacios a los lados y hasta 200 caracteres. */
    public static String nombre(String escrito) {
        if (escrito == null || escrito.isBlank()) {
            return null;
        }
        String limpio = escrito.strip();
        return limpio.length() > LARGO_DEL_NOMBRE ? limpio.substring(0, LARGO_DEL_NOMBRE) : limpio;
    }

    /** El título de la vacante como viaja al CRM: hasta 60 caracteres, como en los avisos. */
    public static String tituloParaElMensaje(String titulo) {
        return titulo == null ? "" : TextosDeWhatsapp.cortar(titulo, TextosDeWhatsapp.LARGO_DE_LA_VACANTE);
    }

    /**
     * La hora en que salió el correo: ISO 8601 con zona ({@code 2026-12-02T10:15:00-05:00}) o en
     * UTC ({@code …Z}). Vacío si no se entiende.
     */
    public static Optional<Instant> instante(String escrito) {
        if (escrito == null || escrito.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(OffsetDateTime.parse(escrito.trim()).toInstant());
        } catch (DateTimeParseException conZona) {
            try {
                return Optional.of(Instant.parse(escrito.trim()));
            } catch (DateTimeParseException sinZona) {
                return Optional.empty();
            }
        }
    }
}

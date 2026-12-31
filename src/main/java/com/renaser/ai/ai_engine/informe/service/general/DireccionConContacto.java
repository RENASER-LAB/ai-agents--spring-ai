package com.renaser.ai.ai_engine.informe.service.general;

import com.renaser.ai.ai_engine.informe.service.general.SinNombres.Palabra;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Si la dirección de un enlace lleva dentro el celular o el correo de alguien: {@code wa.me/51987654321},
 * {@code ?c=ana%40correo.pe}. Ese enlace no va en los archivos del informe general.
 *
 * <p>Se mira lo que dice la dirección, también lo escrito con «%», con las mismas reglas que tapan un
 * celular o un correo en un texto. En una dirección hay además números largos que no son de nadie —el id
 * de una página, una firma, una fecha—: esos no cuentan.
 */
final class DireccionConContacto {

    /** Una dirección dentro de otra puede venir codificada más de una vez. */
    private static final int VECES_CODIFICADA = 5;
    private static final Pattern PORCENTAJE_SUELTO = Pattern.compile("%(?![0-9a-fA-F]{2})");
    private static final Pattern FIN_DE_DOMINIO = Pattern.compile("\\.\\p{L}{2}");
    /** Las que sirven para escribir o llamar a alguien: el número que llevan es el suyo, sea del país que sea. */
    private static final Pattern PARA_LLAMAR = Pattern.compile(
            "(?<![\\p{L}\\d])(?:wa\\.me/|whatsapp\\.com/|whatsapp:|tel:|sms:|callto:)", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMERO_LARGO = Pattern.compile("\\d(?:[ .()-]{0,3}\\d){7}");
    /** Lo que va delante de un celular: «?phone=», «/cel-», «telefono:». */
    private static final Set<String> DICEN_CELULAR = Set.of("tel", "telf", "telefono", "fono", "phone", "cel", "celu",
            "celular", "movil", "mobile", "whatsapp", "wsp", "wa");
    /** Sus páginas llevan un número de nueve cifras o más que no es un celular. */
    private static final List<String> NUMERAN_SUS_PAGINAS = List.of("linkedin.com", "github.com", "google.com",
            "vimeo.com", "behance.net");
    private static final int SIN_EL_PAIS = 9;
    private static final int GRUPO_MINIMO = 3;

    private DireccionConContacto() {
    }

    static boolean lleva(String direccion) {
        if (direccion == null) {
            return false;
        }
        String clara = descifrada(direccion);
        return SinNombres.correos(clara).stream().anyMatch(DireccionConContacto::esUnCorreo)
                || esParaLlamar(clara)
                || SinNombres.celulares(clara).stream().anyMatch(c -> esUnCelular(direccion, clara, c));
    }

    /** La dirección sin «%40» ni «+» por espacios. Nunca falla: un «%» suelto es un «%». */
    private static String descifrada(String direccion) {
        String clara = direccion;
        for (int i = 0; i < VECES_CODIFICADA; i++) {
            String antes = clara;
            clara = URLDecoder.decode(PORCENTAJE_SUELTO.matcher(antes).replaceAll("%25"), StandardCharsets.UTF_8);
            if (clara.equals(antes)) {
                break;
            }
        }
        return clara;
    }

    /** «paquete@1.2.3» no es un correo: detrás del punto de un dominio van letras. */
    private static boolean esUnCorreo(Palabra correo) {
        return FIN_DE_DOMINIO.matcher(correo.texto()).find(correo.texto().indexOf('@'));
    }

    private static boolean esParaLlamar(String clara) {
        Matcher para = PARA_LLAMAR.matcher(clara);
        return para.find() && NUMERO_LARGO.matcher(clara).find(para.end());
    }

    private static boolean esUnCelular(String direccion, String clara, Palabra numero) {
        String antes = palabraDeDelante(clara, numero.desde());
        if (DICEN_CELULAR.contains(antes)) {
            return true;
        }
        boolean dentroDeOtraCosa = numero.desde() > 0 && Character.isLetter(clara.charAt(numero.desde() - 1))
                || numero.hasta() < clara.length() && Character.isLetter(clara.charAt(numero.hasta()));
        if (dentroDeOtraCosa || !vaEnGrupos(numero.texto())) {
            return false;
        }
        boolean conElPais = numero.texto().chars().filter(Character::isDigit).count() > SIN_EL_PAIS;
        // «?id=987654321», «#gid=987654321» o la página de un sitio que las numera.
        boolean esUnId = "id".equals(antes) || antes.endsWith("id") && clara.charAt(numero.desde() - 1) == '=';
        return conElPais || !esUnId && NUMERAN_SUS_PAGINAS.stream().noneMatch(sitio -> esDe(sitio, direccion));
    }

    /** «987-654-321», y no «9-12-2025-10», que es una fecha. */
    private static boolean vaEnGrupos(String numero) {
        String[] grupos = numero.replaceFirst("^\\D*+(?:00)?51\\D++", "").split("\\D++");
        for (String grupo : grupos) {
            if (!grupo.isEmpty() && grupo.length() < GRUPO_MINIMO) {
                return false;
            }
        }
        return true;
    }

    private static boolean esDe(String sitio, String direccion) {
        String servidor;
        try {
            servidor = URI.create(direccion.strip()).getHost();
        } catch (IllegalArgumentException noEsUnaDireccion) {
            return false;
        }
        String suyo = servidor == null ? "" : servidor.toLowerCase(Locale.ROOT);
        return suyo.equals(sitio) || suyo.endsWith("." + sitio);
    }

    /** La palabra que va delante de un número, con lo que la separa en medio: «phone» en «phone=+51…». */
    private static String palabraDeDelante(String clara, int numero) {
        int hasta = numero;
        while (hasta > 0 && !Character.isLetterOrDigit(clara.charAt(hasta - 1))) {
            hasta--;
        }
        int desde = hasta;
        while (desde > 0 && Character.isLetter(clara.charAt(desde - 1))) {
            desde--;
        }
        return SinNombres.plana(clara.substring(desde, hasta));
    }
}

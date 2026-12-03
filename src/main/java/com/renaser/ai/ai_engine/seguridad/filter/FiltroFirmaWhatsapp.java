package com.renaser.ai.ai_engine.seguridad.filter;

import com.renaser.ai.ai_engine.whatsapp.service.FirmaWhatsapp;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.function.Supplier;

/**
 * La puerta de {@code /api/v1/integraciones/**}: solo pasa lo que viene con la firma del bot
 * (V73). Ver {@link FirmaWhatsapp}.
 *
 * <p>Desde la V97 sirve también a la puerta del script de Drive
 * ({@code /api/v1/integraciones/drive/**}): la misma firma, pero con su propio secreto, su propia
 * autoridad ({@link #AUTORIDAD_DRIVE}) y un cuerpo más grande, porque el historial llega en tandas
 * de hasta 200 invitaciones. Un filtro por puerta: la firma de una no abre la otra.
 *
 * <p>Lee el cuerpo entero antes de dejar pasar —la firma es sobre él— y se lo vuelve a servir al
 * controlador tal cual. La firma cubre también la ruta: la de {@code /bajas} no vale en
 * {@code /vinculos}. Con la firma mala, sin ella o con una marca de más de cinco minutos,
 * contesta 401 aquí mismo: la petición no llega a ningún controlador, así que no se hace nada.
 *
 * <p>⚠️ No es un {@code @Component}, a propósito: Spring Boot registraría un filtro así para
 * TODAS las rutas, y el portal y el panel empezarían a pedir una firma que no tienen. Lo crea
 * {@code ConfiguracionSeguridad} solo para su cadena.
 */
@Slf4j
public class FiltroFirmaWhatsapp extends OncePerRequestFilter {

    /** La autoridad que da una firma válida: es lo único que acepta la cadena de integraciones. */
    public static final String AUTORIDAD = "INTEGRACION_WHATSAPP";

    /** La que da la firma del script de Drive (V97): solo la acepta su cadena. */
    public static final String AUTORIDAD_DRIVE = "INTEGRACION_DRIVE";

    /** Un mensaje del bot es pequeño; esto evita que alguien sin firma nos haga leer megas. */
    static final int MAXIMO_DE_BYTES = 64 * 1024;

    /** Una tanda de 200 invitaciones del script de Drive cabe de sobra (V97). */
    public static final int MAXIMO_DE_BYTES_DRIVE = 1024 * 1024;

    private final Supplier<String> secreto;
    private final Clock reloj;
    private final String autoridadQueDa;
    private final String quienFirma;
    private final String principal;
    private final int maximoDeBytes;

    /** La puerta del bot de WhatsApp. */
    public FiltroFirmaWhatsapp(Supplier<String> secreto, Clock reloj) {
        this(secreto, reloj, AUTORIDAD, "el bot de WhatsApp", "bot-whatsapp", MAXIMO_DE_BYTES);
    }

    /**
     * Una puerta firmada cualquiera.
     *
     * @param autoridad     la que da una firma válida, y la única que su cadena acepta
     * @param quienFirma    quién firma, para el texto del 401 («el script de Drive»)
     * @param principal     el nombre con que queda identificada la llamada
     * @param maximoDeBytes lo más que se lee del cuerpo antes de comprobar la firma
     */
    public FiltroFirmaWhatsapp(Supplier<String> secreto, Clock reloj, String autoridad,
                               String quienFirma, String principal, int maximoDeBytes) {
        this.secreto = secreto;
        this.reloj = reloj;
        this.autoridadQueDa = autoridad;
        this.quienFirma = quienFirma;
        this.principal = principal;
        this.maximoDeBytes = maximoDeBytes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        byte[] cuerpo = request.getInputStream().readNBytes(maximoDeBytes + 1);
        // La ruta firmada es el path tal como llegó, sin host ni query.
        boolean valida = cuerpo.length <= maximoDeBytes && FirmaWhatsapp.esValida(secreto.get(),
                request.getHeader(FirmaWhatsapp.CABECERA_MARCA),
                request.getHeader(FirmaWhatsapp.CABECERA_FIRMA), request.getRequestURI(), cuerpo,
                reloj.instant());
        if (!valida) {
            log.warn("Llamada de integración rechazada por firma: {} {}", request.getMethod(),
                    request.getRequestURI());
            SecurityContextHolder.clearContext();
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            // Los errores de EX hacia el bot llevan {codigo, texto}, como los de /vinculos.
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"codigo\":\"FIRMA_INVALIDA\","
                    + "\"texto\":\"Esta ruta solo acepta llamadas firmadas por " + quienFirma + "\"}");
            return;
        }
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(autoridadQueDa))));
        chain.doFilter(new CuerpoRepetible(request, cuerpo), response);
    }

    /** La misma petición, con el cuerpo ya leído servido otra vez. */
    static final class CuerpoRepetible extends HttpServletRequestWrapper {

        private final byte[] cuerpo;

        CuerpoRepetible(HttpServletRequest request, byte[] cuerpo) {
            super(request);
            this.cuerpo = cuerpo;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream origen = new ByteArrayInputStream(cuerpo);
            return new ServletInputStream() {
                @Override
                public boolean isFinished() {
                    return origen.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException("Lectura síncrona solamente");
                }

                @Override
                public int read() {
                    return origen.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return origen.read(b, off, len);
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return cuerpo.length;
        }

        @Override
        public long getContentLengthLong() {
            return cuerpo.length;
        }
    }
}

package com.renaser.ai.ai_engine.informe.service.impl;

import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa;
import com.renaser.ai.ai_engine.ai.service.ColaCalificacionIa.Seguimiento;
import com.renaser.ai.ai_engine.informe.dto.DtosInforme.ArchivoArmado;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.CandidatoVista;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Comparacion;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.EntradaAlInforme;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.InformeGeneral;
import com.renaser.ai.ai_engine.informe.dto.DtosInformeGeneral.Persona;
import com.renaser.ai.ai_engine.informe.entity.InformeGeneralGuardado;
import com.renaser.ai.ai_engine.informe.service.FormatoDelInforme;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante;
import com.renaser.ai.ai_engine.informe.service.OrdenDeLaVacante.Orden;
import com.renaser.ai.ai_engine.informe.service.ServicioInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.ArmadoDeLaComparacion;
import com.renaser.ai.ai_engine.informe.service.general.CambiosDelInforme;
import com.renaser.ai.ai_engine.informe.service.general.CapitulosDelInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante.Calificado;
import com.renaser.ai.ai_engine.informe.service.general.ElegidosDeLaVacante.Elegidos;
import com.renaser.ai.ai_engine.informe.service.general.EtapasDelInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.FrasesConDatos;
import com.renaser.ai.ai_engine.informe.service.general.GuardadoDelInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.PdfDelInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.VistaDelInformeGeneral;
import com.renaser.ai.ai_engine.informe.service.general.VistaDelInformeGeneral.Alguien;
import com.renaser.ai.ai_engine.informe.service.general.VistaDelInformeGeneral.DeLaVacante;
import com.renaser.ai.ai_engine.informe.service.general.VistaDelInformeGeneral.Situacion;
import com.renaser.ai.ai_engine.organizacion.entity.Organizacion;
import com.renaser.ai.ai_engine.organizacion.repository.OrganizacionRepository;
import com.renaser.ai.ai_engine.perfilintegral.dto.DtosPerfilIntegral.FilaRanking;
import com.renaser.ai.ai_engine.perfilintegral.entity.NotaEtapa;
import com.renaser.ai.ai_engine.perfilintegral.repository.NotaEtapaRepository;
import com.renaser.ai.ai_engine.perfilintegral.service.ServicioPerfilIntegralPanel;
import com.renaser.ai.ai_engine.pesos.entity.Etapa;
import com.renaser.ai.ai_engine.postulacion.entity.Postulacion;
import com.renaser.ai.ai_engine.postulacion.repository.PostulacionRepository;
import com.renaser.ai.ai_engine.seguridad.dto.ContextoUsuario;
import com.renaser.ai.ai_engine.usuario.service.NombresDeUsuarios;
import com.renaser.ai.ai_engine.vacante.entity.Vacante;
import com.renaser.ai.ai_engine.vacante.service.AlcanceSobreLaVacante;
import com.renaser.ai.ai_engine.vacante.service.RecorridoDeLaVacante;
import com.renaser.ai.ai_engine.vacante.service.Remuneracion;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Ver {@link ServicioInformeGeneral}. */
@Service
@RequiredArgsConstructor
@Slf4j
public class ServicioInformeGeneralImpl implements ServicioInformeGeneral {

    /** Los del ranking y los de los tres informes: aquí se ve todo eso junto. */
    private static final List<String> PERMISOS = List.of("ver_embudo", "ver_perfil_integral",
            "ver_respuestas_evaluacion", "abrir_ficha_candidato");
    private static final String TIPO_PDF = "application/pdf";
    private static final String SIN_GENTE = "Hacen falta al menos dos postulantes calificados.";
    private static final String NO_TERMINO = "La IA no pudo terminar.";
    /** Recién abierto, su trabajo puede no estar todavía en la cola: no es un fallo. */
    private static final Duration RECIEN_PEDIDO = Duration.ofMinutes(1);

    private final AlcanceSobreLaVacante alcance;
    private final ServicioPerfilIntegralPanel tandas;
    private final NotaEtapaRepository notasEtapa;
    private final RecorridoDeLaVacante recorridos;
    private final PostulacionRepository postulaciones;
    private final OrganizacionRepository organizaciones;
    private final NombresDeUsuarios nombres;
    private final ArmadoDeLaComparacion armado;
    private final GuardadoDelInformeGeneral guardado;
    private final ColaCalificacionIa cola;
    private final CapitulosDelInformeGeneral capitulos;
    private final PdfDelInformeGeneral generadorPdf;

    // ================================================================== la entrada

    @Override
    public EntradaAlInforme entrada(ContextoUsuario quien, Long vacanteId) {
        alcance.laVacanteVisible(quien, vacanteId, PERMISOS.getFirst());
        boolean puede = PERMISOS.stream().allMatch(quien::tiene);
        return new EntradaAlInforme(puede, puede ? cuantosCalificados(vacanteId) : 0);
    }

    /** Lo mismo que cuenta el orden, sin armar el ranking entero para saber si se pinta un botón. */
    private int cuantosCalificados(Long vacanteId) {
        List<Long> siguen = postulaciones.findByVacanteIdOrderByCreadoEnDesc(vacanteId).stream()
                .filter(p -> ElegidosDeLaVacante.sigue(p.getEstadoCodigo())).map(Postulacion::getId).toList();
        if (siguen.isEmpty()) {
            return 0;
        }
        List<String> recorrido = recorridos.de(vacanteId);
        return (int) notasEtapa.findByPostulacionIdIn(siguen).stream()
                .filter(n -> n.getPuntaje() != null && recorrido.contains(n.getEtapaCodigo()))
                .map(NotaEtapa::getPostulacionId).distinct().count();
    }

    // ================================================================== ver

    /** La vacante de hoy: su orden, quiénes están calificados y los primeros. */
    private record Hoy(ContextoUsuario quien, Vacante vacante, Orden orden, List<Calificado> calificados,
                       Elegidos primeros) {

        Set<Long> siguen() {
            return calificados.stream().map(Calificado::id).collect(Collectors.toSet());
        }
    }

    /**
     * A quiénes se pide.
     *
     * @param losPrimeros si son los primeros de la vacante, pedidos así o elegidos uno a uno
     */
    private record Pedido(String clave, List<Long> ids, boolean losPrimeros) {
    }

    @Override
    public InformeGeneral ver(ContextoUsuario quien, Long vacanteId, List<Long> personas) {
        Hoy hoy = leer(quien, vacanteId);
        return ver(hoy, pedido(hoy, personas));
    }

    private Hoy leer(ContextoUsuario quien, Long vacanteId) {
        for (String permiso : PERMISOS) {
            if (!quien.tiene(permiso)) {
                throw new AccessDeniedException("No tienes el permiso «" + permiso + "»");
            }
        }
        // El alcance se guarda por permiso: hay que llegar a esta vacante con los cuatro.
        PERMISOS.forEach(permiso -> alcance.laVacanteVisible(quien, vacanteId, permiso));
        Vacante vacante = alcance.laVacanteVisible(quien, vacanteId, PERMISOS.getFirst());
        Orden orden = new OrdenDeLaVacante(tandas, notasEtapa, recorridos).de(quien, vacanteId);
        return new Hoy(quien, vacante, orden, ElegidosDeLaVacante.calificados(orden),
                ElegidosDeLaVacante.primeros(orden));
    }

    private static Pedido pedido(Hoy hoy, List<Long> personas) {
        Elegidos primeros = hoy.primeros();
        if (personas == null || personas.isEmpty()) {
            return new Pedido(primeros.clave(), primeros.ids(), true);
        }
        ElegidosDeLaVacante.exigirCuantos(personas);
        String clave = ElegidosDeLaVacante.claveDe(personas);
        return new Pedido(clave, personas, clave.equals(primeros.clave()));
    }

    private InformeGeneral ver(Hoy hoy, Pedido pedido) {
        Long vacanteId = hoy.vacante().getId();
        Optional<InformeGeneralGuardado> enCurso = guardado.enCurso(vacanteId)
                .filter(i -> i.getClavePersonas().equals(pedido.clave())
                        || pedido.losPrimeros() && i.isEranLosPrimeros())
                .filter(this::avanza);
        if (enCurso.isPresent()) {
            return escribiendo(hoy, enCurso.get());
        }
        Comparacion actual = compararSiSePuede(hoy, pedido.ids());
        boolean enteros = actual != null && actual.personas().size() == Set.copyOf(pedido.ids()).size();
        InformeGeneralGuardado escrito = (enteros ? guardado.escritaCon(vacanteId, pedido.clave(), actual)
                : Optional.<InformeGeneralGuardado>empty())
                .or(() -> guardado.ultimaEscrita(vacanteId, pedido.clave(), pedido.losPrimeros()))
                .orElse(null);
        String fallo = loQueFallo(vacanteId, pedido, escrito);
        if (escrito != null) {
            return escrito(hoy, pedido, escrito, fallo);
        }
        if (!enteros) {
            // No hay con quién comparar, y nunca se escribió uno con ellos.
            if (pedido.losPrimeros()) {
                throw new IllegalStateException(SIN_GENTE);
            }
            throw new IllegalArgumentException(ElegidosDeLaVacante.NO_ESTAN);
        }
        return VistaDelInformeGeneral.de(deLaVacante(hoy, actual, pedido.losPrimeros()),
                fallo == null ? Situacion.de(VistaDelInformeGeneral.SIN_GENERAR, null)
                        : Situacion.de(VistaDelInformeGeneral.ERROR, fallo), actual, null);
    }

    /** La comparación de hoy de quienes siguen, o nula si quedan menos de dos. */
    private Comparacion compararSiSePuede(Hoy hoy, List<Long> ids) {
        Set<Long> siguen = hoy.siguen();
        List<Long> estos = ids.stream().distinct().filter(siguen::contains).toList();
        return estos.size() < ElegidosDeLaVacante.MINIMO ? null
                : armado.armar(hoy.vacante(), ElegidosDeLaVacante.estos(hoy.orden(), estos));
    }

    private InformeGeneral escribiendo(Hoy hoy, InformeGeneralGuardado enCurso) {
        Comparacion datos = GuardadoDelInformeGeneral.datosDe(enCurso);
        boolean losPrimeros = enCurso.isEranLosPrimeros()
                || enCurso.getClavePersonas().equals(hoy.primeros().clave());
        return VistaDelInformeGeneral.de(deLaVacante(hoy, datos, losPrimeros),
                Situacion.de(VistaDelInformeGeneral.ESCRIBIENDO, null), datos, null);
    }

    /** El informe guardado, con los datos de cuando se escribió y lo que cambió desde entonces. */
    private InformeGeneral escrito(Hoy hoy, Pedido pedido, InformeGeneralGuardado escrito, String fallo) {
        Comparacion datos = GuardadoDelInformeGeneral.datosDe(escrito);
        List<Long> suyos = datos.personas().stream().map(Persona::postulacionId).toList();
        DeLaVacante vacante = deLaVacante(hoy, datos, pedido.losPrimeros());
        List<String> cambios = CambiosDelInforme.entre(datos, compararSiSePuede(hoy, suyos),
                pedido.losPrimeros() ? hoy.primeros().ids() : null, hoy.siguen(),
                VistaDelInformeGeneral.nombreDe(datos, vacante.gente()));
        String porQuien = escrito.getPedidoPorUsuarioId() == null ? null
                : nombres.de(escrito.getPedidoPorUsuarioId());
        return VistaDelInformeGeneral.de(vacante, new Situacion(VistaDelInformeGeneral.GENERADO, fallo,
                escrito.getGeneradoEn(), porQuien, cambios), datos, GuardadoDelInformeGeneral.textosDe(escrito));
    }

    // ================================================================== cómo va

    /** Si la generación en curso sigue avanzando. Detenida por el cupo o agotados sus intentos, no. */
    private boolean avanza(InformeGeneralGuardado enCurso) {
        Seguimiento va = cola.comoVaElInformeGeneral(enCurso.getId());
        return switch (va.estado()) {
            case "EN_CURSO" -> true;
            case "SIN_PEDIR" -> enCurso.getPedidoEn().isAfter(Instant.now().minus(RECIEN_PEDIDO));
            default -> false;
        };
    }

    /** Por qué falló el último intento con ese grupo, o nulo si acabó bien o nunca se intentó. */
    private String loQueFallo(Long vacanteId, Pedido pedido, InformeGeneralGuardado escrito) {
        return guardado.ultimoIntento(vacanteId, pedido.clave())
                .filter(i -> !InformeGeneralGuardado.GENERADO.equals(i.getEstado()))
                .filter(i -> escrito == null || i.getId() > escrito.getId())
                .map(i -> InformeGeneralGuardado.FALLIDO.equals(i.getEstado()) && i.getMotivo() != null
                        ? i.getMotivo() : porQueSeDetuvo(i.getOrganizacionId()))
                .orElse(null);
    }

    /** Sin el detalle técnico, que queda en la bitácora de la IA. */
    private String porQueSeDetuvo(Long organizacionId) {
        String noSePuede = cola.porQueNoSePuedeUsarLaIa(organizacionId);
        return noSePuede == null ? NO_TERMINO : noSePuede;
    }

    // ================================================================== generar

    @Override
    public InformeGeneral generar(ContextoUsuario quien, Long vacanteId, List<Long> personas) {
        Hoy hoy = leer(quien, vacanteId);
        Pedido pedido = pedido(hoy, personas);
        if (pedido.losPrimeros() && pedido.ids().size() < ElegidosDeLaVacante.MINIMO) {
            throw new IllegalStateException(SIN_GENTE);
        }
        Comparacion datos = armado.armar(hoy.vacante(), ElegidosDeLaVacante.estos(hoy.orden(), pedido.ids()));
        if (guardado.escritaCon(vacanteId, pedido.clave(), datos).isPresent()) {
            return ver(hoy, pedido);
        }
        Optional<InformeGeneralGuardado> enCurso = guardado.enCurso(vacanteId);
        if (enCurso.isPresent() && avanza(enCurso.get())) {
            return escribiendo(hoy, enCurso.get());
        }
        String noSePuede = cola.porQueNoSePuedeUsarLaIa(hoy.vacante().getOrganizacionId());
        if (noSePuede != null) {
            throw new IllegalStateException(noSePuede);
        }
        try {
            InformeGeneralGuardado abierto = guardado.abrir(InformeGeneralGuardado.builder()
                    .organizacionId(hoy.vacante().getOrganizacionId()).vacanteId(vacanteId)
                    .clavePersonas(pedido.clave()).eranLosPrimeros(pedido.losPrimeros())
                    .pedidoPorUsuarioId(quien.usuarioId()).build(), datos, enCurso.orElse(null));
            if (!cola.encolarInformeGeneral(abierto.getOrganizacionId(), abierto.getId())) {
                guardado.fallar(abierto.getId(), NO_TERMINO);
            }
            log.info("Informe general {} pedido para la vacante {} con {} personas", abierto.getId(), vacanteId,
                    datos.personas().size());
        } catch (DataIntegrityViolationException yaHayUno) {
            // Dos personas pulsaron a la vez: se enseña la que entró primero.
            log.info("Ya se estaba escribiendo un informe general de la vacante {}", vacanteId);
            Optional<InformeGeneralGuardado> elOtro = guardado.enCurso(vacanteId);
            if (elOtro.isPresent()) {
                return escribiendo(hoy, elOtro.get());
            }
        }
        return ver(hoy, pedido);
    }

    // ================================================================== el PDF

    @Override
    public ArchivoArmado pdf(ContextoUsuario quien, Long vacanteId, List<Long> personas, boolean completo) {
        InformeGeneral informe = ver(quien, vacanteId, personas);
        if (informe.textos() == null) {
            throw new IllegalStateException("El informe general todavía no está generado.");
        }
        byte[] pdf = generadorPdf.generar(informe, completo ? capitulos.de(quien, informe) : List.of());
        String nombre = FormatoDelInforme.paraArchivo("Informe general - " + informe.vacante() + " - "
                + LocalDate.now(FormatoDelInforme.LIMA)) + ".pdf";
        return new ArchivoArmado(nombre, TIPO_PDF, pdf);
    }

    // ================================================================== lo de la vacante

    private DeLaVacante deLaVacante(Hoy hoy, Comparacion datos, boolean losPrimeros) {
        Vacante vacante = hoy.vacante();
        boolean vePretension = hoy.orden().ranking().puedeVerPretension() && Remuneracion.laEnsena(vacante);
        List<Long> primeros = hoy.primeros().ids();
        Set<Long> siguen = hoy.siguen();
        List<Long> estos = datos.personas().stream().map(Persona::postulacionId).filter(siguen::contains).toList();
        return new DeLaVacante(vacante.getId(), hoy.orden().ranking().vacante(),
                organizaciones.findById(vacante.getOrganizacionId()).map(Organizacion::getNombre).orElse(null),
                vePretension, primeros,
                losPrimeros || estos.size() < ElegidosDeLaVacante.MINIMO ? primeros : estos, losPrimeros,
                gente(hoy, datos, vePretension), candidatos(hoy, datos.soloCv()));
    }

    /** Los de la vacante por postulación, y los del informe aunque ya no salgan en el ranking. */
    private Map<Long, Alguien> gente(Hoy hoy, Comparacion datos, boolean vePretension) {
        Map<Long, Alguien> salida = new HashMap<>();
        for (FilaRanking f : hoy.orden().ranking().filas()) {
            salida.put(f.postulacionId(), new Alguien(f.candidato(), vePretension ? pretension(f) : null,
                    ElegidosDeLaVacante.sigue(f.estado())));
        }
        datos.personas().forEach(p -> salida.putIfAbsent(p.postulacionId(),
                new Alguien(NombresDeUsuarios.ANONIMO, null, false)));
        return salida;
    }

    /** Lo que pidió al postular aquí o, si no lo dijo, la expectativa de su perfil. */
    private static String pretension(FilaRanking f) {
        if (f.pretensionDeclarada() != null) {
            return Remuneracion.escribirPretension(f.pretensionDeclarada(), f.pretensionDeclaradaMoneda());
        }
        if (f.pretensionMin() != null && f.pretensionMax() != null
                && f.pretensionMin().compareTo(f.pretensionMax()) != 0) {
            return Remuneracion.escribirPretension(f.pretensionMin(), f.pretensionMoneda()) + " a "
                    + Remuneracion.escribirPretension(f.pretensionMax(), f.pretensionMoneda());
        }
        return f.pretensionMin() == null && f.pretensionMax() == null ? null
                : Remuneracion.escribirPretension(f.pretensionMin() == null ? f.pretensionMax()
                        : f.pretensionMin(), f.pretensionMoneda());
    }

    private List<CandidatoVista> candidatos(Hoy hoy, boolean soloCv) {
        Set<String> cuentan = hoy.orden().pesos().keySet();
        Map<String, String> etapas = recorridos.catalogo().stream()
                .collect(Collectors.toMap(Etapa::getCodigo, Etapa::getNombre, (a, b) -> a));
        return hoy.calificados().stream().map(c -> {
            List<String> faltan = cuentan.stream().filter(e -> c.puesto().nota(e) == null).toList();
            return new CandidatoVista(c.id(), c.puesto().fila().candidato(), c.lugar(),
                    c.puesto().ponderada() == null ? null : FrasesConDatos.unDecimal(c.puesto().ponderada()),
                    faltan.isEmpty() ? null : EtapasDelInformeGeneral.leFaltaEntero(faltan, soloCv, etapas));
        }).toList();
    }
}

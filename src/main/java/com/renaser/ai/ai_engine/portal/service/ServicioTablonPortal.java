package com.renaser.ai.ai_engine.portal.service;

import com.renaser.ai.ai_engine.portal.dto.DtosPortal.ConsentimientoDeVacante;
import com.renaser.ai.ai_engine.portal.dto.DtosPortal.VacantePublica;

import java.util.List;

/**
 * El tablón público de vacantes: la única pantalla del sistema que mezcla empresas, a
 * propósito (pieza B). Se sirve sin haber entrado —es lo que hace plataforma a la
 * plataforma— y cada vacante dice de qué empresa es, porque el candidato tiene que
 * saber a quién le manda su currículum.
 */
public interface ServicioTablonPortal {

    List<VacantePublica> vacantesPublicadas();

    VacantePublica vacante(Long id);

    // El texto PROCESO publicado de la empresa de esa vacante: lo que el candidato
    // acepta al postular. 404 si la vacante no está publicada.
    ConsentimientoDeVacante consentimientoDeVacante(Long vacanteId);

    /**
     * Las vacantes publicadas de UNA empresa, con los campos de la tarjeta del tablón (V85): la
     * lista «Vacantes abiertas» de su perfil público. Las mismas que el tablón enseña de ella —ni
     * borradores, ni cerradas, ni eliminadas—, sin el bloque `empresa`, que el perfil ya lleva
     * arriba.
     */
    List<VacantePublica> vacantesPublicadasDe(com.renaser.ai.ai_engine.organizacion.entity.Organizacion empresa);

    /**
     * Si esa vacante recibe postulaciones en ese momento (V97): el mismo colador que el detalle
     * público y el formulario de postular —publicada, no eliminada y de una empresa activa—, y
     * además que su fecha límite no haya llegado, aunque el sondeo aún no la haya cerrado. Una
     * archivada ya está cerrada. Lo usa el WhatsApp a los invitados de Drive para no invitar a
     * terminar una postulación que el portal ya no aceptaría.
     */
    boolean aceptaPostulaciones(Long vacanteId, java.time.Instant ahora);
}

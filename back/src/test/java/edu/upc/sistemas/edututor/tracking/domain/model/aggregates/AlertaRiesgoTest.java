package edu.upc.sistemas.edututor.tracking.domain.model.aggregates;

import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.EstadoAlerta;
import edu.upc.sistemas.edututor.tracking.domain.model.valueobjects.OrigenAlerta;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertaRiesgoTest {

    static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 10, 0);

    @Test
    void manual_quedaAbiertaConMotivoNormalizado() {
        AlertaRiesgo a = AlertaRiesgo.manual(5L, " bajo rendimiento ", "  ", AHORA);

        assertThat(a.getEstado()).isEqualTo(EstadoAlerta.ABIERTA);
        assertThat(a.getOrigen()).isEqualTo(OrigenAlerta.MANUAL);
        assertThat(a.getMotivo()).isEqualTo("BAJO_RENDIMIENTO");
        assertThat(a.getDescripcion()).isNull();
    }

    @Test
    void porInasistencias_esAutomaticaConMotivoInasistencia() {
        AlertaRiesgo a = AlertaRiesgo.porInasistencias(5L, 3, AHORA);

        assertThat(a.getOrigen()).isEqualTo(OrigenAlerta.AUTOMATICA);
        assertThat(a.getMotivo()).isEqualTo(AlertaRiesgo.MOTIVO_INASISTENCIA);
        assertThat(a.getDescripcion()).contains("3 inasistencias");
    }

    @Test
    void flujoDeEstados_abiertaSeguimientoCerrada() {
        AlertaRiesgo a = AlertaRiesgo.manual(5L, "X", null, AHORA);

        a.cambiarEstado(EstadoAlerta.EN_SEGUIMIENTO, AHORA.plusDays(1));
        assertThat(a.getEstado().activa()).isTrue();
        a.cambiarEstado(EstadoAlerta.CERRADA, AHORA.plusDays(2));

        assertThat(a.getEstado().activa()).isFalse();
        assertThat(a.getUpdatedAt()).isEqualTo(AHORA.plusDays(2));
    }

    @Test
    void alertaCerrada_noSeReabre() {
        AlertaRiesgo a = AlertaRiesgo.manual(5L, "X", null, AHORA);
        a.cambiarEstado(EstadoAlerta.CERRADA, AHORA);

        assertThatThrownBy(() -> a.cambiarEstado(EstadoAlerta.EN_SEGUIMIENTO, AHORA))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void volverAAbierta_oMismoEstado_lanzaBusinessRule() {
        AlertaRiesgo a = AlertaRiesgo.manual(5L, "X", null, AHORA);

        assertThatThrownBy(() -> a.cambiarEstado(EstadoAlerta.ABIERTA, AHORA))
                .isInstanceOf(BusinessRuleException.class);
        a.cambiarEstado(EstadoAlerta.EN_SEGUIMIENTO, AHORA);
        assertThatThrownBy(() -> a.cambiarEstado(EstadoAlerta.EN_SEGUIMIENTO, AHORA))
                .isInstanceOf(BusinessRuleException.class);
    }
}

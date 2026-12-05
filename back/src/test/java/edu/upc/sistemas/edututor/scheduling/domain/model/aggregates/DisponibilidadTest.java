package edu.upc.sistemas.edututor.scheduling.domain.model.aggregates;

import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.EstadoDisponibilidad;
import edu.upc.sistemas.edututor.scheduling.domain.model.valueobjects.Modalidad;
import edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException;
import edu.upc.sistemas.edututor.shared.domain.exceptions.ConflictException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DisponibilidadTest {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 10);

    private Disponibilidad bloque(String inicio, String fin) {
        return new Disponibilidad(1L, DIA, LocalTime.parse(inicio), LocalTime.parse(fin), Modalidad.VIRTUAL);
    }

    @Test
    void horaFinAntesDeInicio_lanzaBusinessRule() {
        assertThatThrownBy(() -> bloque("11:00", "10:00")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void bloqueMenorA30Minutos_lanzaBusinessRule() {
        assertThatThrownBy(() -> bloque("10:00", "10:20")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void traslape_detectaCrucesYPermiteBloquesContiguos() {
        Disponibilidad d = bloque("10:00", "11:00");
        assertThat(d.seTraslapaCon(DIA, LocalTime.of(10, 30), LocalTime.of(11, 30))).isTrue();
        assertThat(d.seTraslapaCon(DIA, LocalTime.of(9, 0), LocalTime.of(12, 0))).isTrue();
        assertThat(d.seTraslapaCon(DIA, LocalTime.of(11, 0), LocalTime.of(12, 0))).isFalse();
        assertThat(d.seTraslapaCon(DIA.plusDays(1), LocalTime.of(10, 0), LocalTime.of(11, 0))).isFalse();
    }

    @Test
    void reservarDosVeces_lanzaConflict() {
        Disponibilidad d = bloque("10:00", "11:00");
        d.reservar();
        assertThat(d.getEstado()).isEqualTo(EstadoDisponibilidad.RESERVADO);
        assertThatThrownBy(d::reservar).isInstanceOf(ConflictException.class);
    }

    @Test
    void bloquearReservado_lanzaBusinessRule() {
        Disponibilidad d = bloque("10:00", "11:00");
        d.reservar();
        assertThatThrownBy(d::bloquear).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void bloqueMayorA120Minutos_lanzaBusinessRule() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> bloque("08:00", "10:30"))
                .isInstanceOf(edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException.class)
                .hasMessageContaining("120");
    }

    @Test
    void bloqueFueraDeHorario_lanzaBusinessRule() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> bloque("06:30", "07:30"))
                .isInstanceOf(edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> bloque("21:30", "22:30"))
                .isInstanceOf(edu.upc.sistemas.edututor.shared.domain.exceptions.BusinessRuleException.class);
    }
}

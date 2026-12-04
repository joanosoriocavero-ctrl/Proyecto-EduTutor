package edu.upc.sistemas.edututor.support;

import java.time.*;

/**
 * Reloj de pruebas que se puede mover a voluntad.
 */
public class MutableClock extends Clock {

    private Instant instant;
    private final ZoneId zone;

    public MutableClock(LocalDateTime fechaHora, ZoneId zone) {
        this.instant = fechaHora.atZone(zone).toInstant();
        this.zone = zone;
    }

    public void set(LocalDateTime fechaHora) {
        this.instant = fechaHora.atZone(zone).toInstant();
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return new MutableClock(LocalDateTime.ofInstant(instant, this.zone), zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
}

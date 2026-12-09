package br.com.ifba.ecociclo.infraestructure.config;

import org.junit.jupiter.api.Test;

import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RelogioConfigTest {

    @Test
    void relogioUsaFusoDeBrasiliaIndependenteDoComputador() {
        var clock = new RelogioConfig().clock();
        assertEquals(ZoneId.of("America/Sao_Paulo"), clock.getZone());
    }
}
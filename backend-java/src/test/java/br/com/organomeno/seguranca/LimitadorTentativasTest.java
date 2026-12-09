package br.com.organomeno.seguranca;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LimitadorTentativasTest {

    @Test
    void bloqueiaAcimaDoLimiteELiberaAoFimDaJanela() {
        AtomicLong agora = new AtomicLong(0);
        LimitadorTentativas limitador = new LimitadorTentativas(3, Duration.ofMinutes(1), agora::get);

        assertEquals(0, limitador.tentar("1.2.3.4"));
        assertEquals(0, limitador.tentar("1.2.3.4"));
        assertEquals(0, limitador.tentar("1.2.3.4"));
        long esperar = limitador.tentar("1.2.3.4");
        assertTrue(esperar > 0 && esperar <= 60, "deveria pedir espera, veio " + esperar);

        // Outro IP não é afetado.
        assertEquals(0, limitador.tentar("5.6.7.8"));

        agora.set(Duration.ofMinutes(1).toMillis());
        assertEquals(0, limitador.tentar("1.2.3.4"));
    }
}

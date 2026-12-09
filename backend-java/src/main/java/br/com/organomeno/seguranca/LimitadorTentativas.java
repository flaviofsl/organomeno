package br.com.organomeno.seguranca;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Contador em memória por janela fixa: permite no máximo {@code limite} tentativas
 * por chave a cada {@code janela}. Serve para uma instância só do backend.
 */
public class LimitadorTentativas {

    private record Janela(long inicio, int tentativas) {}

    private final int limite;
    private final long janelaMs;
    private final LongSupplier relogio;
    private final Map<String, Janela> janelas = new ConcurrentHashMap<>();
    private volatile long ultimaLimpeza;

    public LimitadorTentativas(int limite, Duration janela) {
        this(limite, janela, System::currentTimeMillis);
    }

    LimitadorTentativas(int limite, Duration janela, LongSupplier relogio) {
        this.limite = limite;
        this.janelaMs = janela.toMillis();
        this.relogio = relogio;
        this.ultimaLimpeza = relogio.getAsLong();
    }

    /** Registra uma tentativa; devolve 0 se permitida, ou os segundos até liberar. */
    public long tentar(String chave) {
        long agora = relogio.getAsLong();
        limparExpiradas(agora);
        Janela atual = janelas.compute(chave, (k, j) ->
                j == null || agora - j.inicio() >= janelaMs ? new Janela(agora, 1) : new Janela(j.inicio(), j.tentativas() + 1));
        if (atual.tentativas() <= limite) return 0;
        return Math.max(1, (atual.inicio() + janelaMs - agora + 999) / 1000);
    }

    private void limparExpiradas(long agora) {
        if (agora - ultimaLimpeza < janelaMs) return;
        ultimaLimpeza = agora;
        janelas.entrySet().removeIf(e -> agora - e.getValue().inicio() >= janelaMs);
    }
}

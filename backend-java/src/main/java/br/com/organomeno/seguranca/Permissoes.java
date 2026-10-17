package br.com.organomeno.seguranca;

import java.util.*;
import java.util.stream.Collectors;

public final class Permissoes {
    private Permissoes() {}
    public static final List<String> MODULOS = List.of("dashboard", "usuarios", "perfis", "contas", "categorias", "lancamentos", "transferencias", "familia", "pessoas", "importacoes", "relatorios", "configuracoes");
    public static Set<String> todas() {
        return MODULOS.stream().flatMap(m -> java.util.stream.Stream.of(m + ":ler", m + ":escrever"))
                .collect(Collectors.toCollection(TreeSet::new));
    }
    public static Set<String> leitura() {
        return todas().stream().filter(p -> p.endsWith(":ler") && !p.startsWith("usuarios:") && !p.startsWith("perfis:"))
                .collect(Collectors.toCollection(TreeSet::new));
    }
    public static Set<String> membro() {
        Set<String> permissoes = new TreeSet<>(todas());
        permissoes.removeIf(p -> p.startsWith("usuarios:") || p.startsWith("perfis:"));
        return permissoes;
    }
}

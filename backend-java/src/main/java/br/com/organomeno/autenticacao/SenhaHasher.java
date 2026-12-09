package br.com.organomeno.autenticacao;

import io.quarkus.elytron.security.common.BcryptUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/**
 * Hash de senhas com bcrypt.
 * Ainda reconhece o formato antigo (SHA-256 sem salt, em Base64) para permitir
 * que usuários existentes entrem; nesse caso {@link #precisaAtualizar} indica que
 * o hash deve ser regravado em bcrypt.
 */
public final class SenhaHasher {

    static final int CUSTO = 12;
    /** Hash usado quando o e-mail não existe, para o tempo de resposta não revelar isso. */
    private static final String HASH_FICTICIO = BcryptUtil.bcryptHash("senha-ficticia-para-tempo-constante", CUSTO);

    private SenhaHasher() {}

    public static String gerar(String senha) {
        return BcryptUtil.bcryptHash(senha, CUSTO);
    }

    public static boolean confere(String senha, String hash) {
        if (senha == null || hash == null) return false;
        if (ehBcrypt(hash)) return BcryptUtil.matches(senha, hash);
        return MessageDigest.isEqual(sha256Legado(senha).getBytes(StandardCharsets.UTF_8), hash.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean precisaAtualizar(String hash) {
        return !ehBcrypt(hash);
    }

    /** Gasta o mesmo tempo de uma verificação real quando o usuário não existe. */
    public static void verificacaoFicticia(String senha) {
        BcryptUtil.matches(senha == null ? "" : senha, HASH_FICTICIO);
    }

    private static boolean ehBcrypt(String hash) {
        return hash != null && hash.startsWith("$2");
    }

    private static String sha256Legado(String senha) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(senha.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

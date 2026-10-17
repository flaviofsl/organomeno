package br.com.organomeno.seguranca;

import br.com.organomeno.autenticacao.Usuario;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;

@ApplicationScoped
public class SessaoService {
    private static final SecureRandom RANDOM = new SecureRandom();
    @Inject PerfilService perfis;
    public static String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    @Transactional
    public String criar(Usuario usuario) {
        byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Sessao sessao = new Sessao();
        sessao.setTokenHash(hash(token)); sessao.setUsuario(usuario);
        sessao.setExpiraEm(Instant.now().plusSeconds(8 * 60 * 60)); sessao.persist();
        return token;
    }
    @Transactional
    public Usuario validar(String token) {
        if (token == null || token.length() != 43) return null;
        Sessao sessao = Sessao.findById(hash(token));
        if (sessao == null || !sessao.getExpiraEm().isAfter(Instant.now())) return null;
        Usuario u = sessao.getUsuario();
        if (!Boolean.TRUE.equals(u.getAtivo()) || !"ATIVO".equals(u.getStatus()) || !Boolean.TRUE.equals(u.getGrupoFamiliar().getAtivo())) return null;
        if (u.getPerfil() == null) u.setPerfil(perfis.padrao(u.getGrupoFamiliar(), u.getPapel()));
        if (!u.getPerfil().isAtivo() || !u.getPerfil().getGrupoFamiliar().getId().equals(u.getGrupoFamiliar().getId())) return null;
        // Inicializa as permissões enquanto a transação está aberta.
        u.getPerfil().getPermissoes().size();
        return u;
    }
    @Transactional public void revogar(String hash) { Sessao.delete("tokenHash", hash); }
    @Transactional public void revogarUsuario(Long id) { Sessao.delete("usuario.id", id); }
}

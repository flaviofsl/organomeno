package br.com.organomeno.autenticacao;

import br.com.organomeno.grupofamiliar.GrupoFamiliar;
import br.com.organomeno.grupofamiliar.GrupoFamiliarRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@ApplicationScoped
public class AutenticacaoServiceImpl implements AutenticacaoService {

    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject br.com.organomeno.seguranca.PerfilService perfis;
    @Inject br.com.organomeno.seguranca.SessaoService sessoes;
    @Inject jakarta.persistence.EntityManager em;

    @Inject
    UsuarioRepository usuarioRepository;

    @Inject
    GrupoFamiliarRepository grupoFamiliarRepository;

    @Inject
    TokenRepository tokenRepository;

    @Inject
    EmailRecuperacaoSenha emailRecuperacao;

    private static final java.security.SecureRandom RANDOM = new java.security.SecureRandom();

    @Override
    @Transactional
    public java.util.List<UsuarioDTO> listarUsuarios() {
        return usuarioRepository.list("grupoFamiliar.id = ?1 order by nome", acesso.grupoId())
                .stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional
    public UsuarioDTO buscarUsuario(Long id) {
        return toDTO(usuarioDoGrupo(id));
    }

    @Override
    @Transactional
    public UsuarioDTO atualizarUsuario(Long id, CadastroUsuarioDTO dto) {
        Usuario usuario = usuarioDoGrupo(id);
        em.lock(usuario.getGrupoFamiliar(), jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        if (usuario.getPerfil() == null) usuario.setPerfil(perfis.padrao(usuario.getGrupoFamiliar(), usuario.getPapel()));
        acesso.exigirDelegacao(usuario.getPerfil().getPermissoes());
        if (dto.getNome() == null || dto.getNome().isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório.");
        }
        if (dto.getEmail() == null || dto.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email é obrigatório.");
        }
        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.count("email = ?1 and id <> ?2", email, id) > 0) {
            throw new IllegalArgumentException("Email já cadastrado.");
        }
        if (dto.getSenha() != null && !dto.getSenha().isEmpty()) {
            if (dto.getSenha().length() < 6) {
                throw new IllegalArgumentException("Senha deve ter no mínimo 6 caracteres.");
            }
            if (!dto.getSenha().equals(dto.getConfirmacaoSenha())) {
                throw new IllegalArgumentException("Senha e confirmação não conferem.");
            }
            usuario.setSenhaHash(hashSenha(dto.getSenha()));
            sessoes.revogarUsuario(id);
        }
        if (dto.getIdPerfil() != null && (usuario.getPerfil() == null || !dto.getIdPerfil().equals(usuario.getPerfil().getId()))) {
            if (id.equals(acesso.usuarioId())) throw new IllegalArgumentException("Você não pode alterar seu próprio perfil.");
            var perfil = perfilParaUsuario(dto.getIdPerfil());
            usuario.setPerfil(perfil);
            usuario.setPapel(perfil.getCodigoSistema() == null ? "CUSTOM" : perfil.getCodigoSistema());
        }
        usuario.setNome(dto.getNome().trim());
        usuario.setEmail(email);
        usuarioRepository.flush();
        return toDTO(usuario);
    }

    @Override
    @Transactional
    public UsuarioDTO cadastrar(CadastroUsuarioDTO dto) {
        if (dto.getNome() == null || dto.getNome().isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório.");
        }
        if (dto.getEmail() == null || dto.getEmail().isBlank()) {
            throw new IllegalArgumentException("Email é obrigatório.");
        }
        if (dto.getSenha() == null || dto.getSenha().length() < 6) {
            throw new IllegalArgumentException("Senha deve ter no mínimo 6 caracteres.");
        }
        if (!dto.getSenha().equals(dto.getConfirmacaoSenha())) {
            throw new IllegalArgumentException("Senha e confirmação não conferem.");
        }
        String email = dto.getEmail().toLowerCase(Locale.ROOT).trim();
        if (usuarioRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email já cadastrado.");
        }

        GrupoFamiliar grupo;
        String papel;

        if (dto.getNomeGrupoFamiliar() != null && !dto.getNomeGrupoFamiliar().isBlank()) {
            // Cria novo grupo familiar e o usuário é o ADMIN
            grupo = new GrupoFamiliar();
            grupo.setNome(dto.getNomeGrupoFamiliar());
            grupoFamiliarRepository.persist(grupo);
            grupoFamiliarRepository.flush();
            papel = "ADMIN";
        } else {
            throw new IllegalArgumentException("Informe o nome do grupo familiar ou um código de convite.");
        }

        Usuario usuario = new Usuario();
        usuario.setNome(dto.getNome());
        usuario.setEmail(email);
        usuario.setSenhaHash(hashSenha(dto.getSenha()));
        usuario.setGrupoFamiliar(grupo);
        usuario.setPapel(papel);
        inicializarPerfis(grupo);
        usuario.setPerfil(perfis.padrao(grupo, papel));
        usuario.setStatus("ATIVO");
        usuario.setAtivo(true);

        usuarioRepository.persist(usuario);
        usuarioRepository.flush();

        return toDTO(usuario);
    }

    @Override
    @Transactional
    public TokenAcessoDTO login(LoginDTO dto) {
        if (dto.getEmail() == null || dto.getSenha() == null) {
            throw new IllegalArgumentException("Email e senha são obrigatórios.");
        }

        Usuario usuario = usuarioRepository.findByEmail(dto.getEmail().toLowerCase().trim()).orElse(null);
        if (usuario == null) {
            SenhaHasher.verificacaoFicticia(dto.getSenha());
            throw new IllegalArgumentException("Credenciais inválidas.");
        }

        if (!SenhaHasher.confere(dto.getSenha(), usuario.getSenhaHash())) {
            throw new IllegalArgumentException("Credenciais inválidas.");
        }
        if (SenhaHasher.precisaAtualizar(usuario.getSenhaHash())) {
            // Migra o hash antigo (SHA-256) para bcrypt no primeiro login bem-sucedido.
            usuario.setSenhaHash(hashSenha(dto.getSenha()));
        }

        usuario.setUltimoAcesso(LocalDateTime.now());
        usuarioRepository.persist(usuario);

        if (!"ATIVO".equals(usuario.getStatus()) || !Boolean.TRUE.equals(usuario.getGrupoFamiliar().getAtivo())) {
            throw new IllegalArgumentException("Credenciais inválidas.");
        }
        inicializarPerfis(usuario.getGrupoFamiliar());
        if (usuario.getPerfil() == null) usuario.setPerfil(perfis.padrao(usuario.getGrupoFamiliar(), usuario.getPapel()));
        if (!usuario.getPerfil().isAtivo()) throw new IllegalArgumentException("Perfil de acesso inativo.");
        String token = sessoes.criar(usuario);

        return new TokenAcessoDTO(token, toDTOProprio(usuario));
    }

    @Override
    @Transactional
    public void solicitarRecuperacaoSenha(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email é obrigatório.");
        }
        // Não revelar se email existe ou não (segurança)
        usuarioRepository.findByEmail(email.toLowerCase(Locale.ROOT).trim())
                .filter(u -> Boolean.TRUE.equals(u.getAtivo()) && "ATIVO".equals(u.getStatus()))
                .ifPresent(usuario -> {
            // Invalida pedidos anteriores ainda abertos deste usuário.
            tokenRepository.update("usado = true where usuario.id = ?1 and usado = false", usuario.getId());
            String tokenPlano = gerarTokenRecuperacao();
            TokenRecuperacaoSenha token = new TokenRecuperacaoSenha();
            token.setUsuario(usuario);
            // Só o hash vai para o banco: um vazamento da tabela não permite redefinir senhas.
            token.setToken(br.com.organomeno.seguranca.SessaoService.hash(tokenPlano));
            token.setDataExpiracao(LocalDateTime.now().plusHours(2));
            token.setUsado(false);
            tokenRepository.persist(token);
            emailRecuperacao.enviar(usuario, tokenPlano);
        });
    }

    private static String gerarTokenRecuperacao() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    @Transactional
    public void redefinirSenha(String tokenStr, String novaSenha) {
        if (novaSenha == null || novaSenha.length() < 6) {
            throw new IllegalArgumentException("Nova senha deve ter no mínimo 6 caracteres.");
        }

        if (tokenStr == null || tokenStr.isBlank()) {
            throw new IllegalArgumentException("Token inválido ou expirado.");
        }
        TokenRecuperacaoSenha token = tokenRepository.findByToken(br.com.organomeno.seguranca.SessaoService.hash(tokenStr.trim()))
                .orElseThrow(() -> new IllegalArgumentException("Token inválido ou expirado."));

        if (!token.isValido()) {
            throw new IllegalArgumentException("Token inválido ou expirado.");
        }

        token.getUsuario().setSenhaHash(hashSenha(novaSenha));
        token.setUsado(true);
        sessoes.revogarUsuario(token.getUsuario().getId());
        usuarioRepository.persist(token.getUsuario());
        tokenRepository.persist(token);
    }

    private Usuario usuarioDoGrupo(Long id) {
        return usuarioRepository.find("id = ?1 and grupoFamiliar.id = ?2", id, acesso.grupoId())
                .firstResultOptional().orElseThrow(() -> new jakarta.ws.rs.NotFoundException("Usuário não encontrado."));
    }

    private void inicializarPerfis(GrupoFamiliar grupo) {
        perfis.padrao(grupo, "ADMIN");
        perfis.padrao(grupo, "MEMBRO");
        perfis.padrao(grupo, "VISUALIZADOR");
        // Migração compatível: preserva os papéis dos usuários anteriores ao RBAC.
        for (Usuario usuario : usuarioRepository.list("grupoFamiliar.id = ?1 and perfil is null", grupo.getId())) {
            if (java.util.Set.of("ADMIN", "MEMBRO", "VISUALIZADOR").contains(usuario.getPapel())) {
                usuario.setPerfil(perfis.padrao(grupo, usuario.getPapel()));
            }
        }
    }

    private br.com.organomeno.seguranca.Perfil perfilParaUsuario(Long id) {
        var perfil = perfis.buscarDoGrupo(id, acesso.grupoId());
        if (!perfil.isAtivo()) throw new IllegalArgumentException("Selecione um perfil ativo.");
        acesso.exigirDelegacao(perfil.getPermissoes());
        return perfil;
    }

    @Override
    @Transactional
    public UsuarioDTO criarUsuarioInterno(CadastroUsuarioDTO dto) {
        if (dto == null || dto.getNome() == null || dto.getNome().isBlank()) throw new IllegalArgumentException("Nome é obrigatório.");
        if (dto.getEmail() == null || dto.getEmail().isBlank()) throw new IllegalArgumentException("Email é obrigatório.");
        if (dto.getSenha() == null || dto.getSenha().length() < 6) throw new IllegalArgumentException("Senha deve ter no mínimo 6 caracteres.");
        if (!dto.getSenha().equals(dto.getConfirmacaoSenha())) throw new IllegalArgumentException("Senha e confirmação não conferem.");
        String email = dto.getEmail().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByEmail(email)) throw new IllegalArgumentException("Email já cadastrado.");
        GrupoFamiliar grupo = em.find(GrupoFamiliar.class, acesso.grupoId(), jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        var perfil = perfilParaUsuario(dto.getIdPerfil());
        Usuario usuario = new Usuario();
        usuario.setGrupoFamiliar(grupo);
        usuario.setPerfil(perfil);
        usuario.setNome(dto.getNome().trim());
        usuario.setEmail(email);
        usuario.setSenhaHash(hashSenha(dto.getSenha()));
        usuario.setPapel(perfil.getCodigoSistema() == null ? "CUSTOM" : perfil.getCodigoSistema());
        usuarioRepository.persistAndFlush(usuario);
        return toDTO(usuario);
    }

    @Override
    @Transactional
    public UsuarioDTO usuarioAtual() { return toDTOProprio(usuarioDoGrupo(acesso.usuarioId())); }

    @Override
    @Transactional
    public UsuarioDTO atualizarMinhaConta(AtualizarMinhaContaDTO dto) {
        Usuario usuario = usuarioDoGrupo(acesso.usuarioId());
        if (dto == null || dto.nome() == null || dto.nome().isBlank() || dto.nome().trim().length() > 255) {
            throw new IllegalArgumentException("Informe um nome com até 255 caracteres.");
        }
        if (dto.email() == null || !dto.email().trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || dto.email().trim().length() > 255) {
            throw new IllegalArgumentException("Informe um e-mail válido.");
        }
        String email = dto.email().trim().toLowerCase(Locale.ROOT);
        boolean alterarSenha = dto.novaSenha() != null && !dto.novaSenha().isEmpty();
        if (!email.equals(usuario.getEmail()) || alterarSenha) {
            if (!SenhaHasher.confere(dto.senhaAtual(), usuario.getSenhaHash())) {
                throw new IllegalArgumentException("Senha atual incorreta.");
            }
        }
        if (usuarioRepository.count("email = ?1 and id <> ?2", email, usuario.getId()) > 0) {
            throw new IllegalArgumentException("Email já cadastrado.");
        }
        if (alterarSenha) {
            if (dto.novaSenha().length() < 6) throw new IllegalArgumentException("Nova senha deve ter no mínimo 6 caracteres.");
            if (!dto.novaSenha().equals(dto.confirmacaoSenha())) throw new IllegalArgumentException("Senha e confirmação não conferem.");
            usuario.setSenhaHash(hashSenha(dto.novaSenha()));
            sessoes.revogarUsuario(usuario.getId());
        }
        usuario.setNome(dto.nome().trim());
        usuario.setEmail(email);
        usuarioRepository.flush();
        return toDTO(usuario);
    }

    private UsuarioDTO toDTOProprio(Usuario u) {
        UsuarioDTO dto = toDTO(u);
        dto.setSuperAdmin(Boolean.TRUE.equals(u.getSuperAdmin()));
        return dto;
    }

    private UsuarioDTO toDTO(Usuario u) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(u.getId());
        dto.setNome(u.getNome());
        dto.setEmail(u.getEmail());
        dto.setPapel(u.getPapel());
        if (u.getPerfil() != null) {
            dto.setIdPerfil(u.getPerfil().getId());
            dto.setNomePerfil(u.getPerfil().getNome());
            dto.setPermissoes(u.getPerfil().isAtivo() ? java.util.Set.copyOf(u.getPerfil().getPermissoes()) : java.util.Set.of());
        }
        dto.setStatus(u.getStatus());
        dto.setAtivo(u.getAtivo());
        dto.setDataCriacao(u.getDataCriacao());
        dto.setUltimoAcesso(u.getUltimoAcesso());
        if (u.getGrupoFamiliar() != null) {
            dto.setIdGrupoFamiliar(u.getGrupoFamiliar().getId());
            dto.setNomeGrupoFamiliar(u.getGrupoFamiliar().getNome());
        }
        return dto;
    }

    private String hashSenha(String senha) {
        return SenhaHasher.gerar(senha);
    }
}

package br.com.organomeno.autenticacao;

public interface AutenticacaoService {

    java.util.List<UsuarioDTO> listarUsuarios();

    UsuarioDTO buscarUsuario(Long id);

    UsuarioDTO atualizarUsuario(Long id, CadastroUsuarioDTO dto);

    UsuarioDTO criarUsuarioInterno(CadastroUsuarioDTO dto);

    UsuarioDTO usuarioAtual();

    UsuarioDTO atualizarMinhaConta(AtualizarMinhaContaDTO dto);

    UsuarioDTO cadastrar(CadastroUsuarioDTO dto);

    TokenAcessoDTO login(LoginDTO dto);

    void solicitarRecuperacaoSenha(String email);

    void redefinirSenha(String token, String novaSenha);
}

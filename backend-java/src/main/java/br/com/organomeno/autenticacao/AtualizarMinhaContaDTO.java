package br.com.organomeno.autenticacao;

/** Dados pessoais da sessão: não aceita ID de usuário, grupo, papel ou perfil. */
public record AtualizarMinhaContaDTO(String nome, String email, String senhaAtual, String novaSenha, String confirmacaoSenha) {}

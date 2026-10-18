package br.com.organomeno.seguranca;

import br.com.organomeno.autenticacao.Usuario;
import br.com.organomeno.grupofamiliar.GrupoFamiliar;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.ws.rs.NotFoundException;

/** Identidades sempre derivadas da sessão; nunca dos campos enviados pelo cliente. */
@RequestScoped
public class EscopoDados {
    @Inject AcessoAtual acesso;
    @Inject EntityManager em;

    public GrupoFamiliar grupo() { return em.getReference(GrupoFamiliar.class, acesso.grupoId()); }
    public Usuario usuario() { return em.getReference(Usuario.class, acesso.usuarioId()); }
    public void exigirGrupo(Long id) {
        if (id != null && !id.equals(acesso.grupoId())) throw new NotFoundException("Grupo familiar não encontrado.");
    }
    public <T> T buscar(Class<T> tipo, Object id) {
        if (id == null) throw new NotFoundException("Registro não encontrado.");
        return em.createQuery("from " + tipo.getSimpleName() + " e where e.id = :id and e.grupoFamiliar.id = :grupo", tipo)
                .setParameter("id", id).setParameter("grupo", acesso.grupoId()).setMaxResults(1).getResultList().stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Registro não encontrado."));
    }
}

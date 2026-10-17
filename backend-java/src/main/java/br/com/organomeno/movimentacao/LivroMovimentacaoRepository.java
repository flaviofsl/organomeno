package br.com.organomeno.movimentacao;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class LivroMovimentacaoRepository implements PanacheRepository<LivroMovimentacao> {

    public List<LivroMovimentacao> findByGrupo(Long idGrupoFamiliar) {
        return find("select m from LivroMovimentacao m left join m.conta c left join m.lancamento l left join m.usuarioCriador u " +
                "where m.grupoFamiliar.id = ?1 or (m.grupoFamiliar is null and coalesce(c.grupoFamiliar.id, l.grupoFamiliar.id, u.grupoFamiliar.id) = ?1) " +
                "order by m.dataMovimentacao desc, m.id desc", idGrupoFamiliar).list();
    }
}


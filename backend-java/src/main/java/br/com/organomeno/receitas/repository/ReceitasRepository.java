package br.com.organomeno.receitas.repository;

import br.com.organomeno.notaFiscal.entity.NotaFiscal;
import br.com.organomeno.receitas.entity.Receitas;
import br.com.organomeno.receitas.entity.ReceitasFiltroDTO;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

@ApplicationScoped
public class ReceitasRepository implements PanacheRepositoryBase<Receitas, Integer> {
    @jakarta.inject.Inject br.com.organomeno.seguranca.AcessoAtual acesso;


    public List<Receitas> buscarReceitasPorNota(NotaFiscal notaFiscal) {
        return find("grupoFamiliar.id = ?1 and notaFiscal.id = ?2", acesso.grupoId(), notaFiscal.getId()).stream().toList();
    }

    public List<Receitas> filtrarReceitas(ReceitasFiltroDTO receitasFiltroDTO) {
        StringJoiner query = new StringJoiner(" ");
        query.add("FROM Receitas r WHERE r.grupoFamiliar.id = :grupo AND");
        query.add("(:descricao IS NULL OR r.descricao = :descricao)");
        query.add("AND (:valorBruto IS NULL OR valorBruto = :valorBruto)");
        query.add("AND (:dataCadastro IS NULL OR dataCadastro = :dataCadastro)");
        query.add("AND (:notaFiscal IS NULL OR notaFiscal.id = :notaFiscal)");

        Map<String, Object> parametros = new HashMap<>();
        parametros.put("grupo", acesso.grupoId());
        parametros.put("descricao", receitasFiltroDTO.getDescricao());
        parametros.put("valorBruto", receitasFiltroDTO.getValorBruto());
        parametros.put("dataCadastro", receitasFiltroDTO.getDataEntrada());
        parametros.put("notaFiscal", receitasFiltroDTO.getNotaFiscal());

        PanacheQuery<Receitas> receitas = find(query.toString(), parametros);
        if (receitasFiltroDTO.getPageNum() == null && receitasFiltroDTO.getPageSize() == null) {
            return receitas.stream().toList();
        }
        receitas.page(Page.of(receitasFiltroDTO.getPageNum(), receitasFiltroDTO.getPageSize()));
        return receitas.stream().toList();
    }

    public Receitas findByFitId(String fitId){
        return find("grupoFamiliar.id = ?1 and fitId = ?2", acesso.grupoId(), fitId).firstResult();
    }
}

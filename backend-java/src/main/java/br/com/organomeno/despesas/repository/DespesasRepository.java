package br.com.organomeno.despesas.repository;


import br.com.organomeno.despesas.entity.Despesas;
import br.com.organomeno.despesas.entity.DespesasFiltroDTO;
import br.com.organomeno.notaFiscal.entity.NotaFiscalDTO;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import io.quarkus.panache.common.Page;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.*;

@ApplicationScoped
public class DespesasRepository implements PanacheRepositoryBase<Despesas,Integer> {
    @jakarta.inject.Inject br.com.organomeno.seguranca.AcessoAtual acesso;


    public List<Despesas> encontrarDespesasPorCategoria(String categoria){
        return find("grupoFamiliar.id = ?1 and idCategoria = ?2", acesso.grupoId(), Integer.valueOf(categoria)).list();
    }
    public List<Despesas> encontrarDespesasPorNota(NotaFiscalDTO notaFiscal){
        return find("grupoFamiliar.id = ?1 and notaFiscal.id = ?2", acesso.grupoId(), notaFiscal.getId()).list();
    }
    public List<Despesas> filtrarDespesas(DespesasFiltroDTO despesasFiltroDTO){
        StringJoiner query = new StringJoiner(" ");
        query.add("FROM Despesas d WHERE d.grupoFamiliar.id = :grupo AND");
        query.add("(:categoria IS NULL OR d.idCategoria = :categoria)");
        query.add("AND (:descricao IS NULL OR d.descricao = :descricao)");
        query.add("AND (:valorBruto IS NULL OR d.valorBruto = :valorBruto)");
        query.add("AND (:dataCadastro IS NULL OR d.dataCadastro = :dataCadastro)");
        query.add("AND (:notaFiscal IS NULL OR d.notaFiscal.id = :notaFiscal)");

        Map<String, Object> parametros = new HashMap<>();
        parametros.put("categoria", despesasFiltroDTO.getCategoria() == null || despesasFiltroDTO.getCategoria().isBlank() ? null : Integer.valueOf(despesasFiltroDTO.getCategoria()));
        parametros.put("grupo", acesso.grupoId());
        parametros.put("descricao", despesasFiltroDTO.getDescricao());
        parametros.put("valorBruto", despesasFiltroDTO.getValorBruto());
        parametros.put("dataCadastro", despesasFiltroDTO.getDataCadastro());
        parametros.put("notaFiscal", despesasFiltroDTO.getNotaFiscal());

        PanacheQuery<Despesas> despesas = find(query.toString(),parametros);

        if (despesasFiltroDTO.getPageNum() != null && despesasFiltroDTO.getPageSize() != null) {
            despesas.page(Page.of(despesasFiltroDTO.getPageNum(), despesasFiltroDTO.getPageSize()));
            return despesas.stream().toList();
        }
        return despesas.stream().toList();
    }

    public Despesas findByFitId(String fitId){
        return find("grupoFamiliar.id = ?1 and fitId = ?2", acesso.grupoId(), fitId).firstResult();
    }

}

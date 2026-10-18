package br.com.organomeno.receitas.services;

import br.com.organomeno.receitas.entity.Receitas;
import br.com.organomeno.receitas.entity.ReceitasDTO;
import br.com.organomeno.receitas.entity.ReceitasFiltroDTO;
import br.com.organomeno.receitas.entity.ReceitasMapper;
import br.com.organomeno.receitas.repository.ReceitasRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;

import java.util.List;

@ApplicationScoped
public class ReceitasServiceImpl implements ReceitasService{
    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject br.com.organomeno.seguranca.EscopoDados escopo;

    @Inject
    ReceitasRepository receitasRepository;
    @Inject
    ReceitasMapper receitasMapper;

    @Override
    public Response filtrarReceitas(ReceitasFiltroDTO receitasFiltroDTO) {
        List<ReceitasDTO> receitas = receitasMapper.toDTOList(receitasRepository.filtrarReceitas(receitasFiltroDTO));
        return Response.ok(receitas).build();
    }

    @Override
    public List<ReceitasDTO> buscarTodasAsReceitas() {
        return receitasMapper.toDTOList(receitasRepository.list("grupoFamiliar.id", acesso.grupoId()));
    }

    @Override
    public ReceitasDTO buscarReceitaPorId(Integer id) {
        Receitas receita = escopo.buscar(Receitas.class, id);
        if (receita == null) {
            throw new IllegalArgumentException("Receita não encontrada com o ID: " + id);
        }
        return receitasMapper.toDTO(receita);
    }

    @Override
    @Transactional
    public Response inserirReceita(ReceitasDTO receitasDTO) {
        Receitas receita = receitasMapper.toEntity(receitasDTO);
        receita.setId(null);
        receita.setGrupoFamiliar(escopo.grupo());
        receita.setIdOperador(Math.toIntExact(acesso.usuarioId()));
        if("".equals(receita.getFitId()))
            receita.setFitId(null);

        validarVinculos(receita);
        receitasRepository.persist(receita);
        receitasRepository.flush();
        ReceitasDTO criada = receitasMapper.toDTO(receita);
        return Response.status(Response.Status.CREATED).entity(criada).build();
    }

    @Override
    @Transactional
    public Response inserirNotaFiscal(ReceitasDTO dto) {
        Receitas registro = escopo.buscar(Receitas.class, dto.getId());
        registro.setNotaFiscal(dto.getNotaFiscal() == null ? null : escopo.buscar(br.com.organomeno.notaFiscal.entity.NotaFiscal.class, dto.getNotaFiscal().getId()));
        return Response.ok().build();
    }

    @Override
    @Transactional
    public ReceitasDTO atualizarReceita(Integer id, ReceitasDTO receitasDTO) {
        Receitas receita = escopo.buscar(Receitas.class, id);

        if (receita == null) {
            throw new IllegalArgumentException("Receita não encontrada com o ID: " + id);
        }
        
        if (receitasDTO.getDescricao() != null) {
            receita.setDescricao(receitasDTO.getDescricao());
        }
        if (receitasDTO.getValorBruto() != null) {
            receita.setValorBruto(receitasDTO.getValorBruto());
        }
        if (receitasDTO.getDataCadastro() != null) {
            receita.setDataCadastro(receitasDTO.getDataCadastro());;
        }
        if (receitasDTO.getFitId() != null) {
            receita.setFitId(receitasDTO.getFitId());
        }
        if("".equals(receita.getFitId()))
            receita.setFitId(null);
        validarVinculos(receita);
        receitasRepository.persist(receita);
        receitasRepository.flush();
        return receitasMapper.toDTO(receita);
    }

    private void validarVinculos(Receitas registro) {
        if (registro.getIdConta() != null) escopo.buscar(br.com.organomeno.conta.Conta.class, registro.getIdConta().longValue());
        if (registro.getIdCategoria() != null) escopo.buscar(br.com.organomeno.categoria.Categoria.class, registro.getIdCategoria().longValue());
        if (registro.getNotaFiscal() != null) registro.setNotaFiscal(escopo.buscar(br.com.organomeno.notaFiscal.entity.NotaFiscal.class, registro.getNotaFiscal().getId()));
    }
}

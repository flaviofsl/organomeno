package br.com.organomeno.despesas.services;

import br.com.organomeno.despesas.entity.Despesas;
import br.com.organomeno.despesas.entity.DespesasFiltroDTO;
import br.com.organomeno.despesas.repository.DespesasRepository;
import br.com.organomeno.despesas.entity.DespesasDTO;
import br.com.organomeno.despesas.entity.DespesasMapper;
import br.com.organomeno.notaFiscal.entity.NotaFiscalDTO;
import io.vertx.core.json.Json;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.core.Response;

import java.util.List;

@ApplicationScoped
public class DespesasServiceImpl implements DespesasService {

    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject br.com.organomeno.seguranca.EscopoDados escopo;
    @Inject
    DespesasRepository despesasRepository;
    @Inject
    DespesasMapper despesasMapper;

    @Override
    public List<DespesasDTO> buscarTodasAsDespesas() {
        return despesasMapper.toListDTO(despesasRepository.list("grupoFamiliar.id", acesso.grupoId()));
    }

    @Override
    public DespesasDTO buscarDespesaPorId(Integer id) {
        return despesasMapper.toDTO(escopo.buscar(Despesas.class, id));
    }

    @Override
    public List<DespesasDTO> buscarDespesasPorNota(NotaFiscalDTO notaFiscalDTO) {
        return despesasMapper.toListDTO(despesasRepository.encontrarDespesasPorNota(notaFiscalDTO));
    }

    @Override
    @Transactional
    public Response inserirDespesa(DespesasDTO despesasDTO) {
        Despesas despesa = despesasMapper.toEntity(despesasDTO);
        despesa.setId(null);
        despesa.setGrupoFamiliar(escopo.grupo());
        despesa.setIdOperador(Math.toIntExact(acesso.usuarioId()));
        if("".equals(despesa.getFitId()))
            despesa.setFitId(null);
        validarVinculos(despesa);
        despesasRepository.persist(despesa);
        despesasRepository.flush();
        DespesasDTO criada = despesasMapper.toDTO(despesa);
        return Response.status(Response.Status.CREATED).entity(criada).build();
    }

    @Override
    public List<DespesasDTO> filtrarDespesas(DespesasFiltroDTO despesasFiltroDTO) {
        return despesasMapper.toListDTO(despesasRepository.filtrarDespesas(despesasFiltroDTO));
    }

    @Override
    @Transactional
    public Response vincularNotaFiscal(DespesasDTO dto) {
        Despesas registro = escopo.buscar(Despesas.class, dto.getId());
        registro.setNotaFiscal(dto.getNotaFiscal() == null ? null : escopo.buscar(br.com.organomeno.notaFiscal.entity.NotaFiscal.class, dto.getNotaFiscal().getId()));
        return Response.ok().build();
    }

    @Override
    @Transactional
    public DespesasDTO atualizarDespesa(Integer id, DespesasDTO despesasDTO) {
        Despesas despesa = escopo.buscar(Despesas.class, id);
        if (despesa == null) {
            throw new IllegalArgumentException("Despesa não encontrada com o ID: " + id);
        }
        
        if (despesasDTO.getIdCategoria() != null) {
            despesa.setIdCategoria(despesasDTO.getIdCategoria());
        }
        if (despesasDTO.getDescricao() != null) {
            despesa.setDescricao(despesasDTO.getDescricao());
        }
        if (despesasDTO.getValorBruto() != null) {
            despesa.setValorBruto(despesasDTO.getValorBruto());
        }
        if (despesasDTO.getDataCadastro() != null) {
            despesa.setDataCadastro(despesasDTO.getDataCadastro());
        }
        if (despesasDTO.getFitId() != null) {
            despesa.setFitId(despesasDTO.getFitId());
        }
        if("".equals(despesa.getFitId()))
            despesa.setFitId(null);
        validarVinculos(despesa);
        despesasRepository.persist(despesa);
        despesasRepository.flush();
        return despesasMapper.toDTO(despesa);
    }

    private void validarVinculos(Despesas registro) {
        if (registro.getIdConta() != null) escopo.buscar(br.com.organomeno.conta.Conta.class, registro.getIdConta().longValue());
        if (registro.getIdCategoria() != null) escopo.buscar(br.com.organomeno.categoria.Categoria.class, registro.getIdCategoria().longValue());
        if (registro.getNotaFiscal() != null) registro.setNotaFiscal(escopo.buscar(br.com.organomeno.notaFiscal.entity.NotaFiscal.class, registro.getNotaFiscal().getId()));
    }
}

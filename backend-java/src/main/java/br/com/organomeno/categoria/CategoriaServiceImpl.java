package br.com.organomeno.categoria;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@ApplicationScoped
public class CategoriaServiceImpl implements CategoriaService {

    @Inject br.com.organomeno.seguranca.AcessoAtual acesso;
    @Inject br.com.organomeno.seguranca.EscopoDados escopo;

    @Inject jakarta.persistence.EntityManager em;

    @Inject
    CategoriaRepository categoriaRepository;

    @Override
    @Transactional
    public List<CategoriaDTO> listarCategorias() {
        return categoriaRepository.list("grupoFamiliar.id", acesso.grupoId()).stream()
                .map(CategoriaMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public CategoriaDTO criarCategoria(CategoriaDTO categoriaDTO) {
        Categoria categoria = CategoriaMapper.toEntity(categoriaDTO);
        categoria.setGrupoFamiliar(escopo.grupo());
        if (categoria.getNome() == null || categoria.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome da categoria é obrigatório.");
        }
        definirPai(categoria, categoriaDTO.getIdCategoriaPai());
        categoriaRepository.persist(categoria);
        categoriaRepository.flush();
        return CategoriaMapper.toDTO(categoria);
    }

    @Override
    @Transactional
    public CategoriaDTO buscarCategoriaPorId(Long id) {
        Categoria categoria = escopo.buscar(Categoria.class, id);
        if (categoria == null) {
            throw new IllegalArgumentException("Categoria não encontrada com o ID: " + id);
        }
        return CategoriaMapper.toDTO(categoria);
    }

    @Override
    @Transactional
    public CategoriaDTO atualizarCategoria(Long id, CategoriaDTO categoriaDTO) {
        Categoria categoria = escopo.buscar(Categoria.class, id);
        if (categoria == null) {
            throw new IllegalArgumentException("Categoria não encontrada com o ID: " + id);
        }
        
        if (categoriaDTO.getNome() == null || categoriaDTO.getNome().isBlank()) {
            throw new IllegalArgumentException("O nome da categoria é obrigatório.");
        }
        
        categoria.setNome(categoriaDTO.getNome());
        categoria.setDescricao(categoriaDTO.getDescricao());
        categoria.setTipo(categoriaDTO.getTipo());
        categoria.setIcone(categoriaDTO.getIcone());
        categoria.setCor(categoriaDTO.getCor());
        categoria.setAtiva(categoriaDTO.getAtiva() != null ? categoriaDTO.getAtiva() : true);
        
        definirPai(categoria, categoriaDTO.getIdCategoriaPai());
        categoriaRepository.persist(categoria);
        categoriaRepository.flush();
        return CategoriaMapper.toDTO(categoria);
    }

    @Override
    @Transactional
    public void deletarCategoria(Long id) {
        Categoria categoria = escopo.buscar(Categoria.class, id);
        if (categoria == null) {
            throw new IllegalArgumentException("Categoria não encontrada com o ID: " + id);
        }
        if (categoriaRepository.count("categoriaPai.id", id) > 0) {
            throw new jakarta.ws.rs.BadRequestException("Altere a categoria pai das subcategorias antes de excluir esta categoria.");
        }
        categoriaRepository.delete(categoria);
    }
    private void definirPai(Categoria categoria, Long idPai) {
        // Serializa mudanças na hierarquia, inclusive entre requisições concorrentes.
        em.createQuery("select c from Categoria c where c.grupoFamiliar.id = :grupo order by c.id", Categoria.class)
                .setParameter("grupo", acesso.grupoId()).setLockMode(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE).getResultList();
        if (idPai == null) { categoria.setCategoriaPai(null); return; }
        Categoria pai = escopo.buscar(Categoria.class, idPai);
        if (pai == null) throw new IllegalArgumentException("Categoria pai não encontrada.");
        Long grupo = categoria.getGrupoFamiliar() == null ? null : categoria.getGrupoFamiliar().getId();
        Long grupoPai = pai.getGrupoFamiliar() == null ? null : pai.getGrupoFamiliar().getId();
        if (!java.util.Objects.equals(grupo, grupoPai)) throw new IllegalArgumentException("Categoria pai deve pertencer ao mesmo grupo familiar.");
        java.util.Set<Long> visitadas = new java.util.HashSet<>();
        Categoria ancestral = pai;
        while (ancestral != null) {
            if (java.util.Objects.equals(ancestral.getId(), categoria.getId()) || !visitadas.add(ancestral.getId())) {
                throw new IllegalArgumentException("Categoria pai não pode ser a própria categoria ou uma de suas descendentes.");
            }
            ancestral = ancestral.getCategoriaPai();
        }
        categoria.setCategoriaPai(pai);
    }

}


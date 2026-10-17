package br.com.organomeno.seguranca;

import br.com.organomeno.grupofamiliar.GrupoFamiliar;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.*;

@Entity
@Table(name = "PERFIL_ACESSO", uniqueConstraints = @UniqueConstraint(columnNames = {"ID_GRUPO_FAMILIAR", "NOME"}))
@Getter @Setter
public class Perfil extends PanacheEntityBase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_GRUPO_FAMILIAR", nullable = false)
    private GrupoFamiliar grupoFamiliar;
    @Column(name = "NOME", nullable = false, length = 100)
    private String nome;
    @Column(length = 500)
    private String descricao;
    @Column(nullable = false)
    private boolean ativo = true;
    // Identifica os perfis padrão protegidos contra alteração e exclusão.
    private String codigoSistema;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "PERFIL_PERMISSAO", joinColumns = @JoinColumn(name = "ID_PERFIL"))
    @Column(name = "PERMISSAO", nullable = false)
    private Set<String> permissoes = new TreeSet<>();
}

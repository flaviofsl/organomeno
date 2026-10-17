package br.com.organomeno.seguranca;

import br.com.organomeno.autenticacao.Usuario;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "SESSAO_ACESSO")
@Getter @Setter
public class Sessao extends PanacheEntityBase {
    @Id @Column(length = 64) private String tokenHash;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ID_USUARIO", nullable = false) private Usuario usuario;
    @Column(nullable = false) private Instant expiraEm;
}

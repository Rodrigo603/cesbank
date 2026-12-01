package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.time.Instant;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "CAS_SENHA_CARTAO")
public class SenhaCartaoJpa {
    @Id private String identificador;
    @MapsId @NotNull @OneToOne(fetch = FetchType.LAZY) @JoinColumn(name = "CAR_ID")
    private CartaoCreditoJpa cartao;
    @NotNull private String hash;
    private int falhas;
    private @Nullable Instant desbloqueio;

    @SuppressWarnings("NullAway.Init")
    protected SenhaCartaoJpa() {}

    public SenhaCartaoJpa(CartaoCreditoJpa cartao, String hash) {
        this.cartao = cartao;
        this.identificador = cartao.getIdentificador();
        this.hash = hash;
    }

    boolean bloqueadaEm(Instant agora) {
        return desbloqueio != null && agora.isBefore(desbloqueio);
    }

    void registrar(boolean confere, Instant agora) {
        if (confere) {
            falhas = 0;
            desbloqueio = null;
            return;
        }
        if (++falhas >= 5) {
            falhas = 0;
            desbloqueio = agora.plusSeconds(900);
        }
    }

    String getHash() { return hash; }
}

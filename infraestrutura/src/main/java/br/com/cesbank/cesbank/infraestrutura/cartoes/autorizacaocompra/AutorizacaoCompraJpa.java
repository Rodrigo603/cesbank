package br.com.cesbank.cesbank.infraestrutura.cartoes.autorizacaocompra;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.CartaoCreditoJpa;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaovirtual.CartaoVirtualJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "AUC_AUTORIZACAO_COMPRA", indexes = @Index(columnList = "CAR_ID"))
public class AutorizacaoCompraJpa implements IAgregadoJpa<AutorizacaoCompra> {
    @Id @Column(updatable = false) @Size(max = AutorizacaoCompraIdentificador.TAMANHO)
    private String identificador;
    @NotNull @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "CAR_ID", updatable = false)
    private CartaoCreditoJpa cartao;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "CAV_ID", updatable = false)
    private @Nullable CartaoVirtualJpa virtual;
    @NotNull @Column(precision = 17, scale = 2, updatable = false) private BigDecimal valor;
    @NotNull @Enumerated(EnumType.STRING) @Column(updatable = false) private AutorizacaoCompra.Canal canal;
    @NotNull @Enumerated(EnumType.STRING) private AutorizacaoCompra.Situacao situacao;
    @NotNull @Column(updatable = false) private Instant criadaEm;
    @NotNull @Column(updatable = false) private Instant expiraEm;

    public AutorizacaoCompraJpa(AutorizacaoCompra dominio, CartaoCreditoJpa cartao, @Nullable CartaoVirtualJpa virtual) {
        identificador = dominio.getIdentificador().orElseThrow().toString();
        this.cartao = cartao;
        this.virtual = virtual;
        valor = dominio.getValor();
        canal = dominio.getCanal();
        situacao = dominio.getSituacao();
        criadaEm = dominio.getCriadaEm();
        expiraEm = dominio.getExpiraEm();
    }

    public AutorizacaoCompra paraDominio() {
        return new AutorizacaoCompra(new AutorizacaoCompraIdentificador(identificador),
                new CartaoCreditoIdentificador(cartao.getIdentificador()), valor, canal,
                Optional.ofNullable(virtual).map(v -> new CartaoVirtualIdentificador(v.getIdentificador())),
                criadaEm, expiraEm, situacao);
    }

    @SuppressWarnings("NullAway.Init")
    protected AutorizacaoCompraJpa() {}

    public String getIdentificador() { return identificador; }
}

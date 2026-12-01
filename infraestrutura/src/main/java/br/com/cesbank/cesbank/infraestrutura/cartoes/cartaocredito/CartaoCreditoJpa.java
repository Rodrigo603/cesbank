package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "CAR_CARTAO_CREDITO", indexes = @Index(columnList = "titular"))
public class CartaoCreditoJpa implements IAgregadoJpa<CartaoCredito> {
    @Id @Column(updatable = false) @Size(max = CartaoCreditoIdentificador.TAMANHO)
    private String identificador;
    @NotNull private String titular;
    @NotNull @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "CBA_ID", updatable = false)
    private ContaBancariaJpa conta;
    @Column(unique = true) private @Nullable Long contaComCartaoVigente;
    @NotNull private String criterioEmissao;
    @NotNull @Size(max = 7) private String validade;
    @NotNull @Enumerated(EnumType.STRING) private CartaoCredito.Situacao situacao;
    @NotNull @Column(precision = 17, scale = 2) private BigDecimal limiteTotal;
    @NotNull @Column(precision = 17, scale = 2) private BigDecimal presencial;
    @NotNull @Column(precision = 17, scale = 2) private BigDecimal naoPresencial;
    @NotNull @Column(precision = 17, scale = 2) private BigDecimal aproximacao;

    public CartaoCreditoJpa(CartaoCredito dominio, ContaBancariaJpa conta) {
        identificador = dominio.getIdentificador().orElseThrow().toString();
        titular = dominio.getTitular();
        this.conta = conta;
        situacao = dominio.getSituacao();
        contaComCartaoVigente = situacao == CartaoCredito.Situacao.CANCELADO ? null : conta.getIdentificador();
        criterioEmissao = dominio.getCriterioEmissao();
        validade = dominio.getValidade().toString();
        limiteTotal = dominio.getLimiteTotal();
        var canais = dominio.getLimitesPorCanal();
        presencial = canais.presencial();
        naoPresencial = canais.naoPresencial();
        aproximacao = canais.aproximacao();
    }

    public CartaoCredito paraDominio() {
        return new CartaoCredito(new CartaoCreditoIdentificador(identificador), titular,
                Objects.requireNonNull(conta.getIdentificador()).toString(), criterioEmissao, YearMonth.parse(validade),
                limiteTotal, new CartaoCredito.LimitesPorCanal(presencial, naoPresencial, aproximacao), situacao);
    }

    @SuppressWarnings("NullAway.Init")
    protected CartaoCreditoJpa() {}

    public String getIdentificador() { return identificador; }
}

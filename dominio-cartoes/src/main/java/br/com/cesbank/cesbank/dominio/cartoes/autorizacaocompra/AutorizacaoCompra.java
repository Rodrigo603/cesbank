package br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual.CartaoVirtualIdentificador;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;

public final class AutorizacaoCompra implements IAgregado<AutorizacaoCompraIdentificador> {
    public enum Canal {
        PRESENCIAL, NAO_PRESENCIAL, APROXIMACAO
    }

    public enum Situacao {
        RESERVADA, CONFIRMADA, EXPIRADA
    }

    private final AutorizacaoCompraIdentificador identificador;
    private final CartaoCreditoIdentificador cartaoCredito;
    private final BigDecimal valor;
    private final Canal canal;
    private final Optional<CartaoVirtualIdentificador> cartaoVirtual;
    private final Instant criadaEm;
    private final Instant expiraEm;
    private Situacao situacao = Situacao.RESERVADA;

    public AutorizacaoCompra(AutorizacaoCompraIdentificador identificador, CartaoCreditoIdentificador cartaoCredito,
            BigDecimal valor, Canal canal,
            Optional<CartaoVirtualIdentificador> cartaoVirtual, Instant criadaEm, Instant expiraEm) {
        this(identificador, cartaoCredito, valor, canal, cartaoVirtual, criadaEm, expiraEm, Situacao.RESERVADA);
    }

    public AutorizacaoCompra(AutorizacaoCompraIdentificador identificador, CartaoCreditoIdentificador cartaoCredito,
            BigDecimal valor, Canal canal, Optional<CartaoVirtualIdentificador> cartaoVirtual, Instant criadaEm,
            Instant expiraEm, Situacao situacao) {
        this.identificador = requireNonNull(identificador);
        this.cartaoCredito = requireNonNull(cartaoCredito);
        this.valor = requireNonNull(valor);
        Validate.isTrue(valor.signum() > 0 && valor.stripTrailingZeros().scale() <= 2,
                "O valor da compra deve ser positivo e exato em centavos.");
        this.canal = requireNonNull(canal);
        this.cartaoVirtual = requireNonNull(cartaoVirtual);
        this.criadaEm = requireNonNull(criadaEm);
        this.expiraEm = requireNonNull(expiraEm);
        this.situacao = requireNonNull(situacao);
        Validate.isTrue(expiraEm.isAfter(criadaEm), "A reserva deve expirar após a autorização.");
        Validate.isTrue(cartaoVirtual.isEmpty() || canal == Canal.NAO_PRESENCIAL,
                "Cartão virtual só pode ser usado em compras não presenciais.");
    }

    public boolean estaReservadaEm(Instant instante) {
        requireNonNull(instante);
        return situacao == Situacao.RESERVADA && !instante.isBefore(criadaEm) && instante.isBefore(expiraEm);
    }

    public void confirmar(Instant instante) {
        requireNonNull(instante);
        Validate.isTrue(!instante.isBefore(criadaEm), "A confirmação não pode anteceder a autorização.");
        Validate.validState(situacao == Situacao.RESERVADA && instante.isBefore(expiraEm),
                "A reserva não está disponível para confirmação.");
        situacao = Situacao.CONFIRMADA;
    }

    public void expirar(Instant instante) {
        requireNonNull(instante);
        if (situacao == Situacao.RESERVADA && !instante.isBefore(expiraEm)) {
            situacao = Situacao.EXPIRADA;
        }
    }

    @Override
    public Optional<AutorizacaoCompraIdentificador> getIdentificador() {
        return Optional.of(identificador);
    }

    public CartaoCreditoIdentificador getCartaoCredito() { return cartaoCredito; }
    public BigDecimal getValor() { return valor; }
    public Canal getCanal() { return canal; }
    public Optional<CartaoVirtualIdentificador> getCartaoVirtual() { return cartaoVirtual; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getExpiraEm() { return expiraEm; }
    public Situacao getSituacao() { return situacao; }
}

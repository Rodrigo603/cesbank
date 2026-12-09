package br.com.cesbank.cesbank.dominio.cartoes.cartaovirtual;

import static java.util.Objects.requireNonNull;

import java.util.Optional;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;

public final class CartaoVirtual implements IAgregado<CartaoVirtualIdentificador> {
    private final CartaoVirtualIdentificador identificador;
    private final CartaoCreditoIdentificador cartaoCredito;
    private final String numero;
    private boolean descartado;

    public CartaoVirtual(CartaoVirtualIdentificador identificador, CartaoCreditoIdentificador cartaoCredito,
            String numero) {
        this(identificador, cartaoCredito, numero, false);
    }

    public CartaoVirtual(CartaoVirtualIdentificador identificador, CartaoCreditoIdentificador cartaoCredito,
            String numero, boolean descartado) {
        this.identificador = requireNonNull(identificador);
        this.cartaoCredito = requireNonNull(cartaoCredito);
        this.numero = requireNonNull(numero);
        Validate.matchesPattern(numero, "[0-9]{13,19}", "Informe o número do cartão virtual.");
        this.descartado = descartado;
    }

    public void descartar() {
        Validate.validState(!descartado, "O cartão virtual já foi descartado.");
        descartado = true;
    }

    @Override
    public Optional<CartaoVirtualIdentificador> getIdentificador() {
        return Optional.of(identificador);
    }

    public CartaoCreditoIdentificador getCartaoCredito() { return cartaoCredito; }
    public String getNumero() { return numero; }
    public String getNumeroMascarado() { return "**** " + numero.substring(numero.length() - 4); }
    public boolean isDescartado() { return descartado; }

}

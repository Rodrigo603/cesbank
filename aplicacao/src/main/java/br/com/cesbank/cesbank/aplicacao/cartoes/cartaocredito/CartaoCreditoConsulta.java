package br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito;

import java.util.Optional;

import org.apache.commons.lang3.Validate;

import dev.sauloaraujo.d5.framework.aplicacao.IOrdenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;

public final class CartaoCreditoConsulta extends Consulta<CartaoCreditoConsulta.Ordenacao> {
    public enum Ordenacao implements IOrdenacao<CartaoCreditoResumo> {
        VALIDADE, LIMITE_TOTAL
    }

    private final Optional<String> titular;

    public CartaoCreditoConsulta(Optional<Ordenacao> ordenacao, Optional<Boolean> descendente,
            Optional<Integer> indicePagina, Optional<Integer> tamanhoPagina) {
        this(ordenacao.or(() -> Optional.of(Ordenacao.VALIDADE)), descendente, indicePagina, tamanhoPagina,
                Optional.empty());
    }

    private CartaoCreditoConsulta(Optional<Ordenacao> ordenacao, Optional<Boolean> descendente,
            Optional<Integer> indicePagina, Optional<Integer> tamanhoPagina, Optional<String> titular) {
        super(ordenacao, descendente, indicePagina, tamanhoPagina);
        this.titular = titular;
    }

    public CartaoCreditoConsulta paraTitular(String cliente) {
        return new CartaoCreditoConsulta(getOrdenacao(), Optional.of(isDescendente()), Optional.of(getIndicePagina()),
                Optional.of(getTamanhoPagina()), Optional.of(Validate.notBlank(cliente, "Titular obrigatório.")));
    }

    public Optional<String> titular() {
        return titular;
    }
}

package br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito;

import java.math.BigDecimal;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import dev.sauloaraujo.d5.framework.aplicacao.IProjecao;

public record CartaoCreditoResumo(String identificador, String conta, String situacao, String validade,
        String limiteTotal) implements IProjecao<CartaoCredito> {
    public CartaoCreditoResumo(String identificador, Long conta, CartaoCredito.Situacao situacao,
            String validade, BigDecimal limiteTotal) {
        this(identificador, conta.toString(), situacao.name(), validade, limiteTotal.toPlainString());
    }
}

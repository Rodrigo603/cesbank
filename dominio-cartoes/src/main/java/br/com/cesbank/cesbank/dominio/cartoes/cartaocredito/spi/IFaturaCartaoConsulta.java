package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import java.math.BigDecimal;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

/** Contrato para a F011 informar o comprometimento e o atraso de compras já confirmadas. */
public interface IFaturaCartaoConsulta {
    record Posicao(BigDecimal utilizado, boolean emAtraso) {}

    Optional<Posicao> consultar(CartaoCreditoIdentificador cartao);
}

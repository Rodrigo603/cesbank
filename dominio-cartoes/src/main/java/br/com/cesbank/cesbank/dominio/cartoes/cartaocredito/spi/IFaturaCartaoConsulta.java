package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import java.math.BigDecimal;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

/** Consulta à posição de faturas e compras da F011. */
public interface IFaturaCartaoConsulta {
    record Posicao(BigDecimal utilizado, boolean emAtraso) {}

    Optional<Posicao> consultar(CartaoCreditoIdentificador cartao);

    boolean bloqueadoPorFatura(CartaoCreditoIdentificador cartao);
}

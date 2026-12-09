package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

/** Consulta à posição de faturas e compras da F011. */
public interface IFaturaCartaoConsulta {
    record Posicao(BigDecimal utilizado, boolean emAtraso, Set<AutorizacaoCompraIdentificador> incorporadas) {
        public Posicao {
            incorporadas = Set.copyOf(incorporadas);
        }

        public Posicao(BigDecimal utilizado, boolean emAtraso) {
            this(utilizado, emAtraso, Set.of());
        }
    }

    Optional<Posicao> consultar(CartaoCreditoIdentificador cartao);

    boolean bloqueadoPorFatura(CartaoCreditoIdentificador cartao);
}

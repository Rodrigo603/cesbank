package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import java.time.YearMonth;
import java.util.List;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface ICartaoCreditoRepositorio extends IAgregadoRepositorio<CartaoCreditoIdentificador, CartaoCredito> {
    boolean existeNaoCanceladoNaConta(String conta);
    List<CartaoCredito> listarDoTitular(String titular);
    List<CartaoCreditoIdentificador> listarParaRenovacao(YearMonth ate);
    CartaoCredito bloquear(CartaoCreditoIdentificador id);
}

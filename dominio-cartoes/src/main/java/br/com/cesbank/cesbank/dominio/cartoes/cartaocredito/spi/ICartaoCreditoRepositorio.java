package br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi;

import java.time.YearMonth;
import java.util.List;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;

import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

/** Repositório do cartão (F010), criado pela F011, que precisa buscar o cartão da compra e da fatura. */
public interface ICartaoCreditoRepositorio extends IAgregadoRepositorio<CartaoCreditoIdentificador, CartaoCredito> {
	/** Todos os cartões, para a rotina de fechamento das faturas. */
	List<CartaoCreditoIdentificador> listarIdentificadores();

	boolean existeNaoCanceladoNaConta(String conta);

	List<CartaoCredito> listarDoTitular(String titular);

	List<CartaoCreditoIdentificador> listarParaRenovacao(YearMonth ate);

	CartaoCredito bloquear(CartaoCreditoIdentificador identificador);
}

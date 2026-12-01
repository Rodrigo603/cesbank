package br.com.cesbank.cesbank.dominio.cartoes.fatura.spi;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaIdentificador;

import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IFaturaRepositorio extends IAgregadoRepositorio<FaturaIdentificador, Fatura> {
	/** A fatura aberta do cartão; cada cartão tem no máximo uma. */
	Optional<Fatura> buscarAberta(CartaoCreditoIdentificador cartaoCredito);

	Optional<Fatura> buscarPorCiclo(CartaoCreditoIdentificador cartaoCredito, CicloFaturamento ciclo);

	/** Faturas fechadas que ainda podem receber ou liquidar pagamentos: fechada, paga parcialmente ou em atraso. */
	List<Fatura> pesquisarEmCobranca(CartaoCreditoIdentificador cartaoCredito);

	/** Todas as faturas já fechadas do cartão, em qualquer situação. */
	List<Fatura> pesquisarDisponiveis(CartaoCreditoIdentificador cartaoCredito);

	/** A fatura em atraso que bloqueou o cartão, se houver (RN009). */
	Optional<Fatura> buscarQueBloqueouCartao(CartaoCreditoIdentificador cartaoCredito);

	/** Soma do saldo devedor das faturas fechadas e ainda não pagas, que ocupa o limite do cartão. */
	BigDecimal somarSaldoDevedor(CartaoCreditoIdentificador cartaoCredito);
}

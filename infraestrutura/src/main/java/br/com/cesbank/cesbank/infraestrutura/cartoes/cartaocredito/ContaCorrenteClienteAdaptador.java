package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IContaCorrenteCliente;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.LancamentoContaServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento;

/**
 * Debita o pagamento da fatura e a antecipação na conta do cliente pela movimentação pública da F002, a
 * mesma que o empréstimo (F009) usa: ela trava a conta, confere o saldo disponível, grava o lançamento que
 * aparece no extrato e não repete uma referência já debitada. A conta escolhida é a corrente mais antiga
 * do cliente, ou a mais antiga ativa se ele não tiver corrente. O titular do cartão é o login; quando a
 * abertura de conta (F005) provisionou um vínculo, as contas ficam no cliente vinculado a esse login.
 */
@Component
public class ContaCorrenteClienteAdaptador implements IContaCorrenteCliente {
	private final LancamentoContaServico lancamentos;
	private final ICartaoCreditoRepositorioJpa jpa;
	private final Optional<IVinculoAcessoCadastro> vinculos;

	public ContaCorrenteClienteAdaptador(LancamentoContaServico lancamentos, ICartaoCreditoRepositorioJpa jpa) {
		this(lancamentos, jpa, Optional.empty());
	}

	@Autowired
	public ContaCorrenteClienteAdaptador(LancamentoContaServico lancamentos, ICartaoCreditoRepositorioJpa jpa,
			Optional<IVinculoAcessoCadastro> vinculos) {
		this.lancamentos = Objects.requireNonNull(lancamentos);
		this.jpa = Objects.requireNonNull(jpa);
		this.vinculos = Objects.requireNonNull(vinculos);
	}

	@Override
	public ResultadoDebito debitar(String cliente, BigDecimal valor, String referencia, String descricao) {
		var operacional = vinculos.flatMap(v -> v.porLogin(cliente)).map(Object::toString).orElse(cliente);
		var contas = jpa.listarContasAtivasDoCliente(operacional);
		if (contas.isEmpty()) {
			return ResultadoDebito.SEM_CONTA;
		}
		var resultado = lancamentos.movimentar(new ContaBancariaIdentificador(contas.getFirst().toString()),
				NaturezaLancamento.DEBITO, new Dinheiro(valor.setScale(2), Dinheiro.REAL), referencia,
				TipoLancamento.OUTROS, descricao, Instant.now());
		return switch (resultado.situacao()) {
		case EFETIVADO -> ResultadoDebito.DEBITADO;
		case SALDO_INSUFICIENTE -> ResultadoDebito.SALDO_INSUFICIENTE;
		case INDISPONIVEL -> ResultadoDebito.SEM_CONTA;
		};
	}
}

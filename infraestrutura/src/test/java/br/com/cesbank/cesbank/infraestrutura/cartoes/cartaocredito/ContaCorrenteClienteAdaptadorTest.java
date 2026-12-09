package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IContaCorrenteCliente.ResultadoDebito;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancaria;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.LimitesTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.TipoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Titular;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.ILancamentoContaRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.LancamentoContaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.LancamentoContaServico;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import jakarta.persistence.EntityManager;

/** O pagamento da fatura e a antecipação debitados na conta do cliente pela F002 (F011, RN008 e RN010). */
@DataJpaTest
class ContaCorrenteClienteAdaptadorTest {
	@Autowired
	private IContaBancariaRepositorioJpa contasJpa;

	@Autowired
	private ILancamentoContaRepositorioJpa lancamentosJpa;

	@Autowired
	private ICartaoCreditoRepositorioJpa cartoesJpa;

	@Autowired
	private EntityManager em;

	private ContaBancariaRepositorio contas;
	private ContaCorrenteClienteAdaptador adaptador;

	@BeforeEach
	void configurar() {
		contas = new ContaBancariaRepositorio(contasJpa, em);
		var lancamentos = new LancamentoContaRepositorio(lancamentosJpa, contasJpa);
		adaptador = new ContaCorrenteClienteAdaptador(
				new LancamentoContaServico(mock(ISegurancaServico.class), lancamentos, contas), cartoesJpa);
	}

	private ContaBancaria conta(String numero, TipoConta tipo, boolean ativa, String saldo) {
		return conta("u", numero, tipo, ativa, saldo);
	}

	private ContaBancaria conta(String cliente, String numero, TipoConta tipo, boolean ativa, String saldo) {
		return contas.incluir(new ContaBancaria(Optional.empty(), cliente, DadosBancarios.cesbank("0001", numero), tipo,
				new Titular("Maria da Silva", "52998224725"), ativa, Dinheiro.reais(saldo), Dinheiro.reais("0.00"),
				LimitesTransferencia.maximos(), Optional.empty()));
	}

	private Dinheiro saldo(ContaBancaria conta) {
		em.flush();
		em.clear();
		return contas.buscarPorIdentificador(conta.getIdentificador().orElseThrow()).getSaldo();
	}

	@Test
	void debitaAContaCorrenteUmaVezPorReferencia() {
		var poupanca = conta("1111", TipoConta.SVGS, true, "900.00");
		var corrente = conta("2222", TipoConta.CACC, true, "500.00");

		var resultado = adaptador.debitar("u", new BigDecimal("350.00"), "FATURA-1-1", "Pagamento da fatura nov/2026");
		var repetido = adaptador.debitar("u", new BigDecimal("350.00"), "FATURA-1-1", "Pagamento da fatura nov/2026");

		assertEquals(ResultadoDebito.DEBITADO, resultado);
		assertEquals(ResultadoDebito.DEBITADO, repetido);
		assertEquals(Dinheiro.reais("150.00"), saldo(corrente));
		assertEquals(Dinheiro.reais("900.00"), saldo(poupanca));
		assertEquals(1, lancamentosJpa.count());
	}

	@Test
	void semSaldoOuSemContaNadaMuda() {
		var corrente = conta("2222", TipoConta.CACC, true, "100.00");
		conta("3333", TipoConta.CACC, false, "5000.00");

		assertEquals(ResultadoDebito.SALDO_INSUFICIENTE,
				adaptador.debitar("u", new BigDecimal("203.98"), "ANTECIPACAO-1-3", "Antecipação"));
		assertEquals(ResultadoDebito.SEM_CONTA,
				adaptador.debitar("loja", new BigDecimal("10.00"), "FATURA-2-1", "Pagamento"));
		assertEquals(Dinheiro.reais("100.00"), saldo(corrente));
		assertEquals(0, lancamentosJpa.count());
	}

	@Test
	void debitaAContaDoClienteVinculadoAoLoginPelaAberturaDeConta() {
		var aberta = conta("42", "4444", TipoConta.CACC, true, "800.00");
		var vinculos = new IVinculoAcessoCadastro() {
			@Override
			public Optional<ClienteIdentificador> porLogin(String login) {
				return "novo".equals(login) ? Optional.of(new ClienteIdentificador("42")) : Optional.empty();
			}

			@Override
			public boolean possuiCliente(String cliente) {
				return "42".equals(cliente);
			}
		};
		var lancamentos = new LancamentoContaRepositorio(lancamentosJpa, contasJpa);
		var vinculado = new ContaCorrenteClienteAdaptador(
				new LancamentoContaServico(mock(ISegurancaServico.class), lancamentos, contas), cartoesJpa,
				Optional.of(vinculos));

		assertEquals(ResultadoDebito.DEBITADO,
				vinculado.debitar("novo", new BigDecimal("300.00"), "FATURA-3-1", "Pagamento da fatura"));
		assertEquals(Dinheiro.reais("500.00"), saldo(aberta));
	}
}

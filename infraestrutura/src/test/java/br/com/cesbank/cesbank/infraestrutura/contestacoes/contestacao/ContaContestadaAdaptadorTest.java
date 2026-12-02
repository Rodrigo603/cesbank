package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancaria;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.DadosBancarios;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.LimitesTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.TipoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Titular;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.Comprovante;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.DestinoTransferencia;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.FormaDestino;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdRequisicao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.IdentificadorPontaAPonta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.ParteComprovante;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.SituacaoTransacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.Transferencia;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao.CompraCartaoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao.ICompraCartaoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.CartaoCreditoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.ILancamentoContaRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.LancamentoContaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia.ITransferenciaRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia.TransferenciaRepositorio;
import jakarta.persistence.EntityManager;

/** A contestação de uma transferência refletida nas contas da F002 (F012, RN005 e RN008). */
@DataJpaTest
class ContaContestadaAdaptadorTest {
	private static final Instant TRANSFERIDA_EM = Instant.parse("2026-12-01T17:00:00Z");
	private static final String TRANSACAO = "E12345678202612011700aB3xY9kL2mQ";

	@Autowired
	private ITransferenciaRepositorioJpa transferenciasJpa;

	@Autowired
	private IContaBancariaRepositorioJpa contasJpa;

	@Autowired
	private ILancamentoContaRepositorioJpa lancamentosJpa;

	@Autowired
	private IContestacaoRepositorioJpa contestacoesJpa;

	@Autowired
	private INotificacaoClienteRepositorioJpa notificacoesJpa;

	@Autowired
	private ICompraCartaoRepositorioJpa comprasJpa;

	@Autowired
	private ICartaoCreditoRepositorioJpa cartoesJpa;

	@Autowired
	private EntityManager em;

	private ContaBancariaRepositorio contas;
	private TransferenciaRepositorio transferencias;
	private ContaContestadaAdaptador adaptador;
	private ContaBancaria origem;
	private ContaBancaria destino;

	@BeforeEach
	void configurar() {
		contas = new ContaBancariaRepositorio(contasJpa, em);
		transferencias = new TransferenciaRepositorio(transferenciasJpa, contasJpa);
		adaptador = new ContaContestadaAdaptador(transferencias, contas,
				new LancamentoContaRepositorio(lancamentosJpa, contasJpa), () -> LocalDateTime.of(2026, 12, 2, 10, 0));
	}

	private void transferir(String saldoDestino) {
		origem = conta("1111", "u", new Titular("Maria da Silva", "52998224725"), "1000.00");
		destino = conta("2222", "loja", new Titular("Loja Exemplo", "11222333000181"), saldoDestino);
		var id = new IdentificadorPontaAPonta(TRANSACAO);
		var transferencia = Transferencia.iniciar(id, new IdRequisicao("ec9dfa64-7b3c-4a91-9f2e-426655440000"), "u",
				origem.getIdentificador().orElseThrow(), destino.getIdentificador().orElseThrow(),
				DestinoTransferencia.porDadosBancarios(destino.getDadosBancarios()), Dinheiro.reais("150.00"),
				TRANSFERIDA_EM);
		transferencia.efetivar(new Comprovante(id, TRANSFERIDA_EM, Dinheiro.reais("150.00"),
				FormaDestino.DADOS_BANCARIOS, ParteComprovante.de(origem), ParteComprovante.de(destino)), TRANSFERIDA_EM);
		transferencias.incluir(transferencia);
		em.flush();
	}

	private ContaBancaria conta(String numero, String cliente, Titular titular, String saldo) {
		return contas.incluir(new ContaBancaria(Optional.empty(), cliente, DadosBancarios.cesbank("0001", numero),
				TipoConta.CACC, titular, true, Dinheiro.reais(saldo), Dinheiro.reais("0.00"),
				LimitesTransferencia.maximos(), Optional.empty()));
	}

	private ContaBancaria relida(ContaBancaria conta) {
		em.flush();
		em.clear();
		return contas.buscarPorIdentificador(conta.getIdentificador().orElseThrow());
	}

	@Test
	void bloqueiaNaContaQueRecebeuELibera() {
		transferir("200.00");

		adaptador.bloquear(TRANSACAO, new BigDecimal("150.00"));
		var bloqueada = relida(destino);
		assertEquals(Dinheiro.reais("150.00"), bloqueada.getBloqueado());
		assertEquals(Dinheiro.reais("50.00"), bloqueada.getSaldoDisponivel());

		adaptador.liberar(TRANSACAO, new BigDecimal("150.00"));
		assertEquals(Dinheiro.reais("0.00"), relida(destino).getBloqueado());
	}

	@Test
	void devolveAoPagadorLiberandoOBloqueioEMarcaATransferencia() {
		transferir("200.00");
		adaptador.bloquear(TRANSACAO, new BigDecimal("150.00"));

		adaptador.devolver(TRANSACAO, new BigDecimal("150.00"), MotivoDevolucao.MD06, new BigDecimal("150.00"));

		var recebedor = relida(destino);
		assertEquals(Dinheiro.reais("50.00"), recebedor.getSaldo());
		assertEquals(Dinheiro.reais("0.00"), recebedor.getBloqueado());
		assertEquals(Dinheiro.reais("1150.00"), relida(origem).getSaldo());
		var transferencia = transferencias.buscarPorIdentificador(new IdentificadorPontaAPonta(TRANSACAO));
		assertEquals(SituacaoTransacao.DEVOLVIDA, transferencia.getSituacao());
		assertEquals(Optional.of(
				br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.MotivoDevolucao.MD06),
				transferencia.getMotivoDevolucao());
		assertEquals(2, lancamentosJpa.count());
	}

	@Test
	void semSaldoNaContaQueRecebeuNadaMuda() {
		transferir("100.00");

		assertThrows(IllegalStateException.class,
				() -> adaptador.devolver(TRANSACAO, new BigDecimal("150.00"), MotivoDevolucao.MD06, BigDecimal.ZERO));

		assertEquals(Dinheiro.reais("100.00"), relida(destino).getSaldo());
		assertEquals(Dinheiro.reais("1000.00"), relida(origem).getSaldo());
		assertEquals(SituacaoTransacao.EFETIVADA,
				transferencias.buscarPorIdentificador(new IdentificadorPontaAPonta(TRANSACAO)).getSituacao());
		assertEquals(0, lancamentosJpa.count());
	}

	@Test
	void aTransferenciaEfetivadaEContestavelPeloPagador() {
		transferir("200.00");
		var objetos = new ObjetosContestaveisAdaptador(new CompraCartaoRepositorio(comprasJpa, cartoesJpa),
				new CartaoCreditoRepositorio(cartoesJpa), transferencias);
		var aplicacao = new ContestacaoAplicacaoRepositorio(contestacoesJpa, notificacoesJpa, comprasJpa);

		var objeto = objetos.buscar(TipoObjetoContestado.TRANSACAO_CONTA, TRANSACAO).orElseThrow();
		assertEquals("u", objeto.getTitular());
		assertEquals("Transferência para Loja Exemplo em 01/12/2026", objeto.getDescricao());
		assertEquals(new BigDecimal("150.00"), objeto.getValor());
		assertTrue(objetos.buscar(TipoObjetoContestado.TRANSACAO_CONTA, "inexistente").isEmpty());

		var contestaveis = aplicacao.listarTransacoesContestaveis("u", LocalDate.of(2026, 11, 1));
		assertEquals(1, contestaveis.size());
		assertEquals(objeto.getDescricao(), contestaveis.getFirst().objeto().getDescricao());
		assertTrue(aplicacao.listarTransacoesContestaveis("u", LocalDate.of(2026, 12, 2)).isEmpty());
		assertTrue(aplicacao.listarTransacoesContestaveis("loja", LocalDate.of(2026, 11, 1)).isEmpty());
	}
}

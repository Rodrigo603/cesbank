package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.SituacaoContestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.CartaoCreditoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao.CompraCartaoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao.ICompraCartaoRepositorioJpa;

@DataJpaTest
class ContestacaoRepositorioTest {
	private static final CartaoCreditoIdentificador CARTAO_U = new CartaoCreditoIdentificador(
			"11111111-1111-4111-8111-111111111111");
	private static final LocalDateTime ABERTURA = LocalDateTime.of(2026, 12, 1, 10, 0);

	@Autowired
	private IContestacaoRepositorioJpa repositorioJpa;

	@Autowired
	private INotificacaoClienteRepositorioJpa notificacaoRepositorioJpa;

	@Autowired
	private ICompraCartaoRepositorioJpa compraCartaoRepositorioJpa;

	@Autowired
	private ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa;

	private ContestacaoRepositorio repositorio;
	private ContestacaoAplicacaoRepositorio aplicacaoRepositorio;
	private CompraCartaoRepositorio compraCartaoRepositorio;

	@BeforeEach
	void configurar() {
		repositorio = new ContestacaoRepositorio(repositorioJpa);
		aplicacaoRepositorio = new ContestacaoAplicacaoRepositorio(repositorioJpa, notificacaoRepositorioJpa,
				compraCartaoRepositorioJpa);
		compraCartaoRepositorio = new CompraCartaoRepositorio(compraCartaoRepositorioJpa, cartaoCreditoRepositorioJpa);
		var limite = new BigDecimal("20000.00");
		var cartao = new CartaoCredito(CARTAO_U, "u", "0001-0007654321", "Teste", YearMonth.of(2031, 12), limite,
				new LimitesPorCanal(limite, limite, limite));
		cartao.ativar();
		new CartaoCreditoRepositorio(cartaoCreditoRepositorioJpa).incluir(cartao);
	}

	private static Contestacao contestacao(Protocolo protocolo, String referencia, String cliente) {
		var objeto = new ObjetoContestado(TipoObjetoContestado.COMPRA_CARTAO, referencia, cliente,
				"Loja Exemplo em 20/11/2026", new BigDecimal("600.00"), LocalDate.of(2026, 11, 20));
		return Contestacao.abrir(protocolo, cliente, objeto, "Não reconheço esta compra", false, ABERTURA,
				LocalDate.of(2026, 12, 15));
	}

	@Test
	void gravaERestauraAOcorrenciaComOHistorico() {
		repositorio.incluir(contestacao(Protocolo.de(2026, 1), "7", "u"));

		var buscada = repositorio.buscarPorIdentificador(new Protocolo("2026-0000000001"));
		assertEquals(SituacaoContestacao.ABERTA, buscada.getSituacao());
		assertEquals("7", buscada.getObjeto().getReferencia());
		assertEquals(new BigDecimal("600.00"), buscada.getObjeto().getValor());
		assertEquals(LocalDate.of(2026, 12, 15), buscada.getPrazoResposta());
		assertEquals(ABERTURA, buscada.getHistorico().getFirst().getMomento());
		assertEquals("u", buscada.getHistorico().getFirst().getResponsavel());
	}

	@Test
	void gravaAProrrogacaoADecisaoEADevolucao() {
		var contestacao = repositorio.incluir(contestacao(Protocolo.de(2026, 1), "7", "u"));
		var analise = ABERTURA.plusDays(1);
		contestacao.iniciarAnalise(analise, "a");
		contestacao.prorrogar("Aguardando o estabelecimento", LocalDate.of(2026, 12, 30));
		contestacao.decidirProcedente(MotivoDevolucao.FR01, new BigDecimal("250.00"), analise, "a");
		contestacao.efetivarDevolucao(analise);
		repositorio.alterar(contestacao);

		var buscada = repositorio.buscarPorIdentificador(Protocolo.de(2026, 1));
		assertEquals(SituacaoContestacao.PROCEDENTE, buscada.getSituacao());
		assertEquals(Optional.of("Aguardando o estabelecimento"), buscada.getJustificativaProrrogacao());
		assertEquals(LocalDate.of(2026, 12, 30), buscada.getPrazoResposta());
		var devolucao = buscada.getDevolucao().orElseThrow();
		assertEquals(MotivoDevolucao.FR01, devolucao.getMotivo());
		assertEquals(new BigDecimal("250.00"), devolucao.getValor());
		assertEquals(analise.plusHours(78), devolucao.getEfetivarAte());
		assertEquals(Optional.of(analise), devolucao.getEfetivadaEm());
		assertEquals(3, buscada.getHistorico().size());
	}

	@Test
	void gravaOBloqueioCautelarEListaAsDevolucoesPendentes() {
		var objeto = new ObjetoContestado(TipoObjetoContestado.TRANSACAO_CONTA, "E12345678202612011700aB3xY9kL2mQ", "u",
				"Transferência para Loja Exemplo em 01/12/2026", new BigDecimal("150.00"), LocalDate.of(2026, 12, 1));
		var contestacao = repositorio.incluir(Contestacao.abrir(Protocolo.de(2026, 1), "u", objeto, "Golpe", true,
				ABERTURA, LocalDate.of(2026, 12, 15)));
		repositorio.incluir(contestacao(Protocolo.de(2026, 2), "7", "u"));
		assertEquals(new BigDecimal("150.00"),
				repositorio.buscarPorIdentificador(Protocolo.de(2026, 1)).getBloqueio().orElseThrow().getValor());
		assertTrue(repositorio.pesquisarDevolucoesPendentes().isEmpty());

		var decisao = ABERTURA.plusDays(1);
		contestacao.iniciarAnalise(decisao, "a");
		contestacao.decidirProcedente(MotivoDevolucao.MD06, new BigDecimal("150.00"), decisao, "a");
		repositorio.alterar(contestacao);
		assertEquals(Protocolo.de(2026, 1), repositorio.pesquisarDevolucoesPendentes().getFirst().getProtocolo());

		contestacao.efetivarDevolucao(decisao.plusHours(1));
		contestacao.liberarBloqueio(decisao.plusHours(1));
		repositorio.alterar(contestacao);
		var buscada = repositorio.buscarPorIdentificador(Protocolo.de(2026, 1));
		assertEquals(Optional.of(decisao.plusHours(1)), buscada.getBloqueio().orElseThrow().getLiberadoEm());
		assertTrue(repositorio.pesquisarDevolucoesPendentes().isEmpty());
	}

	@Test
	void continuaOSequencialDoAnoEAchaAOcorrenciaEmAberto() {
		repositorio.incluir(contestacao(Protocolo.de(2026, 9), "7", "u"));
		repositorio.incluir(contestacao(Protocolo.de(2026, 10), "8", "u"));
		repositorio.incluir(contestacao(Protocolo.de(2025, 99), "9", "u"));

		assertEquals(Optional.of(Protocolo.de(2026, 10)), repositorio.buscarUltimoProtocolo(2026));
		assertTrue(repositorio.buscarUltimoProtocolo(2027).isEmpty());
		assertEquals(Protocolo.de(2026, 9),
				repositorio.buscarEmAberto(TipoObjetoContestado.COMPRA_CARTAO, "7").orElseThrow().getProtocolo());
		assertTrue(repositorio.buscarEmAberto(TipoObjetoContestado.TRANSACAO_CONTA, "7").isEmpty());
	}

	@Test
	void pesquisaAsContestacoesDoClienteEOsAvisos() {
		repositorio.incluir(contestacao(Protocolo.de(2026, 1), "7", "u"));
		repositorio.incluir(contestacao(Protocolo.de(2026, 2), "8", "maria"));
		new NotificadorCliente(notificacaoRepositorioJpa).notificar("u", "Contestação aberta", ABERTURA);

		var doCliente = aplicacaoRepositorio.pesquisar(new ContestacaoConsulta(Optional.empty(), Optional.empty(),
				Optional.empty(), Optional.empty(), Optional.of("u")), PageRequest.of(0, 10));
		var todas = aplicacaoRepositorio.pesquisar(new ContestacaoConsulta(Optional.empty(), Optional.empty(),
				Optional.empty(), Optional.empty(), Optional.empty()), PageRequest.of(0, 10));

		assertEquals(1, doCliente.getTotalElements());
		assertEquals(2, todas.getTotalElements());
		assertEquals("Contestação aberta", aplicacaoRepositorio.listarNotificacoes("u").getFirst().mensagem());
	}

	@Test
	void listaAsComprasContestaveisComAOcorrenciaEmAberto() {
		var compra = compraCartaoRepositorio.incluir(CompraCartao.realizar(CARTAO_U,
				new AutorizacaoCompraIdentificador(UUID.randomUUID().toString()), "Loja Exemplo",
				new BigDecimal("600.00"), 3, BigDecimal.ZERO, Canal.PRESENCIAL, LocalDate.of(2026, 11, 20)));
		var referencia = compra.getIdentificador().orElseThrow().toString();
		repositorio.incluir(contestacao(Protocolo.de(2026, 1), referencia, "u"));
		compra.suspenderPorContestacao("2026-0000000001");
		compraCartaoRepositorio.alterar(compra);

		var contestaveis = aplicacaoRepositorio.listarComprasContestaveis("u", LocalDate.of(2026, 9, 1));
		assertEquals(1, contestaveis.size());
		assertEquals("Loja Exemplo em 20/11/2026", contestaveis.getFirst().objeto().getDescricao());
		assertEquals("2026-0000000001", contestaveis.getFirst().protocoloEmAberto());
		assertTrue(aplicacaoRepositorio.listarComprasContestaveis("u", LocalDate.of(2026, 11, 21)).isEmpty());
		assertEquals(Optional.of("2026-0000000001"),
				compraCartaoRepositorio.buscarPorIdentificador(compra.getIdentificador().orElseThrow()).getContestacao());
	}
}

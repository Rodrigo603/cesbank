package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import br.com.cesbank.cesbank.aplicacao.cartoes.fatura.FaturaConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.Fatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.FormaPagamento;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.LancamentoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.TipoLancamentoFatura;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.CartaoCreditoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;

@DataJpaTest
class FaturaRepositorioTest {
	private static final CartaoCreditoIdentificador CARTAO_U = new CartaoCreditoIdentificador(
			"11111111-1111-4111-8111-111111111111");
	private static final CartaoCreditoIdentificador CARTAO_MARIA = new CartaoCreditoIdentificador(
			"22222222-2222-4222-8222-222222222222");
	private static final CicloFaturamento NOVEMBRO = new CicloFaturamento("2026-11");
	private static final LocalDateTime ABERTURA = LocalDateTime.of(2026, 10, 26, 0, 5);
	private static final LocalDateTime FECHAMENTO = LocalDateTime.of(2026, 11, 26, 0, 5);

	@Autowired
	private IFaturaRepositorioJpa repositorioJpa;

	@Autowired
	private ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa;

	private FaturaRepositorio repositorio;
	private FaturaAplicacaoRepositorio aplicacaoRepositorio;

	@BeforeEach
	void configurar() {
		repositorio = new FaturaRepositorio(repositorioJpa, cartaoCreditoRepositorioJpa);
		aplicacaoRepositorio = new FaturaAplicacaoRepositorio(repositorioJpa, cartaoCreditoRepositorioJpa);
		var cartoes = new CartaoCreditoRepositorio(cartaoCreditoRepositorioJpa);
		cartoes.incluir(cartao(CARTAO_U, "u"));
		cartoes.incluir(cartao(CARTAO_MARIA, "maria"));
	}

	private static CartaoCredito cartao(CartaoCreditoIdentificador identificador, String titular) {
		var limite = new BigDecimal("20000.00");
		var cartao = new CartaoCredito(identificador, titular, "0001-0007654321", "Teste", YearMonth.of(2031, 12),
				limite, new LimitesPorCanal(limite, limite, limite));
		cartao.ativar();
		return cartao;
	}

	private static List<LancamentoFatura> lancamentos() {
		return List.of(
				new LancamentoFatura(TipoLancamentoFatura.COMPRA, LocalDate.of(2026, 11, 20),
						"Loja Exemplo, parcela 1 de 3", new BigDecimal("200.00"),
						Optional.of(new CompraCartaoIdentificador("7"))),
				new LancamentoFatura(TipoLancamentoFatura.COMPRA, LocalDate.of(2026, 11, 25), "Padaria",
						new BigDecimal("150.00"), Optional.of(new CompraCartaoIdentificador("8"))));
	}

	private Fatura fecharNovembro(CartaoCreditoIdentificador cartao) {
		var aberta = repositorio.incluir(Fatura.abrir(cartao, NOVEMBRO, ABERTURA, Fatura.RESPONSAVEL_SISTEMA));
		aberta.fechar(lancamentos(), FECHAMENTO, Fatura.RESPONSAVEL_SISTEMA);
		repositorio.alterar(aberta);
		return aberta;
	}

	@Test
	void gravaERestauraLancamentosEHistorico() {
		var fechada = fecharNovembro(CARTAO_U);
		var buscada = repositorio.buscarPorIdentificador(fechada.getIdentificador().orElseThrow());

		assertEquals(SituacaoFatura.FECHADA, buscada.getSituacao());
		assertEquals(NOVEMBRO, buscada.getCiclo());
		assertEquals(lancamentos(), buscada.getLancamentos());
		assertEquals(new BigDecimal("350.00"), buscada.getValorTotal());
		assertEquals(new BigDecimal("52.50"), buscada.getValorMinimo());
		assertEquals(List.of(SituacaoFatura.ABERTA, SituacaoFatura.FECHADA),
				buscada.getHistorico().stream().map(m -> m.getSituacao()).toList());
		assertEquals(FECHAMENTO, buscada.getHistorico().getLast().getMomento());
	}

	@Test
	void buscaAFaturaAbertaESomaOSaldoDevedorDasFechadas() {
		fecharNovembro(CARTAO_U);
		repositorio.incluir(Fatura.abrir(CARTAO_U, NOVEMBRO.proximo(), FECHAMENTO, Fatura.RESPONSAVEL_SISTEMA));

		assertEquals(NOVEMBRO.proximo(), repositorio.buscarAberta(CARTAO_U).orElseThrow().getCiclo());
		assertTrue(repositorio.buscarAberta(CARTAO_MARIA).isEmpty());
		assertEquals(0, new BigDecimal("350.00").compareTo(repositorio.somarSaldoDevedor(CARTAO_U)));
		assertEquals(0, BigDecimal.ZERO.compareTo(repositorio.somarSaldoDevedor(CARTAO_MARIA)));
	}

	@Test
	void pesquisaSoAsFaturasDisponiveisDoTitular() {
		fecharNovembro(CARTAO_U);
		fecharNovembro(CARTAO_MARIA);
		repositorio.incluir(Fatura.abrir(CARTAO_U, NOVEMBRO.proximo(), FECHAMENTO, Fatura.RESPONSAVEL_SISTEMA));

		var consulta = new FaturaConsulta(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
				Optional.empty(), Optional.of("u"));
		var resultado = aplicacaoRepositorio.pesquisar(consulta, PageRequest.of(0, 10));

		assertEquals(1, resultado.getTotalElements());
		var projecao = resultado.getContent().getFirst();
		assertEquals(NOVEMBRO, projecao.getCiclo());
		assertEquals(2, projecao.getLancamentos().size());
		assertEquals(15, projecao.getDiasAntecedencia());
	}

	@Test
	void gravaPagamentosLiquidacaoESaldoTransferido() {
		var fatura = fecharNovembro(CARTAO_U);
		fatura.pagar(FormaPagamento.MINIMO, Optional.empty(), FECHAMENTO, "u");
		repositorio.alterar(fatura);

		var emProcessamento = repositorio.pesquisarEmCobranca(CARTAO_U).getFirst();
		assertEquals(new BigDecimal("52.50"), emProcessamento.getValorEmProcessamento());
		assertEquals(0, new BigDecimal("350.00").compareTo(repositorio.somarSaldoDevedor(CARTAO_U)));

		emProcessamento.liquidarPagamentos(FECHAMENTO.plusDays(1), Fatura.RESPONSAVEL_SISTEMA);
		emProcessamento.transferirSaldo();
		repositorio.alterar(emProcessamento);

		var buscada = repositorio.buscarPorCiclo(CARTAO_U, NOVEMBRO).orElseThrow();
		assertEquals(SituacaoFatura.PAGA_PARCIALMENTE, buscada.getSituacao());
		assertEquals(new BigDecimal("52.50"), buscada.getValorPago());
		assertEquals(FECHAMENTO.plusDays(1), buscada.getPagamentos().getFirst().getMomentoLiquidacao().orElseThrow());
		assertEquals(Optional.of(new BigDecimal("297.50")), buscada.getSaldoTransferido());
		assertEquals(0, BigDecimal.ZERO.compareTo(repositorio.somarSaldoDevedor(CARTAO_U)));
		assertTrue(repositorio.buscarPorCiclo(CARTAO_U, NOVEMBRO.proximo()).isEmpty());
	}

	@Test
	void gravaAtrasoEBloqueioDoCartao() {
		var fatura = fecharNovembro(CARTAO_U);
		fatura.verificarAtraso(LocalDateTime.of(2026, 12, 11, 0, 5), Fatura.RESPONSAVEL_SISTEMA);
		fatura.registrarBloqueioDoCartao();
		repositorio.alterar(fatura);

		var bloqueadora = repositorio.buscarQueBloqueouCartao(CARTAO_U).orElseThrow();
		assertEquals(SituacaoFatura.EM_ATRASO, bloqueadora.getSituacao());
		assertTrue(bloqueadora.isBloqueouCartao());
		assertTrue(repositorio.buscarQueBloqueouCartao(CARTAO_MARIA).isEmpty());

		bloqueadora.liberarBloqueioDoCartao();
		repositorio.alterar(bloqueadora);
		assertTrue(repositorio.buscarQueBloqueouCartao(CARTAO_U).isEmpty());
	}

	@Test
	void identificadorNaoNumericoNaoExiste() {
		assertFalse(repositorio.existePorIdentificador(new FaturaIdentificador("abc")));
	}
}

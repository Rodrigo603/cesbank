package br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;

import br.com.cesbank.cesbank.aplicacao.cartoes.compracartao.CompraCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.Situacao;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.CicloFaturamento;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.CartaoCreditoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.ICartaoCreditoRepositorioJpa;

import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;

@DataJpaTest
class CompraCartaoRepositorioTest {
	private static final CartaoCreditoIdentificador CARTAO_U = new CartaoCreditoIdentificador(
			"11111111-1111-4111-8111-111111111111");
	private static final CartaoCreditoIdentificador CARTAO_MARIA = new CartaoCreditoIdentificador(
			"22222222-2222-4222-8222-222222222222");

	@Autowired
	private ICompraCartaoRepositorioJpa repositorioJpa;

	@Autowired
	private ICartaoCreditoRepositorioJpa cartaoCreditoRepositorioJpa;

	private CompraCartaoRepositorio repositorio;
	private CartaoCreditoRepositorio cartaoCreditoRepositorio;
	private CompraCartaoAplicacaoRepositorio aplicacaoRepositorio;

	@BeforeEach
	void configurar() {
		repositorio = new CompraCartaoRepositorio(repositorioJpa, cartaoCreditoRepositorioJpa);
		cartaoCreditoRepositorio = new CartaoCreditoRepositorio(cartaoCreditoRepositorioJpa);
		aplicacaoRepositorio = new CompraCartaoAplicacaoRepositorio(repositorioJpa, cartaoCreditoRepositorioJpa);
		cartaoCreditoRepositorio.incluir(cartao(CARTAO_U, "u"));
		cartaoCreditoRepositorio.incluir(cartao(CARTAO_MARIA, "maria"));
	}

	private static CartaoCredito cartao(CartaoCreditoIdentificador identificador, String titular) {
		var limite = new BigDecimal("20000.00");
		var cartao = new CartaoCredito(identificador, titular, "0001-0007654321", "Teste", YearMonth.of(2031, 12),
				limite, new LimitesPorCanal(limite, limite, new BigDecimal("2000.00")));
		cartao.ativar();
		return cartao;
	}

	private static CompraCartao compra(CartaoCreditoIdentificador cartao, String valor, int parcelas, String taxa) {
		return CompraCartao.realizar(cartao,
				new AutorizacaoCompraIdentificador(java.util.UUID.randomUUID().toString()), "Loja Exemplo",
				new BigDecimal(valor), parcelas, new BigDecimal(taxa), Canal.PRESENCIAL, LocalDate.of(2026, 11, 20));
	}

	@Test
	void incluiGerandoIdentificadorEPreservandoAsParcelas() {
		var incluida = repositorio.incluir(compra(CARTAO_U, "600.00", 3, "2.00"));
		var buscada = repositorio.buscarPorIdentificador(incluida.getIdentificador().orElseThrow());

		assertEquals(new BigDecimal("600.00"), buscada.getValor());
		assertEquals(3, buscada.getQuantidadeParcelas());
		assertEquals(new BigDecimal("624.16"), buscada.calcularTotal());
		assertEquals("2027-01", buscada.getParcelas().get(2).getCiclo().toString());
		assertEquals(CARTAO_U, buscada.getCartaoCredito());
	}

	@Test
	void somaOPrincipalDoCicloEmDiantePorCartao() {
		repositorio.incluir(compra(CARTAO_U, "600.00", 3, "2.00"));
		repositorio.incluir(compra(CARTAO_U, "100.00", 1, "0"));
		repositorio.incluir(compra(CARTAO_MARIA, "50.00", 1, "0"));

		var novembro = new CicloFaturamento("2026-11");
		assertEquals(0, new BigDecimal("700.00").compareTo(repositorio.somarPrincipalAPartirDoCiclo(CARTAO_U, novembro)));
		// A partir de dezembro saem a compra à vista e a 1ª parcela (principal 196,05) da compra parcelada.
		assertEquals(0, new BigDecimal("403.95")
				.compareTo(repositorio.somarPrincipalAPartirDoCiclo(CARTAO_U, novembro.proximo())));
		assertEquals(0, BigDecimal.ZERO.compareTo(repositorio.somarPrincipalAPartirDoCiclo(
				new CartaoCreditoIdentificador("33333333-3333-4333-8333-333333333333"), novembro)));
	}

	@Test
	void parcelaAntecipadaSaiDoLimiteEDaFatura() {
		var compra = repositorio.incluir(compra(CARTAO_U, "600.00", 3, "2.00"));
		var novembro = new CicloFaturamento("2026-11");
		compra.anteciparParcela(3, novembro, LocalDate.of(2026, 11, 22));
		repositorio.alterar(compra);

		var buscada = repositorio.buscarPorIdentificador(compra.getIdentificador().orElseThrow());
		assertEquals(Optional.of(LocalDate.of(2026, 11, 22)), buscada.getParcelas().get(2).getAntecipadaEm());
		assertEquals(0, new BigDecimal("396.02").compareTo(repositorio.somarPrincipalAPartirDoCiclo(CARTAO_U, novembro)));
		assertEquals(0, repositorio.pesquisarPorCiclo(CARTAO_U, new CicloFaturamento("2027-01")).size());
	}

	@Test
	void pesquisaAsComprasComParcelaNoCiclo() {
		repositorio.incluir(compra(CARTAO_U, "600.00", 3, "0"));
		repositorio.incluir(compra(CARTAO_U, "100.00", 1, "0"));
		repositorio.incluir(compra(CARTAO_MARIA, "50.00", 1, "0"));

		assertEquals(2, repositorio.pesquisarPorCiclo(CARTAO_U, new CicloFaturamento("2026-11")).size());
		assertEquals(1, repositorio.pesquisarPorCiclo(CARTAO_U, new CicloFaturamento("2027-01")).size());
		assertEquals(0, repositorio.pesquisarPorCiclo(CARTAO_U, new CicloFaturamento("2027-02")).size());
		assertEquals(java.util.List.of(CARTAO_U, CARTAO_MARIA), cartaoCreditoRepositorio.listarIdentificadores());
	}

	@Test
	void pesquisaSoAsComprasDoTitular() {
		repositorio.incluir(compra(CARTAO_U, "600.00", 3, "0"));
		repositorio.incluir(compra(CARTAO_MARIA, "50.00", 1, "0"));

		var consulta = new CompraCartaoConsulta(Optional.empty(), Optional.empty(), Optional.empty(),
				Optional.empty(), Optional.empty(), Optional.of("u"));
		var resultado = aplicacaoRepositorio.pesquisar(consulta, PageRequest.of(0, 10));

		assertEquals(1, resultado.getTotalElements());
		assertEquals(3, resultado.getContent().getFirst().getQuantidadeParcelas());
		assertEquals(java.util.List.of(CARTAO_U), aplicacaoRepositorio.listarCartoes("u"));
	}

	@Test
	void restauraASituacaoDoCartao() {
		var bloqueado = cartao(new CartaoCreditoIdentificador("44444444-4444-4444-8444-444444444444"), "u");
		bloqueado.bloquear();
		cartaoCreditoRepositorio.incluir(bloqueado);

		var buscado = cartaoCreditoRepositorio.buscarPorIdentificador(bloqueado.getIdentificador().orElseThrow());
		assertEquals(Situacao.BLOQUEADO, buscado.getSituacao());
	}

	@Test
	void identificadorNaoNumericoNaoExiste() {
		assertFalse(repositorio.existePorIdentificador(new CompraCartaoIdentificador("abc")));
		assertThrows(AgregadoInexistenteExcecao.class,
				() -> repositorio.buscarPorIdentificador(new CompraCartaoIdentificador("999")));
		assertTrue(cartaoCreditoRepositorio.existePorIdentificador(CARTAO_U));
	}
}

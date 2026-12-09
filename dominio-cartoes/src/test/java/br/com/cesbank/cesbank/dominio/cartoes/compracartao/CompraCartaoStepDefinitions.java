package br.com.cesbank.cesbank.dominio.cartoes.compracartao;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi.IAutorizacaoCompraRepositorio;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;

import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra;

import java.util.UUID;

import java.util.Optional;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IContaCorrenteCliente;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.spi.IFaturaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public final class CompraCartaoStepDefinitions {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final CartaoCreditoIdentificador CARTAO = new CartaoCreditoIdentificador(
			"0b6f1c2e-3a4d-4e5f-8a9b-1c2d3e4f5a6b");

	private final Map<String, CartaoCredito> cartoes = new HashMap<>();
	private final List<CompraCartao> compras = new ArrayList<>();

	private final ISegurancaServico segurancaServico = mock(ISegurancaServico.class);
	private final ICompraCartaoRepositorio repositorio = mock(ICompraCartaoRepositorio.class);
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio = mock(ICartaoCreditoRepositorio.class);
	private final IFaturaRepositorio faturaRepositorio = mock(IFaturaRepositorio.class);
	private final IRelogio relogio = mock(IRelogio.class);

	/** Autorizações gravadas pela F010 no cartão: reservas e compras confirmadas lá. */
	private final List<AutorizacaoCompra> autorizacoesF010 = new ArrayList<>();
	private final IAutorizacaoCompraRepositorio autorizacaoCompraRepositorio = mock(IAutorizacaoCompraRepositorio.class);
	private LocalDate dataAtual = LocalDate.of(2026, 11, 20);

	private final CompraCartaoServico servico = new CompraCartaoServico(segurancaServico, repositorio,
			cartaoCreditoRepositorio, faturaRepositorio, relogio,
			(cliente, valor, referencia, descricao) -> IContaCorrenteCliente.ResultadoDebito.DEBITADO,
			autorizacaoCompraRepositorio);

	private List<OpcaoParcelamento> opcoes = List.of();
	private CompraCartao compra;
	private RuntimeException excecao;

	public CompraCartaoStepDefinitions() {
		when(segurancaServico.possuiAutorizacao(Autorizacao.USUARIO.name())).thenReturn(true);
		when(relogio.hoje()).thenCallRealMethod();
		when(relogio.agoraNoFuso()).thenCallRealMethod();
		when(cartaoCreditoRepositorio.existePorIdentificador(any()))
				.thenAnswer(chamada -> cartoes.containsKey(chamada.getArgument(0).toString()));
		when(cartaoCreditoRepositorio.buscarPorIdentificador(any()))
				.thenAnswer(chamada -> cartoes.get(chamada.getArgument(0).toString()));
		when(cartaoCreditoRepositorio.bloquear(any()))
				.thenAnswer(chamada -> cartoes.get(chamada.getArgument(0).toString()));
		// Nesta funcionalidade ainda não há fatura: todo o principal das parcelas ocupa o limite.
		when(faturaRepositorio.buscarAberta(any())).thenReturn(java.util.Optional.empty());
		when(faturaRepositorio.somarSaldoDevedor(any())).thenReturn(BigDecimal.ZERO);
		when(repositorio.somarPrincipalAPartirDoCiclo(any(), any())).thenAnswer(chamada -> compras.stream()
				.filter(c -> c.getCartaoCredito().equals(chamada.getArgument(0)))
				.map(c -> c.calcularPrincipalAPartirDo(chamada.getArgument(1))).reduce(BigDecimal.ZERO,
						BigDecimal::add));
		when(autorizacaoCompraRepositorio.listarDoCartao(any())).thenAnswer(chamada -> autorizacoesF010.stream()
				.filter(a -> a.getCartaoCredito().equals(chamada.getArgument(0))).toList());
		when(repositorio.listarAutorizacoesDoCartao(any())).thenAnswer(chamada -> compras.stream()
				.filter(c -> c.getCartaoCredito().equals(chamada.getArgument(0)))
				.map(CompraCartao::getAutorizacaoCompra).collect(java.util.stream.Collectors.toSet()));
		when(repositorio.incluir(any())).thenAnswer(chamada -> {
			CompraCartao nova = chamada.getArgument(0);
			var incluida = new CompraCartao(java.util.Optional.of(new CompraCartaoIdentificador(
					String.valueOf(compras.size() + 1))), nova.getCartaoCredito(), nova.getAutorizacaoCompra(),
					nova.getEstabelecimento(), nova.getValor(), nova.getTaxaMensal(), nova.getCanal(),
					nova.getDataCompra(), nova.getParcelas());
			compras.add(incluida);
			return incluida;
		});
	}

	@Dado("que sou o cliente {string}")
	public void que_sou_o_cliente(String usuario) {
		when(segurancaServico.getUsuario()).thenReturn(usuario);
	}

	@Dado("que tenho um cartão de crédito ativo com limite de {string}")
	public void que_tenho_um_cartao_ativo(String limite) {
		var valor = new BigDecimal(limite);
		var cartao = new CartaoCredito(CARTAO, "u", "0001-0007654321", "Faixa ALTA", YearMonth.of(2031, 12), valor,
				new LimitesPorCanal(valor, valor, valor));
		cartao.ativar();
		cartoes.put(CARTAO.toString(), cartao);
	}

	@Dado("que hoje é {string}")
	public void que_hoje_e(String data) {
		dataAtual = LocalDate.parse(data, DATA);
		when(relogio.agora()).thenReturn(dataAtual.atTime(LocalTime.of(10, 0)));
	}

	@Dado("que agora são {string}")
	public void que_agora_sao(String hora) {
		when(relogio.agora()).thenReturn(dataAtual.atTime(LocalTime.parse(hora)));
	}

	private Instant instante(String hora) {
		return dataAtual.atTime(LocalTime.parse(hora)).atZone(IRelogio.FUSO_HORARIO).toInstant();
	}

	@Dado("que a F010 reservou {string} no cartão às {string} com validade até {string}")
	public void que_a_f010_reservou(String valor, String criadaEm, String expiraEm) {
		autorizacoesF010.add(new AutorizacaoCompra(new AutorizacaoCompraIdentificador(UUID.randomUUID().toString()),
				CARTAO, new BigDecimal(valor), Canal.PRESENCIAL, Optional.empty(), instante(criadaEm),
				instante(expiraEm)));
	}

	@Dado("que a F010 confirmou uma compra de {string} no cartão")
	public void que_a_f010_confirmou(String valor) {
		confirmarNaF010(new AutorizacaoCompraIdentificador(UUID.randomUUID().toString()), new BigDecimal(valor));
	}

	@Dado("que a autorização da compra em {string} também está confirmada na F010")
	public void que_a_autorizacao_da_compra_esta_confirmada(String estabelecimento) {
		var comprada = compras.stream().filter(c -> c.getEstabelecimento().equals(estabelecimento)).findFirst()
				.orElseThrow();
		confirmarNaF010(comprada.getAutorizacaoCompra(), comprada.getValor());
	}

	private void confirmarNaF010(AutorizacaoCompraIdentificador id, BigDecimal valor) {
		autorizacoesF010.add(new AutorizacaoCompra(id, CARTAO, valor, Canal.PRESENCIAL, Optional.empty(),
				instante("09:00"), instante("09:15"), AutorizacaoCompra.Situacao.CONFIRMADA));
	}

	@Dado("que o meu cartão está bloqueado")
	public void que_o_meu_cartao_esta_bloqueado() {
		cartoes.get(CARTAO.toString()).bloquear();
	}

	@Dado("que já comprei {string} em {int} parcelas sem juros em {string}")
	public void que_ja_comprei(String valor, int parcelas, String estabelecimento) {
		comprar(valor, parcelas, "0", estabelecimento);
		assertNull(excecao);
	}

	@Quando("eu simulo uma compra de {string} sem juros")
	public void eu_simulo_sem_juros(String valor) {
		opcoes = servico.simular(new BigDecimal(valor), BigDecimal.ZERO);
	}

	@Quando("eu simulo uma compra de {string} com taxa de {string} por cento ao mês")
	public void eu_simulo_com_taxa(String valor, String taxa) {
		opcoes = servico.simular(new BigDecimal(valor), new BigDecimal(taxa));
	}

	@Quando("eu compro {string} em {int} parcelas sem juros em {string}")
	@Quando("eu tento comprar {string} em {int} parcelas sem juros em {string}")
	public void eu_compro_sem_juros(String valor, int parcelas, String estabelecimento) {
		comprar(valor, parcelas, "0", estabelecimento);
	}

	@Quando("eu compro {string} em {int} parcelas com taxa de {string} por cento ao mês em {string}")
	public void eu_compro_com_taxa(String valor, int parcelas, String taxa, String estabelecimento) {
		comprar(valor, parcelas, taxa, estabelecimento);
	}

	private void comprar(String valor, int parcelas, String taxa, String estabelecimento) {
		try {
			compra = servico.comprar(CARTAO, estabelecimento, new BigDecimal(valor), parcelas, new BigDecimal(taxa),
					Canal.PRESENCIAL);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Então("recebo {int} opções de parcelamento")
	public void recebo_opcoes(int quantidade) {
		assertEquals(quantidade, opcoes.size());
	}

	@Então("a opção em {int} parcelas tem parcela de {string} e total de {string}")
	public void a_opcao_tem(int quantidade, String parcela, String total) {
		var opcao = opcoes.get(quantidade - 1);
		assertEquals(quantidade, opcao.getQuantidade());
		assertEquals(new BigDecimal(parcela), opcao.getValorParcela());
		assertEquals(new BigDecimal(total), opcao.getTotal());
	}

	@Então("a compra é registrada")
	public void a_compra_e_registrada() {
		assertNull(excecao);
		assertNotNull(compra);
		assertEquals(1, compras.size());
	}

	@Então("as parcelas valem {string}, {string} e {string}")
	public void as_parcelas_valem(String primeira, String segunda, String terceira) {
		var valores = compra.getParcelas().stream().map(ParcelaCompra::getValor).toList();
		assertEquals(List.of(new BigDecimal(primeira), new BigDecimal(segunda), new BigDecimal(terceira)), valores);
	}

	@Então("a parcela {int} tem principal de {string} e encargos de {string}")
	public void a_parcela_tem(int numero, String principal, String encargos) {
		var parcela = compra.getParcelas().get(numero - 1);
		assertEquals(new BigDecimal(principal), parcela.getPrincipal());
		assertEquals(new BigDecimal(encargos), parcela.getEncargos());
	}

	@Então("o total das parcelas é {string}")
	public void o_total_das_parcelas(String total) {
		assertEquals(new BigDecimal(total), compra.calcularTotal());
	}

	@Então("a compra é recusada com a mensagem {string}")
	public void a_compra_e_recusada(String mensagem) {
		assertNotNull(excecao, "A compra deveria ter sido recusada");
		assertEquals(mensagem, excecao.getMessage());
		assertEquals(0, compras.stream().filter(c -> c.getEstabelecimento().equals("Outra Loja")).count());
	}

	@Então("a compra é recusada por falta de autorização")
	public void a_compra_e_recusada_por_falta_de_autorizacao() {
		assertInstanceOf(NaoAutorizadoExcecao.class, excecao);
		assertEquals(0, compras.size());
	}

	@Então("as parcelas ficam nos ciclos {string}, {string} e {string}")
	public void as_parcelas_ficam_nos_ciclos(String primeiro, String segundo, String terceiro) {
		var ciclos = compra.getParcelas().stream().map(p -> p.getCiclo().toString()).toList();
		assertEquals(List.of(primeiro, segundo, terceiro), ciclos);
	}

	@Então("a parcela fica no ciclo {string}, que fecha em {string} e vence em {string}")
	public void a_parcela_fica_no_ciclo(String ciclo, String fechamento, String vencimento) {
		var parcela = compra.getParcelas().getFirst();
		assertEquals(ciclo, parcela.getCiclo().toString());
		assertEquals(LocalDate.parse(fechamento, DATA), parcela.getCiclo().getDataFechamento());
		assertEquals(LocalDate.parse(vencimento, DATA), parcela.getCiclo().getDataVencimento());
	}

	@Então("o limite disponível do cartão passa a ser {string}")
	public void o_limite_disponivel_passa_a_ser(String limite) {
		assertEquals(new BigDecimal(limite), servico.calcularLimiteDisponivel(CARTAO));
	}
}

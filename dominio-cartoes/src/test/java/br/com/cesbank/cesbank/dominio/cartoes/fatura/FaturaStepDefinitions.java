package br.com.cesbank.cesbank.dominio.cartoes.fatura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompra.Canal;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.AutorizacaoCompraIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.LimitesPorCanal;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCreditoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.autorizacaocompra.spi.IAutorizacaoCompraRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.ICartaoCreditoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IContaCorrenteCliente;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IContaCorrenteCliente.ResultadoDebito;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartao;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoIdentificador;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.CompraCartaoServico;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.ParcelaCompra;
import br.com.cesbank.cesbank.dominio.cartoes.compracartao.spi.ICompraCartaoRepositorio;
import br.com.cesbank.cesbank.dominio.cartoes.fatura.spi.IFaturaRepositorio;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public final class FaturaStepDefinitions {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final LocalTime HORA = LocalTime.of(10, 0);
	private static final CartaoCreditoIdentificador CARTAO = new CartaoCreditoIdentificador(
			"7d1e2f3a-4b5c-4d6e-8f70-819203a4b5c6");

	private final Map<String, CartaoCredito> cartoes = new HashMap<>();
	private final List<CompraCartao> compras = new ArrayList<>();
	private final List<Fatura> faturas = new ArrayList<>();

	private final ISegurancaServico segurancaServico = mock(ISegurancaServico.class);
	private final IFaturaRepositorio repositorio = mock(IFaturaRepositorio.class);
	private final ICompraCartaoRepositorio compraCartaoRepositorio = mock(ICompraCartaoRepositorio.class);
	private final ICartaoCreditoRepositorio cartaoCreditoRepositorio = mock(ICartaoCreditoRepositorio.class);
	private final IRelogio relogio = mock(IRelogio.class);

	/** A conta corrente do cliente na F002, simulada: debita enquanto houver saldo. */
	private BigDecimal saldoConta = new BigDecimal("100000.00");
	private final List<BigDecimal> debitos = new ArrayList<>();
	private final IContaCorrenteCliente contaCorrente = (cliente, valor, referencia, descricao) -> {
		if (valor.compareTo(saldoConta) > 0) {
			return ResultadoDebito.SALDO_INSUFICIENTE;
		}
		saldoConta = saldoConta.subtract(valor);
		debitos.add(valor);
		return ResultadoDebito.DEBITADO;
	};

	private final FaturaServico servico = new FaturaServico(segurancaServico, repositorio, compraCartaoRepositorio,
			cartaoCreditoRepositorio, relogio, contaCorrente);
	private final CompraCartaoServico compraCartaoServico = new CompraCartaoServico(segurancaServico,
			compraCartaoRepositorio, cartaoCreditoRepositorio, repositorio, relogio, contaCorrente,
			mock(IAutorizacaoCompraRepositorio.class));

	private RuntimeException excecao;
	private String cicloPago = "";
	private ParcelaCompra parcelaAntecipada;

	public FaturaStepDefinitions() {
		when(segurancaServico.possuiAutorizacao(Autorizacao.USUARIO.name())).thenReturn(true);
		when(relogio.hoje()).thenCallRealMethod();
		when(relogio.agoraNoFuso()).thenCallRealMethod();

		when(cartaoCreditoRepositorio.listarIdentificadores())
				.thenAnswer(chamada -> cartoes.keySet().stream().map(CartaoCreditoIdentificador::new).toList());
		when(cartaoCreditoRepositorio.existePorIdentificador(any()))
				.thenAnswer(chamada -> cartoes.containsKey(chamada.getArgument(0).toString()));
		when(cartaoCreditoRepositorio.buscarPorIdentificador(any()))
				.thenAnswer(chamada -> cartoes.get(chamada.getArgument(0).toString()));
		when(cartaoCreditoRepositorio.bloquear(any()))
				.thenAnswer(chamada -> cartoes.get(chamada.getArgument(0).toString()));

		when(compraCartaoRepositorio.pesquisarPorCiclo(any(), any())).thenAnswer(chamada -> compras.stream()
				.filter(c -> c.getCartaoCredito().equals(chamada.getArgument(0)))
				.filter(c -> c.temParcelaNoCiclo(chamada.getArgument(1))).toList());
		when(compraCartaoRepositorio.somarPrincipalAPartirDoCiclo(any(), any())).thenAnswer(chamada -> compras
				.stream().filter(c -> c.getCartaoCredito().equals(chamada.getArgument(0)))
				.map(c -> c.calcularPrincipalAPartirDo(chamada.getArgument(1)))
				.reduce(BigDecimal.ZERO, BigDecimal::add));

		when(repositorio.incluir(any())).thenAnswer(chamada -> {
			Fatura nova = chamada.getArgument(0);
			var incluida = new Fatura(Optional.of(new FaturaIdentificador(String.valueOf(faturas.size() + 1))),
					nova.getCartaoCredito(), nova.getCiclo(), nova.getLancamentos(), nova.getHistorico());
			faturas.add(incluida);
			return incluida;
		});
		doAnswer(chamada -> {
			Fatura alterada = chamada.getArgument(0);
			faturas.replaceAll(f -> f.getIdentificador().equals(alterada.getIdentificador()) ? alterada : f);
			return null;
		}).when(repositorio).alterar(any());
		when(repositorio.buscarAberta(any())).thenAnswer(chamada -> faturas.stream()
				.filter(f -> f.getCartaoCredito().equals(chamada.getArgument(0)))
				.filter(f -> f.getSituacao() == SituacaoFatura.ABERTA).findFirst());
		when(repositorio.buscarPorCiclo(any(), any())).thenAnswer(chamada -> faturas.stream()
				.filter(f -> f.getCartaoCredito().equals(chamada.getArgument(0)))
				.filter(f -> f.getCiclo().equals(chamada.getArgument(1))).findFirst());
		when(repositorio.pesquisarEmCobranca(any())).thenAnswer(chamada -> faturas.stream()
				.filter(f -> f.getCartaoCredito().equals(chamada.getArgument(0)))
				.filter(f -> List.of(SituacaoFatura.FECHADA, SituacaoFatura.PAGA_PARCIALMENTE, SituacaoFatura.EM_ATRASO)
						.contains(f.getSituacao()))
				.toList());
		when(repositorio.existePorIdentificador(any())).thenAnswer(
				chamada -> faturas.stream().anyMatch(f -> f.getIdentificador().orElseThrow().equals(chamada.getArgument(0))));
		when(repositorio.buscarPorIdentificador(any())).thenAnswer(chamada -> faturas.stream()
				.filter(f -> f.getIdentificador().orElseThrow().equals(chamada.getArgument(0))).findFirst().orElseThrow());
		when(repositorio.pesquisarDisponiveis(any())).thenAnswer(chamada -> faturas.stream()
				.filter(f -> f.getCartaoCredito().equals(chamada.getArgument(0))).filter(Fatura::isDisponivel)
				.toList());
		when(repositorio.buscarQueBloqueouCartao(any())).thenAnswer(chamada -> faturas.stream()
				.filter(f -> f.getCartaoCredito().equals(chamada.getArgument(0))).filter(Fatura::isBloqueouCartao)
				.findFirst());
		when(compraCartaoRepositorio.existePorIdentificador(any())).thenAnswer(chamada -> compras.stream()
				.anyMatch(c -> c.getIdentificador().orElseThrow().equals(chamada.getArgument(0))));
		when(compraCartaoRepositorio.buscarPorIdentificador(any())).thenAnswer(chamada -> compras.stream()
				.filter(c -> c.getIdentificador().orElseThrow().equals(chamada.getArgument(0))).findFirst()
				.orElseThrow());
		when(repositorio.somarSaldoDevedor(any())).thenAnswer(chamada -> faturas.stream()
				.filter(f -> f.getCartaoCredito().equals(chamada.getArgument(0))).map(Fatura::getSaldoDevedor)
				.reduce(BigDecimal.ZERO, BigDecimal::add));
	}

	@Dado("que o cliente {string} tem um cartão de crédito com limite de {string}")
	public void que_o_cliente_tem_um_cartao(String cliente, String limite) {
		when(segurancaServico.getUsuario()).thenReturn(cliente);
		var valor = new BigDecimal(limite);
		var cartao = new CartaoCredito(CARTAO, cliente, "0001-0007654321", "Faixa ALTA", YearMonth.of(2031, 12),
				valor, new LimitesPorCanal(valor, valor, valor));
		cartao.ativar();
		cartoes.put(CARTAO.toString(), cartao);
	}

	@Dado("que o cartão tem as compras:")
	public void que_o_cartao_tem_as_compras(DataTable tabela) {
		for (var linha : tabela.asMaps()) {
			registrarCompra(linha.get("data"), linha.get("estabelecimento"), linha.get("valor"),
					Integer.parseInt(linha.get("parcelas")), linha.get("taxa"));
		}
	}

	@Dado("que o cartão também tem a compra de {string} em {int} parcelas com taxa de {string} por cento em {string} em {string}")
	public void que_o_cartao_tambem_tem_a_compra(String valor, int parcelas, String taxa, String estabelecimento,
			String data) {
		registrarCompra(data, estabelecimento, valor, parcelas, taxa);
	}

	private void registrarCompra(String data, String estabelecimento, String valor, int parcelas, String taxa) {
		var compra = CompraCartao.realizar(CARTAO, new AutorizacaoCompraIdentificador(UUID.randomUUID().toString()),
				estabelecimento, new BigDecimal(valor), parcelas, new BigDecimal(taxa), Canal.PRESENCIAL,
				LocalDate.parse(data, DATA));
		compras.add(new CompraCartao(Optional.of(new CompraCartaoIdentificador(String.valueOf(compras.size() + 1))),
				compra.getCartaoCredito(), compra.getAutorizacaoCompra(), compra.getEstabelecimento(),
				compra.getValor(), compra.getTaxaMensal(), compra.getCanal(), compra.getDataCompra(),
				compra.getParcelas()));
	}

	@Dado("que a data atual é {string}")
	public void que_a_data_atual_e(String data) {
		when(relogio.agora()).thenReturn(LocalDate.parse(data, DATA).atTime(HORA));
	}

	@Dado("que as faturas do cartão foram atualizadas")
	@Quando("as faturas do cartão são atualizadas")
	public void as_faturas_sao_atualizadas() {
		servico.atualizarFaturas();
	}

	@Dado("que a data atual passa a ser {string} e as faturas do cartão são atualizadas")
	@Quando("a data atual passa a ser {string} e as faturas do cartão são atualizadas")
	public void a_data_atual_passa_a_ser(String data) {
		que_a_data_atual_e(data);
		servico.atualizarFaturas();
	}

	@Quando("o sistema tenta fechar de novo a fatura {string}")
	public void o_sistema_tenta_fechar_de_novo(String ciclo) {
		try {
			fatura(ciclo).fechar(List.of(), relogio.agora(), Fatura.RESPONSAVEL_SISTEMA);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Quando("o sistema tenta fechar a fatura aberta em {string}")
	public void o_sistema_tenta_fechar_a_fatura_aberta_em(String data) {
		try {
			repositorio.buscarAberta(CARTAO).orElseThrow().fechar(List.of(), LocalDate.parse(data, DATA).atTime(HORA),
					Fatura.RESPONSAVEL_SISTEMA);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Quando("o cliente {string} consulta a fatura aberta do cartão")
	public void o_cliente_consulta_a_fatura_aberta(String cliente) {
		when(segurancaServico.getUsuario()).thenReturn(cliente);
		try {
			servico.buscarAberta(CARTAO);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Dado("que paguei a fatura {string} pela forma {string}")
	public void que_paguei_a_fatura(String ciclo, String forma) {
		pagar(ciclo, forma, Optional.empty());
		assertEquals(null, excecao, () -> "O pagamento deveria ter sido aceito: " + excecao.getMessage());
	}

	@Quando("eu pago a fatura {string} pela forma {string}")
	public void eu_pago_a_fatura(String ciclo, String forma) {
		pagar(ciclo, forma, Optional.empty());
	}

	@Quando("eu pago a fatura {string} pela forma {string} com o valor {string}")
	public void eu_pago_a_fatura_com_o_valor(String ciclo, String forma, String valor) {
		pagar(ciclo, forma, Optional.of(new BigDecimal(valor)));
	}

	@Quando("o cliente {string} tenta pagar a fatura {string} pela forma {string}")
	public void o_cliente_tenta_pagar(String cliente, String ciclo, String forma) {
		when(segurancaServico.getUsuario()).thenReturn(cliente);
		pagar(ciclo, forma, Optional.empty());
	}

	private void pagar(String ciclo, String forma, Optional<BigDecimal> valor) {
		excecao = null;
		cicloPago = ciclo;
		try {
			servico.pagar(fatura(ciclo).getIdentificador().orElseThrow(), FormaPagamento.valueOf(forma), valor);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Dado("que a conta do cliente tem saldo de {string}")
	public void que_a_conta_do_cliente_tem_saldo(String saldo) {
		saldoConta = new BigDecimal(saldo);
	}

	@Então("a conta do cliente foi debitada em {string} e ficou com {string}")
	public void a_conta_do_cliente_foi_debitada(String valor, String saldo) {
		assertEquals(List.of(new BigDecimal(valor)), debitos);
		assertEquals(new BigDecimal(saldo), saldoConta);
	}

	@Então("a conta do cliente não foi debitada")
	public void a_conta_do_cliente_nao_foi_debitada() {
		assertEquals(List.of(), debitos);
	}

	@Então("a fatura {string} não tem pagamentos")
	public void a_fatura_nao_tem_pagamentos(String ciclo) {
		assertEquals(List.of(), fatura(ciclo).getPagamentos());
	}

	@Então("a parcela {int} da compra em {string} não foi antecipada")
	public void a_parcela_nao_foi_antecipada(int numero, String estabelecimento) {
		var compra = compras.stream().filter(c -> c.getEstabelecimento().equals(estabelecimento)).findFirst()
				.orElseThrow();
		assertTrue(!compra.getParcelas().get(numero - 1).isAntecipada());
	}

	@Então("o pagamento de {string} fica em processamento")
	public void o_pagamento_fica_em_processamento(String valor) {
		assertEquals(null, excecao, () -> "O pagamento deveria ter sido aceito: " + excecao.getMessage());
		var pagamento = fatura(cicloPago).getPagamentos().getLast();
		assertEquals(new BigDecimal(valor), pagamento.getValor());
		assertFalse(pagamento.isLiquidado());
	}

	@Então("o pagamento de {string} foi liquidado")
	public void o_pagamento_foi_liquidado(String valor) {
		var pagamento = fatura(cicloPago).getPagamentos().getLast();
		assertEquals(new BigDecimal(valor), pagamento.getValor());
		assertTrue(pagamento.isLiquidado());
	}

	@Então("a fatura {string} tem {string} pagos e {string} a pagar")
	public void a_fatura_tem_pagos_e_a_pagar(String ciclo, String pago, String aPagar) {
		assertEquals(new BigDecimal(pago), fatura(ciclo).getValorPago());
		assertEquals(new BigDecimal(aPagar), fatura(ciclo).getValorAPagar());
	}

	@Então("a fatura {string} tem {string} em processamento e {string} a pagar")
	public void a_fatura_tem_em_processamento(String ciclo, String emProcessamento, String aPagar) {
		assertEquals(new BigDecimal(emProcessamento), fatura(ciclo).getValorEmProcessamento());
		assertEquals(new BigDecimal(aPagar), fatura(ciclo).getValorAPagar());
	}

	@Então("o histórico da fatura {string} termina com a situação {string} registrada em {string} por {string}")
	public void o_historico_termina_com(String ciclo, String situacao, String momento, String responsavel) {
		var ultima = fatura(ciclo).getHistorico().getLast();
		assertEquals(SituacaoFatura.valueOf(situacao), ultima.getSituacao());
		assertEquals(LocalDateTime.parse(momento, DATA_HORA), ultima.getMomento());
		assertEquals(responsavel, ultima.getResponsavel());
	}

	@Então("a fatura {string} não aceita mais pagamento: {string}")
	public void a_fatura_nao_aceita_mais_pagamento(String ciclo, String mensagem) {
		pagar(ciclo, FormaPagamento.TOTAL.name(), Optional.empty());
		a_operacao_e_recusada(mensagem);
	}

	@Então("o cartão tem uma fatura aberta do ciclo {string}")
	public void o_cartao_tem_uma_fatura_aberta(String ciclo) {
		var abertas = faturas.stream().filter(f -> f.getSituacao() == SituacaoFatura.ABERTA).toList();
		assertEquals(1, abertas.size(), "Cada cartão tem uma única fatura aberta");
		assertEquals(ciclo, abertas.getFirst().getCiclo().toString());
	}

	@Então("a fatura {string} está {string}")
	public void a_fatura_esta(String ciclo, String situacao) {
		assertEquals(SituacaoFatura.valueOf(situacao), fatura(ciclo).getSituacao());
	}

	@Então("as faturas {string}, {string} e {string} estão disponíveis")
	public void as_faturas_estao_disponiveis(String primeira, String segunda, String terceira) {
		for (var ciclo : List.of(primeira, segunda, terceira)) {
			assertTrue(fatura(ciclo).isDisponivel(), "A fatura " + ciclo + " deveria estar fechada");
		}
	}

	@Então("a fatura {string} tem o histórico:")
	public void a_fatura_tem_o_historico(String ciclo, DataTable tabela) {
		var historico = fatura(ciclo).getHistorico();
		var linhas = tabela.asMaps();
		assertEquals(linhas.size(), historico.size());
		for (var i = 0; i < linhas.size(); i++) {
			var linha = linhas.get(i);
			var mudanca = historico.get(i);
			assertEquals(SituacaoFatura.valueOf(linha.get("situacao")), mudanca.getSituacao());
			assertEquals(linha.get("responsavel"), mudanca.getResponsavel());
			if (linha.containsKey("momento")) {
				assertEquals(LocalDateTime.parse(linha.get("momento"), DATA_HORA), mudanca.getMomento());
			}
		}
	}

	@Então("a fatura {string} tem os lançamentos:")
	public void a_fatura_tem_os_lancamentos(String ciclo, DataTable tabela) {
		var lancamentos = fatura(ciclo).getLancamentos();
		var esperados = tabela.asMaps();
		assertEquals(esperados.size(), lancamentos.size());
		for (var i = 0; i < esperados.size(); i++) {
			var esperado = esperados.get(i);
			var lancamento = lancamentos.get(i);
			assertEquals(LocalDate.parse(esperado.get("data"), DATA), lancamento.getData());
			assertEquals(esperado.get("descricao"), lancamento.getDescricao());
			assertEquals(new BigDecimal(esperado.get("valor")), lancamento.getValor());
		}
	}

	@Então("a fatura {string} tem o lançamento {string} de {string}")
	public void a_fatura_tem_o_lancamento(String ciclo, String descricao, String valor) {
		assertTrue(contem(fatura(ciclo).getLancamentos(), descricao, valor),
				"Lançamento não encontrado: " + descricao);
	}

	@Então("a fatura {string} tem total de {string} e mínimo de {string}")
	public void a_fatura_tem_total_e_minimo(String ciclo, String total, String minimo) {
		var fatura = fatura(ciclo);
		assertEquals(new BigDecimal(total), fatura.getValorTotal());
		assertEquals(new BigDecimal(minimo), fatura.getValorMinimo());
	}

	@Então("a operação é recusada com a mensagem {string}")
	public void a_operacao_e_recusada(String mensagem) {
		assertNotNull(excecao, "A operação deveria ter sido recusada");
		assertEquals(mensagem, excecao.getMessage());
	}

	@Então("a fatura {string} está disponível desde {string}, {int} dias antes do vencimento em {string}")
	public void a_fatura_esta_disponivel(String ciclo, String disponibilizacao, int dias, String vencimento) {
		var fatura = fatura(ciclo);
		assertTrue(fatura.isDisponivel());
		assertEquals(LocalDate.parse(disponibilizacao, DATA), fatura.getDataDisponibilizacao());
		assertEquals(dias, fatura.getDiasAntecedencia());
		assertEquals(LocalDate.parse(vencimento, DATA), fatura.getDataVencimento());
	}

	@Então("a fatura aberta do ciclo {string} ainda não está disponível")
	public void a_fatura_aberta_nao_esta_disponivel(String ciclo) {
		assertFalse(fatura(ciclo).isDisponivel());
	}

	@Então("o cliente vê a prévia da fatura aberta com o lançamento {string} de {string}")
	public void o_cliente_ve_a_previa(String descricao, String valor) {
		assertTrue(contem(servico.preverLancamentos(servico.buscarAberta(CARTAO).orElseThrow()), descricao, valor),
				"Lançamento não encontrado na prévia: " + descricao);
	}

	@Dado("que o cliente bloqueou o cartão")
	public void que_o_cliente_bloqueou_o_cartao() {
		cartoes.get(CARTAO.toString()).bloquear();
	}

	@Dado("que o cartão está {string}")
	@Então("o cartão está {string}")
	public void o_cartao_esta(String situacao) {
		assertEquals(CartaoCredito.Situacao.valueOf(situacao), cartoes.get(CARTAO.toString()).getSituacao());
	}

	@Então("uma nova compra de {string} é recusada com a mensagem {string}")
	public void uma_nova_compra_e_recusada(String valor, String mensagem) {
		excecao = null;
		try {
			compraCartaoServico.comprar(CARTAO, "Outra Loja", new BigDecimal(valor), 1, BigDecimal.ZERO,
					Canal.PRESENCIAL);
		} catch (RuntimeException e) {
			excecao = e;
		}
		a_operacao_e_recusada(mensagem);
	}

	@Dado("que antecipei a parcela {int} da compra em {string}")
	public void que_antecipei_a_parcela(int numero, String estabelecimento) {
		antecipar(numero, estabelecimento);
		assertEquals(null, excecao, () -> "A antecipação deveria ter sido aceita: " + excecao.getMessage());
	}

	@Quando("eu antecipo a parcela {int} da compra em {string}")
	public void eu_antecipo_a_parcela(int numero, String estabelecimento) {
		antecipar(numero, estabelecimento);
	}

	@Quando("o cliente {string} tenta antecipar a parcela {int} da compra em {string}")
	public void o_cliente_tenta_antecipar(String cliente, int numero, String estabelecimento) {
		when(segurancaServico.getUsuario()).thenReturn(cliente);
		antecipar(numero, estabelecimento);
	}

	private void antecipar(int numero, String estabelecimento) {
		excecao = null;
		var compra = compras.stream().filter(c -> c.getEstabelecimento().equals(estabelecimento)).findFirst()
				.orElseThrow();
		try {
			parcelaAntecipada = compraCartaoServico.anteciparParcela(compra.getIdentificador().orElseThrow(), numero);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Então("pago {string} pela parcela, com desconto de {string}")
	public void pago_pela_parcela_com_desconto(String principal, String desconto) {
		assertEquals(null, excecao, () -> "A antecipação deveria ter sido aceita: " + excecao.getMessage());
		assertTrue(parcelaAntecipada.isAntecipada());
		assertEquals(new BigDecimal(principal), parcelaAntecipada.getPrincipal());
		assertEquals(new BigDecimal(desconto), parcelaAntecipada.getEncargos());
	}

	@Então("a fatura {string} não tem o lançamento {string}")
	public void a_fatura_nao_tem_o_lancamento(String ciclo, String descricao) {
		assertFalse(fatura(ciclo).getLancamentos().stream().anyMatch(l -> l.getDescricao().equals(descricao)),
				"Lançamento inesperado: " + descricao);
	}

	@Dado("que a compra em {string} foi contestada pelo protocolo {string}")
	public void que_a_compra_foi_contestada(String estabelecimento, String protocolo) {
		contestar(estabelecimento, protocolo);
		assertEquals(null, excecao, () -> "A suspensão deveria ter sido aceita: " + excecao.getMessage());
	}

	@Quando("a compra em {string} é contestada pelo protocolo {string}")
	public void a_compra_e_contestada(String estabelecimento, String protocolo) {
		contestar(estabelecimento, protocolo);
	}

	private void contestar(String estabelecimento, String protocolo) {
		excecao = null;
		var compra = compras.stream().filter(c -> c.getEstabelecimento().equals(estabelecimento)).findFirst()
				.orElseThrow();
		try {
			servico.suspenderCobrancaPorContestacao(compra.getIdentificador().orElseThrow(), protocolo);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Quando("a contestação {string} da compra em {string} é resolvida como improcedente")
	public void a_contestacao_e_resolvida_improcedente(String protocolo, String estabelecimento) {
		resolver(protocolo, estabelecimento, false, BigDecimal.ZERO);
	}

	@Quando("a contestação {string} da compra em {string} é resolvida como procedente com devolução de {string}")
	public void a_contestacao_e_resolvida_procedente(String protocolo, String estabelecimento, String valor) {
		resolver(protocolo, estabelecimento, true, new BigDecimal(valor));
	}

	private void resolver(String protocolo, String estabelecimento, boolean procedente, BigDecimal valor) {
		excecao = null;
		var compra = compras.stream().filter(c -> c.getEstabelecimento().equals(estabelecimento)).findFirst()
				.orElseThrow();
		try {
			servico.resolverContestacao(compra.getIdentificador().orElseThrow(), protocolo, procedente, valor);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Então("o lançamento {string} da fatura {string} foi retomado")
	public void o_lancamento_foi_retomado(String descricao, String ciclo) {
		assertEquals(null, excecao, () -> "A resolução deveria ter sido aceita: " + excecao.getMessage());
		assertTrue(fatura(ciclo).getLancamentos().stream()
				.anyMatch(l -> l.getDescricao().equals(descricao) && l.isRetomado()), "Lançamento não retomado: " + descricao);
	}

	@Então("o lançamento {string} da fatura {string} está suspenso")
	public void o_lancamento_esta_suspenso(String descricao, String ciclo) {
		assertTrue(fatura(ciclo).getLancamentos().stream()
				.anyMatch(l -> l.getDescricao().equals(descricao) && l.isSuspenso()), "Lançamento não suspenso: " + descricao);
	}

	@Dado("que o limite disponível do cartão é {string}")
	@Então("o limite disponível do cartão é {string}")
	public void o_limite_disponivel_e(String limite) {
		assertEquals(new BigDecimal(limite), compraCartaoServico.calcularLimiteDisponivel(CARTAO));
	}

	@Então("a consulta é recusada por falta de autorização")
	public void a_consulta_e_recusada_por_falta_de_autorizacao() {
		assertInstanceOf(NaoAutorizadoExcecao.class, excecao);
	}

	private Fatura fatura(String ciclo) {
		return faturas.stream().filter(f -> f.getCiclo().toString().equals(ciclo)).findFirst()
				.orElseThrow(() -> new AssertionError("Não há fatura do ciclo " + ciclo));
	}

	private static boolean contem(List<LancamentoFatura> lancamentos, String descricao, String valor) {
		return lancamentos.stream().anyMatch(
				l -> l.getDescricao().equals(descricao) && l.getValor().compareTo(new BigDecimal(valor)) == 0);
	}
}

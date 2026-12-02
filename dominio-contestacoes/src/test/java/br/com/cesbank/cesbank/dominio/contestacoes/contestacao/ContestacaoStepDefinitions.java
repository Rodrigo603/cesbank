package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.ICobrancaCartao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContaContestada;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContestacaoRepositorio;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IObjetosContestaveis;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.dominio.spi.NaoAutorizadoExcecao;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public final class ContestacaoStepDefinitions {
	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
	private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private final Map<String, ObjetoContestado> compras = new HashMap<>();
	private final Map<String, Contestacao> contestacoes = new HashMap<>();
	private final List<String> notificacoes = new ArrayList<>();
	private final Map<String, String> suspensoes = new HashMap<>();
	private final Map<String, String> resolucoes = new HashMap<>();
	private Optional<Protocolo> ultimoProtocolo = Optional.empty();

	private final ISegurancaServico segurancaServico = mock(ISegurancaServico.class);
	private final IContestacaoRepositorio repositorio = mock(IContestacaoRepositorio.class);
	private final IObjetosContestaveis objetosContestaveis = mock(IObjetosContestaveis.class);
	private final IRelogio relogio = mock(IRelogio.class);
	private final Map<String, String> bloqueios = new HashMap<>();
	private final Map<String, String> liberacoes = new HashMap<>();
	private final Map<String, String> devolucoesConta = new HashMap<>();
	private boolean contaSemSaldo;
	private final IContaContestada contaContestada = new IContaContestada() {
		@Override
		public void bloquear(String transacao, BigDecimal valor) {
			bloqueios.put(transacao, valor.toString());
		}

		@Override
		public void liberar(String transacao, BigDecimal valor) {
			liberacoes.put(transacao, valor.toString());
		}

		@Override
		public void devolver(String transacao, BigDecimal valor, MotivoDevolucao motivo, BigDecimal bloqueado) {
			if (contaSemSaldo) {
				throw new IllegalStateException("Saldo insuficiente");
			}
			devolucoesConta.put(transacao, valor + ":" + motivo + ":" + bloqueado);
		}
	};
	private final ContestacaoServico servico = new ContestacaoServico(segurancaServico, repositorio,
			objetosContestaveis, contaContestada, relogio);

	private Contestacao aberta;
	private RuntimeException excecao;

	public ContestacaoStepDefinitions() {
		when(relogio.hoje()).thenCallRealMethod();
		when(objetosContestaveis.buscar(any(), any()))
				.thenAnswer(chamada -> Optional.ofNullable(compras.get(chamada.<String>getArgument(1))));
		when(repositorio.buscarUltimoProtocolo(anyInt())).thenAnswer(chamada -> contestacoes.keySet().stream()
				.map(Protocolo::new).filter(p -> p.getAno() == chamada.<Integer>getArgument(0))
				.max((a, b) -> Long.compare(a.getSequencial(), b.getSequencial()))
				.or(() -> ultimoProtocolo.filter(p -> p.getAno() == chamada.<Integer>getArgument(0))));
		when(repositorio.buscarEmAberto(any(), any())).thenAnswer(chamada -> contestacoes.values().stream()
				.filter(c -> c.getObjeto().getTipo() == chamada.getArgument(0))
				.filter(c -> c.getObjeto().getReferencia().equals(chamada.getArgument(1)))
				.filter(c -> c.getSituacao().isEmAberto()).findFirst());
		when(repositorio.incluir(any())).thenAnswer(chamada -> {
			Contestacao nova = chamada.getArgument(0);
			contestacoes.put(nova.getProtocolo().toString(), nova);
			return nova;
		});
		INotificadorCliente notificador = (cliente, mensagem, momento) -> notificacoes.add(cliente + ": " + mensagem);
		ICobrancaCartao cobranca = new ICobrancaCartao() {
			@Override
			public void suspender(String compra, Protocolo protocolo) {
				suspensoes.put(compra, protocolo.toString());
			}

			@Override
			public void resolver(String compra, Protocolo protocolo, boolean procedente, BigDecimal valor) {
				resolucoes.put(compra, procedente ? "procedente:" + valor : "improcedente");
			}
		};
		when(repositorio.existePorIdentificador(any()))
				.thenAnswer(chamada -> contestacoes.containsKey(chamada.getArgument(0).toString()));
		when(repositorio.buscarPorIdentificador(any()))
				.thenAnswer(chamada -> contestacoes.get(chamada.getArgument(0).toString()));
		servico.adicionarObservador(new NotificacaoClienteObserver(notificador));
		servico.adicionarObservador(new CobrancaCartaoObserver(cobranca));
		servico.adicionarObservador(new ContaObserver(contaContestada));
		when(repositorio.pesquisarDevolucoesPendentes()).thenAnswer(chamada -> contestacoes.values().stream()
				.filter(Contestacao::isDevolucaoPendente).toList());
	}

	@Dado("que as compras de cartão contestáveis são:")
	public void que_as_compras_contestaveis_sao(DataTable tabela) {
		for (var linha : tabela.asMaps()) {
			compras.put(linha.get("referencia"),
					new ObjetoContestado(TipoObjetoContestado.COMPRA_CARTAO, linha.get("referencia"),
							linha.get("cliente"), linha.get("descricao"), new BigDecimal(linha.get("valor")),
							LocalDate.parse(linha.get("data"), DATA)));
		}
	}

	@Dado("que as transações da conta contestáveis são:")
	public void que_as_transacoes_contestaveis_sao(DataTable tabela) {
		for (var linha : tabela.asMaps()) {
			compras.put(linha.get("referencia"),
					new ObjetoContestado(TipoObjetoContestado.TRANSACAO_CONTA, linha.get("referencia"),
							linha.get("cliente"), linha.get("descricao"), new BigDecimal(linha.get("valor")),
							LocalDate.parse(linha.get("data"), DATA)));
		}
	}

	@Dado("que contestei a transação {string} com indício de fraude")
	@Quando("eu contesto a transação {string} com indício de fraude")
	public void eu_contesto_a_transacao_com_fraude(String transacao) {
		contestarTransacao(transacao, true);
	}

	@Dado("que contestei a transação {string} sem indício de fraude")
	@Quando("eu contesto a transação {string} sem indício de fraude")
	public void eu_contesto_a_transacao_sem_fraude(String transacao) {
		contestarTransacao(transacao, false);
	}

	private void contestarTransacao(String transacao, boolean fraude) {
		executar(() -> servico.abrir(TipoObjetoContestado.TRANSACAO_CONTA, transacao, "Não reconheço", fraude));
		assertNull(excecao, () -> "A contestação deveria ter sido aberta: " + excecao.getMessage());
	}

	@Dado("que a conta que recebeu não tem saldo para a devolução")
	public void que_a_conta_nao_tem_saldo() {
		contaSemSaldo = true;
	}

	@Quando("agora é {string} e a rotina de devoluções roda")
	public void agora_e_a_rotina_roda(String momento) {
		que_agora_e(momento);
		servico.efetivarDevolucoesPendentes();
	}

	@Então("{string} ficam bloqueados na conta que recebeu a transação {string}")
	public void ficam_bloqueados(String valor, String transacao) {
		assertEquals(new BigDecimal(valor).toString(), bloqueios.get(transacao));
	}

	@Então("nenhum valor é bloqueado na conta que recebeu a transação {string}")
	public void nenhum_valor_e_bloqueado(String transacao) {
		assertNull(bloqueios.get(transacao));
	}

	@Então("{string} são liberados na conta que recebeu a transação {string}")
	public void sao_liberados(String valor, String transacao) {
		assertEquals(new BigDecimal(valor).toString(), liberacoes.get(transacao));
	}

	@Então("o bloqueio da contestação {string} está liberado")
	public void o_bloqueio_esta_liberado(String protocolo) {
		org.junit.jupiter.api.Assertions.assertTrue(contestacao(protocolo).getBloqueio().orElseThrow().isLiberado());
	}

	@Dado("que a devolução da contestação {string} ainda não foi efetivada")
	@Então("a devolução da contestação {string} ainda não foi efetivada")
	public void a_devolucao_ainda_nao_foi_efetivada(String protocolo) {
		org.junit.jupiter.api.Assertions.assertTrue(contestacao(protocolo).isDevolucaoPendente());
	}

	@Então("a transação {string} é devolvida com {string} pelo motivo {string}, liberando {string} bloqueados")
	public void a_transacao_e_devolvida(String transacao, String valor, String motivo, String bloqueado) {
		assertEquals(new BigDecimal(valor) + ":" + motivo + ":" + new BigDecimal(bloqueado), devolucoesConta.get(transacao));
	}

	@Dado("que o cliente autenticado é {string}")
	public void que_o_cliente_autenticado_e(String cliente) {
		when(segurancaServico.getUsuario()).thenReturn(cliente);
		when(segurancaServico.possuiAutorizacao(Autorizacao.USUARIO.name())).thenReturn(true);
		when(segurancaServico.possuiAutorizacao(Autorizacao.ADMINISTRADOR.name())).thenReturn(false);
	}

	@Dado("que o usuário autenticado é o analista {string}")
	public void que_o_usuario_autenticado_e_o_analista(String analista) {
		when(segurancaServico.getUsuario()).thenReturn(analista);
		when(segurancaServico.possuiAutorizacao(Autorizacao.USUARIO.name())).thenReturn(true);
		when(segurancaServico.possuiAutorizacao(Autorizacao.ADMINISTRADOR.name())).thenReturn(true);
	}

	@Dado("que agora é {string}")
	public void que_agora_e(String momento) {
		when(relogio.agora()).thenReturn(LocalDateTime.parse(momento, DATA_HORA));
	}

	@Dado("que o último protocolo de 2026 é {string}")
	public void que_o_ultimo_protocolo_e(String protocolo) {
		ultimoProtocolo = Optional.of(new Protocolo(protocolo));
	}

	@Dado("que contestei a compra {string}")
	public void que_contestei_a_compra(String compra) {
		contestar(compra, "Não reconheço esta compra");
		assertNull(excecao);
	}

	@Quando("eu contesto a compra {string} pelo motivo {string}")
	public void eu_contesto_a_compra(String compra, String motivo) {
		contestar(compra, motivo);
	}

	private void contestar(String compra, String motivo) {
		excecao = null;
		try {
			aberta = servico.abrir(TipoObjetoContestado.COMPRA_CARTAO, compra, motivo, false);
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Então("a contestação é aberta com o protocolo {string}")
	public void a_contestacao_e_aberta_com_o_protocolo(String protocolo) {
		assertNull(excecao, () -> "A contestação deveria ter sido aberta: " + excecao.getMessage());
		assertEquals(protocolo, aberta.getProtocolo().toString());
	}

	@Então("a contestação {string} está {string}")
	public void a_contestacao_esta(String protocolo, String situacao) {
		assertEquals(SituacaoContestacao.valueOf(situacao), contestacao(protocolo).getSituacao());
	}

	@Então("a contestação {string} deve ser respondida até {string}")
	public void a_contestacao_deve_ser_respondida_ate(String protocolo, String data) {
		assertEquals(LocalDate.parse(data, DATA), contestacao(protocolo).getPrazoResposta());
	}

	@Então("a contestação é recusada com a mensagem {string}")
	@Então("a operação é recusada com a mensagem {string}")
	public void a_contestacao_e_recusada(String mensagem) {
		assertNotNull(excecao, "A contestação deveria ter sido recusada");
		assertEquals(mensagem, excecao.getMessage());
	}

	@Então("a contestação é recusada por falta de autorização")
	public void a_contestacao_e_recusada_por_falta_de_autorizacao() {
		assertInstanceOf(NaoAutorizadoExcecao.class, excecao);
	}

	@Dado("que o analista iniciou a análise da contestação {string}")
	@Quando("o analista inicia a análise da contestação {string}")
	public void o_analista_inicia_a_analise(String protocolo) {
		executar(() -> servico.iniciarAnalise(new Protocolo(protocolo)));
	}

	@Dado("que o analista prorrogou a contestação {string}")
	public void que_o_analista_prorrogou(String protocolo) {
		o_analista_prorroga(protocolo, "Aguardando documentos");
		assertNull(excecao);
	}

	@Quando("o analista prorroga a contestação {string} com a justificativa {string}")
	public void o_analista_prorroga(String protocolo, String justificativa) {
		executar(() -> servico.prorrogar(new Protocolo(protocolo), justificativa));
	}

	@Dado("que o analista decidiu procedente a contestação {string} devolvendo {string} pelo motivo {string}")
	@Quando("o analista decide procedente a contestação {string} devolvendo {string} pelo motivo {string}")
	public void o_analista_decide_procedente(String protocolo, String valor, String motivo) {
		executar(() -> servico.decidir(new Protocolo(protocolo), true, Optional.of(MotivoDevolucao.valueOf(motivo)),
				Optional.of(new BigDecimal(valor)), ""));
	}

	@Dado("que o analista decidiu improcedente a contestação {string}")
	public void que_o_analista_decidiu_improcedente(String protocolo) {
		o_analista_decide_improcedente(protocolo, "Compra reconhecida pelo estabelecimento");
		assertNull(excecao);
	}

	@Quando("o analista decide improcedente a contestação {string} com a justificativa {string}")
	public void o_analista_decide_improcedente(String protocolo, String justificativa) {
		executar(() -> servico.decidir(new Protocolo(protocolo), false, Optional.empty(), Optional.empty(),
				justificativa));
	}

	@Dado("que o analista encerrou a contestação {string}")
	@Quando("o analista encerra a contestação {string}")
	public void o_analista_encerra(String protocolo) {
		executar(() -> servico.encerrar(new Protocolo(protocolo)));
	}

	private void executar(Runnable comando) {
		excecao = null;
		try {
			comando.run();
		} catch (RuntimeException e) {
			excecao = e;
		}
	}

	@Então("a cobrança da compra {string} é resolvida como procedente com crédito de {string}")
	public void a_cobranca_e_resolvida_procedente(String compra, String valor) {
		assertNull(excecao, () -> "A decisão deveria ter sido aceita: " + excecao.getMessage());
		assertEquals("procedente:" + new BigDecimal(valor), resolucoes.get(compra));
	}

	@Então("a cobrança da compra {string} é resolvida como improcedente")
	public void a_cobranca_e_resolvida_improcedente(String compra) {
		assertNull(excecao, () -> "A decisão deveria ter sido aceita: " + excecao.getMessage());
		assertEquals("improcedente", resolucoes.get(compra));
	}

	@Então("a devolução da contestação {string} deve ser iniciada até {string} e efetivada até {string}")
	public void a_devolucao_deve_ser(String protocolo, String iniciarAte, String efetivarAte) {
		var devolucao = contestacao(protocolo).getDevolucao().orElseThrow();
		assertEquals(LocalDateTime.parse(iniciarAte, DATA_HORA), devolucao.getIniciarAte());
		assertEquals(LocalDateTime.parse(efetivarAte, DATA_HORA), devolucao.getEfetivarAte());
	}

	@Então("a devolução da contestação {string} foi efetivada em {string}")
	public void a_devolucao_foi_efetivada(String protocolo, String momento) {
		var devolucao = contestacao(protocolo).getDevolucao().orElseThrow();
		assertEquals(Optional.of(LocalDateTime.parse(momento, DATA_HORA)), devolucao.getEfetivadaEm());
	}

	@Então("o cliente {string} recebe por último a notificação {string}")
	public void o_cliente_recebe_por_ultimo(String cliente, String mensagem) {
		assertNull(excecao, () -> "A operação deveria ter sido aceita: " + excecao.getMessage());
		assertEquals(cliente + ": " + mensagem, notificacoes.getLast());
	}

	@Então("a cobrança da compra {string} é suspensa pela contestação {string}")
	public void a_cobranca_e_suspensa(String compra, String protocolo) {
		assertEquals(protocolo, suspensoes.get(compra));
	}

	@Então("o cliente {string} recebe a notificação {string}")
	public void o_cliente_recebe_a_notificacao(String cliente, String mensagem) {
		assertEquals(List.of(cliente + ": " + mensagem), notificacoes);
	}

	@Então("o histórico da contestação {string} tem a situação {string} registrada em {string} por {string}")
	public void o_historico_tem(String protocolo, String situacao, String momento, String responsavel) {
		var mudanca = contestacao(protocolo).getHistorico().getLast();
		assertEquals(SituacaoContestacao.valueOf(situacao), mudanca.getSituacao());
		assertEquals(LocalDateTime.parse(momento, DATA_HORA), mudanca.getMomento());
		assertEquals(responsavel, mudanca.getResponsavel());
	}

	private Contestacao contestacao(String protocolo) {
		var contestacao = contestacoes.get(protocolo);
		assertNotNull(contestacao, "Não há contestação " + protocolo);
		return contestacao;
	}
}

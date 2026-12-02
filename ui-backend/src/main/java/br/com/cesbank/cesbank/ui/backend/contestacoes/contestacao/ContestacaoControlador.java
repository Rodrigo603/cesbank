package br.com.cesbank.cesbank.ui.backend.contestacoes.contestacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoConsulta;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoProjecao;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.NotificacaoCliente;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.TransacaoContestavel;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoAutorizacoes;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoServico;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import dev.sauloaraujo.d5.framework.ui.AgregadoControladorAbstrato;
import dev.sauloaraujo.d5.framework.ui.Backend;

@RestController
@RequestMapping(Backend.PREFIXO + "contestacoes/contestacao")
public class ContestacaoControlador extends
		AgregadoControladorAbstrato<Protocolo, Contestacao, ContestacaoAutorizacoes, ContestacaoProjecao, ContestacaoConsulta> {
	private final ContestacaoServico servico;
	private final ContestacaoAplicacaoServico servicoAplicacao;
	private final IRelogio relogio;

	public ContestacaoControlador(ContestacaoServico servico, ContestacaoAplicacaoServico servicoAplicacao,
			IRelogio relogio) {
		super(servico, servicoAplicacao);
		this.servico = Objects.requireNonNull(servico);
		this.servicoAplicacao = Objects.requireNonNull(servicoAplicacao);
		this.relogio = Objects.requireNonNull(relogio);
	}

	/**
	 * Dados iniciais da rota /contestacoes/contestacao/contestacoes: as compras do cartão e as transferências
	 * da conta que o cliente ainda pode contestar e os avisos recebidos. As ocorrências vêm da pesquisa padrão.
	 */
	@GetMapping("contestacoes")
	public ContestacoesRecurso contestacoes() {
		return new ContestacoesRecurso(servicoAplicacao.listarComprasContestaveis(),
				servicoAplicacao.listarTransacoesContestaveis(), servicoAplicacao.listarNotificacoes(), relogio.hoje(), ContestacaoServico.PRAZO_CONTESTACAO_DIAS,
				ContestacaoServico.PRAZO_ANALISE_DIAS_UTEIS);
	}

	/** Abre a contestação e devolve a ocorrência com o protocolo (RN001). */
	@PostMapping("abrir")
	public ContestacaoProjecao abrir(@RequestBody AberturaRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		return new ContestacaoProjecao(servico.abrir(requisicao.tipo(), requisicao.referencia(), requisicao.motivo(),
				requisicao.indicioFraude()));
	}

	/** Dados da rota do analista: a data de hoje, para destacar prazos vencidos, e os motivos de devolução. */
	@GetMapping("atendimento")
	public AtendimentoRecurso atendimento() {
		var motivos = Arrays.stream(MotivoDevolucao.values())
				.map(motivo -> new MotivoRecurso(motivo, motivo.getDescricao())).toList();
		return new AtendimentoRecurso(relogio.hoje(), motivos);
	}

	@PostMapping("iniciar-analise")
	public ContestacaoProjecao iniciarAnalise(@RequestBody ProtocoloRequisicao requisicao) {
		return new ContestacaoProjecao(servico.iniciarAnalise(Objects.requireNonNull(requisicao).protocolo()));
	}

	@PostMapping("prorrogar")
	public ContestacaoProjecao prorrogar(@RequestBody ProrrogacaoRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		return new ContestacaoProjecao(servico.prorrogar(requisicao.protocolo(), requisicao.justificativa()));
	}

	@PostMapping("decidir")
	public ContestacaoProjecao decidir(@RequestBody DecisaoRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		return new ContestacaoProjecao(servico.decidir(requisicao.protocolo(), requisicao.procedente(),
				Optional.ofNullable(requisicao.motivo()), Optional.ofNullable(requisicao.valor()),
				Objects.requireNonNullElse(requisicao.justificativa(), "")));
	}

	@PostMapping("encerrar")
	public ContestacaoProjecao encerrar(@RequestBody ProtocoloRequisicao requisicao) {
		return new ContestacaoProjecao(servico.encerrar(Objects.requireNonNull(requisicao).protocolo()));
	}

	public record ProtocoloRequisicao(Protocolo protocolo) {
	}

	public record ProrrogacaoRequisicao(Protocolo protocolo, String justificativa) {
	}

	public record DecisaoRequisicao(Protocolo protocolo, boolean procedente, @Nullable MotivoDevolucao motivo,
			@Nullable BigDecimal valor, @Nullable String justificativa) {
	}

	public record MotivoRecurso(MotivoDevolucao codigo, String descricao) {
	}

	public record AtendimentoRecurso(LocalDate hoje, List<MotivoRecurso> motivos) {
	}

	public record AberturaRequisicao(TipoObjetoContestado tipo, String referencia, String motivo,
			boolean indicioFraude) {
	}

	public record ContestacoesRecurso(List<TransacaoContestavel> contestaveis,
			List<TransacaoContestavel> transacoes, List<NotificacaoCliente> notificacoes,
			LocalDate hoje, int prazoContestacaoDias, int prazoAnaliseDiasUteis) {
	}
}

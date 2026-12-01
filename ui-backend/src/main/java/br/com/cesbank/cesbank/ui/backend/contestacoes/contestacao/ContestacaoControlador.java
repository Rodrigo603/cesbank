package br.com.cesbank.cesbank.ui.backend.contestacoes.contestacao;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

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
	 * Dados iniciais da rota /contestacoes/contestacao/contestacoes: as compras que o cliente ainda pode
	 * contestar e os avisos recebidos. As ocorrências vêm da pesquisa padrão.
	 */
	@GetMapping("contestacoes")
	public ContestacoesRecurso contestacoes() {
		return new ContestacoesRecurso(servicoAplicacao.listarComprasContestaveis(),
				servicoAplicacao.listarNotificacoes(), relogio.hoje(), ContestacaoServico.PRAZO_CONTESTACAO_DIAS,
				ContestacaoServico.PRAZO_ANALISE_DIAS_UTEIS);
	}

	/** Abre a contestação e devolve a ocorrência com o protocolo (RN001). */
	@PostMapping("abrir")
	public ContestacaoProjecao abrir(@RequestBody AberturaRequisicao requisicao) {
		Objects.requireNonNull(requisicao);
		return new ContestacaoProjecao(servico.abrir(requisicao.tipo(), requisicao.referencia(), requisicao.motivo(),
				requisicao.indicioFraude()));
	}

	public record AberturaRequisicao(TipoObjetoContestado tipo, String referencia, String motivo,
			boolean indicioFraude) {
	}

	public record ContestacoesRecurso(List<TransacaoContestavel> contestaveis, List<NotificacaoCliente> notificacoes,
			LocalDate hoje, int prazoContestacaoDias, int prazoAnaliseDiasUteis) {
	}
}

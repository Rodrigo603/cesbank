package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.BloqueioCautelar;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoServico;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.DevolucaoContestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.PrazosDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MudancaSituacaoContestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContestacaoRepositorio;

import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;

public class ContestacaoRepositorio extends AgregadoRepositorioAbstrato<Protocolo, Contestacao, String, ContestacaoJpa>
		implements IContestacaoRepositorio {
	private final IContestacaoRepositorioJpa repositorioJpa;

	public ContestacaoRepositorio(IContestacaoRepositorioJpa repositorioJpa) {
		super(repositorioJpa, ContestacaoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
		this.repositorioJpa = Objects.requireNonNull(repositorioJpa);
	}

	@Override
	protected ContestacaoJpa paraJpa(Contestacao agregado) {
		Objects.requireNonNull(agregado);
		var objeto = agregado.getObjeto();
		var historico = agregado.getHistorico().stream().map(m -> new MudancaSituacaoContestacaoJpa(m.getSituacao(),
				m.getMomento(), m.getResponsavel(), m.getDetalhe())).toList();
		var entidade = new ContestacaoJpa(agregado.getProtocolo().toString(), agregado.getCliente(), objeto.getTipo(),
				objeto.getReferencia(), objeto.getDescricao(), objeto.getValor(), objeto.getData(), agregado.getMotivo(),
				agregado.isIndicioFraude(), agregado.getAbertaEm(), agregado.getPrazoResposta(), agregado.getSituacao(),
				historico);
		var devolucao = agregado.getDevolucao();
		entidade.registrarAnalise(agregado.getJustificativaProrrogacao().orElse(null),
				agregado.getJustificativaDecisao().orElse(null), devolucao.map(DevolucaoContestacao::getMotivo).orElse(null),
				devolucao.map(DevolucaoContestacao::getValor).orElse(null),
				devolucao.map(DevolucaoContestacao::getSolicitadaEm).orElse(null),
				devolucao.map(DevolucaoContestacao::getIniciarAte).orElse(null),
				devolucao.map(DevolucaoContestacao::getEfetivarAte).orElse(null),
				devolucao.flatMap(DevolucaoContestacao::getEfetivadaEm).orElse(null));
		var bloqueio = agregado.getBloqueio();
		entidade.registrarBloqueio(bloqueio.map(BloqueioCautelar::getValor).orElse(null),
				bloqueio.map(BloqueioCautelar::getBloqueadoEm).orElse(null),
				bloqueio.flatMap(BloqueioCautelar::getLiberadoEm).orElse(null));
		return entidade;
	}

	/** O titular do objeto contestado é o próprio cliente que abriu a ocorrência. */
	@Override
	protected Contestacao paraAgregado(ContestacaoJpa entidadeJpa) {
		Objects.requireNonNull(entidadeJpa);
		var objeto = new ObjetoContestado(entidadeJpa.getObjetoTipo(), entidadeJpa.getObjetoReferencia(),
				entidadeJpa.getCliente(), entidadeJpa.getObjetoDescricao(), entidadeJpa.getObjetoValor(),
				entidadeJpa.getObjetoData());
		var historico = entidadeJpa.getHistorico().stream().map(m -> new MudancaSituacaoContestacao(m.getSituacao(),
				m.getMomento(), m.getResponsavel(), m.getDetalhe())).toList();
		return new Contestacao(new Protocolo(entidadeJpa.getProtocolo()), entidadeJpa.getCliente(), objeto,
				entidadeJpa.getMotivo(), entidadeJpa.isIndicioFraude(), entidadeJpa.getAbertaEm(),
				entidadeJpa.getPrazoResposta(), Optional.ofNullable(entidadeJpa.getJustificativaProrrogacao()),
				Optional.ofNullable(entidadeJpa.getJustificativaDecisao()), paraDevolucao(entidadeJpa),
				paraBloqueio(entidadeJpa), historico);
	}

	private static Optional<DevolucaoContestacao> paraDevolucao(ContestacaoJpa entidadeJpa) {
		var motivo = entidadeJpa.getDevolucaoMotivo();
		var valor = entidadeJpa.getDevolucaoValor();
		var solicitadaEm = entidadeJpa.getDevolucaoSolicitadaEm();
		var iniciarAte = entidadeJpa.getDevolucaoIniciarAte();
		var efetivarAte = entidadeJpa.getDevolucaoEfetivarAte();
		if (motivo == null || valor == null || solicitadaEm == null || iniciarAte == null || efetivarAte == null) {
			return Optional.empty();
		}
		return Optional.of(new DevolucaoContestacao(motivo, valor, solicitadaEm,
				new PrazosDevolucao(iniciarAte, efetivarAte), Optional.ofNullable(entidadeJpa.getDevolucaoEfetivadaEm())));
	}

	private static Optional<BloqueioCautelar> paraBloqueio(ContestacaoJpa entidadeJpa) {
		var valor = entidadeJpa.getBloqueioValor();
		var em = entidadeJpa.getBloqueioEm();
		if (valor == null || em == null) {
			return Optional.empty();
		}
		return Optional.of(new BloqueioCautelar(valor, em, Optional.ofNullable(entidadeJpa.getBloqueioLiberadoEm())));
	}

	@Override
	public List<Contestacao> pesquisarDevolucoesPendentes() {
		return repositorioJpa.pesquisarDevolucoesPendentes().stream().map(this::paraAgregado).toList();
	}

	@Override
	protected String paraIdentificadorJpa(Protocolo identificador) {
		return Objects.requireNonNull(identificador).toString();
	}

	@Override
	public Optional<Protocolo> buscarUltimoProtocolo(int ano) {
		return Optional.ofNullable(repositorioJpa.buscarUltimoProtocolo("%04d-%%".formatted(ano))).map(Protocolo::new);
	}

	@Override
	public Optional<Contestacao> buscarEmAberto(TipoObjetoContestado tipo, String referencia) {
		Objects.requireNonNull(tipo);
		Objects.requireNonNull(referencia);
		return repositorioJpa.buscarEmAberto(tipo, referencia).map(this::paraAgregado);
	}
}

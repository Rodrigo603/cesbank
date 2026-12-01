package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.util.Objects;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoServico;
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
		return new ContestacaoJpa(agregado.getProtocolo().toString(), agregado.getCliente(), objeto.getTipo(),
				objeto.getReferencia(), objeto.getDescricao(), objeto.getValor(), objeto.getData(), agregado.getMotivo(),
				agregado.isIndicioFraude(), agregado.getAbertaEm(), agregado.getPrazoResposta(), agregado.getSituacao(),
				historico);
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
				entidadeJpa.getPrazoResposta(), historico);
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

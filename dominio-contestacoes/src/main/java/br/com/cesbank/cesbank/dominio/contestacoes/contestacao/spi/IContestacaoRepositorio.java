package br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi;

import java.util.List;
import java.util.Optional;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Contestacao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.Protocolo;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;

import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;

public interface IContestacaoRepositorio extends IAgregadoRepositorio<Protocolo, Contestacao> {
	/** Último protocolo emitido no ano, para continuar o sequencial (RN001). */
	Optional<Protocolo> buscarUltimoProtocolo(int ano);

	/** A ocorrência ainda não encerrada da transação, se houver (RN004). */
	Optional<Contestacao> buscarEmAberto(TipoObjetoContestado tipo, String referencia);

	/** Ocorrências procedentes cuja devolução ainda não foi efetivada (RN009). */
	List<Contestacao> pesquisarDevolucoesPendentes();
}

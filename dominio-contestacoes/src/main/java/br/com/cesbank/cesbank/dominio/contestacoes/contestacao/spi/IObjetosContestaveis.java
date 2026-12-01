package br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi;

import java.util.Optional;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;

/**
 * Busca a transação ou compra a contestar no contexto de origem (cartões ou operações bancárias), com o
 * titular, a data e o valor (F012, RN002).
 */
public interface IObjetosContestaveis {
	Optional<ObjetoContestado> buscar(TipoObjetoContestado tipo, String referencia);
}

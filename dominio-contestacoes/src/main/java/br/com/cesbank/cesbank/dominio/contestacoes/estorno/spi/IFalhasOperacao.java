package br.com.cesbank.cesbank.dominio.contestacoes.estorno.spi;

import java.util.List;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.FalhaOperacao;

/**
 * O que o estorno automático pede às operações bancárias (F002): as operações com débito efetuado e crédito
 * não confirmado, e a devolução do valor à conta de origem (F012, RN010).
 */
public interface IFalhasOperacao {
	List<FalhaOperacao> listarDebitosSemCredito();

	void estornar(FalhaOperacao falha, MotivoDevolucao motivo);
}

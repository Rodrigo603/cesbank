package br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.spi;

import java.time.LocalDate;
import java.util.List;

import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoConsulta;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.ContestacaoProjecao;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.NotificacaoCliente;
import br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao.TransacaoContestavel;

import dev.sauloaraujo.d5.framework.aplicacao.spi.IAgregadoAplicacaoRepositorio;

public interface IContestacaoAplicacaoRepositorio
		extends IAgregadoAplicacaoRepositorio<ContestacaoProjecao, ContestacaoConsulta> {
	/** Os avisos mais recentes do cliente. */
	List<NotificacaoCliente> listarNotificacoes(String cliente);

	/** Compras do cartão do cliente feitas a partir da data, que ainda podem ser contestadas. */
	List<TransacaoContestavel> listarComprasContestaveis(String cliente, LocalDate desde);

	/** Transferências efetivadas pelo cliente a partir da data, que ainda podem ser contestadas. */
	List<TransacaoContestavel> listarTransacoesContestaveis(String cliente, LocalDate desde);
}

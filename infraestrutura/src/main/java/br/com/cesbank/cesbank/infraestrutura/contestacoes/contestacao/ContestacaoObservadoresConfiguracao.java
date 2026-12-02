package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.util.Objects;

import org.springframework.context.annotation.Configuration;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.CobrancaCartaoObserver;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContaObserver;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoServico;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.NotificacaoClienteObserver;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.ICobrancaCartao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.IContaContestada;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;

/** Registra os observadores da contestação (padrão Observer) quando a aplicação sobe. */
@Configuration
public class ContestacaoObservadoresConfiguracao {
	public ContestacaoObservadoresConfiguracao(ContestacaoServico contestacaoServico, INotificadorCliente notificador,
			ICobrancaCartao cobranca, IContaContestada conta) {
		Objects.requireNonNull(contestacaoServico);
		contestacaoServico.adicionarObservador(new NotificacaoClienteObserver(Objects.requireNonNull(notificador)));
		contestacaoServico.adicionarObservador(new CobrancaCartaoObserver(Objects.requireNonNull(cobranca)));
		contestacaoServico.adicionarObservador(new ContaObserver(Objects.requireNonNull(conta)));
	}
}

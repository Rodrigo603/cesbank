package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ContestacaoServico;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.EstornoAutomatico;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.EstornoAutomaticoServico;

/**
 * Rotinas do sistema da contestação (F012): efetiva as devoluções pendentes das transações da conta e
 * estorna as operações que falharam depois do débito. Rodam ao subir o backend, a cada minuto e quando o
 * relógio da demonstração avança. O prazo mais curto é de 48 horas, então um minuto sobra.
 */
@Configuration
@EnableScheduling
@Order(3)
public class ContestacaoAgendador implements ApplicationRunner {
	private static final Logger LOG = LoggerFactory.getLogger(ContestacaoAgendador.class);

	private final ContestacaoServico contestacaoServico;
	private final EstornoAutomaticoServico estornoServico;
	private final TransactionTemplate transacao;

	public ContestacaoAgendador(ContestacaoServico contestacaoServico, EstornoAutomaticoServico estornoServico,
			PlatformTransactionManager gerenciadorTransacao) {
		this.contestacaoServico = Objects.requireNonNull(contestacaoServico);
		this.estornoServico = Objects.requireNonNull(estornoServico);
		this.transacao = new TransactionTemplate(Objects.requireNonNull(gerenciadorTransacao));
	}

	@Override
	public void run(ApplicationArguments argumentos) {
		executar();
	}

	@Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
	public void executar() {
		var efetivadas = Objects.requireNonNull(transacao.execute(status -> contestacaoServico.efetivarDevolucoesPendentes()));
		if (efetivadas > 0) {
			LOG.info("{} devolução(ões) de contestação efetivada(s)", efetivadas);
		}
		List<EstornoAutomatico> estornos = Objects.requireNonNull(transacao.execute(status -> estornoServico.estornarFalhas()));
		if (!estornos.isEmpty()) {
			LOG.info("{} estorno(s) automático(s) feito(s)", estornos.size());
		}
	}
}

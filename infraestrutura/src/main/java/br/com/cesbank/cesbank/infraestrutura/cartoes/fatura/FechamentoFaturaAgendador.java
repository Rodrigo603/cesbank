package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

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

import br.com.cesbank.cesbank.dominio.cartoes.fatura.FaturaServico;

/**
 * Rotina do sistema que fecha as faturas (F011, RN001): roda ao subir o backend, depois dos dados de
 * demonstração, e todo dia logo depois da meia-noite no fuso do Cesbank. Quem avança o relógio da
 * demonstração também dispara a rotina.
 */
@Configuration
@EnableScheduling
@Order(2)
public class FechamentoFaturaAgendador implements ApplicationRunner {
	private static final Logger LOG = LoggerFactory.getLogger(FechamentoFaturaAgendador.class);

	private final FaturaServico faturaServico;
	private final TransactionTemplate transacao;

	public FechamentoFaturaAgendador(FaturaServico faturaServico, PlatformTransactionManager gerenciadorTransacao) {
		this.faturaServico = Objects.requireNonNull(faturaServico);
		this.transacao = new TransactionTemplate(Objects.requireNonNull(gerenciadorTransacao));
	}

	@Override
	public void run(ApplicationArguments argumentos) {
		atualizarFaturas();
	}

	@Scheduled(cron = "0 5 0 * * *", zone = "America/Recife")
	public void atualizarFaturas() {
		var fechadas = Objects.requireNonNull(transacao.execute(status -> faturaServico.atualizarFaturas()));
		if (fechadas > 0) {
			LOG.info("{} fatura(s) fechada(s)", fechadas);
		}
	}
}

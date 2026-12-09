package br.com.cesbank.cesbank.ui.backend.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.caixinha.CaixinhaServico;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.AplicacaoServico;
import java.time.*;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.config.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
public class InvestimentoConfiguracao {
  @Bean
  public ScheduledTaskRegistrar apuracaoRendimentos(
      AplicacaoServico servico,
      CaixinhaServico caixinhas,
      PlatformTransactionManager gerente,
      @Value("${cesbank.investimentos.apuracao-ativa:true}") boolean ativa,
      @Value("${cesbank.investimentos.apuracao-minutos:60}") int minutos) {
    Validate.isTrue(minutos > 0, "Intervalo de apuração positivo");
    var agendador = new ScheduledTaskRegistrar();
    if (ativa) {
      var tx = new TransactionTemplate(gerente);
      agendador.addFixedDelayTask(
          new IntervalTask(
              () ->
                  tx.executeWithoutResult(
                      t -> {
                        var hoje = AplicacaoServico.dataDe(Instant.now());
                        servico.apurarRendimentos(hoje);
                        caixinhas.apurarRendimentos(hoje);
                      }),
              Duration.ofMinutes(minutos),
              Duration.ofMinutes(1)));
    }
    return agendador;
  }
}

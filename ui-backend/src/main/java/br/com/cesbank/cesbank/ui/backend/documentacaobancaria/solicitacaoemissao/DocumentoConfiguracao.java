package br.com.cesbank.cesbank.ui.backend.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.SolicitacaoEmissaoServico;
import java.time.*;
import org.apache.commons.lang3.Validate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.config.*;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
public class DocumentoConfiguracao {
  @Bean
  public ScheduledTaskRegistrar descarteDocumentos(
      SolicitacaoEmissaoServico servico,
      PlatformTransactionManager gerente,
      @Value("${cesbank.documentacao.expiracao-ativa:true}") boolean ativo,
      @Value("${cesbank.documentacao.varredura-segundos:60}") int segundos) {
    Validate.isTrue(segundos > 0, "Intervalo de descarte positivo");
    var agendador = new ScheduledTaskRegistrar();
    if (ativo) {
      var tx = new TransactionTemplate(gerente);
      var intervalo = Duration.ofSeconds(segundos);
      agendador.addFixedDelayTask(
          new IntervalTask(
              () -> tx.executeWithoutResult(t -> servico.descartarExpirados(Instant.now())),
              intervalo,
              intervalo));
    }
    return agendador;
  }
}

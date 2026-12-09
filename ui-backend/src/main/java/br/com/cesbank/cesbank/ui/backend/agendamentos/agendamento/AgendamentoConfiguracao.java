package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.ExecucaoBoletoAgendado;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.ExecucaoTransferenciaAgendada;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.TransferenciaServico;
import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.config.IntervalTask;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration(proxyBeanMethods = false)
public class AgendamentoConfiguracao {
  @Bean
  IExecucaoPagamento execucaoPagamento(
      BoletoServico boletos, PagamentoBoletoServico pagamentos, TransferenciaServico transferencias) {
    var boleto = new ExecucaoBoletoAgendado(boletos, pagamentos);
    var transferencia = new ExecucaoTransferenciaAgendada(transferencias);
    return (cliente, conta, pedido, referencia, instante) -> switch (pedido.tipo()) {
      case BOLETO -> boleto.executar(cliente, conta, pedido, referencia, instante);
      case PIX, TRANSFERENCIA -> transferencia.executar(cliente, conta, pedido, referencia, instante);
    };
  }

  @Bean
  public ExecutorAgendamentos executorAgendamentos(
      PlatformTransactionManager transacoes,
      IAgendamentoRepositorio series,
      IOcorrenciaExecucaoRepositorio ocorrencias,
      ObjectProvider<IExecucaoPagamento> pagamentos,
      ObjectProvider<IAvisoAgendamento> avisos,
      @Value("${cesbank.agendamentos.maximo-tentativas:3}") int maximo,
      @Value("${cesbank.agendamentos.intervalo-minutos:60}") int minutos) {
    return new ExecutorAgendamentos(
        new TransactionTemplate(transacoes),
        series,
        ocorrencias,
        pagamentos,
        avisos,
        new PoliticaTentativas(maximo, minutos));
  }

  /** O Spring cria e encerra o agendador exclusivo de F004. */
  @Bean
  public ScheduledTaskRegistrar agendadorAgendamentos(
      ExecutorAgendamentos executor,
      @Value("${cesbank.agendamentos.ativo:true}") boolean ativo,
      @Value("${cesbank.agendamentos.varredura-segundos:60}") int segundos) {
    org.apache.commons.lang3.Validate.isTrue(segundos > 0, "Intervalo de varredura positivo");
    var agendador = new ScheduledTaskRegistrar();
    if (ativo) {
      var intervalo = Duration.ofSeconds(segundos);
      agendador.addFixedDelayTask(new IntervalTask(executor::varrer, intervalo, intervalo));
    }
    return agendador;
  }
}

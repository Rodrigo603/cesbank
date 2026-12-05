package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PoliticaLiquidacaoBoleto;
import java.util.*;
import org.apache.commons.lang3.Validate;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class AgendamentoIntegracaoConfiguracao {
  @Bean
  public br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IAvisoAgendamento
      avisoAgendamento(
          IAgendamentoRepositorio series,
          br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi
                  .IOcorrenciaExecucaoRepositorio
              ocorrencias,
          br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente
              notificador) {
    return new AvisoAgendamentoIntegracao(series, ocorrencias, notificador);
  }

  @Bean
  public IClienteAgendamentoConsulta clienteAgendamento(IClienteOperacoesConsulta identidade) {
    return Objects.requireNonNull(identidade)::clienteAutenticado;
  }

  @Bean
  public IContaAgendamentoConsulta contaAgendamento(IContaBancariaRepositorio contas) {
    Objects.requireNonNull(contas);
    return (cliente, identificador) -> {
      var conta = contas.buscarPorIdentificador(new ContaBancariaIdentificador(identificador));
      if (!conta.getCliente().equals(Objects.requireNonNull(cliente)))
        throw new NoSuchElementException("Conta inexistente");
      Validate.validState(conta.isAtiva(), "Conta de origem inativa");
    };
  }

  @Bean
  public ICalendarioBancario calendarioAgendamento() {
    // Não injetar o bean da F003: ele próprio consome ICalendarioBancario.
    var politica = new PoliticaLiquidacaoBoleto();
    return data -> politica.primeiroDiaUtilEmOuApos(Objects.requireNonNull(data)).equals(data);
  }
}

package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import java.util.*;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
public class DocumentoIntegracaoConfiguracao {
  @Bean
  public IClienteDocumentoConsulta clienteDocumento(IClienteOperacoesConsulta identidade) {
    return Objects.requireNonNull(identidade)::clienteAutenticado;
  }

  @Bean
  public IContaDocumentoConsulta contaDocumento(IContaBancariaRepositorio contas) {
    Objects.requireNonNull(contas);
    return (cliente, identificador) -> {
      var conta = contas.buscarPorIdentificador(new ContaBancariaIdentificador(identificador));
      if (!conta.getCliente().equals(Objects.requireNonNull(cliente)))
        throw new NoSuchElementException("Conta inexistente");
      var dados = conta.getDadosBancarios();
      return new ContaDocumento(
          identificador, dados.agencia(), dados.numero(), conta.getTitular().nome());
    };
  }

  @Bean
  public ITransacoesDocumentoConsulta transacoesDocumento(
      IDocumentoLancamentoLeituraJpa leitura, IContaDocumentoConsulta contas) {
    return new TransacoesDocumentoIntegracao(leitura, contas);
  }
}

package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class ClienteOperacoesSessaoConsulta implements IClienteOperacoesConsulta {
  private final ISegurancaServico seguranca;

  public ClienteOperacoesSessaoConsulta(ISegurancaServico seguranca) {
    this.seguranca = Objects.requireNonNull(seguranca);
  }

  @Override
  public String clienteAutenticado() {
    return seguranca.getUsuario();
  }
}

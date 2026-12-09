package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class ClienteOperacoesSessaoConsulta implements IClienteOperacoesConsulta {
  private final ISegurancaServico seguranca;
  private final java.util.Optional<br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro> vinculos;

  public ClienteOperacoesSessaoConsulta(ISegurancaServico seguranca) {
    this.seguranca = Objects.requireNonNull(seguranca);
    this.vinculos = java.util.Optional.empty();
  }

  @org.springframework.beans.factory.annotation.Autowired
  public ClienteOperacoesSessaoConsulta(ISegurancaServico seguranca,
      java.util.Optional<br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IVinculoAcessoCadastro> vinculos) {
    this.seguranca = Objects.requireNonNull(seguranca);
    this.vinculos = Objects.requireNonNull(vinculos);
  }

  @Override
  public String clienteAutenticado() {
    var login = seguranca.getUsuario();
    // Somente um vínculo explicitamente provisionado muda a identidade operacional.
    // Contas e contratos anteriores, identificados pelo login, continuam compatíveis.
    return vinculos.flatMap(v -> v.porLogin(login)).map(Object::toString).orElse(login);
  }
}

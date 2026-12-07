package br.com.cesbank.cesbank.infraestrutura.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IClienteCreditoConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Usa em F9 a identidade operacional existente, sem fabricar vínculo com o cadastro. */
@Component
public final class ClienteCreditoSessaoConsulta implements IClienteCreditoConsulta {
  private final IClienteOperacoesConsulta operacoes;

  public ClienteCreditoSessaoConsulta(IClienteOperacoesConsulta operacoes) {
    this.operacoes = Objects.requireNonNull(operacoes);
  }

  @Override
  public String clienteAutenticado() {
    return IClienteOperacoesConsulta.exigir(Optional.of(operacoes));
  }
}

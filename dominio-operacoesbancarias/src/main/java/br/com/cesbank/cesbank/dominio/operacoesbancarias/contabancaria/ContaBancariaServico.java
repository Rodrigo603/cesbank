package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;

public final class ContaBancariaServico
    extends AgregadoServicoAbstrato<
        ContaBancariaIdentificador, ContaBancaria, ContaBancariaAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Conta bancária inexistente: %s";
  private final IContaBancariaRepositorio contas;
  private final Optional<IClienteOperacoesConsulta> identidade;

  public ContaBancariaServico(
      ISegurancaServico seguranca,
      IContaBancariaRepositorio contas,
      Optional<IClienteOperacoesConsulta> identidade) {
    super(seguranca, contas, "Conta bancária existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.contas = Objects.requireNonNull(contas);
    this.identidade = Objects.requireNonNull(identidade);
  }

  public String clienteAutenticado() {
    return IClienteOperacoesConsulta.exigir(identidade);
  }

  @Override
  public ContaBancariaAutorizacoes criarAutorizacoes(Optional<ContaBancariaIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && id.isPresent()) {
      var conta = contas.buscarPorIdentificador(id.orElseThrow());
      if (!conta.getCliente().equals(clienteAutenticado()))
        throw new NoSuchElementException("Conta bancária inexistente");
    }
    return new ContaBancariaAutorizacoes(permitido);
  }

  public void configurarLimites(ContaBancariaIdentificador id, LimitesTransferencia limites) {
    Objects.requireNonNull(id);
    Objects.requireNonNull(limites);
    validarAutorizacao(Optional.of(id), ContaBancariaAutorizacoes::getConfigurarLimites);
    contas.bloquear(id);
    var conta = contas.buscarPorIdentificador(id);
    conta.configurarLimites(limites);
    contas.alterar(conta);
  }

  public LimitesTransferencia tetos() {
    return LimitesTransferencia.maximos();
  }
}

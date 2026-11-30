package br.com.cesbank.cesbank.infraestrutura.cadastro.cliente;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class ClienteRepositorio
    extends AgregadoRepositorioAbstrato<ClienteIdentificador, Cliente, Long, ClienteJpa>
    implements IClienteRepositorio {
  private final IClienteRepositorioJpa jpa;

  public ClienteRepositorio(IClienteRepositorioJpa jpa) {
    super(jpa, ClienteServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected ClienteJpa paraJpa(Cliente c) {
    Objects.requireNonNull(c);
    var e = ClienteJpa.de(c);
    c.getIdentificador()
        .ifPresent(
            id ->
                e.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return e;
  }

  @Override
  protected Cliente paraAgregado(ClienteJpa e) {
    return Objects.requireNonNull(e).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(ClienteIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException e) {
      throw new AgregadoInexistenteExcecao("Identificador inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(ClienteIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao e) {
      return false;
    }
  }

  @Override
  public boolean existePorCpf(Cpf cpf, Optional<ClienteIdentificador> ignorado) {
    Objects.requireNonNull(cpf);
    Objects.requireNonNull(ignorado);
    return ignorado.isPresent()
        ? jpa.existsByCpfAndIdentificadorNot(cpf.toString(), paraIdentificadorJpa(ignorado.get()))
        : jpa.existsByCpf(cpf.toString());
  }

  @Override
  public Cliente buscarPorCpf(Cpf cpf) {
    return jpa.findByCpf(Objects.requireNonNull(cpf).toString()).orElseThrow().paraDominio();
  }
}

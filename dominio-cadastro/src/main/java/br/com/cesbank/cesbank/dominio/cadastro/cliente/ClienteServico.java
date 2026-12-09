package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ClienteServico
    extends AgregadoServicoAbstrato<ClienteIdentificador, Cliente, AgregadoAutorizacoes<Cliente>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Cliente inexistente: %s";
  private final IClienteRepositorio repositorio;

  public ClienteServico(ISegurancaServico seguranca, IClienteRepositorio repositorio) {
    super(seguranca, repositorio, "Cliente existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.repositorio = Objects.requireNonNull(repositorio);
  }

  @Override
  public AgregadoAutorizacoes<Cliente> criarAutorizacoes(
      Optional<ClienteIdentificador> identificador) {
    Objects.requireNonNull(identificador);
    boolean permitido;
    try {
      permitido =
          getSegurancaServico().possuiAutorizacao("USUARIO")
              || getSegurancaServico().possuiAutorizacao("ADMINISTRADOR");
    } catch (dev.sauloaraujo.d5.framework.dominio.spi.NaoAutenticadoExcecao e) {
      permitido = false;
    }
    // O novo cliente é incluído pelo fluxo público de abertura, após a análise cadastral.
    return new AgregadoAutorizacoes<>(true, permitido, false, false);
  }

  @Override
  protected void validarInclusao(Cliente agregado) {
    Validate.isTrue(agregado.getIdentificador().isEmpty(), "Identificador gerado na inclusão");
  }

  @Override
  protected void validarInclusaoAlteracao(Cliente c) {
    Validate.isTrue(
        !repositorio.existePorCpf(c.getCpf(), c.getIdentificador()), "CPF já cadastrado");
  }
}

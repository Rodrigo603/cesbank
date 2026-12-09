package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IRegularidadeCadastralChavesPix;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public final class RegularidadeCadastralChavesPixAdaptador
    implements IRegularidadeCadastralChavesPix {
  private final IClienteRepositorio clientes;

  public RegularidadeCadastralChavesPixAdaptador(IClienteRepositorio clientes) {
    this.clientes = Objects.requireNonNull(clientes);
  }

  @Override
  public boolean documentoRegular(String tipoPessoa, String documento) {
    if (!("PF".equals(tipoPessoa) || "CPF".equals(tipoPessoa)) || !documento.matches("[0-9]{11}"))
      return false;
    try {
      clientes.buscarPorCpf(new Cpf(documento));
      return true;
    } catch (RuntimeException inexistente) {
      return false;
    }
  }

  @Override
  public boolean nomeCompativel(String documento, String nome) {
    if (!documento.matches("[0-9]{11}")) return false;
    try {
      return clientes.buscarPorCpf(new Cpf(documento)).getNomeCivil().equalsIgnoreCase(nome);
    } catch (RuntimeException inexistente) {
      return false;
    }
  }
}

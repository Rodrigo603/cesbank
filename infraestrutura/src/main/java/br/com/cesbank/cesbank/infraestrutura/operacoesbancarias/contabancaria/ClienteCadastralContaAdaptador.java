package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import org.apache.commons.lang3.Validate;
import org.springframework.stereotype.Component;

@Component
public final class ClienteCadastralContaAdaptador {
  public static final String SEM_CADASTRO =
      "Integração pendente: qualificação indisponível para cliente não cadastrado";
  private static final Pattern IDENTIFICADOR_CADASTRAL = Pattern.compile("[1-9][0-9]{0,18}");
  private final IContaBancariaRepositorioJpa contas;
  private final IClienteRepositorio clientes;

  public ClienteCadastralContaAdaptador(IContaBancariaRepositorioJpa contas,
      IClienteRepositorio clientes) {
    this.contas = Objects.requireNonNull(contas);
    this.clientes = Objects.requireNonNull(clientes);
  }

  public ClienteIdentificador resolver(String cliente) {
    Validate.notBlank(cliente, "Cliente obrigatório");
    if (IDENTIFICADOR_CADASTRAL.matcher(cliente).matches()) return new ClienteIdentificador(cliente);
    var documentos = contas.documentosTitular(cliente);
    Validate.validState(documentos.size() == 1, SEM_CADASTRO);
    final Cpf cpf;
    try {
      cpf = new Cpf(documentos.getFirst());
    } catch (IllegalArgumentException documentoNaoPessoal) {
      throw new IllegalStateException(SEM_CADASTRO, documentoNaoPessoal);
    }
    Validate.validState(clientes.existePorCpf(cpf, Optional.empty()), SEM_CADASTRO);
    return clientes.buscarPorCpf(cpf).getIdentificador().orElseThrow();
  }
}

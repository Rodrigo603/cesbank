package br.com.cesbank.cesbank.dominio.cadastro.cliente.spi;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.ClienteIdentificador;
import java.util.Optional;

public interface IVinculoAcessoCadastro {
  Optional<ClienteIdentificador> porLogin(String login);

  boolean possuiCliente(String cliente);
}

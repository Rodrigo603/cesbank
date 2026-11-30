package br.com.cesbank.cesbank.dominio.cadastro.cliente.spi;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.*;
import dev.sauloaraujo.d5.framework.dominio.spi.IAgregadoRepositorio;
import java.util.Optional;

public interface IClienteRepositorio extends IAgregadoRepositorio<ClienteIdentificador, Cliente> {
  boolean existePorCpf(Cpf cpf, Optional<ClienteIdentificador> ignorado);

  Cliente buscarPorCpf(Cpf cpf);
}

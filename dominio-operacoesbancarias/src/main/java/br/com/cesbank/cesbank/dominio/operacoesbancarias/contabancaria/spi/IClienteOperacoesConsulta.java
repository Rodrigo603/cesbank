package br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi;

import java.util.*;
import org.apache.commons.lang3.Validate;

public interface IClienteOperacoesConsulta {
  String clienteAutenticado();

  static String exigir(Optional<IClienteOperacoesConsulta> consulta) {
    return Validate.notBlank(
        Objects.requireNonNull(consulta)
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "Integração pendente: associação usuário/cliente de operações bancárias"))
            .clienteAutenticado(),
        "Cliente autenticado obrigatório");
  }
}

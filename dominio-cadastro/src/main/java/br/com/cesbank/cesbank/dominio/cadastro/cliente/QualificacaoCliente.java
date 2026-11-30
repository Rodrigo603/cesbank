package br.com.cesbank.cesbank.dominio.cadastro.cliente;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record QualificacaoCliente(String ocupacao, RendaInformada renda) implements IObjetoValor {
  public QualificacaoCliente {
    ocupacao = Validate.notBlank(ocupacao, "Ocupação obrigatória");
    Objects.requireNonNull(renda);
  }
}

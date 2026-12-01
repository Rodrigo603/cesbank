package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.FormatoArquivo;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record PedidoExtrato(
    String conta,
    Optional<LocalDate> inicio,
    Optional<LocalDate> fim,
    Set<String> tipos,
    Optional<NaturezaLancamento> natureza,
    FormatoArquivo formato)
    implements IObjetoValor {
  public PedidoExtrato {
    Validate.notBlank(conta, "Conta obrigatória");
    Objects.requireNonNull(inicio);
    Objects.requireNonNull(fim);
    tipos = Set.copyOf(tipos);
    Objects.requireNonNull(natureza);
    Objects.requireNonNull(formato);
  }

  public FiltroExtrato filtro(LocalDate hoje) {
    return new FiltroExtrato(PeriodoExtrato.de(inicio, fim, hoje), tipos, natureza);
  }
}

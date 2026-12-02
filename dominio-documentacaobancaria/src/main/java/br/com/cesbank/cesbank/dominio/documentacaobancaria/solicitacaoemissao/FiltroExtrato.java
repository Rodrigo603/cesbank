package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record FiltroExtrato(
    PeriodoExtrato periodo, Set<String> tipos, Optional<NaturezaLancamento> natureza)
    implements IObjetoValor {
  public FiltroExtrato {
    Objects.requireNonNull(periodo);
    tipos = Set.copyOf(tipos);
    Objects.requireNonNull(natureza);
    tipos.forEach(
        t -> {
          Validate.notBlank(t, "Tipo vazio");
          Validate.isTrue(t.length() <= 100, "Tipo excede 100 caracteres");
        });
  }

  public boolean aceita(LancamentoDocumento l) {
    Objects.requireNonNull(l);
    return periodo.contem(l.instante())
        && (tipos.isEmpty() || tipos.contains(l.tipo()))
        && (natureza.isEmpty() || natureza.orElseThrow() == l.natureza());
  }
}

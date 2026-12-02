package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public record AlteracaoLimites(
    TipoLimite limite,
    Dinheiro valorAnterior,
    Dinheiro valorSolicitado,
    LocalDateTime solicitadaEm,
    Optional<LocalDateTime> vigenciaEm,
    SituacaoAlteracaoLimites situacao,
    boolean confirmada)
    implements IObjetoValor {
  public AlteracaoLimites(TipoLimite limite, Dinheiro valorAnterior, Dinheiro valorSolicitado,
      LocalDateTime solicitadaEm, Optional<LocalDateTime> vigenciaEm,
      SituacaoAlteracaoLimites situacao) {
    this(limite, valorAnterior, valorSolicitado, solicitadaEm, vigenciaEm, situacao, false);
  }

  public AlteracaoLimites {
    Objects.requireNonNull(limite);
    Objects.requireNonNull(valorAnterior);
    Objects.requireNonNull(valorSolicitado);
    Objects.requireNonNull(solicitadaEm);
    Objects.requireNonNull(vigenciaEm);
    Objects.requireNonNull(situacao);
  }
}

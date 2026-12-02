package br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record ResultadoMovimentacao(
    SituacaoMovimentacao situacao, Optional<LancamentoContaIdentificador> lancamento)
    implements IObjetoValor {
  public ResultadoMovimentacao {
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(lancamento);
    Validate.isTrue(
        lancamento.isPresent() == (situacao == SituacaoMovimentacao.EFETIVADO),
        "Somente movimentação efetivada tem lançamento");
  }

  public static ResultadoMovimentacao efetivado(LancamentoContaIdentificador lancamento) {
    return new ResultadoMovimentacao(SituacaoMovimentacao.EFETIVADO, Optional.of(lancamento));
  }

  public static ResultadoMovimentacao recusado(SituacaoMovimentacao situacao) {
    return new ResultadoMovimentacao(situacao, Optional.empty());
  }
}

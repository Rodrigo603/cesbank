package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record ParcelaEmprestimo(
    int numero,
    LocalDate vencimento,
    BigDecimal valor,
    BigDecimal juros,
    BigDecimal amortizacao,
    SituacaoParcela situacao,
    Optional<String> operacao)
    implements IObjetoValor {
  public ParcelaEmprestimo {
    Objects.requireNonNull(vencimento);
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(operacao);
    Validate.isTrue(
        numero > 0 && valor.signum() > 0 && juros.signum() >= 0 && amortizacao.signum() >= 0,
        "Parcela inválida");
    Validate.isTrue(
        valor.compareTo(juros.add(amortizacao)) == 0, "Composição da parcela inconsistente");
    Validate.isTrue(
        (situacao == SituacaoParcela.PAGA || situacao == SituacaoParcela.ANTECIPADA)
            == operacao.isPresent(),
        "Liquidação sem operação ou operação sem liquidação");
    operacao.ifPresent(s -> Validate.notBlank(s, "Operação vazia"));
  }

  public boolean pendente() {
    return situacao == SituacaoParcela.PENDENTE || situacao == SituacaoParcela.EM_ATRASO;
  }

  public ParcelaEmprestimo comSituacao(SituacaoParcela nova, Optional<String> operacao) {
    return new ParcelaEmprestimo(numero, vencimento, valor, juros, amortizacao, nova, operacao);
  }
}

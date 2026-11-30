package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi;

import java.math.BigDecimal;
import java.util.*;
import org.apache.commons.lang3.Validate;

/**
 * Contrato consumidor F9. O provedor deve participar da transação do chamador. Débitos verificam
 * saldo e efetivam atomicamente; crédito/débito confirmado fora dessa transação não atende ao
 * contrato. A referência deduplica o efeito EFETIVADO. SALDO_INSUFICIENTE não reserva a referência:
 * admite nova tentativa, inclusive com encargos atualizados. Se já efetivada, responder a
 * confirmação original sem novo efeito. INDISPONIVEL não representa saldo insuficiente nem
 * confirmação financeira.
 */
public interface IOperacoesContaIntegracao {
  record Conta(
      String identificador, Set<String> titulares, boolean ativa, boolean mesmaInstituicao) {
    public Conta {
      Validate.notBlank(identificador, "Conta obrigatória");
      titulares = Set.copyOf(titulares);
      Validate.isTrue(!titulares.isEmpty(), "Titular obrigatório");
      titulares.forEach(t -> Validate.notBlank(t, "Titular inválido"));
    }
  }

  record Resultado(String situacao, String operacao) {
    public Resultado {
      Validate.isTrue(
          Set.of("EFETIVADO", "SALDO_INSUFICIENTE", "INDISPONIVEL")
              .contains(Objects.requireNonNull(situacao)),
          "Resultado inválido");
      Objects.requireNonNull(operacao);
      if (situacao.equals("EFETIVADO"))
        Validate.notBlank(operacao, "Confirmação financeira obrigatória");
    }
  }

  Conta consultarConta(String conta);

  Resultado creditar(String conta, BigDecimal valor, String referencia);

  Resultado debitar(String conta, BigDecimal valor, String referencia);
}

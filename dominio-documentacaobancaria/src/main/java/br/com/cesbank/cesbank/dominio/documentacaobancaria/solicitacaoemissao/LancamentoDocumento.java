package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

/** Retrato somente de leitura fornecido pelo módulo da operação original. */
public record LancamentoDocumento(
    String identificador,
    Instant instante,
    String tipo,
    NaturezaLancamento natureza,
    String descricao,
    String situacao,
    BigDecimal valor,
    Optional<ContraparteDocumento> contraparte,
    Optional<String> autenticacao)
    implements IObjetoValor {
  public LancamentoDocumento {
    Validate.notBlank(identificador, "Transação obrigatória");
    Objects.requireNonNull(instante);
    Validate.notBlank(tipo, "Tipo obrigatório");
    Objects.requireNonNull(natureza);
    Validate.notBlank(descricao, "Descrição obrigatória");
    Validate.notBlank(situacao, "Situação obrigatória");
    valor = Objects.requireNonNull(valor).setScale(2, RoundingMode.UNNECESSARY);
    Validate.isTrue(
        valor.signum() >= 0, "Valor deve ser não negativo; natureza define crédito/débito");
    Objects.requireNonNull(contraparte);
    Objects.requireNonNull(autenticacao).ifPresent(a -> Validate.notBlank(a, "Autenticação vazia"));
  }

  public LancamentoDocumento mascarado() {
    return new LancamentoDocumento(
        identificador,
        instante,
        tipo,
        natureza,
        descricao,
        situacao,
        valor,
        contraparte.map(ContraparteDocumento::mascarada),
        autenticacao);
  }
}

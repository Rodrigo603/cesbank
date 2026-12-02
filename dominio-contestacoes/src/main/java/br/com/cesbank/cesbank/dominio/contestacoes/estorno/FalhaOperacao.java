package br.com.cesbank.cesbank.dominio.contestacoes.estorno;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

import org.apache.commons.lang3.Validate;

/**
 * Operação que debitou a conta de origem e não confirmou o crédito no destino: a transação, a conta de
 * origem, o cliente, o valor e quando a falha foi identificada (F012, RN010).
 */
public record FalhaOperacao(String transacao, String contaOrigem, String cliente, BigDecimal valor,
		LocalDateTime identificadaEm) {
	public FalhaOperacao {
		Validate.notBlank(transacao, "Informe a transação que falhou");
		Validate.notBlank(contaOrigem, "Informe a conta de origem");
		Validate.notBlank(cliente, "Informe o cliente");
		Objects.requireNonNull(valor);
		Validate.isTrue(valor.signum() > 0, "O valor debitado deve ser positivo");
		Objects.requireNonNull(identificadaEm);
	}
}

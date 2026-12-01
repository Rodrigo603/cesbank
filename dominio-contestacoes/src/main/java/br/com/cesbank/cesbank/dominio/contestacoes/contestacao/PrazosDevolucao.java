package br.com.cesbank.cesbank.dominio.contestacoes.contestacao;

import java.time.LocalDateTime;
import java.util.Objects;

import org.apache.commons.lang3.Validate;

/** Até quando a devolução deve ser iniciada e efetivada (F012, RN009). */
public record PrazosDevolucao(LocalDateTime iniciarAte, LocalDateTime efetivarAte) {
	public PrazosDevolucao {
		Objects.requireNonNull(iniciarAte);
		Objects.requireNonNull(efetivarAte);
		Validate.isTrue(!efetivarAte.isBefore(iniciarAte), "A efetivação não pode ter prazo anterior ao início");
	}
}

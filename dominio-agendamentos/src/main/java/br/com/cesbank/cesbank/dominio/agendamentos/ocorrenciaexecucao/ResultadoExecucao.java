package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import java.util.*;
import org.apache.commons.lang3.Validate;

/** TEMPORARIO deve ser reconciliado pelo provedor com a mesma referência, sem duplicar débito. */
public record ResultadoExecucao(String resultado, String motivo, Optional<String> transacao)
    implements dev.sauloaraujo.d5.framework.dominio.IObjetoValor {
  public ResultadoExecucao {
    Objects.requireNonNull(resultado);
    Validate.notBlank(motivo, "Motivo obrigatório");
    Objects.requireNonNull(transacao);
    Validate.isTrue(
        Set.of("CONFIRMADO", "TEMPORARIO", "DEFINITIVO").contains(resultado), "Resultado inválido");
    Validate.isTrue(
        resultado.equals("CONFIRMADO") == transacao.isPresent(), "Confirmação exige transação");
    transacao.ifPresent(t -> Validate.notBlank(t, "Transação vazia"));
  }
}

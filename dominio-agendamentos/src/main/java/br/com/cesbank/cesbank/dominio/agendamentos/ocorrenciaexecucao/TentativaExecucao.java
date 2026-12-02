package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.time.Instant;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record TentativaExecucao(Instant instante, String motivo) implements IObjetoValor {
  public TentativaExecucao {
    Objects.requireNonNull(instante);
    Validate.notBlank(motivo, "Motivo obrigatório");
  }
}

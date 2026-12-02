package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record ResultadoRequisicaoChavePix(
    SituacaoRequisicaoChavePix situacao, Optional<String> vinculo, Optional<String> resultado)
    implements IObjetoValor {
  public ResultadoRequisicaoChavePix {
    Objects.requireNonNull(situacao);
    Objects.requireNonNull(vinculo);
    Objects.requireNonNull(resultado);
    if (situacao != SituacaoRequisicaoChavePix.EM_PROCESSAMENTO)
      Validate.isTrue(resultado.isPresent(), "Resultado final obrigatório");
  }
}
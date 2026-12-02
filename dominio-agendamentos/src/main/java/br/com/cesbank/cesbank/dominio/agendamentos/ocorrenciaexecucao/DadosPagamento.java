package br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao;

import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public record DadosPagamento(TipoPagamento tipo, String destino, BigDecimal valor)
    implements IObjetoValor {
  public DadosPagamento {
    Objects.requireNonNull(tipo);
    Validate.notBlank(destino, "Destino obrigatório");
    Validate.isTrue(destino.length() <= 500, "Destino excede 500 caracteres");
    Objects.requireNonNull(valor);
    valor = valor.setScale(2, RoundingMode.UNNECESSARY);
    Validate.isTrue(
        valor.signum() > 0 && valor.precision() <= 17,
        "Valor positivo com até 15 inteiros e 2 decimais");
  }
}

package br.com.cesbank.cesbank.dominio.credito.propostacredito.spi;

import java.math.BigDecimal;
import java.util.*;
import org.apache.commons.lang3.Validate;

public interface IDadosAnaliseCredito {
  record Dados(BigDecimal rendaMensal, BigDecimal mediaMovimentacao, List<String> restricoes) {
    public Dados {
      restricoes = List.copyOf(restricoes);
      Validate.isTrue(
          rendaMensal.signum() >= 0 && mediaMovimentacao.signum() >= 0, "Dado negativo");
    }
  }

  Dados consultar(String cliente);
}

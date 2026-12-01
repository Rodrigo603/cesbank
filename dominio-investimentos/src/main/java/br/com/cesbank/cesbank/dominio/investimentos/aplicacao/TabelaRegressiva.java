package br.com.cesbank.cesbank.dominio.investimentos.aplicacao;

import java.math.BigDecimal;
import org.apache.commons.lang3.Validate;

public final class TabelaRegressiva {
  private static final int[] IOF = {
    96, 93, 90, 86, 83, 80, 76, 73, 70, 66, 63, 60, 56, 53, 50, 46, 43, 40, 36, 33, 30, 26, 23, 20,
    16, 13, 10, 6, 3
  };
  public static final int DIAS_ISENCAO_IOF = 30;

  private TabelaRegressiva() {}

  public static BigDecimal aliquotaIr(long dias) {
    Validate.isTrue(dias >= 0, "Prazo negativo");
    if (dias <= 180) return new BigDecimal("22.5");
    if (dias <= 360) return new BigDecimal("20.0");
    if (dias <= 720) return new BigDecimal("17.5");
    return new BigDecimal("15.0");
  }

  public static BigDecimal aliquotaIof(long dias) {
    Validate.isTrue(dias >= 0, "Prazo negativo");
    if (dias >= DIAS_ISENCAO_IOF) return BigDecimal.ZERO;
    return BigDecimal.valueOf(IOF[(int) Math.max(dias, 1) - 1]);
  }
}

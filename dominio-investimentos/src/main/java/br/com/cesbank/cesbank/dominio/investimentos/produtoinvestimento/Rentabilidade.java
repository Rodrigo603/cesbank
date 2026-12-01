package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import dev.sauloaraujo.d5.framework.dominio.IObjetoValor;
import java.math.*;
import java.time.*;
import java.util.Objects;
import org.apache.commons.lang3.Validate;

public record Rentabilidade(TipoRentabilidade tipo, BigDecimal taxa) implements IObjetoValor {
  public static final int CASAS_TAXA = 4;
  public static final int DIAS_UTEIS_ANO = 252;
  public static final int DIAS_CORRIDOS_ANO = 365;
  public static final MathContext PRECISAO = MathContext.DECIMAL128;
  private static final BigDecimal CEM = BigDecimal.valueOf(100);
  private static final BigDecimal TAXA_MAXIMA = BigDecimal.valueOf(1000);
  private static final BigDecimal TOLERANCIA = new BigDecimal("1E-30");

  public Rentabilidade {
    Objects.requireNonNull(tipo);
    Objects.requireNonNull(taxa);
    Validate.isTrue(taxa.signum() > 0, "A taxa da rentabilidade deve ser positiva");
    Validate.isTrue(
        taxa.stripTrailingZeros().scale() <= CASAS_TAXA,
        "A taxa da rentabilidade admite no máximo quatro casas decimais");
    Validate.isTrue(taxa.compareTo(TAXA_MAXIMA) <= 0, "Taxa da rentabilidade fora do limite");
    taxa = taxa.setScale(CASAS_TAXA);
  }

  public static boolean isDiaUtil(LocalDate dia) {
    var semana = Objects.requireNonNull(dia).getDayOfWeek();
    return semana != DayOfWeek.SATURDAY && semana != DayOfWeek.SUNDAY;
  }

  public BigDecimal fatorDiario(LocalDate dia, IIndicadoresConsulta indicadores) {
    Objects.requireNonNull(dia);
    Objects.requireNonNull(indicadores);
    return switch (tipo) {
      case PREFIXADO -> raiz(BigDecimal.ONE.add(percentual(taxa)), DIAS_CORRIDOS_ANO);
      case POS_FIXADO_CDI ->
          isDiaUtil(dia)
              ? BigDecimal.ONE.add(
                  raiz(BigDecimal.ONE.add(percentual(indicadores.cdiAnual(dia))), DIAS_UTEIS_ANO)
                      .subtract(BigDecimal.ONE)
                      .multiply(percentual(taxa), PRECISAO))
              : BigDecimal.ONE;
      case HIBRIDO_IPCA ->
          raiz(
              BigDecimal.ONE
                  .add(percentual(indicadores.ipcaAnual(dia)))
                  .multiply(BigDecimal.ONE.add(percentual(taxa)), PRECISAO),
              DIAS_CORRIDOS_ANO);
    };
  }

  private static BigDecimal percentual(BigDecimal valor) {
    Objects.requireNonNull(valor);
    Validate.isTrue(valor.signum() >= 0, "Indicador negativo não suportado");
    return valor.divide(CEM, PRECISAO);
  }

  static BigDecimal raiz(BigDecimal valor, int indice) {
    Validate.isTrue(valor.signum() > 0, "Raiz de valor não positivo");
    Validate.isTrue(indice > 0, "Índice da raiz deve ser positivo");
    var n = BigDecimal.valueOf(indice);
    var anterior = BigDecimal.ONE.add(valor.subtract(BigDecimal.ONE).divide(n, PRECISAO));
    for (int i = 0; i < 200; i++) {
      var proximo =
          anterior
              .multiply(BigDecimal.valueOf(indice - 1L), PRECISAO)
              .add(valor.divide(anterior.pow(indice - 1, PRECISAO), PRECISAO))
              .divide(n, PRECISAO);
      if (proximo.subtract(anterior).abs().compareTo(TOLERANCIA) < 0) return proximo;
      anterior = proximo;
    }
    return anterior;
  }
}

package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public final class RentabilidadePrefixada implements EstrategiaRentabilidade {
  @Override
  public BigDecimal fatorDiario(BigDecimal taxa, LocalDate dia, IIndicadoresConsulta indicadores) {
    Objects.requireNonNull(dia);
    return Rentabilidade.raiz(
        BigDecimal.ONE.add(Rentabilidade.percentual(taxa)), Rentabilidade.DIAS_CORRIDOS_ANO);
  }
}

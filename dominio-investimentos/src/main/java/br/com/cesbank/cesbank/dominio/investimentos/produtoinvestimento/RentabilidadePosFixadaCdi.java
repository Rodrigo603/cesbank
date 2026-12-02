package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public final class RentabilidadePosFixadaCdi implements EstrategiaRentabilidade {
  @Override
  public BigDecimal fatorDiario(BigDecimal taxa, LocalDate dia, IIndicadoresConsulta indicadores) {
    Objects.requireNonNull(indicadores);
    if (!Rentabilidade.isDiaUtil(dia)) return BigDecimal.ONE;
    var cdiDiario =
        Rentabilidade.raiz(
                BigDecimal.ONE.add(Rentabilidade.percentual(indicadores.cdiAnual(dia))),
                Rentabilidade.DIAS_UTEIS_ANO)
            .subtract(BigDecimal.ONE);
    return BigDecimal.ONE.add(
        cdiDiario.multiply(Rentabilidade.percentual(taxa), Rentabilidade.PRECISAO));
  }
}

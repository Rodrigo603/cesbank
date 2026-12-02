package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public final class RentabilidadeHibridaIpca implements EstrategiaRentabilidade {
  @Override
  public BigDecimal fatorDiario(BigDecimal taxa, LocalDate dia, IIndicadoresConsulta indicadores) {
    Objects.requireNonNull(indicadores);
    var anual =
        BigDecimal.ONE
            .add(Rentabilidade.percentual(indicadores.ipcaAnual(dia)))
            .multiply(BigDecimal.ONE.add(Rentabilidade.percentual(taxa)), Rentabilidade.PRECISAO);
    return Rentabilidade.raiz(anual, Rentabilidade.DIAS_CORRIDOS_ANO);
  }
}

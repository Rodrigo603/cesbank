package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface EstrategiaRentabilidade {
  BigDecimal fatorDiario(BigDecimal taxa, LocalDate dia, IIndicadoresConsulta indicadores);
}

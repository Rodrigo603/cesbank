package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface IIndicadoresConsulta {
  BigDecimal cdiAnual(LocalDate dia);

  BigDecimal ipcaAnual(LocalDate dia);
}

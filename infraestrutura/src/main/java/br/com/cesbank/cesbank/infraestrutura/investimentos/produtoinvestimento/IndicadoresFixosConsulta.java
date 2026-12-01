package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class IndicadoresFixosConsulta implements IIndicadoresConsulta {
  public static final BigDecimal CDI_ANUAL = new BigDecimal("10.65");
  public static final BigDecimal IPCA_ANUAL = new BigDecimal("4.50");

  @Override
  public BigDecimal cdiAnual(LocalDate dia) {
    Objects.requireNonNull(dia);
    return CDI_ANUAL;
  }

  @Override
  public BigDecimal ipcaAnual(LocalDate dia) {
    Objects.requireNonNull(dia);
    return IPCA_ANUAL;
  }
}

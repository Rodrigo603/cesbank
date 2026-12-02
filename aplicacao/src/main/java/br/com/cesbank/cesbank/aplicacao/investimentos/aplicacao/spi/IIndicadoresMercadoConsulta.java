package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.PainelMercado;
import java.time.LocalDate;
import java.util.List;

public interface IIndicadoresMercadoConsulta {
  List<PainelMercado.Indicador> vigentes(LocalDate hoje);
}

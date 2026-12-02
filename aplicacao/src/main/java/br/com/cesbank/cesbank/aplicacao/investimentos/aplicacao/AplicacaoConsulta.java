package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi.IAplicacaoAplicacaoRepositorio.Ordenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class AplicacaoConsulta extends Consulta<Ordenacao> {
  private final Optional<String> cliente;

  public AplicacaoConsulta(
      Optional<Ordenacao> ordenacao,
      Optional<Boolean> descendente,
      Optional<Integer> indicePagina,
      Optional<Integer> tamanhoPagina) {
    super(
        ordenacao.or(() -> Optional.of(Ordenacao.DATA_APLICACAO)),
        descendente.or(() -> Optional.of(true)),
        indicePagina,
        tamanhoPagina.or(() -> Optional.of(20)));
    cliente = Optional.empty();
  }

  private AplicacaoConsulta(AplicacaoConsulta origem, String cliente) {
    super(
        origem.getOrdenacao(),
        Optional.of(origem.isDescendente()),
        Optional.of(origem.getIndicePagina()),
        Optional.of(origem.getTamanhoPagina()));
    this.cliente = Optional.of(Validate.notBlank(cliente, "Cliente obrigatório"));
  }

  public AplicacaoConsulta paraCliente(String cliente) {
    return new AplicacaoConsulta(this, cliente);
  }

  public String cliente() {
    return cliente.orElseThrow(() -> new IllegalStateException("Consulta sem cliente autenticado"));
  }
}

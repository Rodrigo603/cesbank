package br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.spi.ISolicitacaoEmissaoAplicacaoRepositorio.Ordenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class SolicitacaoEmissaoConsulta extends Consulta<Ordenacao> {
  private final Optional<String> cliente;

  public SolicitacaoEmissaoConsulta(
      Optional<Ordenacao> ordenacao,
      Optional<Boolean> descendente,
      Optional<Integer> indicePagina,
      Optional<Integer> tamanhoPagina) {
    super(
        ordenacao.or(() -> Optional.of(Ordenacao.IDENTIFICADOR)),
        descendente.or(() -> Optional.of(true)),
        indicePagina,
        tamanhoPagina.or(() -> Optional.of(20)));
    cliente = Optional.empty();
  }

  private SolicitacaoEmissaoConsulta(SolicitacaoEmissaoConsulta origem, String cliente) {
    super(
        origem.getOrdenacao(),
        Optional.of(origem.isDescendente()),
        Optional.of(origem.getIndicePagina()),
        Optional.of(origem.getTamanhoPagina()));
    this.cliente = Optional.of(Validate.notBlank(cliente, "Cliente obrigatório"));
  }

  public SolicitacaoEmissaoConsulta paraCliente(String cliente) {
    return new SolicitacaoEmissaoConsulta(this, cliente);
  }

  public String cliente() {
    return cliente.orElseThrow(() -> new IllegalStateException("Consulta sem cliente autenticado"));
  }
}

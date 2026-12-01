package br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.spi.ITransferenciaAplicacaoRepositorio.Ordenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class TransferenciaConsulta extends Consulta<Ordenacao> {
  private final Optional<String> cliente;

  public TransferenciaConsulta(
      Optional<Ordenacao> ordenacao,
      Optional<Boolean> descendente,
      Optional<Integer> indicePagina,
      Optional<Integer> tamanhoPagina) {
    super(
        ordenacao.or(() -> Optional.of(Ordenacao.CRIADA_EM)),
        descendente.or(() -> Optional.of(true)),
        indicePagina,
        tamanhoPagina.or(() -> Optional.of(20)));
    cliente = Optional.empty();
  }

  private TransferenciaConsulta(TransferenciaConsulta origem, String cliente) {
    super(
        origem.getOrdenacao(),
        Optional.of(origem.isDescendente()),
        Optional.of(origem.getIndicePagina()),
        Optional.of(origem.getTamanhoPagina()));
    this.cliente = Optional.of(Validate.notBlank(cliente, "Cliente obrigatório"));
  }

  public TransferenciaConsulta paraCliente(String cliente) {
    return new TransferenciaConsulta(this, cliente);
  }

  public String cliente() {
    return cliente.orElseThrow(() -> new IllegalStateException("Consulta sem cliente autenticado"));
  }
}

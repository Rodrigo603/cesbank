package br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.spi.IAgendamentoAplicacaoRepositorio.Ordenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;
import java.util.*;
import org.apache.commons.lang3.Validate;

/** O cliente é vinculado pelo serviço, nunca por parâmetro HTTP. */
public final class AgendamentoConsulta extends Consulta<Ordenacao> {
  private final Optional<String> cliente;

  public AgendamentoConsulta(
      Optional<Ordenacao> ordenacao,
      Optional<Boolean> descendente,
      Optional<Integer> indicePagina,
      Optional<Integer> tamanhoPagina) {
    super(
        ordenacao.isPresent() ? ordenacao : Optional.of(Ordenacao.IDENTIFICADOR),
        descendente.isPresent() ? descendente : Optional.of(true),
        indicePagina,
        tamanhoPagina.isPresent() ? tamanhoPagina : Optional.of(20));
    cliente = Optional.empty();
  }

  private AgendamentoConsulta(AgendamentoConsulta consulta, String cliente) {
    super(
        consulta.getOrdenacao(),
        Optional.of(consulta.isDescendente()),
        Optional.of(consulta.getIndicePagina()),
        Optional.of(consulta.getTamanhoPagina()));
    this.cliente = Optional.of(Validate.notBlank(cliente, "Cliente obrigatório"));
  }

  public AgendamentoConsulta paraCliente(String cliente) {
    return new AgendamentoConsulta(this, cliente);
  }

  public String cliente() {
    return cliente.orElseThrow(() -> new IllegalStateException("Consulta sem cliente autenticado"));
  }

  public static AgendamentoConsulta doCliente(String cliente, int pagina, int tamanho) {
    return new AgendamentoConsulta(
            Optional.empty(), Optional.empty(), Optional.of(pagina), Optional.of(tamanho))
        .paraCliente(cliente);
  }
}

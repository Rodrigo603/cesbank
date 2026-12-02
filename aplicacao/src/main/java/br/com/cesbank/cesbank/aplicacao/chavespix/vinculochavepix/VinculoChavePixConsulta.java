package br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.aplicacao.chavespix.vinculochavepix.spi.IVinculoChavePixAplicacaoRepositorio.Ordenacao;
import dev.sauloaraujo.d5.framework.aplicacao.impl.Consulta;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class VinculoChavePixConsulta extends Consulta<Ordenacao> {
  private final Optional<String> cliente;
  private final Optional<String> conta;
  private final Optional<String> situacao;

  public VinculoChavePixConsulta(
      Optional<String> conta,
      Optional<String> situacao,
      Optional<Ordenacao> ordenacao,
      Optional<Boolean> descendente,
      Optional<Integer> indicePagina,
      Optional<Integer> tamanhoPagina) {
    super(
        ordenacao.or(() -> Optional.of(Ordenacao.CRIADO_EM)),
        descendente.or(() -> Optional.of(true)),
        indicePagina,
        tamanhoPagina.or(() -> Optional.of(20)));
    this.cliente = Optional.empty();
    this.conta = Objects.requireNonNull(conta).map(v -> Validate.notBlank(v, "Conta obrigatória"));
    this.situacao = Objects.requireNonNull(situacao);
  }

  private VinculoChavePixConsulta(VinculoChavePixConsulta origem, String cliente) {
    super(
        origem.getOrdenacao(),
        Optional.of(origem.isDescendente()),
        Optional.of(origem.getIndicePagina()),
        Optional.of(origem.getTamanhoPagina()));
    this.cliente = Optional.of(Validate.notBlank(cliente, "Cliente obrigatório"));
    this.conta = origem.conta;
    this.situacao = origem.situacao;
  }

  public VinculoChavePixConsulta paraCliente(String cliente) {
    return new VinculoChavePixConsulta(this, cliente);
  }

  public String cliente() {
    return cliente.orElseThrow(() -> new IllegalStateException("Consulta sem cliente autenticado"));
  }

  public Optional<String> conta() { return conta; }
  public Optional<String> situacao() { return situacao; }
}
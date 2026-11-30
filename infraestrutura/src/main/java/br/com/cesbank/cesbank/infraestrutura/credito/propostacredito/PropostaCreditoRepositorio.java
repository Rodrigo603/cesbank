package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class PropostaCreditoRepositorio
    extends AgregadoRepositorioAbstrato<
        PropostaCreditoIdentificador, PropostaCredito, Long, PropostaCreditoJpa>
    implements IPropostaCreditoRepositorio {
  private final IPropostaCreditoRepositorioJpa jpa;

  public PropostaCreditoRepositorio(IPropostaCreditoRepositorioJpa jpa) {
    super(jpa, PropostaCreditoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected PropostaCreditoJpa paraJpa(PropostaCredito c) {
    Objects.requireNonNull(c);
    var e = PropostaCreditoJpa.de(c);
    c.getIdentificador()
        .ifPresent(
            id ->
                e.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return e;
  }

  @Override
  protected PropostaCredito paraAgregado(PropostaCreditoJpa e) {
    return Objects.requireNonNull(e).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(PropostaCreditoIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException e) {
      throw new AgregadoInexistenteExcecao("Identificador inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(PropostaCreditoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao e) {
      return false;
    }
  }

  @Override
  public void bloquearCliente(String cliente) {
    jpa.findFirstByClienteOrderByIdentificadorAsc(Objects.requireNonNull(cliente)).orElseThrow();
  }
}

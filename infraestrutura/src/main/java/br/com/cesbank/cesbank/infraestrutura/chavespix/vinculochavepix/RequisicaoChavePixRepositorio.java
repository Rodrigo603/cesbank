package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IRequisicaoChavePixRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.*;
import java.util.*;

public final class RequisicaoChavePixRepositorio
    extends AgregadoRepositorioAbstrato<
        RequisicaoChavePixIdentificador, RequisicaoChavePix, String, RequisicaoChavePixJpa>
    implements IRequisicaoChavePixRepositorio {
  private final IRequisicaoChavePixRepositorioJpa jpa;
  private final IRequisicaoChavePixBloqueioJpa bloqueios;
  private final EntityManager em;

  public RequisicaoChavePixRepositorio(
      IRequisicaoChavePixRepositorioJpa jpa,
      IRequisicaoChavePixBloqueioJpa bloqueios,
      EntityManager em) {
    super(jpa, "Requisição Pix inexistente: %s");
    this.jpa = Objects.requireNonNull(jpa);
    this.bloqueios = Objects.requireNonNull(bloqueios);
    this.em = Objects.requireNonNull(em);
  }

  @Override
  protected RequisicaoChavePixJpa paraJpa(RequisicaoChavePix requisicao) {
    var entidade = RequisicaoChavePixJpa.de(Objects.requireNonNull(requisicao));
    requisicao
        .getIdentificador()
      .ifPresent(
        id ->
          jpa.findById(id.toString())
            .ifPresent(existente -> entidade.definirVersao(existente.getVersao())));
    return entidade;
  }

  @Override
  protected RequisicaoChavePix paraAgregado(RequisicaoChavePixJpa entidade) {
    return Objects.requireNonNull(entidade).paraDominio();
  }

  @Override
  protected String paraIdentificadorJpa(RequisicaoChavePixIdentificador identificador) {
    return Objects.requireNonNull(identificador).toString();
  }

  @Override
  public boolean existePorIdentificador(RequisicaoChavePixIdentificador identificador) {
    return jpa.existsById(paraIdentificadorJpa(identificador));
  }

  @Override
  public void bloquearRequestId(String requestId) {
    var identificador = new RequisicaoChavePixIdentificador(requestId).toString();
    var bloqueio =
        bloqueios
            .findById(identificador)
            .orElseGet(
                () ->
                    bloqueios.saveAndFlush(
                        new RequisicaoChavePixBloqueioJpa(identificador)));
    bloqueios.buscarBloqueada(identificador).orElseThrow();
    em.refresh(bloqueio, LockModeType.PESSIMISTIC_WRITE);
  }

  @Override
  public void bloquear(RequisicaoChavePixIdentificador identificador) {
    jpa.buscarBloqueada(paraIdentificadorJpa(identificador))
        .orElseThrow(() -> new AgregadoInexistenteExcecao("Requisição Pix inexistente"));
  }
}
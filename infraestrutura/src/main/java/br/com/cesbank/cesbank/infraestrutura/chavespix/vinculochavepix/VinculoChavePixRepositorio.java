package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.IVinculoChavePixRepositorio;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.*;
import java.util.*;

public final class VinculoChavePixRepositorio
    extends AgregadoRepositorioAbstrato<
        VinculoChavePixIdentificador, VinculoChavePix, Long, VinculoChavePixJpa>
    implements IVinculoChavePixRepositorio {
  private final IVinculoChavePixRepositorioJpa jpa;
  private final IContaChavePixBloqueioJpa bloqueios;
  private final EntityManager em;

  public VinculoChavePixRepositorio(
      IVinculoChavePixRepositorioJpa jpa,
      IContaChavePixBloqueioJpa bloqueios,
      EntityManager em) {
    super(jpa, VinculoChavePixServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.bloqueios = Objects.requireNonNull(bloqueios);
    this.em = Objects.requireNonNull(em);
  }

  @Override
  protected VinculoChavePixJpa paraJpa(VinculoChavePix vinculo) {
    var entidade = VinculoChavePixJpa.de(Objects.requireNonNull(vinculo));
    vinculo
        .getIdentificador()
        .ifPresent(
            id ->
                entidade.definirVersao(
                    jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return entidade;
  }

  @Override
  protected VinculoChavePix paraAgregado(VinculoChavePixJpa entidade) {
    return Objects.requireNonNull(entidade).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(VinculoChavePixIdentificador identificador) {
    try {
      return Long.valueOf(Objects.requireNonNull(identificador).toString());
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao("Vínculo Pix inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(VinculoChavePixIdentificador identificador) {
    try {
      return super.existePorIdentificador(identificador);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public void bloquearPorConta(String conta) {
    Objects.requireNonNull(conta);
    var bloqueio =
        bloqueios
            .findById(conta)
            .orElseGet(() -> bloqueios.saveAndFlush(new ContaChavePixBloqueioJpa(conta)));
    bloqueios.buscarBloqueada(conta).orElseThrow();
    em.refresh(bloqueio, LockModeType.PESSIMISTIC_WRITE);
  }

  @Override
  public boolean existeVigentePorChave(ChavePix chave) {
    return jpa.existsByIdentidadeVigente(Objects.requireNonNull(chave).identidadeCanonica());
  }

  @Override
  public int contarAtivosPorConta(String conta) {
    return jpa.countByContaAndSituacao(
        Objects.requireNonNull(conta), SituacaoVinculoChavePix.ATIVA.name());
  }

  @Override
  public List<VinculoChavePix> daConta(String cliente, String conta) {
    return jpa.findByClienteAndContaOrderByCriadoEmDesc(
            Objects.requireNonNull(cliente), Objects.requireNonNull(conta))
        .stream()
        .map(this::paraAgregado)
        .toList();
  }
}
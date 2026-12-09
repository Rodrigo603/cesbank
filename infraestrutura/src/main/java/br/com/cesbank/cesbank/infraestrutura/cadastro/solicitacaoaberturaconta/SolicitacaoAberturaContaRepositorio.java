package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.*;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.util.*;

public final class SolicitacaoAberturaContaRepositorio
    extends AgregadoRepositorioAbstrato<
        SolicitacaoAberturaContaIdentificador,
        SolicitacaoAberturaConta,
        Long,
        SolicitacaoAberturaContaJpa>
    implements ISolicitacaoAberturaContaRepositorio {
  private final ISolicitacaoAberturaContaRepositorioJpa jpa;

  public SolicitacaoAberturaContaRepositorio(ISolicitacaoAberturaContaRepositorioJpa jpa) {
    super(jpa, SolicitacaoAberturaContaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected SolicitacaoAberturaContaJpa paraJpa(SolicitacaoAberturaConta c) {
    Objects.requireNonNull(c);
    var e = SolicitacaoAberturaContaJpa.de(c);
    c.getIdentificador()
        .ifPresent(id ->
            e.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return e;
  }

  @Override
  protected SolicitacaoAberturaConta paraAgregado(SolicitacaoAberturaContaJpa e) {
    return Objects.requireNonNull(e).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(SolicitacaoAberturaContaIdentificador id) {
    try {
      return Long.valueOf(Objects.requireNonNull(id).toString());
    } catch (NumberFormatException e) {
      throw new AgregadoInexistenteExcecao("Identificador inexistente");
    }
  }

  @Override
  public boolean existePorIdentificador(SolicitacaoAberturaContaIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao e) {
      return false;
    }
  }

  @Override
  public void bloquear(SolicitacaoAberturaContaIdentificador id) {
    jpa.bloquear(paraIdentificadorJpa(id)).orElseThrow();
  }

  @Override
  public java.util.List<SolicitacaoAberturaConta> doTitular(String cpf) {
    return jpa.doTitular(cpf).stream().map(SolicitacaoAberturaContaJpa::paraDominio).toList();
  }

  @Override
  public boolean existePorRequisicao(String requisicao) {
    return jpa.existsByRequisicao(Objects.requireNonNull(requisicao));
  }

  @Override
  public SolicitacaoAberturaConta buscarPorRequisicao(String requisicao) {
    return jpa.findByRequisicao(Objects.requireNonNull(requisicao)).orElseThrow().paraDominio();
  }
}

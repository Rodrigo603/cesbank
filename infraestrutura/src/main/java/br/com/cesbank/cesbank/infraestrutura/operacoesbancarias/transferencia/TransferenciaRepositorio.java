package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.spi.ITransferenciaRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import java.time.Instant;
import java.util.*;

public final class TransferenciaRepositorio
    extends AgregadoRepositorioAbstrato<
        IdentificadorPontaAPonta, Transferencia, String, TransferenciaJpa>
    implements ITransferenciaRepositorio {
  private static final Set<SituacaoTransacao> REALIZADAS =
      EnumSet.of(SituacaoTransacao.EFETIVADA, SituacaoTransacao.DEVOLVIDA);

  private final ITransferenciaRepositorioJpa jpa;
  private final IContaBancariaRepositorioJpa contas;

  public TransferenciaRepositorio(
      ITransferenciaRepositorioJpa jpa, IContaBancariaRepositorioJpa contas) {
    super(jpa, TransferenciaServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.contas = Objects.requireNonNull(contas);
  }

  private static Long conta(ContaBancariaIdentificador id) {
    return Long.valueOf(Objects.requireNonNull(id).toString());
  }

  @Override
  protected TransferenciaJpa paraJpa(Transferencia t) {
    Objects.requireNonNull(t);
    var j =
        TransferenciaJpa.de(
            t,
            contas.getReferenceById(conta(t.getContaOrigem())),
            contas.getReferenceById(conta(t.getContaDestino())));
    jpa.findById(paraIdentificadorJpa(t.getIdentificador().orElseThrow()))
        .ifPresent(existente -> j.definirVersao(existente.getVersao()));
    return j;
  }

  @Override
  protected Transferencia paraAgregado(TransferenciaJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected String paraIdentificadorJpa(IdentificadorPontaAPonta id) {
    return Objects.requireNonNull(id).toString();
  }

  @Override
  public boolean existePorIdRequisicao(IdRequisicao idRequisicao) {
    return jpa.existsByIdRequisicao(Objects.requireNonNull(idRequisicao).toString());
  }

  @Override
  public Transferencia buscarPorIdRequisicao(IdRequisicao idRequisicao) {
    return jpa.findByIdRequisicao(Objects.requireNonNull(idRequisicao).toString())
        .map(TransferenciaJpa::paraDominio)
        .orElseThrow(() -> new NoSuchElementException("Requisição não processada"));
  }

  @Override
  public Dinheiro somarTransferidoPorContaOrigem(
      ContaBancariaIdentificador id, Instant inicio, Instant fim) {
    Objects.requireNonNull(inicio);
    Objects.requireNonNull(fim);
    return new Dinheiro(jpa.somarTransferido(conta(id), inicio, fim, REALIZADAS), Dinheiro.REAL);
  }
}

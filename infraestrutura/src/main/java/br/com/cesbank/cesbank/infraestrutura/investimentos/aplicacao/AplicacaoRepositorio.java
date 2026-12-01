package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi.IAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.ProdutoInvestimentoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento.IProdutoInvestimentoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.IContaBancariaRepositorioJpa;
import dev.sauloaraujo.d5.framework.dominio.AgregadoInexistenteExcecao;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoRepositorioAbstrato;
import jakarta.persistence.*;
import java.util.*;

public final class AplicacaoRepositorio
    extends AgregadoRepositorioAbstrato<AplicacaoIdentificador, Aplicacao, Long, AplicacaoJpa>
    implements IAplicacaoRepositorio {
  private final IAplicacaoRepositorioJpa jpa;
  private final IContaBancariaRepositorioJpa contas;
  private final IProdutoInvestimentoRepositorioJpa produtos;
  private final EntityManager em;

  public AplicacaoRepositorio(
      IAplicacaoRepositorioJpa jpa,
      IContaBancariaRepositorioJpa contas,
      IProdutoInvestimentoRepositorioJpa produtos,
      EntityManager em) {
    super(jpa, AplicacaoServico.IDENTIFICADOR_INEXISTENTE_MODELO);
    this.jpa = Objects.requireNonNull(jpa);
    this.contas = Objects.requireNonNull(contas);
    this.produtos = Objects.requireNonNull(produtos);
    this.em = Objects.requireNonNull(em);
  }

  private static Long numero(Object id) {
    return Long.valueOf(Objects.requireNonNull(id).toString());
  }

  @Override
  protected AplicacaoJpa paraJpa(Aplicacao a) {
    Objects.requireNonNull(a);
    var j =
        AplicacaoJpa.de(
            a,
            contas.getReferenceById(numero(a.getConta())),
            produtos.getReferenceById(numero(a.getProduto())));
    a.getIdentificador()
        .ifPresent(
            id ->
                j.definirVersao(jpa.findById(paraIdentificadorJpa(id)).orElseThrow().getVersao()));
    return j;
  }

  @Override
  protected Aplicacao paraAgregado(AplicacaoJpa j) {
    return Objects.requireNonNull(j).paraDominio();
  }

  @Override
  protected Long paraIdentificadorJpa(AplicacaoIdentificador id) {
    try {
      return numero(id);
    } catch (NumberFormatException erro) {
      throw new AgregadoInexistenteExcecao(
          AplicacaoServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id));
    }
  }

  @Override
  public boolean existePorIdentificador(AplicacaoIdentificador id) {
    try {
      return super.existePorIdentificador(id);
    } catch (AgregadoInexistenteExcecao erro) {
      return false;
    }
  }

  @Override
  public void bloquear(AplicacaoIdentificador id) {
    var entidade =
        jpa.findById(paraIdentificadorJpa(id))
            .orElseThrow(
                () ->
                    new AgregadoInexistenteExcecao(
                        AplicacaoServico.IDENTIFICADOR_INEXISTENTE_MODELO.formatted(id)));
    em.refresh(entidade, LockModeType.PESSIMISTIC_WRITE);
  }

  @Override
  public boolean existePorProduto(ProdutoInvestimentoIdentificador produto) {
    return jpa.existePorProduto(numero(produto));
  }

  @Override
  public boolean existePosicaoAcao(
      ContaBancariaIdentificador conta, ProdutoInvestimentoIdentificador produto) {
    return !jpa.posicoesAcao(numero(conta), numero(produto)).isEmpty();
  }

  @Override
  public AplicacaoIdentificador identificarPosicaoAcao(
      ContaBancariaIdentificador conta, ProdutoInvestimentoIdentificador produto) {
    return jpa.posicoesAcao(numero(conta), numero(produto)).stream()
        .findFirst()
        .map(id -> new AplicacaoIdentificador(id.toString()))
        .orElseThrow(() -> new NoSuchElementException("Posição em ação inexistente"));
  }

  @Override
  public List<AplicacaoIdentificador> identificarRendaFixaAtivas() {
    return jpa.rendaFixaAtivas().stream()
        .map(id -> new AplicacaoIdentificador(id.toString()))
        .toList();
  }
}

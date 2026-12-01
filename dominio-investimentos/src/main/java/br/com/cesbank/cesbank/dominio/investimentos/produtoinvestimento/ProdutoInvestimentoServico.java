package br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.spi.IAplicacaoRepositorio;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IProdutoInvestimentoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.impl.*;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ProdutoInvestimentoServico
    extends AgregadoServicoAbstrato<
        ProdutoInvestimentoIdentificador,
        ProdutoInvestimento,
        AgregadoAutorizacoes<ProdutoInvestimento>> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO =
      "Produto de investimento inexistente: %s";
  public static final String NOME_EXISTENTE_MODELO =
      "Já existe produto de investimento com o nome %s";
  public static final String PRODUTO_COM_APLICACOES =
      "Produto com aplicações não pode ser excluído; torne-o indisponível";
  private final IProdutoInvestimentoRepositorio produtos;
  private final IAplicacaoRepositorio aplicacoes;

  public ProdutoInvestimentoServico(
      ISegurancaServico seguranca,
      IProdutoInvestimentoRepositorio produtos,
      IAplicacaoRepositorio aplicacoes) {
    super(
        seguranca,
        produtos,
        "Produto de investimento existente: %s",
        IDENTIFICADOR_INEXISTENTE_MODELO);
    this.produtos = Objects.requireNonNull(produtos);
    this.aplicacoes = Objects.requireNonNull(aplicacoes);
  }

  @Override
  public AgregadoAutorizacoes<ProdutoInvestimento> criarAutorizacoes(
      Optional<ProdutoInvestimentoIdentificador> id) {
    Objects.requireNonNull(id);
    boolean administrador =
        getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    boolean consulta =
        administrador || getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name());
    return new AgregadoAutorizacoes<>(administrador, consulta, administrador, administrador);
  }

  @Override
  protected void validarInclusaoAlteracao(ProdutoInvestimento produto) {
    validarInexistencia(
        (String nome) -> produtos.existePorNome(nome, produto.getIdentificador()),
        produto.getNome(),
        NOME_EXISTENTE_MODELO);
  }

  @Override
  protected void validarExclusao(ProdutoInvestimentoIdentificador id) {
    Validate.validState(!aplicacoes.existePorProduto(id), PRODUTO_COM_APLICACOES);
  }
}

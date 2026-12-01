package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.spi.IProdutoInvestimentoAplicacaoRepositorio;
import dev.sauloaraujo.d5.framework.infraestrutura.AgregadoAplicacaoRepositorioAbstrato;
import java.util.Objects;
import org.springframework.data.domain.*;

public final class ProdutoInvestimentoAplicacaoRepositorio
    extends AgregadoAplicacaoRepositorioAbstrato<
        ProdutoInvestimentoProjecao,
        IProdutoInvestimentoAplicacaoRepositorio.Ordenacao,
        ProdutoInvestimentoConsulta>
    implements IProdutoInvestimentoAplicacaoRepositorio {
  private final IProdutoInvestimentoRepositorioJpa jpa;

  public ProdutoInvestimentoAplicacaoRepositorio(IProdutoInvestimentoRepositorioJpa jpa) {
    this.jpa = Objects.requireNonNull(jpa);
  }

  @Override
  protected Page<ProdutoInvestimentoProjecao> pesquisar(
      ProdutoInvestimentoConsulta consulta, Pageable pageable) {
    return jpa.pesquisar(consulta.getDisponivel().orElse(null), pageable);
  }

  @Override
  protected String paraPropriedadeOrdenacao(Ordenacao ordenacao) {
    Objects.requireNonNull(ordenacao);
    return "nome";
  }
}

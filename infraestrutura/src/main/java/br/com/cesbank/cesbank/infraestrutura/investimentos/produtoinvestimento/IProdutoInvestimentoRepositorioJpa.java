package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.ProdutoInvestimentoProjecao;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface IProdutoInvestimentoRepositorioJpa
    extends JpaRepository<ProdutoInvestimentoJpa, Long> {
  @Query(
      "select count(p)>0 from ProdutoInvestimentoJpa p where lower(p.nome)=lower(:nome)"
          + " and (:ignorado is null or p.identificador<>:ignorado)")
  boolean existePorNome(String nome, @Nullable Long ignorado);

  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.investimentos.produtoinvestimento.ProdutoInvestimentoProjecao("
          + "p.identificador,p.nome,p.tipoAtivo,p.tipoRentabilidade,p.taxa,p.liquidez,p.carenciaDias,"
          + "p.aplicacaoMinima,p.moeda,p.codigoNegociacao,p.disponivel)"
          + " from ProdutoInvestimentoJpa p where (:disponivel is null or p.disponivel=:disponivel)")
  Page<ProdutoInvestimentoProjecao> pesquisar(@Nullable Boolean disponivel, Pageable pageable);
}

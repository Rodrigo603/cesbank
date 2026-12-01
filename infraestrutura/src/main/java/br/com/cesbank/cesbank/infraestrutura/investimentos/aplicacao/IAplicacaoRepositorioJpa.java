package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.*;
import java.util.List;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface IAplicacaoRepositorioJpa extends JpaRepository<AplicacaoJpa, Long> {
  @Query("select count(a)>0 from AplicacaoJpa a where a.produto.identificador=:produto")
  boolean existePorProduto(Long produto);

  @Query(
      "select a.identificador from AplicacaoJpa a where a.conta.identificador=:conta"
          + " and a.produto.identificador=:produto and a.tipoAtivo="
          + "br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.TipoAtivo.ACAO"
          + " and a.situacao<>"
          + "br.com.cesbank.cesbank.dominio.investimentos.aplicacao.SituacaoAplicacao.RESGATADA"
          + " order by a.identificador")
  List<Long> posicoesAcao(Long conta, Long produto);

  @Query(
      "select a.identificador from AplicacaoJpa a where a.tipoAtivo<>"
          + "br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.TipoAtivo.ACAO"
          + " and a.situacao<>"
          + "br.com.cesbank.cesbank.dominio.investimentos.aplicacao.SituacaoAplicacao.RESGATADA"
          + " order by a.identificador")
  List<Long> rendaFixaAtivas();

  @Query(
      "select new br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.AplicacaoProjecao("
          + "a.identificador,p.identificador,p.nome,a.tipoAtivo,a.dataAplicacao,a.situacao,"
          + "a.principal,a.fator,a.moeda,a.quantidade,a.precoMedio,a.codigoNegociacao)"
          + " from AplicacaoJpa a join a.produto p where a.cliente=:cliente")
  Page<AplicacaoProjecao> pesquisar(String cliente, Pageable pageable);

  @Query(
      "select new br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.LinhaPosicao("
          + "p.identificador,p.nome,a.tipoAtivo,p.codigoNegociacao,sum(a.principal),"
          + "sum(a.principal*a.fator),sum(a.quantidade),sum(a.quantidade*a.precoMedio))"
          + " from AplicacaoJpa a join a.produto p where a.cliente=:cliente and a.situacao<>"
          + "br.com.cesbank.cesbank.dominio.investimentos.aplicacao.SituacaoAplicacao.RESGATADA"
          + " group by p.identificador,p.nome,a.tipoAtivo,p.codigoNegociacao order by p.nome")
  List<LinhaPosicao> consolidarPorProduto(String cliente);
}

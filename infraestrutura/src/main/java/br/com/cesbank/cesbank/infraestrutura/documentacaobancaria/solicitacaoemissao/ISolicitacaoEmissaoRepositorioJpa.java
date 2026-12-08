package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.SolicitacaoEmissaoProjecao;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface ISolicitacaoEmissaoRepositorioJpa
    extends JpaRepository<SolicitacaoEmissaoJpa, Long> {
  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.documentacaobancaria.solicitacaoemissao.SolicitacaoEmissaoProjecao("
          + "s.identificador,s.protocolo,s.conta,s.tipo,s.formato,s.solicitado,s.expira,s.situacao,s.falha)"
          + " from SolicitacaoEmissaoJpa s where s.cliente=:cliente")
  Page<SolicitacaoEmissaoProjecao> pesquisar(String cliente, Pageable pageable);

  @Query(
      "select s.identificador from SolicitacaoEmissaoJpa s where s.situacao='GERADA' and"
          + " s.expira<=:instante order by s.identificador")
  List<Long> vencidas(Instant instante, Pageable pageable);
}

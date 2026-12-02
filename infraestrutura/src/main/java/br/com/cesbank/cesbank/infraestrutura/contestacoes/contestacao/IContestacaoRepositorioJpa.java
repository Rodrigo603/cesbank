package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.TipoObjetoContestado;

public interface IContestacaoRepositorioJpa extends JpaRepository<ContestacaoJpa, String> {
	/** O protocolo tem tamanho fixo, então o maior em texto é o último emitido no ano. */
	@Query("select max(c.protocolo) from ContestacaoJpa c where c.protocolo like :prefixo")
	@Nullable
	String buscarUltimoProtocolo(String prefixo);

	@Query("""
			select c
			  from ContestacaoJpa c
			 where c.objetoTipo = :tipo
			   and c.objetoReferencia = :referencia
			   and c.situacao <> br.com.cesbank.cesbank.dominio.contestacoes.contestacao.SituacaoContestacao.ENCERRADA
			""")
	Optional<ContestacaoJpa> buscarEmAberto(TipoObjetoContestado tipo, String referencia);

	/** Transferências efetivadas pelo cliente desde o instante, as mais recentes primeiro (F002). */
	@Query("""
			select new br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao.TransferenciaContestavelJpa(
			       t.identificador, t.criadaEm, t.valor, t.forma, t.cmpRecebedorNome)
			  from TransferenciaJpa t
			 where t.cliente = :cliente
			   and t.situacao = br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.SituacaoTransacao.EFETIVADA
			   and t.criadaEm >= :desde
			 order by t.criadaEm desc
			""")
	List<TransferenciaContestavelJpa> listarTransferenciasContestaveis(String cliente, Instant desde);

	/** Procedentes com a devolução ainda não efetivada (RN008 e RN009). */
	@Query("""
			select c
			  from ContestacaoJpa c
			 where c.devolucaoMotivo is not null
			   and c.devolucaoEfetivadaEm is null
			 order by c.protocolo
			""")
	List<ContestacaoJpa> pesquisarDevolucoesPendentes();

	@Query("""
			select c
			  from ContestacaoJpa c
			 where (:cliente is null or c.cliente = :cliente)
			""")
	Page<ContestacaoJpa> pesquisar(@Nullable String cliente, Pageable pageable);
}

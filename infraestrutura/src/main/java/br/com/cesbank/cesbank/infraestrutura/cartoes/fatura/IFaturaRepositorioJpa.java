package br.com.cesbank.cesbank.infraestrutura.cartoes.fatura;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface IFaturaRepositorioJpa extends JpaRepository<FaturaJpa, Long> {
	@Query("""
			select f
			  from FaturaJpa f
			 where f.cartaoCredito.identificador = :cartaoCredito
			   and f.situacao = br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura.ABERTA
			""")
	Optional<FaturaJpa> buscarAberta(String cartaoCredito);

	@Query("""
			select f
			  from FaturaJpa f
			 where f.cartaoCredito.identificador = :cartaoCredito
			   and f.ciclo = :ciclo
			""")
	Optional<FaturaJpa> buscarPorCiclo(String cartaoCredito, String ciclo);

	@Query("""
			select f
			  from FaturaJpa f
			 where f.cartaoCredito.identificador = :cartaoCredito
			   and f.situacao in (br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura.FECHADA,
			                      br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura.PAGA_PARCIALMENTE,
			                      br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura.EM_ATRASO)
			 order by f.ciclo
			""")
	List<FaturaJpa> pesquisarEmCobranca(String cartaoCredito);

	@Query("""
			select f
			  from FaturaJpa f
			 where f.cartaoCredito.identificador = :cartaoCredito
			   and f.situacao <> br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura.ABERTA
			 order by f.ciclo
			""")
	List<FaturaJpa> pesquisarFechadas(String cartaoCredito);

	@Query("""
			select f
			  from FaturaJpa f
			 where f.cartaoCredito.identificador = :cartaoCredito
			   and f.bloqueouCartao = true
			""")
	Optional<FaturaJpa> buscarQueBloqueouCartao(String cartaoCredito);

	@Query("""
			select coalesce(sum(f.saldoDevedor), 0)
			  from FaturaJpa f
			 where f.cartaoCredito.identificador = :cartaoCredito
			""")
	BigDecimal somarSaldoDevedor(String cartaoCredito);

	/** Só as faturas já disponíveis ao cliente, isto é, as que não estão mais abertas (RN012). */
	@Query("""
			select f
			  from FaturaJpa f
			  join f.cartaoCredito cc
			 where cc.titular = :titular
			   and (:cartaoCredito is null or cc.identificador = :cartaoCredito)
			   and f.situacao <> br.com.cesbank.cesbank.dominio.cartoes.fatura.SituacaoFatura.ABERTA
			""")
	Page<FaturaJpa> pesquisarDisponiveis(String titular, @Nullable String cartaoCredito, Pageable pageable);
}

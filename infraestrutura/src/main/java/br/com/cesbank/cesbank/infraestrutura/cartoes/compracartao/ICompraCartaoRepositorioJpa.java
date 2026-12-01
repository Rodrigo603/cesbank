package br.com.cesbank.cesbank.infraestrutura.cartoes.compracartao;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ICompraCartaoRepositorioJpa extends JpaRepository<CompraCartaoJpa, Long> {
	@Query("""
			select coalesce(sum(p.principal), 0)
			  from CompraCartaoJpa c
			  join c.parcelas p
			 where c.cartaoCredito.identificador = :cartaoCredito
			   and p.ciclo >= :ciclo
			   and p.antecipadaEm is null
			""")
	BigDecimal somarPrincipalAPartirDoCiclo(String cartaoCredito, String ciclo);

	@Query("""
			select distinct c
			  from CompraCartaoJpa c
			  join c.parcelas p
			 where c.cartaoCredito.identificador = :cartaoCredito
			   and p.ciclo = :ciclo
			   and p.antecipadaEm is null
			""")
	List<CompraCartaoJpa> pesquisarPorCiclo(String cartaoCredito, String ciclo);

	@Query("""
			select c
			  from CompraCartaoJpa c
			  join c.cartaoCredito cc
			 where cc.titular = :titular
			   and (:cartaoCredito is null or cc.identificador = :cartaoCredito)
			""")
	Page<CompraCartaoJpa> pesquisar(String titular, @Nullable String cartaoCredito, Pageable pageable);
}

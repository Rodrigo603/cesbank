package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ICartaoCreditoRepositorioJpa extends JpaRepository<CartaoCreditoJpa, String> {
	@Query("""
			select c.identificador
			  from CartaoCreditoJpa c
			 where c.titular = :titular
			 order by c.identificador
			""")
	List<String> listarPorTitular(String titular);

	@Query("select c.identificador from CartaoCreditoJpa c order by c.identificador")
	List<String> listarIdentificadores();
}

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

	/** Contas ativas do cliente na F002, a corrente primeiro e depois a mais antiga (RN008 e RN010). */
	@Query("""
			select c.identificador
			  from ContaBancariaJpa c
			 where c.cliente = :cliente and c.ativa = true
			 order by case when c.tipoConta = br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.TipoConta.CACC
			               then 0 else 1 end, c.identificador
			""")
	List<Long> listarContasAtivasDoCliente(String cliente);
}

package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.util.List;
import java.util.Optional;

import br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoResumo;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.CartaoCredito.Situacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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

	boolean existsByContaAndSituacaoNot(String conta, Situacao situacao);

	List<CartaoCreditoJpa> findByTitularOrderByValidadeDesc(String titular);

	@Query("""
			select new br.com.cesbank.cesbank.aplicacao.cartoes.cartaocredito.CartaoCreditoResumo(
			    c.identificador, c.conta, c.situacao, c.validade, c.limiteTotal)
			  from CartaoCreditoJpa c where c.titular = :titular
			""")
	Page<CartaoCreditoResumo> pesquisar(String titular, Pageable pagina);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from CartaoCreditoJpa c where c.identificador = :id")
	Optional<CartaoCreditoJpa> bloquear(String id);

	@Query("select c.identificador from CartaoCreditoJpa c where c.situacao = ATIVO and c.validade <= :ate")
	List<String> identificarParaRenovacao(String ate);

	/** Contas ativas do cliente na F002, a corrente primeiro e depois a mais antiga (RN008 e RN010). */
	@Query("""
			select c.identificador
			  from ContaBancariaJpa c
			 where (c.cliente = :cliente or exists (select t.cliente from c.titulares t where t.cliente=:cliente)) and c.ativa = true
			 order by case when c.tipoConta = br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.TipoConta.CACC
			               then 0 else 1 end, c.identificador
			""")
	List<Long> listarContasAtivasDoCliente(String cliente);
}

package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ICartaoCreditoRepositorioJpa extends JpaRepository<CartaoCreditoJpa, String> {
    boolean existsByContaComCartaoVigente(Long conta);

    List<CartaoCreditoJpa> findByTitularOrderByValidadeDesc(String titular);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CartaoCreditoJpa c where c.identificador = :id")
    Optional<CartaoCreditoJpa> bloquear(String id);

    @Query("select c.identificador from CartaoCreditoJpa c where c.situacao = ATIVO and c.validade <= :ate")
    List<String> identificarParaRenovacao(String ate);
}

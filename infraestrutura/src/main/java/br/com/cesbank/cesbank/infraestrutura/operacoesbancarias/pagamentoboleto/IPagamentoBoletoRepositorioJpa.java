package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IPagamentoBoletoRepositorioJpa extends JpaRepository<PagamentoBoletoJpa, Long> {
    @Override
    @EntityGraph(attributePaths = "boleto")
    Optional<PagamentoBoletoJpa> findById(Long chave);

    @EntityGraph(attributePaths = "boleto")
    Optional<PagamentoBoletoJpa> findByIdentificador(String identificador);

    @Query("select a.chave from PagamentoBoletoJpa a where a.identificador = :identificador")
    Optional<Long> buscarChave(@Param("identificador") String identificador);

    @Query("select p.identificador from PagamentoBoletoJpa p where p.boleto.identificador = :boleto")
    Optional<String> buscarIdentificadorPorBoleto(@Param("boleto") String boleto);
}

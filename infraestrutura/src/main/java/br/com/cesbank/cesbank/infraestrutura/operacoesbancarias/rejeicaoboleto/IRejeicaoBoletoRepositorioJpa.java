package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IRejeicaoBoletoRepositorioJpa extends JpaRepository<RejeicaoBoletoJpa, Long> {
    @Override
    @EntityGraph(attributePaths = "anexos")
    Optional<RejeicaoBoletoJpa> findById(Long chave);

    @EntityGraph(attributePaths = "anexos")
    Optional<RejeicaoBoletoJpa> findByIdentificador(String identificador);

    @Query("select a.chave from RejeicaoBoletoJpa a where a.identificador = :identificador")
    Optional<Long> buscarChave(@Param("identificador") String identificador);

}

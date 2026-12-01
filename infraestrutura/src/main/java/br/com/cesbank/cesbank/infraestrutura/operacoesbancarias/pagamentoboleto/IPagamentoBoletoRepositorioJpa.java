package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IPagamentoBoletoRepositorioJpa extends JpaRepository<PagamentoBoletoJpa, String> {
    @Query("select p.identificador from PagamentoBoletoJpa p where p.boleto.identificador = :boleto")
    Optional<String> buscarIdentificadorPorBoleto(@Param("boleto") String boleto);
}

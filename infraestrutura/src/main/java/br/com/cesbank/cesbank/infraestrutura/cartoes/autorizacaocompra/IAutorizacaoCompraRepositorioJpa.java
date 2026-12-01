package br.com.cesbank.cesbank.infraestrutura.cartoes.autorizacaocompra;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IAutorizacaoCompraRepositorioJpa extends JpaRepository<AutorizacaoCompraJpa, String> {
    List<AutorizacaoCompraJpa> findByCartaoIdentificadorOrderByIdentificadorAsc(String cartao);
}

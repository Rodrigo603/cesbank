package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaovirtual;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ICartaoVirtualRepositorioJpa extends JpaRepository<CartaoVirtualJpa, String> {
    List<CartaoVirtualJpa> findByCartaoIdentificadorOrderByIdentificadorAsc(String cartao);
}

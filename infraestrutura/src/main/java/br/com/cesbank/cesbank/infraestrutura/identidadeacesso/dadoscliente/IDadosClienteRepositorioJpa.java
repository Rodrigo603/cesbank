package br.com.cesbank.cesbank.infraestrutura.identidadeacesso.dadoscliente;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IDadosClienteRepositorioJpa extends JpaRepository<DadosClienteJpa, Long> { Optional<DadosClienteJpa> findByCliente(String cliente); }

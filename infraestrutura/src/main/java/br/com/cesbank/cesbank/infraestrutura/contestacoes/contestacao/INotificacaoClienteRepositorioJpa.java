package br.com.cesbank.cesbank.infraestrutura.contestacoes.contestacao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface INotificacaoClienteRepositorioJpa extends JpaRepository<NotificacaoClienteJpa, Long> {
	List<NotificacaoClienteJpa> findTop20ByClienteOrderByMomentoDescIdentificadorDesc(String cliente);
}

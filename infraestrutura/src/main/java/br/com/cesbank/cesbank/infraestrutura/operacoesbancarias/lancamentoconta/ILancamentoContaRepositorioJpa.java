package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ILancamentoContaRepositorioJpa extends JpaRepository<LancamentoContaJpa, Long> {}

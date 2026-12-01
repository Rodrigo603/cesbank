package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IRejeicaoBoletoRepositorioJpa extends JpaRepository<RejeicaoBoletoJpa, String> {
}

package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.ContaBancariaProjecao;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface IContaBancariaRepositorioJpa extends JpaRepository<ContaBancariaJpa, Long> {
  @Override
  @EntityGraph(attributePaths="titulares")
  Optional<ContaBancariaJpa> findById(Long id);

  @EntityGraph(attributePaths="titulares")
  Optional<ContaBancariaJpa> findByInstituicaoAndAgenciaAndNumero(
      String instituicao, String agencia, String numero);

  boolean existsByInstituicaoAndAgenciaAndNumero(
      String instituicao, String agencia, String numero);

  boolean existsByReferenciaAbertura(String referenciaAbertura);

  @EntityGraph(attributePaths="titulares")
  Optional<ContaBancariaJpa> findByReferenciaAbertura(String referenciaAbertura);

  @Query(
      "select new"
          + " br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.ContaBancariaProjecao("
          + "c.identificador,c.instituicao,c.agencia,c.numero,c.tipoConta,c.ativa,c.moeda,c.saldo,"
          + "c.bloqueado,c.limiteDiario,c.limitePorTransacao,c.limiteNoturno)"
          + " from ContaBancariaJpa c where c.cliente=:cliente or exists (select t.cliente from c.titulares t where t.cliente=:cliente)")
  Page<ContaBancariaProjecao> pesquisar(String cliente, Pageable pageable);

  @Query("select distinct c.titularDocumento from ContaBancariaJpa c where c.cliente=:cliente or exists (select t.cliente from c.titulares t where t.cliente=:cliente)")
  List<String> documentosTitular(String cliente);
}

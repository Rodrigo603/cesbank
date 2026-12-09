package br.com.cesbank.cesbank.infraestrutura.investimentos.caixinha;

import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface ICaixinhaRepositorioJpa extends JpaRepository<CaixinhaJpa, Long> {
  @Query("select c.identificador from CaixinhaJpa c where c.encerrada=false order by c.identificador")
  List<Long> ativas();

  @Query("select c.identificador from CaixinhaJpa c where c.cliente=:cliente order by c.encerrada, c.identificador")
  List<Long> porCliente(String cliente);

  @Query("select count(c) from CaixinhaJpa c where c.cliente=:cliente and c.encerrada=false")
  long contarAtivas(String cliente);
}

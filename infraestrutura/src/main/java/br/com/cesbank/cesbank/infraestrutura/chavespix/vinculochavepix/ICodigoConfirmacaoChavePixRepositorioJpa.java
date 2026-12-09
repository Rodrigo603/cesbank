package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ICodigoConfirmacaoChavePixRepositorioJpa extends JpaRepository<CodigoConfirmacaoChavePixJpa, Long> {
  List<CodigoConfirmacaoChavePixJpa> findByEncerradoFalse();
  Optional<CodigoConfirmacaoChavePixJpa> findByDesafioAndEncerradoFalse(String desafio);
}

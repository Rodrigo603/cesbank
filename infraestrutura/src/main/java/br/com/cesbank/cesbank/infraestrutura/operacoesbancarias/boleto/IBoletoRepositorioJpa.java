package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface IBoletoRepositorioJpa extends JpaRepository<BoletoJpa, String> {
    Optional<BoletoJpa> findByLinhaDigitavel(String linhaDigitavel);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BoletoJpa b where b.identificador = :identificador")
    Optional<BoletoJpa> bloquear(@Param("identificador") String identificador);
}

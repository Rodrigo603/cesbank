package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoProjecao;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface IBoletoRepositorioJpa extends JpaRepository<BoletoJpa, Long> {
    @Override
    @EntityGraph(attributePaths = "rejeicao")
    Optional<BoletoJpa> findById(Long chave);

    @EntityGraph(attributePaths = "rejeicao")
    Optional<BoletoJpa> findByIdentificador(String identificador);

    @Query("select a.chave from BoletoJpa a where a.identificador = :identificador")
    Optional<Long> buscarChave(@Param("identificador") String identificador);

    @EntityGraph(attributePaths = "rejeicao")
    Optional<BoletoJpa> findByLinhaDigitavel(String linhaDigitavel);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BoletoJpa b where b.identificador = :identificador")
    Optional<BoletoJpa> bloquear(@Param("identificador") String identificador);

    @Query("""
            select b.identificador from BoletoJpa b join b.rejeicao r
            where r.situacao = AGUARDANDO_RECURSO and r.prazoRecurso < :hoje
            """)
    List<String> comPrazoDeRecursoEncerrado(LocalDate hoje);
    @Query("""
            select new br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoProjecao(
                b.identificador, b.linhaDigitavel, b.beneficiario, b.valorNominal, b.vencimento,
                r.situacao, r.identificador)
            from BoletoJpa b left join b.rejeicao r
            where b.identificador in :vinculados and not exists (
                select p.chave from PagamentoBoletoJpa p where p.boleto = b
            )
            """)
    Page<BoletoProjecao> pesquisarVinculados(@Param("vinculados") List<String> vinculados, Pageable pagina);
}

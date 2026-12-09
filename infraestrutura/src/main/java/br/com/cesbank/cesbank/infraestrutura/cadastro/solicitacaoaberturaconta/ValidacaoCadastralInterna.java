package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IRevisaoCadastro;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.*;
import br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta.spi.IValidacaoCadastral;
import jakarta.persistence.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.commons.lang3.Validate;
import org.springframework.stereotype.Component;

/** Fonte acadêmica real: decisões humanas persistidas, vinculadas ao conteúdo examinado. */
@Component
@org.springframework.transaction.annotation.Transactional(readOnly = true)
public class ValidacaoCadastralInterna implements IValidacaoCadastral, IRevisaoCadastro {
  private final EntityManager em;

  public ValidacaoCadastralInterna(EntityManager em) {
    this.em = Objects.requireNonNull(em);
  }

  private Optional<RevisaoCadastroJpa> ultima(Cpf cpf) {
    return em
        .createQuery(
            "select r from RevisaoCadastroJpa r where r.cpf=:cpf order by r.instante desc,"
                + " r.solicitacao desc",
            RevisaoCadastroJpa.class)
        .setParameter("cpf", Objects.requireNonNull(cpf).toString())
        .setMaxResults(1)
        .getResultList()
        .stream()
        .findFirst();
  }

  private static String hash(DocumentoCadastral d) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      // Inclui metadados: não reutilizar a aprovação para outro número/CPF/validade.
      digest.update(
          (d.tipo() + "\n" + d.numero() + "\n" + d.cpf() + "\n" + d.validade() + "\n")
              .getBytes(StandardCharsets.UTF_8));
      return HexFormat.of()
          .formatHex(digest.digest(Base64.getDecoder().decode(d.conteudoBase64())));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 indisponível", e);
    }
  }

  @Override
  public boolean aguardaAnalise(Cpf cpf, List<DocumentoCadastral> documentos) {
    var revisao = ultima(cpf);
    return revisao.isEmpty()
        || !revisao
            .orElseThrow()
            .hashes()
            .equals(
                Objects.requireNonNull(documentos).stream()
                    .map(ValidacaoCadastralInterna::hash)
                    .collect(Collectors.toSet()));
  }

  @Override
  public boolean documentoCompativel(DocumentoCadastral documento, Cpf cpf) {
    var r =
        ultima(cpf)
            .orElseThrow(() ->
                new IllegalStateException("Integração pendente: revisão documental necessária"));
    return r.compativeis() && r.hashes().contains(hash(Objects.requireNonNull(documento)));
  }

  @Override
  public List<String> restricoes(Cpf cpf) {
    return ultima(cpf)
        .orElseThrow(
            () -> new IllegalStateException("Integração pendente: revisão cadastral necessária"))
        .restricoes();
  }

  @Override
  public List<Pendente> pendentes() {
    return em
        .createQuery(
            "select s from SolicitacaoAberturaContaJpa s where s.situacao=:situacao order by"
                + " s.identificador",
            SolicitacaoAberturaContaJpa.class)
        .setParameter("situacao", SituacaoSolicitacao.EM_ANALISE.name())
        .getResultList()
        .stream()
        .map(j -> {
          var s = j.paraDominio();
          return new Pendente(
              s.getIdentificador().orElseThrow().toString(),
              s.criarCliente().nomeExibido(),
              s.criarCliente().getCpf().toString(),
              s.getDocumentos());
        })
        .toList();
  }

  @Override
  @org.springframework.transaction.annotation.Transactional
  public void registrar(
      SolicitacaoAberturaContaIdentificador id,
      boolean compativeis,
      List<String> restricoes,
      String justificativa,
      String analista,
      Instant instante) {
    Validate.notBlank(justificativa, "Justifique a revisão documental e a consulta de restrições");
    Validate.notBlank(analista, "Analista obrigatório");
    Objects.requireNonNull(restricoes).forEach(r -> Validate.notBlank(r, "Restrição vazia"));
    var j =
        em.find(
            SolicitacaoAberturaContaJpa.class,
            Long.valueOf(Objects.requireNonNull(id).toString()),
            LockModeType.PESSIMISTIC_WRITE);
    if (j == null) throw new NoSuchElementException("Solicitação inexistente");
    var s = j.paraDominio();
    Validate.validState(s.getSituacao() == SituacaoSolicitacao.EM_ANALISE, "Solicitação encerrada");
    em.persist(
        new RevisaoCadastroJpa(
            j,
            s.criarCliente().getCpf().toString(),
            compativeis,
            justificativa,
            analista,
            Objects.requireNonNull(instante),
            s.getDocumentos().stream()
                .map(ValidacaoCadastralInterna::hash)
                .collect(Collectors.toSet()),
            restricoes));
    em.flush();
  }
}

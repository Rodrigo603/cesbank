package br.com.cesbank.cesbank.infraestrutura.cadastro.solicitacaoaberturaconta;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "RCA_REVISAO_CADASTRO")
public class RevisaoCadastroJpa {
  @Id
  @Column(name = "SAC_ID")
  private Long solicitacao;

  @OneToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "SAC_ID", insertable = false, updatable = false)
  private SolicitacaoAberturaContaJpa pedido;

  @NotNull
  @Column(name = "RCA_CPF")
  private String cpf;

  @Column(name = "RCA_COMPATIVEIS")
  private boolean compativeis;

  @NotNull
  @Column(name = "RCA_JUSTIFICATIVA", columnDefinition = "text")
  private String justificativa;

  @NotNull
  @Column(name = "RCA_ANALISTA")
  private String analista;

  @NotNull
  @Column(name = "RCA_INSTANTE")
  private Instant instante;

  @ElementCollection
  @CollectionTable(name = "RCD_DOCUMENTO_REVISADO", joinColumns = @JoinColumn(name = "SAC_ID"))
  @Column(name = "RCD_HASH")
  private Set<String> hashes = new HashSet<>();

  @ElementCollection
  @CollectionTable(name = "RCR_RESTRICAO", joinColumns = @JoinColumn(name = "SAC_ID"))
  @OrderColumn(name = "RCR_INDICE")
  @Column(name = "RCR_MOTIVO", columnDefinition = "text")
  private List<String> restricoes = new ArrayList<>();

  @SuppressWarnings("NullAway.Init")
  protected RevisaoCadastroJpa() {}

  RevisaoCadastroJpa(
      SolicitacaoAberturaContaJpa pedido,
      String cpf,
      boolean compativeis,
      String justificativa,
      String analista,
      Instant instante,
      Set<String> hashes,
      List<String> restricoes) {
    this.pedido = pedido;
    this.solicitacao = Objects.requireNonNull(pedido.getIdentificador());
    this.cpf = cpf;
    this.compativeis = compativeis;
    this.justificativa = justificativa;
    this.analista = analista;
    this.instante = instante;
    this.hashes.addAll(hashes);
    this.restricoes.addAll(restricoes);
  }

  boolean compativeis() {
    return compativeis;
  }

  Set<String> hashes() {
    return Set.copyOf(hashes);
  }

  List<String> restricoes() {
    return List.copyOf(restricoes);
  }
}

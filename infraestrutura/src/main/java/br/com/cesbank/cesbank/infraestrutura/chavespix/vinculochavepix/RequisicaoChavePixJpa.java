package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "RCP_REQUISICAO")
public class RequisicaoChavePixJpa implements IAgregadoJpa<RequisicaoChavePix> {
  @Id
  @Size(max = 36)
  @Column(name = "RCP_REQUEST_ID", length = 36)
  private String requestId;

  @NotNull
  @Size(max = 64)
  @Column(name = "RCP_ASSINATURA", length = 64, nullable = false)
  private String assinaturaPedido;

  @Version
  @Column(name = "RCP_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "RCP_CLIENTE", columnDefinition = "text", nullable = false)
  private String cliente;

  @NotNull
  @Column(name = "RCP_CONTA", columnDefinition = "text", nullable = false)
  private String conta;

  @NotNull
  @Column(name = "RCP_OPERACAO", length = 20, nullable = false)
  private String operacao;

  @NotNull
  @Column(name = "RCP_MOTIVO", length = 50, nullable = false)
  private String motivo;

  @NotNull
  @Column(name = "RCP_SITUACAO", length = 20, nullable = false)
  private String situacao;

  @NotNull
  @Column(name = "RCP_SOLICITADA_EM", nullable = false)
  private Instant solicitadaEm;

  @Column(name = "RCP_VINCULO", columnDefinition = "text")
  private @Nullable String vinculo;

  @Column(name = "RCP_RESULTADO", columnDefinition = "text")
  private @Nullable String resultado;

  @SuppressWarnings("NullAway.Init")
  protected RequisicaoChavePixJpa() {}

  public static RequisicaoChavePixJpa de(RequisicaoChavePix requisicao) {
    Objects.requireNonNull(requisicao);
    var jpa = new RequisicaoChavePixJpa();
    jpa.requestId = requisicao.getIdentificador().orElseThrow().toString();
    jpa.assinaturaPedido = requisicao.getAssinaturaPedido();
    jpa.cliente = requisicao.getCliente();
    jpa.conta = requisicao.getConta();
    jpa.operacao = requisicao.getOperacao().name();
    jpa.motivo = requisicao.getMotivo().name();
    jpa.situacao = requisicao.getSituacao().name();
    jpa.solicitadaEm = requisicao.getSolicitadaEm();
    jpa.vinculo = requisicao.getVinculo().orElse(null);
    jpa.resultado = requisicao.getResultado().orElse(null);
    return jpa;
  }

  @Override
  public RequisicaoChavePix paraDominio() {
    return new RequisicaoChavePix(
        new RequisicaoChavePixIdentificador(requestId),
        assinaturaPedido,
        cliente,
        conta,
        TipoOperacaoChavePix.valueOf(operacao),
        MotivoOperacaoChavePix.valueOf(motivo),
        solicitadaEm,
        SituacaoRequisicaoChavePix.valueOf(situacao),
        Optional.ofNullable(vinculo),
        Optional.ofNullable(resultado));
  }

  public String getRequestId() { return requestId; }
  public @Nullable Long getVersao() { return versao; }
  public void definirVersao(@Nullable Long versao) { this.versao = versao; }
}
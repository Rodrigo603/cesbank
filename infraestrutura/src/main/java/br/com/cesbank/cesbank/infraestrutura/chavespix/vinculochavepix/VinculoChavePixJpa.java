package br.com.cesbank.cesbank.infraestrutura.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.*;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "VCP_VINCULO",
    uniqueConstraints = @UniqueConstraint(columnNames = "VCP_IDENTIDADE_VIGENTE"))
public class VinculoChavePixJpa implements IAgregadoJpa<VinculoChavePix> {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "VCP_ID")
  private @Nullable Long identificador;

  @Version
  @Column(name = "VCP_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Column(name = "VCP_CLIENTE", columnDefinition = "text", nullable = false)
  private String cliente;

  @NotNull
  @Column(name = "VCP_CONTA", columnDefinition = "text", nullable = false)
  private String conta;

  @NotNull
  @Column(name = "VCP_TIPO_CHAVE", length = 20, nullable = false)
  private String tipoChave;

  @NotNull
  @Size(max = 500)
  @Column(name = "VCP_VALOR_CHAVE", length = 500, nullable = false)
  private String valorChave;

  @Column(name = "VCP_IDENTIDADE_VIGENTE", length = 530)
  private @Nullable String identidadeVigente;

  @NotNull
  @Column(name = "VCP_SITUACAO", length = 30, nullable = false)
  private String situacao;

  @NotNull
  @Column(name = "VCP_CRIADO_EM", nullable = false)
  private Instant criadoEm;

  @Column(name = "VCP_ATIVADO_EM")
  private @Nullable Instant ativadoEm;

  @Column(name = "VCP_EXCLUIDO_EM")
  private @Nullable Instant excluidoEm;

  @NotNull
  @Column(name = "VCP_MOTIVO_CADASTRO", length = 50, nullable = false)
  private String motivoCadastro;

  @Column(name = "VCP_MOTIVO_EXCLUSAO", length = 50)
  private @Nullable String motivoExclusao;

  @Column(name = "VCP_DESAFIO", columnDefinition = "text")
  private @Nullable String desafio;

  @Column(name = "VCP_DESAFIO_EXPIRA")
  private @Nullable Instant desafioExpira;

  @ElementCollection
  @CollectionTable(name = "VCA_AUDITORIA", joinColumns = @JoinColumn(name = "VCP_ID"))
  @OrderColumn(name = "VCA_INDICE")
  private List<AuditoriaDados> auditoria = new ArrayList<>();

  @SuppressWarnings("NullAway.Init")
  protected VinculoChavePixJpa() {}

  public static VinculoChavePixJpa de(VinculoChavePix vinculo) {
    Objects.requireNonNull(vinculo);
    var jpa = new VinculoChavePixJpa();
    jpa.identificador =
        vinculo.getIdentificador().map(id -> Long.valueOf(id.toString())).orElse(null);
    jpa.cliente = vinculo.getCliente();
    jpa.conta = vinculo.getConta();
    jpa.tipoChave = vinculo.getChave().tipo().name();
    jpa.valorChave = vinculo.getChave().valor();
    jpa.identidadeVigente =
        vinculo.getSituacao() == SituacaoVinculoChavePix.EXCLUIDA
            ? null
            : vinculo.getChave().identidadeCanonica();
    jpa.situacao = vinculo.getSituacao().name();
    jpa.criadoEm = vinculo.getCriadoEm();
    jpa.ativadoEm = vinculo.getAtivadoEm().orElse(null);
    jpa.excluidoEm = vinculo.getExcluidoEm().orElse(null);
    jpa.motivoCadastro = vinculo.getMotivoCadastro().name();
    jpa.motivoExclusao = vinculo.getMotivoExclusao().map(Enum::name).orElse(null);
    jpa.desafio = vinculo.getDesafio().map(DesafioConfirmacao::identificador).orElse(null);
    jpa.desafioExpira = vinculo.getDesafio().map(DesafioConfirmacao::expiraEm).orElse(null);
    jpa.auditoria = new ArrayList<>(vinculo.getAuditoria().stream().map(AuditoriaDados::de).toList());
    return jpa;
  }

  public VinculoChavePix paraDominio() {
    var desafioAtual =
        desafio == null || desafioExpira == null
            ? Optional.<DesafioConfirmacao>empty()
            : Optional.of(new DesafioConfirmacao(desafio, desafioExpira));
    return new VinculoChavePix(
        Optional.ofNullable(identificador).map(id -> new VinculoChavePixIdentificador(id.toString())),
        cliente,
        conta,
        new ChavePix(TipoChavePix.valueOf(tipoChave), valorChave),
        SituacaoVinculoChavePix.valueOf(situacao),
        criadoEm,
        Optional.ofNullable(ativadoEm),
        Optional.ofNullable(excluidoEm),
        MotivoOperacaoChavePix.valueOf(motivoCadastro),
        Optional.ofNullable(motivoExclusao).map(MotivoOperacaoChavePix::valueOf),
        desafioAtual,
        auditoria.stream().map(AuditoriaDados::paraDominio).toList());
  }

  public @Nullable Long getIdentificador() { return identificador; }
  public @Nullable Long getVersao() { return versao; }
  String getCliente() { return cliente; }
  String getConta() { return conta; }
  String getTipoChave() { return tipoChave; }
  String getValorChave() { return valorChave; }
  String getSituacao() { return situacao; }
  public void definirVersao(@Nullable Long versao) { this.versao = versao; }

  @Embeddable
  public static class AuditoriaDados {
    @NotNull
    @Column(name = "VCA_OPERACAO", length = 20, nullable = false)
    private String operacao;

    @NotNull
    @Column(name = "VCA_MOTIVO", length = 50, nullable = false)
    private String motivo;

    @NotNull
    @Column(name = "VCA_REQUEST_ID", length = 36, nullable = false)
    private String requestId;

    @NotNull
    @Column(name = "VCA_INSTANTE", nullable = false)
    private Instant instante;

    @SuppressWarnings("NullAway.Init")
    protected AuditoriaDados() {}

    private static AuditoriaDados de(AuditoriaChavePix auditoria) {
      var dados = new AuditoriaDados();
      dados.operacao = auditoria.operacao().name();
      dados.motivo = auditoria.motivo().name();
      dados.requestId = auditoria.requestId();
      dados.instante = auditoria.instante();
      return dados;
    }

    private AuditoriaChavePix paraDominio() {
      return new AuditoriaChavePix(
          TipoOperacaoChavePix.valueOf(operacao),
          MotivoOperacaoChavePix.valueOf(motivo),
          requestId,
          instante);
    }
  }
}

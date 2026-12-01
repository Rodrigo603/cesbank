package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class VinculoChavePix implements IAgregado<VinculoChavePixIdentificador> {
  public static final int LIMITE_PF = 5;
  public static final int LIMITE_PJ = 20;

  private final Optional<VinculoChavePixIdentificador> identificador;
  private final String cliente;
  private final String conta;
  private final ChavePix chave;
  private final Instant criadoEm;
  private final MotivoOperacaoChavePix motivoCadastro;
  private final List<AuditoriaChavePix> auditoria;
  private SituacaoVinculoChavePix situacao;
  private Optional<Instant> ativadoEm;
  private Optional<Instant> excluidoEm;
  private Optional<MotivoOperacaoChavePix> motivoExclusao;
  private Optional<DesafioConfirmacao> desafio;

  public VinculoChavePix(
      Optional<VinculoChavePixIdentificador> identificador,
      String cliente,
      String conta,
      ChavePix chave,
      SituacaoVinculoChavePix situacao,
      Instant criadoEm,
      Optional<Instant> ativadoEm,
      Optional<Instant> excluidoEm,
      MotivoOperacaoChavePix motivoCadastro,
      Optional<MotivoOperacaoChavePix> motivoExclusao,
      Optional<DesafioConfirmacao> desafio,
      List<AuditoriaChavePix> auditoria) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.conta = Validate.notBlank(conta, "Conta obrigatória");
    this.chave = Objects.requireNonNull(chave);
    this.situacao = Objects.requireNonNull(situacao);
    this.criadoEm = Objects.requireNonNull(criadoEm);
    this.ativadoEm = Objects.requireNonNull(ativadoEm);
    this.excluidoEm = Objects.requireNonNull(excluidoEm);
    this.motivoCadastro = Objects.requireNonNull(motivoCadastro);
    this.motivoExclusao = Objects.requireNonNull(motivoExclusao);
    this.desafio = Objects.requireNonNull(desafio);
    this.auditoria = new ArrayList<>(auditoria);
    validarEstado();
  }

  public static VinculoChavePix novo(
      String cliente,
      String conta,
      ChavePix chave,
      MotivoOperacaoChavePix motivo,
      Optional<DesafioConfirmacao> desafio,
      String requestId,
      Instant instante) {
    Objects.requireNonNull(chave);
    Objects.requireNonNull(desafio);
    boolean pendente = chave.exigeConfirmacaoPosse();
    Validate.isTrue(pendente == desafio.isPresent(), "Desafio incompatível com tipo de chave");
    var auditoria =
        List.of(new AuditoriaChavePix(TipoOperacaoChavePix.CADASTRO, motivo, requestId, instante));
    return new VinculoChavePix(
        Optional.empty(),
        cliente,
        conta,
        chave,
        pendente
            ? SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO
            : SituacaoVinculoChavePix.ATIVA,
        instante,
        pendente ? Optional.empty() : Optional.of(instante),
        Optional.empty(),
        motivo,
        Optional.empty(),
        desafio,
        auditoria);
  }

  public void confirmarPosse(Instant instante) {
    Objects.requireNonNull(instante);
    Validate.validState(
        situacao == SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO,
        "Vínculo não aguarda confirmação");
    Validate.validState(
        desafio.orElseThrow().expiraEm().isAfter(instante), "Desafio de confirmação expirado");
    situacao = SituacaoVinculoChavePix.ATIVA;
    ativadoEm = Optional.of(instante);
    desafio = Optional.empty();
    validarEstado();
  }

  public void atualizarDesafio(DesafioConfirmacao desafio) {
    Objects.requireNonNull(desafio);
    Validate.validState(
        situacao == SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO,
        "Vínculo não aguarda confirmação");
    this.desafio = Optional.of(desafio);
    validarEstado();
  }

  public void excluir(MotivoOperacaoChavePix motivo, String requestId, Instant instante) {
    Objects.requireNonNull(motivo);
    Objects.requireNonNull(instante);
    Validate.validState(situacao == SituacaoVinculoChavePix.ATIVA, "Chave não está ativa");
    situacao = SituacaoVinculoChavePix.EXCLUIDA;
    excluidoEm = Optional.of(instante);
    motivoExclusao = Optional.of(motivo);
    auditoria.add(
        new AuditoriaChavePix(TipoOperacaoChavePix.EXCLUSAO, motivo, requestId, instante));
  }

  private void validarEstado() {
    if (situacao == SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO) {
      Validate.isTrue(ativadoEm.isEmpty() && excluidoEm.isEmpty(), "Estado pendente inconsistente");
      Validate.isTrue(motivoExclusao.isEmpty(), "Estado pendente não pode ter motivo de exclusão");
      Validate.isTrue(desafio.isPresent(), "Desafio obrigatório para vínculo pendente");
    } else if (situacao == SituacaoVinculoChavePix.ATIVA) {
      Validate.isTrue(ativadoEm.isPresent(), "Data de ativação obrigatória");
      Validate.isTrue(excluidoEm.isEmpty() && motivoExclusao.isEmpty(), "Vínculo ativo inconsistente");
      Validate.isTrue(desafio.isEmpty(), "Vínculo ativo não pode manter desafio");
    } else {
      Validate.isTrue(ativadoEm.isPresent(), "Vínculo excluído deve ter sido ativado");
      Validate.isTrue(excluidoEm.isPresent() && motivoExclusao.isPresent(), "Dados de exclusão obrigatórios");
      Validate.isTrue(desafio.isEmpty(), "Vínculo excluído não pode manter desafio");
    }
    Validate.isTrue(!auditoria.isEmpty(), "Trilha de auditoria obrigatória");
  }

  public boolean podeReceber() {
    return situacao == SituacaoVinculoChavePix.ATIVA;
  }

  public Optional<VinculoChavePixIdentificador> getIdentificador() { return identificador; }
  public String getCliente() { return cliente; }
  public String getConta() { return conta; }
  public ChavePix getChave() { return chave; }
  public SituacaoVinculoChavePix getSituacao() { return situacao; }
  public Instant getCriadoEm() { return criadoEm; }
  public Optional<Instant> getAtivadoEm() { return ativadoEm; }
  public Optional<Instant> getExcluidoEm() { return excluidoEm; }
  public MotivoOperacaoChavePix getMotivoCadastro() { return motivoCadastro; }
  public Optional<MotivoOperacaoChavePix> getMotivoExclusao() { return motivoExclusao; }
  public Optional<DesafioConfirmacao> getDesafio() { return desafio; }
  public List<AuditoriaChavePix> getAuditoria() { return List.copyOf(auditoria); }
}
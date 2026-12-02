package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class SolicitacaoEmissao implements IAgregado<SolicitacaoEmissaoIdentificador> {
  private final Optional<SolicitacaoEmissaoIdentificador> identificador;
  private final String protocolo, cliente, conta;
  private final TipoEmissao tipo;
  private final FormatoArquivo formato;
  private final Optional<FiltroExtrato> filtro;
  private final Optional<String> transacao;
  private final Instant solicitadoEm, expiraEm;
  private SituacaoEmissao situacao;
  private Optional<ArquivoGeradoIdentificador> arquivo;
  private Optional<String> falha;

  public SolicitacaoEmissao(
      Optional<SolicitacaoEmissaoIdentificador> identificador,
      String protocolo,
      String cliente,
      String conta,
      TipoEmissao tipo,
      FormatoArquivo formato,
      Optional<FiltroExtrato> filtro,
      Optional<String> transacao,
      Instant solicitadoEm,
      Instant expiraEm,
      SituacaoEmissao situacao,
      Optional<ArquivoGeradoIdentificador> arquivo,
      Optional<String> falha) {
    this.identificador = Objects.requireNonNull(identificador);
    this.protocolo = UUID.fromString(Objects.requireNonNull(protocolo)).toString();
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.conta = Validate.notBlank(conta, "Conta obrigatória");
    this.tipo = Objects.requireNonNull(tipo);
    this.formato = Objects.requireNonNull(formato);
    this.filtro = Objects.requireNonNull(filtro);
    this.transacao = Objects.requireNonNull(transacao);
    transacao.ifPresent(t -> Validate.notBlank(t, "Transação vazia"));
    this.solicitadoEm = Objects.requireNonNull(solicitadoEm);
    this.expiraEm = Objects.requireNonNull(expiraEm);
    Validate.isTrue(expiraEm.isAfter(solicitadoEm), "Prazo deve ser positivo");
    this.situacao = Objects.requireNonNull(situacao);
    this.arquivo = Objects.requireNonNull(arquivo);
    this.falha = Objects.requireNonNull(falha);
    Validate.isTrue(
        (tipo == TipoEmissao.EXTRATO) == filtro.isPresent()
            && (tipo == TipoEmissao.SEGUNDA_VIA) == transacao.isPresent(),
        "Pedido inconsistente");
    Validate.isTrue(
        (situacao == SituacaoEmissao.GERADA || situacao == SituacaoEmissao.EXPIRADA)
            == arquivo.isPresent(),
        "Arquivo inconsistente com situação");
    Validate.isTrue(
        (situacao == SituacaoEmissao.FALHADA) == falha.isPresent(), "Motivo inconsistente");
    falha.ifPresent(m -> Validate.notBlank(m, "Motivo vazio"));
  }

  public static SolicitacaoEmissao nova(
      String cliente,
      String conta,
      TipoEmissao tipo,
      FormatoArquivo formato,
      Optional<FiltroExtrato> filtro,
      Optional<String> transacao,
      Instant instante,
      int prazoDias) {
    Validate.isTrue(prazoDias > 0, "Prazo positivo obrigatório");
    return new SolicitacaoEmissao(
        Optional.empty(),
        UUID.randomUUID().toString(),
        cliente,
        conta,
        tipo,
        formato,
        filtro,
        transacao,
        instante,
        Objects.requireNonNull(instante).plusSeconds(Math.multiplyExact(prazoDias, 86400L)),
        SituacaoEmissao.SOLICITADA,
        Optional.empty(),
        Optional.empty());
  }

  public void concluir(ArquivoGeradoIdentificador arquivo) {
    Objects.requireNonNull(arquivo);
    Validate.validState(situacao == SituacaoEmissao.SOLICITADA, "Solicitação já encerrada");
    this.arquivo = Optional.of(arquivo);
    situacao = SituacaoEmissao.GERADA;
  }

  public void falhar(String motivo) {
    Validate.notBlank(motivo, "Motivo obrigatório");
    Validate.validState(situacao == SituacaoEmissao.SOLICITADA, "Solicitação já encerrada");
    falha = Optional.of(motivo);
    situacao = SituacaoEmissao.FALHADA;
  }

  public boolean disponivel(Instant instante) {
    Objects.requireNonNull(instante);
    return situacao == SituacaoEmissao.GERADA && instante.isBefore(expiraEm);
  }

  public ArquivoGeradoIdentificador exigirArquivoDisponivel(Instant instante) {
    Objects.requireNonNull(instante);
    if (situacao == SituacaoEmissao.EXPIRADA || !instante.isBefore(expiraEm))
      throw new ArquivoExpiradoExcecao();
    Validate.validState(situacao == SituacaoEmissao.GERADA, "Arquivo não disponível");
    return arquivo.orElseThrow();
  }

  public void expirar(Instant instante) {
    Objects.requireNonNull(instante);
    Validate.validState(
        situacao == SituacaoEmissao.GERADA && !instante.isBefore(expiraEm), "Arquivo não venceu");
    situacao = SituacaoEmissao.EXPIRADA;
  }

  public Optional<SolicitacaoEmissaoIdentificador> getIdentificador() {
    return identificador;
  }

  public String getProtocolo() {
    return protocolo;
  }

  public String getCliente() {
    return cliente;
  }

  public String getConta() {
    return conta;
  }

  public TipoEmissao getTipo() {
    return tipo;
  }

  public FormatoArquivo getFormato() {
    return formato;
  }

  public Optional<FiltroExtrato> getFiltro() {
    return filtro;
  }

  public Optional<String> getTransacao() {
    return transacao;
  }

  public Instant getSolicitadoEm() {
    return solicitadoEm;
  }

  public Instant getExpiraEm() {
    return expiraEm;
  }

  public SituacaoEmissao getSituacao() {
    return situacao;
  }

  public Optional<ArquivoGeradoIdentificador> getArquivo() {
    return arquivo;
  }

  public Optional<String> getFalha() {
    return falha;
  }
}

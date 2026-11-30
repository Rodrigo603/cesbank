package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class SolicitacaoAberturaConta
    implements IAgregado<SolicitacaoAberturaContaIdentificador> {
  private final Optional<SolicitacaoAberturaContaIdentificador> identificador;
  private final String requisicao;
  // Retrato imutável dos dados submetidos; não é uma associação ao cliente aprovado.
  private final Cliente.DadosCadastrais dadosCadastrais;
  private final List<DocumentoCadastral> documentos;
  private final AceiteTermos aceite;
  private final TipoContaSolicitada tipoConta;
  private final SubtipoContaSolicitada subtipoConta;
  private SituacaoSolicitacao situacao;
  private Optional<DecisaoCadastro> decisao;
  private Optional<String> contaCriada;

  public SolicitacaoAberturaConta(
      Optional<SolicitacaoAberturaContaIdentificador> identificador,
      String requisicao,
      Cliente cliente,
      List<DocumentoCadastral> documentos,
      AceiteTermos aceite,
      TipoContaSolicitada tipoConta,
      SubtipoContaSolicitada subtipoConta,
      SituacaoSolicitacao situacao,
      Optional<DecisaoCadastro> decisao,
      Optional<String> contaCriada) {
    this.identificador = Objects.requireNonNull(identificador);
    this.requisicao = UUID.fromString(Objects.requireNonNull(requisicao)).toString();
    Validate.isTrue(UUID.fromString(requisicao).version() == 4, "Requisição deve ser UUID v4");
    this.dadosCadastrais = Objects.requireNonNull(cliente).getDadosCadastrais();
    this.documentos = List.copyOf(documentos);
    this.aceite = Objects.requireNonNull(aceite);
    this.tipoConta = Objects.requireNonNull(tipoConta);
    this.subtipoConta = Objects.requireNonNull(subtipoConta);
    this.situacao = Objects.requireNonNull(situacao);
    this.decisao = Objects.requireNonNull(decisao);
    this.contaCriada = Objects.requireNonNull(contaCriada);
    Validate.isTrue(
        (situacao == SituacaoSolicitacao.EM_ANALISE) == decisao.isEmpty(),
        "Decisão incompatível com situação");
    decisao.ifPresent(
        d ->
            Validate.isTrue(
                d.aprovada() == (situacao != SituacaoSolicitacao.RECUSADA),
                "Decisão inconsistente"));
    Validate.isTrue(
        (situacao == SituacaoSolicitacao.CONTA_CONFIRMADA) == contaCriada.isPresent(),
        "Conta incompatível com situação");
    contaCriada.ifPresent(c -> Validate.notBlank(c, "Conta obrigatória"));
  }

  public void decidir(DecisaoCadastro decisao) {
    Objects.requireNonNull(decisao);
    Validate.validState(
        situacao == SituacaoSolicitacao.EM_ANALISE,
        "Solicitação encerrada; crie uma nova solicitação");
    this.decisao = Optional.of(decisao);
    situacao = decisao.aprovada() ? SituacaoSolicitacao.APROVADA : SituacaoSolicitacao.RECUSADA;
  }

  public void confirmarConta(String conta) {
    Validate.notBlank(conta, "Conta obrigatória");
    Validate.validState(situacao == SituacaoSolicitacao.APROVADA, "Cadastro deve estar aprovado");
    contaCriada = Optional.of(conta);
    situacao = SituacaoSolicitacao.CONTA_CONFIRMADA;
  }

  public boolean mesmaEntrada(SolicitacaoAberturaConta outra) {
    Objects.requireNonNull(outra);
    return dadosCadastrais.cpf().equals(outra.dadosCadastrais.cpf())
        && dadosCadastrais.nomeCivil().equals(outra.dadosCadastrais.nomeCivil())
        && dadosCadastrais.nomeSocial().equals(outra.dadosCadastrais.nomeSocial())
        && dadosCadastrais.nascimento().equals(outra.dadosCadastrais.nascimento())
        && dadosCadastrais.endereco().equals(outra.dadosCadastrais.endereco())
        && dadosCadastrais.contatos().equals(outra.dadosCadastrais.contatos())
        && dadosCadastrais.qualificacao().equals(outra.dadosCadastrais.qualificacao())
        && documentos.equals(outra.documentos)
        && aceite.versaoTermos().equals(outra.aceite.versaoTermos())
        && aceite.versaoPrivacidade().equals(outra.aceite.versaoPrivacidade())
        && tipoConta == outra.tipoConta
        && subtipoConta == outra.subtipoConta;
  }

  @Override
  public Optional<SolicitacaoAberturaContaIdentificador> getIdentificador() {
    return identificador;
  }

  public String getRequisicao() {
    return requisicao;
  }

  public Cliente criarCliente() {
    return dadosCadastrais.criarCliente();
  }

  public Cliente.DadosCadastrais getDadosCadastrais() {
    return dadosCadastrais;
  }

  public List<DocumentoCadastral> getDocumentos() {
    return documentos;
  }

  public AceiteTermos getAceite() {
    return aceite;
  }

  public TipoContaSolicitada getTipoConta() {
    return tipoConta;
  }

  public SubtipoContaSolicitada getSubtipoConta() {
    return subtipoConta;
  }

  public SituacaoSolicitacao getSituacao() {
    return situacao;
  }

  public Optional<DecisaoCadastro> getDecisao() {
    return decisao;
  }

  public Optional<String> getContaCriada() {
    return contaCriada;
  }
}

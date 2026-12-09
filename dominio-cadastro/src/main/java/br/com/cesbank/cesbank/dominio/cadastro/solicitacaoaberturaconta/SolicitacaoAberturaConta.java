package br.com.cesbank.cesbank.dominio.cadastro.solicitacaoaberturaconta;

import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cliente;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class SolicitacaoAberturaConta
    implements IAgregado<SolicitacaoAberturaContaIdentificador> {
  private final Optional<SolicitacaoAberturaContaIdentificador> identificador;
  private final String requisicao;
  private final List<String> cpfsCotitulares;
  private final List<AceiteCotitular> aceitesCotitulares;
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
    this(
        identificador,
        requisicao,
        cliente,
        documentos,
        aceite,
        tipoConta,
        subtipoConta,
        situacao,
        decisao,
        contaCriada,
        List.of(),
        List.of());
  }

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
      Optional<String> contaCriada,
      List<String> cpfsCotitulares,
      List<AceiteCotitular> aceitesCotitulares) {
    this.cpfsCotitulares = List.copyOf(cpfsCotitulares);
    this.aceitesCotitulares = new ArrayList<>(aceitesCotitulares);
    cpfsCotitulares.forEach(br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf::new);
    Validate.isTrue(
        cpfsCotitulares.stream().distinct().count() == cpfsCotitulares.size(),
        "Cotitular repetido");
    Validate.isTrue(
        !cpfsCotitulares.contains(cliente.getCpf().toString()),
        "Solicitante não pode ser repetido como cotitular");
    Validate.isTrue(
        subtipoConta != SubtipoContaSolicitada.INDIVIDUAL || cpfsCotitulares.isEmpty(),
        "Conta individual não admite cotitulares");
    Validate.isTrue(
        aceitesCotitulares.stream().map(AceiteCotitular::cpf).distinct().count()
            == aceitesCotitulares.size(),
        "Aceite repetido");
    Validate.isTrue(
        aceitesCotitulares.stream()
            .allMatch(a ->
                a.cpf().equals(cliente.getCpf().toString()) || cpfsCotitulares.contains(a.cpf())),
        "Aceite de terceiro");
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
    decisao.ifPresent(d ->
        Validate.isTrue(
            d.aprovada() == (situacao != SituacaoSolicitacao.RECUSADA), "Decisão inconsistente"));
    Validate.isTrue(
        (situacao == SituacaoSolicitacao.CONTA_CONFIRMADA) == contaCriada.isPresent(),
        "Conta incompatível com situação");
    contaCriada.ifPresent(c -> Validate.notBlank(c, "Conta obrigatória"));
    Validate.isTrue(
        situacao != SituacaoSolicitacao.CONTA_CONFIRMADA || !conjunta() || todosAceitaram(),
        "Conta conjunta confirmada sem todos os aceites");
  }

  public void decidir(DecisaoCadastro decisao) {
    Objects.requireNonNull(decisao);
    Validate.validState(
        situacao == SituacaoSolicitacao.EM_ANALISE,
        "Solicitação encerrada; crie uma nova solicitação");
    this.decisao = Optional.of(decisao);
    situacao = decisao.aprovada() ? SituacaoSolicitacao.APROVADA : SituacaoSolicitacao.RECUSADA;
  }

  public List<String> getCpfsCotitulares() {
    return cpfsCotitulares;
  }

  public List<AceiteCotitular> getAceitesCotitulares() {
    return List.copyOf(aceitesCotitulares);
  }

  public boolean conjunta() {
    return subtipoConta != SubtipoContaSolicitada.INDIVIDUAL;
  }

  public Set<String> cpfsTitulares() {
    var cpfs = new HashSet<>(cpfsCotitulares);
    cpfs.add(dadosCadastrais.cpf().toString());
    return Set.copyOf(cpfs);
  }

  public boolean todosAceitaram() {
    return conjunta()
        && !cpfsCotitulares.isEmpty()
        && aceitesCotitulares.size() == cpfsTitulares().size();
  }

  public void aceitarCotitular(AceiteCotitular aceite) {
    Objects.requireNonNull(aceite);
    if (!cpfsTitulares().contains(aceite.cpf()))
      throw new SecurityException("Solicitação não pertence ao titular");
    Validate.isTrue(
        this.aceite.versaoTermos().equals(aceite.versaoTermos())
            && this.aceite.versaoPrivacidade().equals(aceite.versaoPrivacidade()),
        "Versões dos termos divergentes");
    Validate.validState(
        conjunta()
            && (situacao == SituacaoSolicitacao.APROVADA
                || situacao == SituacaoSolicitacao.CONTA_CONFIRMADA),
        "Aguarde a aprovação do cadastro");
    if (aceitesCotitulares.stream().noneMatch(a -> a.cpf().equals(aceite.cpf())))
      aceitesCotitulares.add(aceite);
  }

  public void confirmarConta(String conta) {
    Validate.notBlank(conta, "Conta obrigatória");
    Validate.validState(situacao == SituacaoSolicitacao.APROVADA, "Cadastro deve estar aprovado");
    Validate.validState(
        !conjunta() || todosAceitaram(), "Aguarde todos os aceites dos cotitulares");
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
        && subtipoConta == outra.subtipoConta
        && cpfsCotitulares.equals(outra.cpfsCotitulares);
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

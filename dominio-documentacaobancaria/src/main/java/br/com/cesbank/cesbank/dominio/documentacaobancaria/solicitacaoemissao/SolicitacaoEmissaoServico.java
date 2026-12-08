package br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.arquivogerado.spi.IArquivoGeradoRepositorio;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
import org.apache.commons.lang3.Validate;

public final class SolicitacaoEmissaoServico
    extends AgregadoServicoAbstrato<
        SolicitacaoEmissaoIdentificador, SolicitacaoEmissao, SolicitacaoEmissaoAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Solicitação inexistente: %s";
  private final ISolicitacaoEmissaoRepositorio solicitacoes;
  private final IArquivoGeradoRepositorio arquivos;
  private final Optional<IClienteDocumentoConsulta> identidade;
  private final Optional<IContaDocumentoConsulta> contas;
  private final Optional<ITransacoesDocumentoConsulta> transacoes;
  private final Optional<IEmissorArquivo> emissor;

  public SolicitacaoEmissaoServico(
      ISegurancaServico seguranca,
      ISolicitacaoEmissaoRepositorio solicitacoes,
      IArquivoGeradoRepositorio arquivos,
      Optional<IClienteDocumentoConsulta> identidade,
      Optional<IContaDocumentoConsulta> contas,
      Optional<ITransacoesDocumentoConsulta> transacoes,
      Optional<IEmissorArquivo> emissor) {
    super(seguranca, solicitacoes, "Solicitação existente: %s", IDENTIFICADOR_INEXISTENTE_MODELO);
    this.solicitacoes = Objects.requireNonNull(solicitacoes);
    this.arquivos = Objects.requireNonNull(arquivos);
    this.identidade = Objects.requireNonNull(identidade);
    this.contas = Objects.requireNonNull(contas);
    this.transacoes = Objects.requireNonNull(transacoes);
    this.emissor = Objects.requireNonNull(emissor);
  }

  public String clienteAutenticado() {
    return Validate.notBlank(
        identidade
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "Integração pendente: associação usuário/cliente de documentos"))
            .clienteAutenticado(),
        "Cliente obrigatório");
  }

  private ITransacoesDocumentoConsulta transacoes() {
    return transacoes.orElseThrow(
        () -> new IllegalStateException("Integração pendente: lançamentos e comprovantes"));
  }

  private IEmissorArquivo emissor() {
    return emissor.orElseThrow(
        () -> new IllegalStateException("Integração pendente: emissor de arquivos"));
  }

  private ContaDocumento contaPropria(String cliente, String conta) {
    Validate.notBlank(conta, "Conta obrigatória");
    var dados =
        contas
            .orElseThrow(() -> new IllegalStateException("Integração pendente: conta própria"))
            .propria(cliente, conta);
    Validate.validState(
        Objects.requireNonNull(dados).identificador().equals(conta),
        "Conta retornada diverge da solicitada");
    return dados;
  }

  @Override
  public SolicitacaoEmissaoAutorizacoes criarAutorizacoes(
      Optional<SolicitacaoEmissaoIdentificador> id) {
    Objects.requireNonNull(id);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido
        && id.isPresent()
        && !solicitacoes
            .buscarPorIdentificador(id.orElseThrow())
            .getCliente()
            .equals(clienteAutenticado()))
      throw new NoSuchElementException("Solicitação inexistente");
    return new SolicitacaoEmissaoAutorizacoes(permitido);
  }

  public Set<String> tiposDisponiveis() {
    validarAutorizacao(Optional.empty(), SolicitacaoEmissaoAutorizacoes::getExportar);
    clienteAutenticado();
    return Set.copyOf(transacoes().tiposDisponiveis());
  }

  private FiltroExtrato filtro(PedidoExtrato pedido, Instant instante) {
    var filtro = pedido.filtro(instante.atZone(PeriodoExtrato.FUSO).toLocalDate());
    Validate.isTrue(
        tiposDisponiveis().containsAll(filtro.tipos()), "Tipo de transação não disponível");
    return filtro;
  }

  private List<LancamentoDocumento> lancamentos(
      String cliente, String conta, FiltroExtrato filtro) {
    return transacoes().extrato(cliente, conta, filtro).stream()
        .filter(filtro::aceita)
        .sorted(
            Comparator.comparing(LancamentoDocumento::instante)
                .thenComparing(LancamentoDocumento::identificador))
        .map(LancamentoDocumento::mascarado)
        .toList();
  }

  public DocumentoParaEmissao visualizarExtrato(PedidoExtrato pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.empty(), SolicitacaoEmissaoAutorizacoes::getExportar);
    var filtro = filtro(pedido, instante);
    var cliente = clienteAutenticado();
    var conta = contaPropria(cliente, pedido.conta());
    return new DocumentoParaEmissao(
        "PRÉVIA",
        TipoEmissao.EXTRATO,
        instante,
        conta,
        Optional.of(filtro),
        lancamentos(cliente, pedido.conta(), filtro));
  }

  public SolicitacaoEmissao exportar(PedidoExtrato pedido, Instant instante, int prazoDias) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    Validate.isTrue(prazoDias > 0, "Prazo positivo obrigatório");

    validarAutorizacao(Optional.empty(), SolicitacaoEmissaoAutorizacoes::getExportar);
    var filtro = filtro(pedido, instante);
    var cliente = clienteAutenticado();
    var conta = contaPropria(cliente, pedido.conta());
    emissor();

    var solicitacao =
        solicitacoes.incluir(
            SolicitacaoEmissao.nova(
                cliente,
                pedido.conta(),
                TipoEmissao.EXTRATO,
                pedido.formato(),
                Optional.of(filtro),
                Optional.empty(),
                instante,
                prazoDias));

    return gerar(
        solicitacao,
        () ->
            new DocumentoParaEmissao(
                solicitacao.getProtocolo(),
                TipoEmissao.EXTRATO,
                instante,
                conta,
                Optional.of(filtro),
                lancamentos(cliente, pedido.conta(), filtro)));
  }

  public SolicitacaoEmissao segundaVia(PedidoSegundaVia pedido, Instant instante, int prazoDias) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    Validate.isTrue(prazoDias > 0, "Prazo positivo obrigatório");

    validarAutorizacao(Optional.empty(), SolicitacaoEmissaoAutorizacoes::getSegundaVia);
    var cliente = clienteAutenticado();
    contaPropria(cliente, pedido.conta());
    transacoes();
    emissor();

    var solicitacao =
        solicitacoes.incluir(
            SolicitacaoEmissao.nova(
                cliente,
                pedido.conta(),
                TipoEmissao.SEGUNDA_VIA,
                pedido.formato(),
                Optional.empty(),
                Optional.of(pedido.transacao()),
                instante,
                prazoDias));

    return gerar(
        solicitacao,
        () -> {
          var original = transacoes().comprovante(cliente, pedido.conta(), pedido.transacao());
          Validate.validState(
              original.conta().identificador().equals(pedido.conta())
                  && original.operacao().identificador().equals(pedido.transacao()),
              "Operação retornada diverge do pedido");
          return new DocumentoParaEmissao(
              solicitacao.getProtocolo(),
              TipoEmissao.SEGUNDA_VIA,
              instante,
              original.conta(),
              Optional.empty(),
              List.of(original.operacao().mascarado()));
        });
  }

  private SolicitacaoEmissao gerar(
      SolicitacaoEmissao solicitacao, Supplier<DocumentoParaEmissao> consultar) {
    ArquivoGerado novo;
    try {
      novo = Objects.requireNonNull(emissor().gerar(consultar.get(), solicitacao.getFormato()));
      Validate.validState(
          novo.getFormato() == solicitacao.getFormato()
              && novo.getIdentificador().isEmpty()
              && !novo.isDescartado(),
          "Arquivo gerado inconsistente");
    } catch (RuntimeException erro) {
      // Não guardar mensagem externa que possa conter dados pessoais ou detalhes internos.
      solicitacao.falhar(
          "Não foi possível gerar o documento. Faça uma nova solicitação ou tente após restabelecer"
              + " a integração.");
      solicitacoes.alterar(solicitacao);
      return solicitacao;
    }

    // Erros de persistência não são convertidos em sucesso: a transação deve ser revertida.
    var salvo = arquivos.incluir(novo);
    solicitacao.concluir(salvo.getIdentificador().orElseThrow());
    solicitacoes.alterar(solicitacao);

    return solicitacao;
  }

  public ArquivoGerado baixar(SolicitacaoEmissaoIdentificador id, Instant instante) {
    Objects.requireNonNull(instante);
    var solicitacao = buscar(id);
    validarAutorizacao(Optional.of(id), SolicitacaoEmissaoAutorizacoes::getBaixar);
    var arquivo = arquivos.buscarPorIdentificador(solicitacao.exigirArquivoDisponivel(instante));
    Validate.validState(!arquivo.isDescartado(), "Conteúdo descartado");
    return arquivo;
  }

  /** Rotina interna em transação; não exposta ao cliente nem dependente de provedores externos. */
  public void descartarExpirados(Instant instante) {
    Objects.requireNonNull(instante);

    for (var id : solicitacoes.vencidas(instante, 100)) {
      solicitacoes.bloquear(id);
      var s = solicitacoes.buscarPorIdentificador(id);
      if (s.getSituacao() != SituacaoEmissao.GERADA || instante.isBefore(s.getExpiraEm())) continue;

      var arquivo = arquivos.buscarPorIdentificador(s.getArquivo().orElseThrow());
      arquivo.descartar();
      arquivos.alterar(arquivo);
      s.expirar(instante);
      solicitacoes.alterar(s);
    }
  }
}

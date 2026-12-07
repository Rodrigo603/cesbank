package br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix;

import br.com.cesbank.cesbank.dominio.Autorizacao;
import br.com.cesbank.cesbank.dominio.chavespix.vinculochavepix.spi.*;
import dev.sauloaraujo.d5.framework.dominio.impl.AgregadoServicoAbstrato;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class VinculoChavePixServico
    extends AgregadoServicoAbstrato<
        VinculoChavePixIdentificador, VinculoChavePix, VinculoChavePixAutorizacoes> {
  public static final String IDENTIFICADOR_INEXISTENTE_MODELO = "Vínculo Pix inexistente: %s";

  private final IVinculoChavePixRepositorio vinculos;
  private final IRequisicaoChavePixRepositorio requisicoes;
  private final Optional<IIdentidadeChavesPixConsulta> identidade;
  private final Optional<IContaChavesPixConsulta> contas;
  private final Optional<IRegularidadeCadastralChavesPix> regularidade;
  private final Optional<IDictChavesPix> dict;
  private final Optional<IConfirmacaoPosseChavePix> confirmacoes;

  public VinculoChavePixServico(
      ISegurancaServico seguranca,
      IVinculoChavePixRepositorio vinculos,
      IRequisicaoChavePixRepositorio requisicoes,
      Optional<IIdentidadeChavesPixConsulta> identidade,
      Optional<IContaChavesPixConsulta> contas,
      Optional<IRegularidadeCadastralChavesPix> regularidade,
      Optional<IDictChavesPix> dict,
      Optional<IConfirmacaoPosseChavePix> confirmacoes) {
    super(
        seguranca,
        vinculos,
        "Vínculo Pix já existente: %s",
        IDENTIFICADOR_INEXISTENTE_MODELO);
    this.vinculos = Objects.requireNonNull(vinculos);
    this.requisicoes = Objects.requireNonNull(requisicoes);
    this.identidade = Objects.requireNonNull(identidade);
    this.contas = Objects.requireNonNull(contas);
    this.regularidade = Objects.requireNonNull(regularidade);
    this.dict = Objects.requireNonNull(dict).map(DictChavesPixProxy::new);
    this.confirmacoes = Objects.requireNonNull(confirmacoes);
  }

  private static <T> T exigir(Optional<T> adaptador, String nome) {
    return adaptador.orElseThrow(() -> new IllegalStateException("Integração pendente: " + nome));
  }

  public String clienteAutenticado() {
    return Validate.notBlank(
        exigir(identidade, "identidade de Chaves Pix").clienteAutenticado(),
        "Cliente autenticado obrigatório");
  }

  @Override
  public VinculoChavePixAutorizacoes criarAutorizacoes(
      Optional<VinculoChavePixIdentificador> identificador) {
    Objects.requireNonNull(identificador);
    boolean permitido =
        getSegurancaServico().possuiAutorizacao(Autorizacao.USUARIO.name())
            || getSegurancaServico().possuiAutorizacao(Autorizacao.ADMINISTRADOR.name());
    if (permitido && identificador.isPresent()) {
      var vinculo = vinculos.buscarPorIdentificador(identificador.orElseThrow());
      if (!vinculo.getCliente().equals(clienteAutenticado()))
        throw new NoSuchElementException("Vínculo Pix inexistente");
    }
    return new VinculoChavePixAutorizacoes(permitido);
  }

  private IDictChavesPix dict() {
    return exigir(dict, "integração DICT");
  }

  private TitularContaChavePix validarTitular(String cliente, String conta) {
    var titular = exigir(contas, "consulta de conta e titularidade").consultar(cliente, conta);
    Validate.isTrue(titular.cliente().equals(cliente), "Conta não pertence ao cliente autenticado");
    titular.validarElegibilidade();
    var fonte = exigir(regularidade, "consulta de regularidade cadastral na Receita Federal");
    Validate.isTrue(
        fonte.documentoRegular(titular.tipoPessoa().name(), titular.documento()),
        "Documento do titular não está regular na Receita Federal");
    Validate.isTrue(
        fonte.nomeCompativel(titular.documento(), titular.nome()),
        "Nome do titular diverge do registro oficial");
    return titular;
  }

    private Optional<ResultadoRequisicaoChavePix> repeticao(
        String requestId,
        String cliente,
        String conta,
        TipoOperacaoChavePix operacao,
        String assinatura) {
    var id = new RequisicaoChavePixIdentificador(requestId);
        if (!requisicoes.existePorIdentificador(id)) return Optional.empty();
    requisicoes.bloquear(id);
    var anterior = requisicoes.buscarPorIdentificador(id);
    if (!anterior.getCliente().equals(cliente)
      || !anterior.getConta().equals(conta)
      || anterior.getOperacao() != operacao
      || !anterior.mesmoPedido(assinatura))
      throw new ConflitoIdempotenciaChavePixExcecao();
    return Optional.of(anterior.resultado());
  }

  private RequisicaoChavePix iniciarRequisicao(
      String requestId,
      String cliente,
      String conta,
      TipoOperacaoChavePix operacao,
      MotivoOperacaoChavePix motivo,
      String assinatura,
      Instant instante) {
    var id = new RequisicaoChavePixIdentificador(requestId);
    if (requisicoes.existePorIdentificador(id)) {
            requisicoes.bloquear(id);
      var anterior = requisicoes.buscarPorIdentificador(id);
        if (!anterior.getCliente().equals(cliente)
          || !anterior.getConta().equals(conta)
          || anterior.getOperacao() != operacao
          || !anterior.mesmoPedido(assinatura))
        throw new ConflitoIdempotenciaChavePixExcecao();
      return anterior;
    }
    return requisicoes.incluir(
        new RequisicaoChavePix(
            id,
            assinatura,
            cliente,
            conta,
            operacao,
            motivo,
            instante,
            SituacaoRequisicaoChavePix.EM_PROCESSAMENTO,
            Optional.empty(),
            Optional.empty()));
  }

  private static String assinaturaCadastro(PedidoCadastroChavePix pedido) {
    String valor = pedido.valor().orElse("");
    if (pedido.tipo() == TipoChavePix.EMAIL) valor = valor.toLowerCase(Locale.ROOT);
    return assinatura(
        String.join(
            "\n",
            TipoOperacaoChavePix.CADASTRO.name(),
            pedido.conta(),
            pedido.tipo().name(),
            valor,
            pedido.motivo().name()));
  }

  private static String assinaturaExclusao(
      VinculoChavePixIdentificador identificador, String conta, PedidoExclusaoChavePix pedido) {
    return assinatura(
        String.join(
            "\n",
            TipoOperacaoChavePix.EXCLUSAO.name(),
            conta,
            identificador.toString(),
            pedido.motivo().name()));
  }

  private static String assinatura(String pedido) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(pedido.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException erro) {
      throw new IllegalStateException("SHA-256 indisponível", erro);
    }
  }

    private ResultadoRequisicaoChavePix recusar(
            RequisicaoChavePix requisicao, RuntimeException erro) {
        String resultado =
                erro instanceof ChaveJaExisteExcecao
                        ? "ChaveJaExiste"
                        : Optional.ofNullable(erro.getMessage()).orElse("Solicitação recusada");
        requisicao.recusar(resultado);
        requisicoes.alterar(requisicao);
        return requisicao.resultado();
    }

  public ResultadoRequisicaoChavePix cadastrar(PedidoCadastroChavePix pedido, Instant instante) {
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.empty(), VinculoChavePixAutorizacoes::getCadastrar);
    var cliente = clienteAutenticado();
    var assinatura = assinaturaCadastro(pedido);
    var repetido =
      repeticao(
        pedido.requestId(),
        cliente,
        pedido.conta(),
        TipoOperacaoChavePix.CADASTRO,
        assinatura);
    if (repetido.isPresent()) return repetido.orElseThrow();
    requisicoes.bloquearRequestId(pedido.requestId());

    vinculos.bloquearPorConta(pedido.conta());
    var requisicao =
        iniciarRequisicao(
          pedido.requestId(),
          cliente,
          pedido.conta(),
          TipoOperacaoChavePix.CADASTRO,
          pedido.motivo(),
            assinatura,
          instante);
    try {
      var titular = validarTitular(cliente, pedido.conta());
      var chave =
          pedido.tipo() == TipoChavePix.ALEATORIA
              ? ChavePix.aleatoria()
              : new ChavePix(pedido.tipo(), pedido.valor().orElseThrow());
      Validate.isTrue(
          chave.titularidadeCompativel(titular.tipoPessoa(), titular.documento()),
          "Chave documental deve corresponder ao titular da conta");
      if (chave.tipo() == TipoChavePix.CPF || chave.tipo() == TipoChavePix.CNPJ)
        Validate.isTrue(
            exigir(regularidade, "consulta de regularidade cadastral na Receita Federal")
                .documentoRegular(chave.tipo().name(), chave.valor()),
            "Chave documental não está regular na Receita Federal");
      Validate.isTrue(
          !vinculos.existeVigentePorChave(chave), "Chave já possui vínculo local vigente");
      if (!dict().disponivel(chave)) throw new ChaveJaExisteExcecao();

      var limite =
          titular.tipoPessoa() == TipoPessoa.PF
              ? VinculoChavePix.LIMITE_PF
              : VinculoChavePix.LIMITE_PJ;
      Validate.isTrue(
          vinculos.contarAtivosPorConta(pedido.conta()) < limite,
          "Limite de chaves Pix ativas da conta atingido");
      Optional<DesafioConfirmacao> desafio = Optional.empty();
      if (chave.exigeConfirmacaoPosse()) {
        desafio =
            Optional.of(
                exigir(confirmacoes, "emissão e entrega de código de confirmação")
                    .emitir(chave.valor(), pedido.requestId()));
      } else {
        dict().cadastrar(pedido.requestId(), chave, titular);
      }
      var vinculo =
          vinculos.incluir(
              VinculoChavePix.novo(
                  cliente,
                  pedido.conta(),
                  chave,
                  pedido.motivo(),
                  desafio,
                  pedido.requestId(),
                  instante));
      requisicao.concluir(
          vinculo.getIdentificador().orElseThrow().toString(),
          desafio.isPresent() ? "PENDENTE_CONFIRMACAO" : "ATIVA");
      requisicoes.alterar(requisicao);
      return requisicao.resultado();
    } catch (ChaveJaExisteExcecao erro) {
      return recusar(requisicao, erro);
    } catch (IllegalArgumentException | NoSuchElementException erro) {
      return recusar(requisicao, erro);
    } catch (IllegalStateException erro) {
      if (erro.getMessage() != null && erro.getMessage().startsWith("Integração pendente:"))
        throw erro;
      return recusar(requisicao, erro);
    }
  }

  public void confirmar(
      VinculoChavePixIdentificador identificador, String codigo, Instant instante) {
    Objects.requireNonNull(identificador);
    Validate.matchesPattern(Objects.requireNonNull(codigo), "[0-9]{6}", "Código deve ter 6 dígitos");
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.of(identificador), VinculoChavePixAutorizacoes::getConfirmar);
    var vinculo = vinculos.buscarPorIdentificador(identificador);
    vinculos.bloquearPorConta(vinculo.getConta());
    vinculo = vinculos.buscarPorIdentificador(identificador);
    Validate.validState(
        vinculo.getSituacao() == SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO,
        "Vínculo não aguarda confirmação");
    Validate.isTrue(
        exigir(confirmacoes, "validação de código de confirmação")
            .confirmar(vinculo.getDesafio().orElseThrow().identificador(), codigo, instante),
        "Código incorreto ou expirado");
    var titular = validarTitular(vinculo.getCliente(), vinculo.getConta());
    Validate.isTrue(
        vinculos.contarAtivosPorConta(vinculo.getConta())
            < (titular.tipoPessoa() == TipoPessoa.PF
                ? VinculoChavePix.LIMITE_PF
                : VinculoChavePix.LIMITE_PJ),
        "Limite de chaves Pix ativas da conta atingido");
    dict().cadastrar(
        vinculo.getAuditoria().getFirst().requestId(), vinculo.getChave(), titular);
    vinculo.confirmarPosse(instante);
    vinculos.alterar(vinculo);
  }

  public void reenviar(VinculoChavePixIdentificador identificador) {
    Objects.requireNonNull(identificador);
    validarAutorizacao(Optional.of(identificador), VinculoChavePixAutorizacoes::getConfirmar);
    var vinculo = vinculos.buscarPorIdentificador(identificador);
    vinculos.bloquearPorConta(vinculo.getConta());
    vinculo = vinculos.buscarPorIdentificador(identificador);
    Validate.validState(
        vinculo.getSituacao() == SituacaoVinculoChavePix.PENDENTE_CONFIRMACAO,
        "Vínculo não aguarda confirmação");
    var desafio =
        exigir(confirmacoes, "reenvio de código de confirmação")
            .reenviar(
                vinculo.getDesafio().orElseThrow().identificador(), UUID.randomUUID().toString());
    vinculo.atualizarDesafio(desafio);
    vinculos.alterar(vinculo);
  }

  public ResultadoRequisicaoChavePix excluir(
      VinculoChavePixIdentificador identificador,
      PedidoExclusaoChavePix pedido,
      Instant instante) {
    Objects.requireNonNull(identificador);
    Objects.requireNonNull(pedido);
    Objects.requireNonNull(instante);
    validarAutorizacao(Optional.of(identificador), VinculoChavePixAutorizacoes::getExcluirChave);
    var vinculo = vinculos.buscarPorIdentificador(identificador);
    var cliente = clienteAutenticado();
    if (!vinculo.getCliente().equals(cliente)) throw new NoSuchElementException("Vínculo Pix inexistente");
    var assinatura = assinaturaExclusao(identificador, vinculo.getConta(), pedido);
    var repetido =
      repeticao(
        pedido.requestId(),
        cliente,
        vinculo.getConta(),
        TipoOperacaoChavePix.EXCLUSAO,
        assinatura);
    if (repetido.isPresent()) return repetido.orElseThrow();
    requisicoes.bloquearRequestId(pedido.requestId());
    vinculos.bloquearPorConta(vinculo.getConta());
    vinculo = vinculos.buscarPorIdentificador(identificador);
    var requisicao =
        iniciarRequisicao(
          pedido.requestId(),
          cliente,
          vinculo.getConta(),
          TipoOperacaoChavePix.EXCLUSAO,
          pedido.motivo(),
            assinatura,
          instante);
        try {
            Validate.validState(vinculo.getSituacao() == SituacaoVinculoChavePix.ATIVA, "Chave não está ativa");
            dict().excluir(pedido.requestId(), vinculo.getChave());
            vinculo.excluir(pedido.motivo(), pedido.requestId(), instante);
            vinculos.alterar(vinculo);
            requisicao.concluir(identificador.toString(), "EXCLUIDA");
            requisicoes.alterar(requisicao);
            return requisicao.resultado();
        } catch (IllegalArgumentException | NoSuchElementException erro) {
            return recusar(requisicao, erro);
        } catch (IllegalStateException erro) {
            if (erro.getMessage() != null && erro.getMessage().startsWith("Integração pendente:"))
                throw erro;
            return recusar(requisicao, erro);
        }
  }

  public ResultadoConsultaChavePix consultarTerceiro(ChavePix chave) {
    Objects.requireNonNull(chave);
    validarAutorizacao(Optional.empty(), VinculoChavePixAutorizacoes::getConsultarTerceiro);
    return ResultadoConsultaChavePix.mascarar(dict().consultar(chave));
  }

    public List<VinculoChavePix> minhasChaves(String conta) {
    validarAutorizacao(Optional.empty(), VinculoChavePixAutorizacoes::getBuscar);
    var cliente = clienteAutenticado();
        consultarConta(conta);
        return vinculos.daConta(cliente, conta);
  }

    public ResumoContaChavePix consultarConta(String conta) {
        Objects.requireNonNull(conta);
        validarAutorizacao(Optional.empty(), VinculoChavePixAutorizacoes::getBuscar);
        var titular = validarTitular(clienteAutenticado(), conta);
        int limite = titular.tipoPessoa() == TipoPessoa.PF ? VinculoChavePix.LIMITE_PF : VinculoChavePix.LIMITE_PJ;
        return new ResumoContaChavePix(
                titular.tipoPessoa(), limite, vinculos.contarAtivosPorConta(conta));
    }
}

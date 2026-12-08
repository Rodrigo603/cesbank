package br.com.cesbank.cesbank.dominio.credito.contratoemprestimo;

import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.math.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class ContratoEmprestimo implements IAgregado<ContratoEmprestimoIdentificador> {
  private final Optional<ContratoEmprestimoIdentificador> identificador;
  private final String cliente;
  private final String proposta;
  private Optional<String> conta;
  private CondicoesEmprestimo condicoes;
  private List<ParcelaEmprestimo> parcelas;
  private final List<HistoricoContrato> historico;
  private SituacaoContrato situacao;
  private final BigDecimal multa;
  private final BigDecimal moraMensal;
  private final Set<String> comandosProcessados;
  private BigDecimal amortizadoAntecipadamente;
  private LocalDate dataUltimaAmortizacao;

  public ContratoEmprestimo(
      Optional<ContratoEmprestimoIdentificador> identificador,
      String cliente,
      String proposta,
      String conta,
      CondicoesEmprestimo condicoes,
      List<ParcelaEmprestimo> parcelas,
      List<HistoricoContrato> historico,
      SituacaoContrato situacao,
      BigDecimal multa,
      BigDecimal moraMensal,
      Set<String> comandosProcessados,
      BigDecimal amortizadoAntecipadamente,
      LocalDate dataUltimaAmortizacao) {
    this(
        identificador,
        cliente,
        proposta,
        condicoes,
        parcelas,
        historico,
        situacao,
        multa,
        moraMensal,
        comandosProcessados,
        amortizadoAntecipadamente,
        dataUltimaAmortizacao,
        Optional.of(Validate.notBlank(conta, "Conta obrigatória")));
  }

  private ContratoEmprestimo(
      Optional<ContratoEmprestimoIdentificador> identificador,
      String cliente,
      String proposta,
      CondicoesEmprestimo condicoes,
      List<ParcelaEmprestimo> parcelas,
      List<HistoricoContrato> historico,
      SituacaoContrato situacao,
      BigDecimal multa,
      BigDecimal moraMensal,
      Set<String> comandosProcessados,
      BigDecimal amortizadoAntecipadamente,
      LocalDate dataUltimaAmortizacao,
      Optional<String> conta) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.proposta = Validate.notBlank(proposta, "Proposta obrigatória");
    this.conta = Objects.requireNonNull(conta);
    conta.ifPresent(valor -> Validate.notBlank(valor, "Conta obrigatória"));
    Validate.isTrue(
        !Set.of(SituacaoContrato.ATIVO, SituacaoContrato.EM_ATRASO, SituacaoContrato.LIQUIDADO)
                .contains(situacao)
            || conta.isPresent(),
        "Contrato financeiro exige conta vinculada");
    this.condicoes = Objects.requireNonNull(condicoes);
    this.parcelas = List.copyOf(parcelas);
    this.historico = new ArrayList<>(historico);
    this.situacao = Objects.requireNonNull(situacao);
    this.multa = Objects.requireNonNull(multa);
    this.moraMensal = Objects.requireNonNull(moraMensal);
    this.comandosProcessados = new HashSet<>(comandosProcessados);
    this.amortizadoAntecipadamente = Objects.requireNonNull(amortizadoAntecipadamente);
    this.dataUltimaAmortizacao = Objects.requireNonNull(dataUltimaAmortizacao);
    Validate.isTrue(
        !dataUltimaAmortizacao.isBefore(condicoes.contratacao()),
        "Amortização anterior ao contrato");
    Validate.isTrue(
        multa.signum() >= 0 && moraMensal.signum() >= 0 && amortizadoAntecipadamente.signum() >= 0,
        "Encargo/amortização inválido");
    Validate.isTrue(
        !parcelas.isEmpty() && !historico.isEmpty() && historico.getLast().situacao() == situacao,
        "Histórico inconsistente");
    Validate.isTrue(
        parcelas.stream().map(ParcelaEmprestimo::numero).distinct().count() == parcelas.size(),
        "Número de parcela repetido");
    Validate.isTrue(
        parcelas.stream()
                .map(ParcelaEmprestimo::amortizacao)
                .reduce(amortizadoAntecipadamente, BigDecimal::add)
                .compareTo(condicoes.valor())
            == 0,
        "Principal inconsistente");
    for (int i = 1; i < historico.size(); i++) {
      Validate.isTrue(
          !historico.get(i).instante().isBefore(historico.get(i - 1).instante()),
          "Histórico fora de ordem");
      Validate.isTrue(
          transicaoPermitida(historico.get(i - 1).situacao(), historico.get(i).situacao()),
          "Transição histórica inválida");
    }
    Validate.isTrue(
        situacao != SituacaoContrato.LIQUIDADO
            || parcelas.stream().noneMatch(ParcelaEmprestimo::pendente),
        "Liquidação com parcela pendente");
    Validate.isTrue(
        situacao != SituacaoContrato.EM_ATRASO
            || parcelas.stream().anyMatch(p -> p.situacao() == SituacaoParcela.EM_ATRASO),
        "Atraso sem parcela atrasada");
  }

  public static ContratoEmprestimo reconstituir(
      Optional<ContratoEmprestimoIdentificador> identificador,
      String cliente,
      String proposta,
      Optional<String> conta,
      CondicoesEmprestimo condicoes,
      List<ParcelaEmprestimo> parcelas,
      List<HistoricoContrato> historico,
      SituacaoContrato situacao,
      BigDecimal multa,
      BigDecimal moraMensal,
      Set<String> comandosProcessados,
      BigDecimal amortizadoAntecipadamente,
      LocalDate dataUltimaAmortizacao) {
    return new ContratoEmprestimo(
        identificador,
        cliente,
        proposta,
        condicoes,
        parcelas,
        historico,
        situacao,
        multa,
        moraMensal,
        comandosProcessados,
        amortizadoAntecipadamente,
        dataUltimaAmortizacao,
        conta);
  }

  public static ContratoEmprestimo emAnalise(
      String cliente,
      String proposta,
      CondicoesEmprestimo condicoes,
      PoliticaCredito politica,
      Instant instante) {
    Objects.requireNonNull(politica);
    Objects.requireNonNull(instante);
    return reconstituir(
        Optional.empty(),
        cliente,
        proposta,
        Optional.empty(),
        condicoes,
        CalculoPrice.cronograma(condicoes),
        List.of(
            new HistoricoContrato(
                SituacaoContrato.EM_ANALISE, "Análise de crédito iniciada", instante)),
        SituacaoContrato.EM_ANALISE,
        politica.multa(),
        politica.moraMensal(),
        Set.of(),
        BigDecimal.ZERO,
        condicoes.contratacao());
  }

  public void decidirAnalise(CondicoesEmprestimo novasCondicoes, DecisaoCredito decisao) {
    Objects.requireNonNull(novasCondicoes);
    Objects.requireNonNull(decisao);
    Validate.validState(situacao == SituacaoContrato.EM_ANALISE, "Análise do contrato encerrada");
    var cronograma = CalculoPrice.cronograma(novasCondicoes);
    var nova =
        decisao.resultado().equals("RECUSADO")
            ? SituacaoContrato.RECUSADO
            : SituacaoContrato.APROVADO;
    registrar(nova, decisao.motivo(), decisao.instante());
    condicoes = novasCondicoes;
    parcelas = cronograma;
    dataUltimaAmortizacao = novasCondicoes.contratacao();
  }

  public void vincularConta(String identificadorConta) {
    Validate.notBlank(identificadorConta, "Conta obrigatória");
    Validate.validState(
        situacao == SituacaoContrato.APROVADO, "Vincular conta somente ao contrato aprovado");
    Validate.validState(
        conta.isEmpty() || conta.orElseThrow().equals(identificadorConta),
        "Conta já vinculada a outro destino");
    conta = Optional.of(identificadorConta);
  }

  public static ContratoEmprestimo novo(
      String cliente,
      String proposta,
      String conta,
      CondicoesEmprestimo c,
      PoliticaCredito politica,
      Instant instante) {
    return new ContratoEmprestimo(
        Optional.empty(),
        cliente,
        proposta,
        conta,
        c,
        CalculoPrice.cronograma(c),
        List.of(
            new HistoricoContrato(SituacaoContrato.EM_ANALISE, "Proposta analisada", instante),
            new HistoricoContrato(SituacaoContrato.APROVADO, "Crédito aprovado", instante)),
        SituacaoContrato.APROVADO,
        politica.multa(),
        politica.moraMensal(),
        Set.of(),
        BigDecimal.ZERO,
        c.contratacao());
  }

  private static boolean transicaoPermitida(SituacaoContrato de, SituacaoContrato para) {
    return switch (de) {
      case EM_ANALISE ->
          para == SituacaoContrato.APROVADO
              || para == SituacaoContrato.RECUSADO
              || para == SituacaoContrato.CANCELADO;
      case APROVADO -> para == SituacaoContrato.ATIVO || para == SituacaoContrato.CANCELADO;
      case ATIVO, EM_ATRASO ->
          para == SituacaoContrato.ATIVO
              || para == SituacaoContrato.EM_ATRASO
              || para == SituacaoContrato.LIQUIDADO;
      default -> false;
    };
  }

  private void registrar(SituacaoContrato nova, String motivo, Instant instante) {
    Objects.requireNonNull(instante);
    Validate.validState(transicaoPermitida(situacao, nova), "Transição não permitida");
    Validate.validState(
        !instante.isBefore(historico.getLast().instante()), "Instante anterior ao histórico");
    historico.add(new HistoricoContrato(nova, motivo, instante));
    situacao = nova;
  }

  public void ativar(String operacao, Instant instante) {
    Validate.notBlank(operacao, "Liberação não confirmada");
    Validate.validState(situacao == SituacaoContrato.APROVADO, "Contrato não aprovado");
    Validate.validState(conta.isPresent(), "Conta ainda não vinculada");
    registrar(SituacaoContrato.ATIVO, "Liberação confirmada: " + operacao, instante);
  }

  public void cancelar(String motivo, Instant instante) {
    Validate.notBlank(motivo, "Motivo obrigatório");
    Validate.validState(
        situacao == SituacaoContrato.APROVADO || situacao == SituacaoContrato.EM_ANALISE,
        "Cancelar somente antes da ativação");
    registrar(SituacaoContrato.CANCELADO, motivo, instante);
  }

  private void validarAtivo() {
    Validate.validState(
        situacao == SituacaoContrato.ATIVO || situacao == SituacaoContrato.EM_ATRASO,
        "Contrato não está ativo");
  }

  public Optional<String> getContaVinculada() {
    return conta;
  }

  public BigDecimal saldoPrincipal() {
    if (situacao == SituacaoContrato.EM_ANALISE
        || situacao == SituacaoContrato.APROVADO
        || situacao == SituacaoContrato.RECUSADO
        || situacao == SituacaoContrato.CANCELADO) return BigDecimal.ZERO.setScale(2);
    return parcelas.stream()
        .filter(ParcelaEmprestimo::pendente)
        .map(ParcelaEmprestimo::amortizacao)
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }

  public BigDecimal valorCobranca(int numero, LocalDate data) {
    Objects.requireNonNull(data);
    var p = parcelas.stream().filter(x -> x.numero() == numero).findFirst().orElseThrow();
    long dias = Math.max(0, ChronoUnit.DAYS.between(p.vencimento(), data));
    return ValorMonetario.arredondar(
        p.valor()
            .add(
                dias == 0
                    ? BigDecimal.ZERO
                    : p.valor()
                        .multiply(multa)
                        .add(
                            p.valor()
                                .multiply(moraMensal)
                                .multiply(BigDecimal.valueOf(dias))
                                .divide(BigDecimal.valueOf(30), CalculoPrice.PRECISAO))));
  }

  public void registrarCobranca(int numero, String resultado, String operacao, Instant instante) {
    Objects.requireNonNull(instante);
    Objects.requireNonNull(operacao);
    Validate.isTrue(
        Set.of("EFETIVADO", "SALDO_INSUFICIENTE", "INDISPONIVEL").contains(resultado),
        "Resultado financeiro inválido");
    var p = parcelas.stream().filter(x -> x.numero() == numero).findFirst().orElseThrow();
    if (!p.pendente()) return;
    validarAtivo();
    var data = instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate();
    Validate.validState(!data.isBefore(p.vencimento()), "Parcela ainda não venceu");
    if (resultado.equals("INDISPONIVEL")) return;
    Validate.validState(
        !instante.isBefore(historico.getLast().instante()), "Instante anterior ao histórico");
    if (resultado.equals("EFETIVADO"))
      Validate.notBlank(operacao, "Operação financeira obrigatória");
    var nova =
        p.comSituacao(
            resultado.equals("EFETIVADO") ? SituacaoParcela.PAGA : SituacaoParcela.EM_ATRASO,
            resultado.equals("EFETIVADO") ? Optional.of(operacao) : Optional.empty());
    var lista = new ArrayList<>(parcelas);
    lista.set(lista.indexOf(p), nova);
    parcelas = List.copyOf(lista);
    var estado =
        parcelas.stream().noneMatch(ParcelaEmprestimo::pendente)
            ? SituacaoContrato.LIQUIDADO
            : parcelas.stream().anyMatch(x -> x.situacao() == SituacaoParcela.EM_ATRASO)
                ? SituacaoContrato.EM_ATRASO
                : SituacaoContrato.ATIVO;
    registrar(
        estado,
        "Parcela "
            + numero
            + ": "
            + resultado
            + (operacao.isBlank() ? "" : "; operação " + operacao),
        instante);
  }

  private BigDecimal encargosIncorridos(LocalDate data, boolean incluirEncargosAtraso) {
    BigDecimal soma = BigDecimal.ZERO;
    var anterior = dataUltimaAmortizacao;
    var saldo = saldoPrincipal();
    for (var p : parcelas) {
      if (!p.pendente()) {
        if (p.vencimento().isAfter(anterior) && !p.vencimento().isAfter(data))
          anterior = p.vencimento();
        continue;
      }
      if (!data.isBefore(p.vencimento())) {
        soma = soma.add(p.juros());
        if (incluirEncargosAtraso)
          soma = soma.add(valorCobranca(p.numero(), data).subtract(p.valor()));
        saldo = saldo.subtract(p.amortizacao());
        anterior = p.vencimento();
      } else {
        long dias = Math.max(0, ChronoUnit.DAYS.between(anterior, data));
        var juros =
            ValorMonetario.arredondar(
                saldo
                    .multiply(condicoes.jurosMensais())
                    .multiply(BigDecimal.valueOf(dias))
                    .divide(BigDecimal.valueOf(30), CalculoPrice.PRECISAO));
        soma = soma.add(juros.min(p.juros()));
        break;
      }
    }
    return ValorMonetario.arredondar(soma);
  }

  private List<ParcelaEmprestimo> parcelasAposAmortizacao(
      ModalidadeQuitacao modalidade, BigDecimal principal, LocalDate data) {
    var pendentes = parcelas.stream().filter(ParcelaEmprestimo::pendente).toList();
    var saldo = saldoPrincipal().subtract(principal);
    var primeira = pendentes.getFirst().vencimento();
    if (!primeira.isAfter(data)) primeira = data.plusMonths(1);
    var prestacao =
        modalidade == ModalidadeQuitacao.REDUZIR_PARCELA
            ? CalculoPrice.prestacao(saldo, condicoes.jurosMensais(), pendentes.size())
            : pendentes.getFirst().valor();
    return CalculoPrice.cronogramaFixo(
        saldo,
        condicoes.jurosMensais(),
        pendentes.size(),
        primeira,
        prestacao,
        pendentes.getFirst().numero());
  }

  public QuitacaoAntecipada simularQuitacao(
      ModalidadeQuitacao modalidade, BigDecimal valor, LocalDate data) {
    Objects.requireNonNull(modalidade);
    Objects.requireNonNull(data);
    valor = new ValorMonetario(valor).valor();
    validarAtivo();
    Validate.isTrue(!data.isBefore(condicoes.contratacao()), "Data anterior ao contrato");
    var principal = modalidade == ModalidadeQuitacao.TOTAL ? saldoPrincipal() : valor;
    Validate.isTrue(
        principal.signum() > 0 && principal.compareTo(saldoPrincipal()) <= 0,
        "Amortização fora do saldo");
    if (modalidade != ModalidadeQuitacao.TOTAL)
      Validate.isTrue(
          principal.compareTo(saldoPrincipal()) < 0,
          "Use quitação total para liquidar todo o saldo");
    var encargos = encargosIncorridos(data, true);
    var futuros =
        parcelas.stream()
            .filter(ParcelaEmprestimo::pendente)
            .map(ParcelaEmprestimo::juros)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .subtract(encargosIncorridos(data, false));
    if (modalidade != ModalidadeQuitacao.TOTAL)
      futuros =
          futuros.subtract(
              parcelasAposAmortizacao(modalidade, principal, data).stream()
                  .map(ParcelaEmprestimo::juros)
                  .reduce(BigDecimal.ZERO, BigDecimal::add));
    futuros = futuros.max(BigDecimal.ZERO);
    return new QuitacaoAntecipada(
        modalidade,
        principal,
        encargos,
        ValorMonetario.arredondar(futuros),
        principal.add(encargos),
        data);
  }

  public static String normalizarComando(String valor) {
    var uuid = UUID.fromString(Objects.requireNonNull(valor));
    Validate.isTrue(uuid.version() == 4, "Comando deve ser UUID v4");
    return uuid.toString();
  }

  public void quitar(QuitacaoAntecipada quitacao, String comando, Instant instante) {
    final var referenciaComando = normalizarComando(comando);

    Objects.requireNonNull(quitacao);
    Validate.isTrue(UUID.fromString(referenciaComando).version() == 4, "Comando deve ser UUID v4");
    Objects.requireNonNull(instante);
    if (comandosProcessados.contains(referenciaComando)) return;
    Validate.validState(
        !instante.isBefore(historico.getLast().instante()), "Instante anterior ao histórico");
    var esperado = simularQuitacao(quitacao.modalidade(), quitacao.principal(), quitacao.data());
    Validate.isTrue(esperado.equals(quitacao), "Simulação de quitação desatualizada");
    Validate.isTrue(
        quitacao.data().equals(instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate()),
        "Quitação deve usar a data de confirmação");
    if (quitacao.modalidade() == ModalidadeQuitacao.TOTAL) {
      parcelas =
          parcelas.stream()
              .map(
                  p ->
                      p.pendente()
                          ? p.comSituacao(
                              SituacaoParcela.ANTECIPADA, Optional.of(referenciaComando))
                          : p)
              .toList();
      registrar(
          SituacaoContrato.LIQUIDADO,
          "Quitação total; principal " + quitacao.principal() + "; encargos " + quitacao.encargos(),
          instante);
    } else {
      var novas =
          parcelasAposAmortizacao(quitacao.modalidade(), quitacao.principal(), quitacao.data());
      var lista = new ArrayList<>(parcelas.stream().filter(p -> !p.pendente()).toList());
      lista.addAll(novas);
      parcelas = List.copyOf(lista);
      amortizadoAntecipadamente = amortizadoAntecipadamente.add(quitacao.principal());
      dataUltimaAmortizacao = quitacao.data();
      registrar(
          SituacaoContrato.ATIVO,
          "Quitação parcial "
              + quitacao.modalidade()
              + "; principal "
              + quitacao.principal()
              + "; encargos "
              + quitacao.encargos(),
          instante);
    }
    comandosProcessados.add(referenciaComando);
  }

  @Override
  public Optional<ContratoEmprestimoIdentificador> getIdentificador() {
    return identificador;
  }

  public String getCliente() {
    return cliente;
  }

  public String getProposta() {
    return proposta;
  }

  public String getConta() {
    return conta.orElseThrow(() -> new IllegalStateException("Conta ainda não vinculada"));
  }

  public CondicoesEmprestimo getCondicoes() {
    return condicoes;
  }

  public List<ParcelaEmprestimo> getParcelas() {
    return parcelas;
  }

  public List<HistoricoContrato> getHistorico() {
    return List.copyOf(historico);
  }

  public SituacaoContrato getSituacao() {
    return situacao;
  }

  public BigDecimal getMulta() {
    return multa;
  }

  public BigDecimal getMoraMensal() {
    return moraMensal;
  }

  public Set<String> getComandosProcessados() {
    return Set.copyOf(comandosProcessados);
  }

  public BigDecimal getAmortizadoAntecipadamente() {
    return amortizadoAntecipadamente;
  }

  public LocalDate getDataUltimaAmortizacao() {
    return dataUltimaAmortizacao;
  }

  public static BigDecimal comprometimentoMensal(List<ContratoEmprestimo> contratos) {
    return List.copyOf(contratos).stream()
        .map(
            c ->
                c.getParcelas().stream()
                    .filter(ParcelaEmprestimo::pendente)
                    .map(ParcelaEmprestimo::valor)
                    .max(BigDecimal::compareTo)
                    .orElse(BigDecimal.ZERO))
        .reduce(BigDecimal.ZERO, BigDecimal::add);
  }
}

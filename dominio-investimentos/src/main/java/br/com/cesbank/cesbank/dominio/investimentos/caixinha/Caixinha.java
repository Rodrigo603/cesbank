package br.com.cesbank.cesbank.dominio.investimentos.caixinha;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.Rentabilidade;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.TipoRentabilidade;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.math.*;
import java.time.*;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class Caixinha implements IAgregado<CaixinhaIdentificador> {
  public static final int TAMANHO_NOME = 40;
  public static final int CASAS_SALDO = 16;
  public static final BigDecimal PERCENTUAL_CDI = BigDecimal.valueOf(100);
  public static final String SALDO_INSUFICIENTE = "SaldoCaixinhaInsuficiente: Saldo insuficiente na caixinha";
  public static final String CAIXINHA_ENCERRADA = "CaixinhaEncerrada: A caixinha está encerrada";
  private static final Rentabilidade CDI =
      new Rentabilidade(TipoRentabilidade.POS_FIXADO_CDI, PERCENTUAL_CDI);

  private final Optional<CaixinhaIdentificador> identificador;
  private final String cliente;
  private final ContaBancariaIdentificador conta;
  private final String nome;
  private final Optional<Dinheiro> meta;
  private final LocalDate criadaEm;
  private BigDecimal saldo;
  private BigDecimal rendimento;
  private LocalDate apuradoAte;
  private boolean encerrada;
  private final List<MovimentoCaixinha> movimentos;

  public Caixinha(
      Optional<CaixinhaIdentificador> identificador,
      String cliente,
      ContaBancariaIdentificador conta,
      String nome,
      Optional<Dinheiro> meta,
      LocalDate criadaEm,
      BigDecimal saldo,
      BigDecimal rendimento,
      LocalDate apuradoAte,
      boolean encerrada,
      List<MovimentoCaixinha> movimentos) {
    this.identificador = Objects.requireNonNull(identificador);
    this.cliente = Validate.notBlank(cliente, "Cliente obrigatório");
    this.conta = Objects.requireNonNull(conta);
    this.nome = Validate.notBlank(nome, "Nome da caixinha obrigatório").strip();
    Validate.isTrue(this.nome.length() <= TAMANHO_NOME, "O nome da caixinha deve ter até 40 caracteres");
    this.meta = Objects.requireNonNull(meta);
    meta.ifPresent(m -> Validate.isTrue(m.isPositivo(), "A meta deve ser maior que zero"));
    this.criadaEm = Objects.requireNonNull(criadaEm);
    Validate.isTrue(Objects.requireNonNull(saldo).signum() >= 0, "Saldo da caixinha negativo");
    Validate.isTrue(Objects.requireNonNull(rendimento).signum() >= 0, "Rendimento negativo");
    this.saldo = saldo.setScale(CASAS_SALDO, RoundingMode.HALF_EVEN);
    this.rendimento = rendimento.setScale(CASAS_SALDO, RoundingMode.HALF_EVEN);
    this.apuradoAte = Objects.requireNonNull(apuradoAte);
    Validate.isTrue(!apuradoAte.isBefore(criadaEm), "Apuração anterior à criação");
    this.encerrada = encerrada;
    Validate.isTrue(!encerrada || saldo.signum() == 0, "Caixinha encerrada deve estar zerada");
    this.movimentos = new ArrayList<>(Objects.requireNonNull(movimentos));
  }

  public static Caixinha criar(
      String cliente, ContaBancariaIdentificador conta, String nome, Optional<Dinheiro> meta, LocalDate data) {
    return new Caixinha(Optional.empty(), cliente, conta, nome, meta, data, BigDecimal.ZERO,
        BigDecimal.ZERO, data, false, List.of());
  }

  public void apurar(LocalDate ate, IIndicadoresConsulta indicadores) {
    Objects.requireNonNull(ate);
    Objects.requireNonNull(indicadores);
    if (encerrada || !ate.isAfter(apuradoAte)) return;
    for (var dia = apuradoAte.plusDays(1); !dia.isAfter(ate); dia = dia.plusDays(1)) {
      var novo = saldo.multiply(CDI.fatorDiario(dia, indicadores), Rentabilidade.PRECISAO)
          .setScale(CASAS_SALDO, RoundingMode.HALF_EVEN);
      rendimento = rendimento.add(novo.subtract(saldo));
      saldo = novo;
    }
    apuradoAte = ate;
  }

  public void guardar(Dinheiro valor, Instant instante) {
    exigirAberta();
    var movimento = new MovimentoCaixinha(TipoMovimentoCaixinha.GUARDAR, valor, instante);
    saldo = saldo.add(valor.valor());
    movimentos.add(movimento);
  }

  public void retirar(Dinheiro valor, Instant instante) {
    exigirAberta();
    var movimento = new MovimentoCaixinha(TipoMovimentoCaixinha.RETIRAR, valor, instante);
    if (valor.maiorQue(getSaldo())) throw new IllegalArgumentException(SALDO_INSUFICIENTE);
    saldo = saldo.subtract(valor.valor());
    movimentos.add(movimento);
  }

  public Dinheiro encerrar(Instant instante) {
    exigirAberta();
    var disponivel = getSaldo();
    if (disponivel.isPositivo())
      movimentos.add(new MovimentoCaixinha(TipoMovimentoCaixinha.RETIRAR, disponivel, instante));
    saldo = BigDecimal.ZERO;
    encerrada = true;
    return disponivel;
  }

  private void exigirAberta() {
    if (encerrada) throw new IllegalStateException(CAIXINHA_ENCERRADA);
  }

  private static Dinheiro centavos(BigDecimal valor) {
    return new Dinheiro(valor.setScale(Dinheiro.CASAS_DECIMAIS, RoundingMode.DOWN), Dinheiro.REAL);
  }

  @Override
  public Optional<CaixinhaIdentificador> getIdentificador() {
    return identificador;
  }

  public String getCliente() {
    return cliente;
  }

  public ContaBancariaIdentificador getConta() {
    return conta;
  }

  public String getNome() {
    return nome;
  }

  public Optional<Dinheiro> getMeta() {
    return meta;
  }

  public LocalDate getCriadaEm() {
    return criadaEm;
  }

  public Dinheiro getSaldo() {
    return centavos(saldo);
  }

  public Dinheiro getRendimento() {
    return centavos(rendimento);
  }

  public BigDecimal getSaldoExato() {
    return saldo;
  }

  public BigDecimal getRendimentoExato() {
    return rendimento;
  }

  public LocalDate getApuradoAte() {
    return apuradoAte;
  }

  public boolean isEncerrada() {
    return encerrada;
  }

  public List<MovimentoCaixinha> getMovimentos() {
    return List.copyOf(movimentos);
  }
}

package br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.Instant;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class LancamentoConta implements IAgregado<LancamentoContaIdentificador> {
  public static final int TAMANHO_REFERENCIA = 64;
  public static final String PREFIXO_REFERENCIA_BOLETO = "BOLETO:";
  public static final int TAMANHO_DESCRICAO = 140;
  private final Optional<LancamentoContaIdentificador> identificador;
  private final ContaBancariaIdentificador conta;
  private final NaturezaLancamento natureza;
  private final TipoLancamento tipo;
  private final Dinheiro valor;
  private final Instant instante;
  private final String referencia;
  private final String descricao;

  public LancamentoConta(
      Optional<LancamentoContaIdentificador> identificador,
      ContaBancariaIdentificador conta,
      NaturezaLancamento natureza,
      TipoLancamento tipo,
      Dinheiro valor,
      Instant instante,
      String referencia,
      String descricao) {
    this.identificador = Objects.requireNonNull(identificador);
    this.conta = Objects.requireNonNull(conta);
    this.natureza = Objects.requireNonNull(natureza);
    this.tipo = Objects.requireNonNull(tipo);
    this.valor = Objects.requireNonNull(valor);
    this.instante = Objects.requireNonNull(instante);
    this.referencia = Validate.notBlank(referencia, "Referência da operação obrigatória");
    this.descricao = Validate.notBlank(descricao, "Descrição obrigatória");
    Validate.isTrue(valor.isPositivo(), "O valor do lançamento deve ser maior que zero");
    Validate.isTrue(referencia.length() <= TAMANHO_REFERENCIA, "Referência excede 64 caracteres");
    Validate.isTrue(descricao.length() <= TAMANHO_DESCRICAO, "Descrição excede 140 caracteres");
  }

  @Override
  public Optional<LancamentoContaIdentificador> getIdentificador() {
    return identificador;
  }

  public ContaBancariaIdentificador getConta() {
    return conta;
  }

  public NaturezaLancamento getNatureza() {
    return natureza;
  }

  public TipoLancamento getTipo() {
    return tipo;
  }

  public Dinheiro getValor() {
    return valor;
  }

  public Instant getInstante() {
    return instante;
  }

  public String getReferencia() {
    return referencia;
  }

  public String getDescricao() {
    return descricao;
  }
}

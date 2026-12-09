package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.*;

@Entity
@Table(name = "ADC_APROVACAO_DEBITO_CONJUNTO")
public class AprovacaoDebitoConjuntoJpa
    implements dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa<AprovacaoDebitoConjunto> {
  @Id
  @Column(name = "ADC_ID", length = 64)
  private String identificador;

  @Version
  @Column(name = "ADC_VERSAO")
  private long versao;

  // Identificador histórico: o pedido sobrevive ao rollback da operação solicitante.
  @NotNull
  @Column(name = "ADC_CONTA")
  private String conta;

  @NotNull
  @Column(name = "ADC_REFERENCIA", columnDefinition = "text")
  private String referencia;

  @NotNull
  @Column(name = "ADC_ASSINATURA", columnDefinition = "text")
  private String assinatura;

  @NotNull
  @Column(name = "ADC_SOLICITANTE", columnDefinition = "text")
  private String solicitante;

  @NotNull
  @Column(name = "ADC_CAMINHO", columnDefinition = "text")
  private String caminho;

  @NotNull
  @Column(name = "ADC_VALOR", precision = 17, scale = 2)
  private BigDecimal valor;

  @NotNull
  @Column(name = "ADC_MOEDA", length = 3)
  private String moeda;

  @Column(name = "ADC_CONSUMIDA")
  private boolean consumida;

  @ElementCollection
  @CollectionTable(name = "ADT_TITULAR_DEBITO", joinColumns = @JoinColumn(name = "ADC_ID"))
  @Column(name = "ADT_CLIENTE")
  private Set<String> titulares = new HashSet<>();

  @ElementCollection
  @CollectionTable(name = "ADA_ASSINATURA_DEBITO", joinColumns = @JoinColumn(name = "ADC_ID"))
  @MapKeyColumn(name = "ADA_CLIENTE")
  @Column(name = "ADA_EVIDENCIA")
  private Map<String, String> aprovacoes = new HashMap<>();

  @SuppressWarnings("NullAway.Init")
  protected AprovacaoDebitoConjuntoJpa() {}

  public AprovacaoDebitoConjuntoJpa(
      String id,
      String conta,
      String referencia,
      String assinatura,
      String solicitante,
      String caminho,
      Dinheiro valor,
      Set<String> titulares) {
    this.identificador = id;
    this.conta = conta;
    this.referencia = referencia;
    this.assinatura = assinatura;
    this.solicitante = solicitante;
    this.caminho = caminho;
    this.valor = valor.valor();
    this.moeda = valor.moeda();
    this.titulares = new HashSet<>(titulares);
  }

  AprovacaoDebitoConjunto paraDominio() {
    return new AprovacaoDebitoConjunto(
        new AprovacaoDebitoIdentificador(identificador),
        new ContaBancariaIdentificador(conta),
        referencia,
        assinatura,
        solicitante,
        caminho,
        new Dinheiro(valor, moeda),
        titulares,
        aprovacoes,
        consumida);
  }

  void atualizar(AprovacaoDebitoConjunto d) {
    aprovacoes = new HashMap<>(d.getAprovacoes());
    consumida = d.isConsumida();
  }

  void validar(String assinatura, String solicitante, Dinheiro valor, Set<String> titulares) {
    org.apache.commons.lang3.Validate.validState(
        this.assinatura.equals(assinatura)
            && this.solicitante.equals(solicitante)
            && this.valor.compareTo(valor.valor()) == 0
            && moeda.equals(valor.moeda())
            && this.titulares.equals(titulares),
        "Operação alterada: solicite novas aprovações");
  }

  String getConta() {
    return conta;
  }

  br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi.IAprovacoesConjuntas
          .Pendente
      projecao(String descricaoConta) {
    return new br.com.cesbank.cesbank.aplicacao.cadastro.solicitacaoaberturaconta.spi
        .IAprovacoesConjuntas.Pendente(
        identificador,
        conta,
        descricaoConta,
        referencia,
        valor.toPlainString(),
        moeda,
        caminho,
        Set.copyOf(titulares),
        Map.copyOf(aprovacoes),
        consumida);
  }
}

package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import dev.sauloaraujo.d5.framework.infraestrutura.IAgregadoJpa;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
    name = "TRF_TRANSFERENCIA",
    indexes = {
      @Index(columnList = "CBA_ID_ORIGEM, TRF_CRIADA_EM"),
      @Index(columnList = "TRF_CLIENTE, TRF_CRIADA_EM")
    })
public class TransferenciaJpa implements IAgregadoJpa<Transferencia> {
  private static final int TAMANHO_DOCUMENTO_MASCARADO = 20;
  private static final int TAMANHO_CONTA_MASCARADA = 24;

  @Id
  @Size(max = IdentificadorPontaAPonta.TAMANHO)
  @Column(name = "TRF_ID")
  private String identificador;

  @Version
  @Column(name = "TRF_VERSAO")
  private @Nullable Long versao;

  @NotNull
  @Size(max = IdRequisicao.TAMANHO)
  @Column(name = "TRF_ID_REQUISICAO", unique = true, updatable = false)
  private String idRequisicao;

  @NotNull
  @Column(name = "TRF_CLIENTE", columnDefinition = "text", updatable = false)
  private String cliente;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "CBA_ID_ORIGEM", updatable = false)
  private ContaBancariaJpa contaOrigem;

  @NotNull
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "CBA_ID_DESTINO", updatable = false)
  private ContaBancariaJpa contaDestino;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "TRF_FORMA", length = 15, updatable = false)
  private FormaDestino forma;

  @Enumerated(EnumType.STRING)
  @Column(name = "TRF_TIPO_CHAVE", length = 5, updatable = false)
  private @Nullable TipoChavePix tipoChave;

  @Size(max = TipoChavePix.TAMANHO_MAXIMO)
  @Column(name = "TRF_CHAVE", updatable = false)
  private @Nullable String chave;

  @Size(max = DadosBancarios.TAMANHO_INSTITUICAO)
  @Column(name = "TRF_DESTINO_INSTITUICAO", updatable = false)
  private @Nullable String destinoInstituicao;

  @Size(max = DadosBancarios.TAMANHO_AGENCIA)
  @Column(name = "TRF_DESTINO_AGENCIA", updatable = false)
  private @Nullable String destinoAgencia;

  @Size(max = DadosBancarios.TAMANHO_NUMERO)
  @Column(name = "TRF_DESTINO_NUMERO", updatable = false)
  private @Nullable String destinoNumero;

  @NotNull
  @Column(name = "TRF_VALOR", precision = 17, scale = 2, updatable = false)
  private BigDecimal valor;

  @NotNull
  @Size(max = 3)
  @Column(name = "TRF_MOEDA", columnDefinition = "char(3)", updatable = false)
  private String moeda;

  @NotNull
  @Column(name = "TRF_CRIADA_EM", updatable = false)
  private Instant criadaEm;

  @NotNull
  @Enumerated(EnumType.STRING)
  @Column(name = "TRF_SITUACAO", length = 16)
  private SituacaoTransacao situacao;

  @Enumerated(EnumType.STRING)
  @Column(name = "TRF_RECUSA", length = 40)
  private @Nullable RecusaMovimentacao recusa;

  @Enumerated(EnumType.STRING)
  @Column(name = "TRF_MOTIVO_DEVOLUCAO", length = 4)
  private @Nullable MotivoDevolucao motivoDevolucao;

  @Column(name = "TRF_CMP_DATA_HORA")
  private @Nullable Instant cmpDataHora;

  @Size(max = Titular.TAMANHO_NOME)
  @Column(name = "TRF_CMP_PAGADOR_NOME")
  private @Nullable String cmpPagadorNome;

  @Size(max = TAMANHO_DOCUMENTO_MASCARADO)
  @Column(name = "TRF_CMP_PAGADOR_DOCUMENTO")
  private @Nullable String cmpPagadorDocumento;

  @Size(max = DadosBancarios.TAMANHO_INSTITUICAO)
  @Column(name = "TRF_CMP_PAGADOR_INSTITUICAO")
  private @Nullable String cmpPagadorInstituicao;

  @Size(max = DadosBancarios.TAMANHO_AGENCIA)
  @Column(name = "TRF_CMP_PAGADOR_AGENCIA")
  private @Nullable String cmpPagadorAgencia;

  @Size(max = TAMANHO_CONTA_MASCARADA)
  @Column(name = "TRF_CMP_PAGADOR_CONTA")
  private @Nullable String cmpPagadorConta;

  @Enumerated(EnumType.STRING)
  @Column(name = "TRF_CMP_PAGADOR_TIPO_CONTA", length = 4)
  private @Nullable TipoConta cmpPagadorTipoConta;

  @Size(max = Titular.TAMANHO_NOME)
  @Column(name = "TRF_CMP_RECEBEDOR_NOME")
  private @Nullable String cmpRecebedorNome;

  @Size(max = TAMANHO_DOCUMENTO_MASCARADO)
  @Column(name = "TRF_CMP_RECEBEDOR_DOCUMENTO")
  private @Nullable String cmpRecebedorDocumento;

  @Size(max = DadosBancarios.TAMANHO_INSTITUICAO)
  @Column(name = "TRF_CMP_RECEBEDOR_INSTITUICAO")
  private @Nullable String cmpRecebedorInstituicao;

  @Size(max = DadosBancarios.TAMANHO_AGENCIA)
  @Column(name = "TRF_CMP_RECEBEDOR_AGENCIA")
  private @Nullable String cmpRecebedorAgencia;

  @Size(max = TAMANHO_CONTA_MASCARADA)
  @Column(name = "TRF_CMP_RECEBEDOR_CONTA")
  private @Nullable String cmpRecebedorConta;

  @Enumerated(EnumType.STRING)
  @Column(name = "TRF_CMP_RECEBEDOR_TIPO_CONTA", length = 4)
  private @Nullable TipoConta cmpRecebedorTipoConta;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "TRH_TRANSFERENCIA_HISTORICO",
      joinColumns = @JoinColumn(name = "TRF_ID"))
  @OrderColumn(name = "TRH_INDICE")
  private List<RegistroSituacaoJpa> historico = new ArrayList<>();

  @SuppressWarnings("NullAway.Init")
  protected TransferenciaJpa() {}

  public static TransferenciaJpa de(
      Transferencia t, ContaBancariaJpa contaOrigem, ContaBancariaJpa contaDestino) {
    Objects.requireNonNull(t);
    var j = new TransferenciaJpa();
    var destino = t.getDestino();
    j.identificador = t.getIdentificador().orElseThrow().toString();
    j.idRequisicao = t.getIdRequisicao().toString();
    j.cliente = t.getCliente();
    j.contaOrigem = Objects.requireNonNull(contaOrigem);
    j.contaDestino = Objects.requireNonNull(contaDestino);
    j.forma = destino.forma();
    j.tipoChave = destino.tipoChave().orElse(null);
    j.chave = destino.chave().orElse(null);
    j.destinoInstituicao = destino.dadosBancarios().map(DadosBancarios::instituicao).orElse(null);
    j.destinoAgencia = destino.dadosBancarios().map(DadosBancarios::agencia).orElse(null);
    j.destinoNumero = destino.dadosBancarios().map(DadosBancarios::numero).orElse(null);
    j.valor = t.getValor().valor();
    j.moeda = t.getValor().moeda();
    j.criadaEm = t.getCriadaEm();
    j.situacao = t.getSituacao();
    j.recusa = t.getRecusa().orElse(null);
    j.motivoDevolucao = t.getMotivoDevolucao().orElse(null);
    t.getComprovante()
        .ifPresent(
            c -> {
              j.cmpDataHora = c.dataHora();
              j.cmpPagadorNome = c.pagador().nome();
              j.cmpPagadorDocumento = c.pagador().documento();
              j.cmpPagadorInstituicao = c.pagador().instituicao();
              j.cmpPagadorAgencia = c.pagador().agencia();
              j.cmpPagadorConta = c.pagador().conta();
              j.cmpPagadorTipoConta = c.pagador().tipoConta();
              j.cmpRecebedorNome = c.recebedor().nome();
              j.cmpRecebedorDocumento = c.recebedor().documento();
              j.cmpRecebedorInstituicao = c.recebedor().instituicao();
              j.cmpRecebedorAgencia = c.recebedor().agencia();
              j.cmpRecebedorConta = c.recebedor().conta();
              j.cmpRecebedorTipoConta = c.recebedor().tipoConta();
            });
    j.historico =
        new ArrayList<>(t.getHistorico().stream().map(RegistroSituacaoJpa::de).toList());
    return j;
  }

  public Transferencia paraDominio() {
    var identificadorDominio = new IdentificadorPontaAPonta(identificador);
    var valorDominio = new Dinheiro(valor, moeda);
    var destino =
        new DestinoTransferencia(
            forma,
            Optional.ofNullable(tipoChave),
            Optional.ofNullable(chave),
            forma == FormaDestino.DADOS_BANCARIOS
                ? Optional.of(
                    new DadosBancarios(
                        Objects.requireNonNull(destinoInstituicao),
                        Objects.requireNonNull(destinoAgencia),
                        Objects.requireNonNull(destinoNumero)))
                : Optional.empty());
    Optional<Comprovante> comprovante =
        cmpDataHora == null
            ? Optional.empty()
            : Optional.of(
                new Comprovante(
                    identificadorDominio,
                    cmpDataHora,
                    valorDominio,
                    forma,
                    new ParteComprovante(
                        Objects.requireNonNull(cmpPagadorNome),
                        Objects.requireNonNull(cmpPagadorDocumento),
                        Objects.requireNonNull(cmpPagadorInstituicao),
                        Objects.requireNonNull(cmpPagadorAgencia),
                        Objects.requireNonNull(cmpPagadorConta),
                        Objects.requireNonNull(cmpPagadorTipoConta)),
                    new ParteComprovante(
                        Objects.requireNonNull(cmpRecebedorNome),
                        Objects.requireNonNull(cmpRecebedorDocumento),
                        Objects.requireNonNull(cmpRecebedorInstituicao),
                        Objects.requireNonNull(cmpRecebedorAgencia),
                        Objects.requireNonNull(cmpRecebedorConta),
                        Objects.requireNonNull(cmpRecebedorTipoConta))));
    return new Transferencia(
        identificadorDominio,
        new IdRequisicao(idRequisicao),
        cliente,
        new ContaBancariaIdentificador(
            Objects.requireNonNull(contaOrigem.getIdentificador()).toString()),
        new ContaBancariaIdentificador(
            Objects.requireNonNull(contaDestino.getIdentificador()).toString()),
        destino,
        valorDominio,
        criadaEm,
        situacao,
        Optional.ofNullable(recusa),
        Optional.ofNullable(motivoDevolucao),
        comprovante,
        historico.stream().map(RegistroSituacaoJpa::paraDominio).toList());
  }

  public @Nullable Long getVersao() {
    return versao;
  }

  public void definirVersao(@Nullable Long versao) {
    this.versao = versao;
  }
}

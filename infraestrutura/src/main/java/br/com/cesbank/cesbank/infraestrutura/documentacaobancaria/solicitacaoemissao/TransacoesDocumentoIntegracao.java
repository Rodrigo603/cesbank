package br.com.cesbank.cesbank.infraestrutura.documentacaobancaria.solicitacaoemissao;

import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.*;
import br.com.cesbank.cesbank.dominio.documentacaobancaria.solicitacaoemissao.spi.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.LancamentoConta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.TipoLancamento;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.FormaDestino;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.Transferencia;
import java.util.*;
import java.util.stream.Collectors;
import org.apache.commons.lang3.Validate;

public final class TransacoesDocumentoIntegracao implements ITransacoesDocumentoConsulta {
  private final IDocumentoLancamentoLeituraJpa leitura;
  private final IContaDocumentoConsulta contas;

  public TransacoesDocumentoIntegracao(
      IDocumentoLancamentoLeituraJpa leitura, IContaDocumentoConsulta contas) {
    this.leitura = Objects.requireNonNull(leitura);
    this.contas = Objects.requireNonNull(contas);
  }

  @Override
  public Set<String> tiposDisponiveis() {
    return Arrays.stream(TipoLancamento.values())
        .map(Enum::name)
        .collect(Collectors.toUnmodifiableSet());
  }

  @Override
  public List<LancamentoDocumento> extrato(String cliente, String conta, FiltroExtrato filtro) {
    Objects.requireNonNull(filtro);
    contas.propria(cliente, conta);

    var periodo = filtro.periodo();
    var lancamentos =
        leitura
            .extrato(
                cliente,
                Long.valueOf(conta),
                periodo.inicio().atStartOfDay(PeriodoExtrato.FUSO).toInstant(),
                periodo.fim().plusDays(1).atStartOfDay(PeriodoExtrato.FUSO).toInstant())
            .stream()
            .map(j -> j.paraDominio())
            .filter(l -> filtro.tipos().isEmpty() || filtro.tipos().contains(l.getTipo().name()))
            .filter(
                l ->
                    filtro.natureza().isEmpty()
                        || filtro.natureza().orElseThrow().name().equals(l.getNatureza().name()))
            .toList();

    var referencias =
        lancamentos.stream()
            .filter(
                l ->
                    l.getTipo() == TipoLancamento.PIX
                        || l.getTipo() == TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO)
            .map(l -> l.getReferencia())
            .collect(Collectors.toSet());

    var comprovantes =
        referencias.isEmpty()
            ? Map.<String, Transferencia>of()
            : leitura.comprovantesDoExtrato(Long.valueOf(conta), referencias).stream()
                .map(j -> j.paraDominio())
                .collect(
                    Collectors.toMap(t -> t.getIdentificador().orElseThrow().toString(), t -> t));

    return lancamentos.stream()
        .map(
            l -> {
              Validate.validState(
                  l.getValor().moeda().equals(Dinheiro.REAL), "Moeda não suportada pela F014");
              var transferencia = Optional.ofNullable(comprovantes.get(l.getReferencia()));
              var original = transferencia.flatMap(t -> t.getComprovante());
              var contraparte =
                  original.map(
                      c -> {
                        var t = transferencia.orElseThrow();
                        var parte =
                            t.getContaOrigem().toString().equals(conta)
                                ? c.recebedor()
                                : c.pagador();
                        return new ContraparteDocumento(
                                parte.nome(), parte.documento(), parte.conta())
                            .mascarada();
                      });
              return new LancamentoDocumento(
                  l.getReferencia(),
                  l.getInstante(),
                  l.getTipo().name(),
                  NaturezaLancamento.valueOf(l.getNatureza().name()),
                  l.getDescricao(),
                  "EFETIVADA",
                  l.getValor().valor(),
                  contraparte,
                  original.map(c -> c.identificador().toString()));
            })
        .toList();
  }

  @Override
  public ComprovanteOriginal comprovante(String cliente, String conta, String transacao) {
    contas.propria(cliente, conta);
    Objects.requireNonNull(transacao);
    if (transacao.startsWith(LancamentoConta.PREFIXO_REFERENCIA_BOLETO)) {
      return comprovanteBoleto(conta, transacao);
    }
    var t =
        leitura
            .comprovante(Long.valueOf(conta), transacao)
            .orElseThrow(
                () ->
                    new NoSuchElementException(
                        "Comprovante original indisponível para esta operação"))
            .paraDominio();

    boolean pagadora = t.getContaOrigem().toString().equals(conta);
    if (!pagadora && !t.getContaDestino().toString().equals(conta))
      throw new NoSuchElementException("Comprovante inexistente");

    var original =
        t.getComprovante()
            .orElseThrow(() -> new NoSuchElementException("Operação sem comprovante"));
    Validate.validState(
        original.valor().moeda().equals(Dinheiro.REAL), "Moeda não suportada pela F014");

    var propria = pagadora ? original.pagador() : original.recebedor();
    var terceira = pagadora ? original.recebedor() : original.pagador();
    var tipo =
        original.forma() == FormaDestino.CHAVE_PIX
            ? TipoLancamento.PIX
            : TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO;

    return new ComprovanteOriginal(
        new ContaDocumento(conta, propria.agencia(), propria.conta(), propria.nome()),
        new LancamentoDocumento(
            original.identificador().toString(),
            original.dataHora(),
            tipo.name(),
            pagadora ? NaturezaLancamento.DEBITO : NaturezaLancamento.CREDITO,
            "Transferência original | Instituição: "
                + propria.instituicao()
                + " | Tipo de conta: "
                + propria.tipoConta()
                + " | Instituição da contraparte: "
                + terceira.instituicao()
                + " | Agência da contraparte: "
                + terceira.agencia()
                + " | Tipo de conta da contraparte: "
                + terceira.tipoConta(),
            "EFETIVADA",
            original.valor().valor(),
            Optional.of(
                new ContraparteDocumento(terceira.nome(), terceira.documento(), terceira.conta())
                    .mascarada()),
            Optional.of(original.identificador().toString())));
  }

  private ComprovanteOriginal comprovanteBoleto(String conta, String referencia) {
    var pagamento = referencia.substring(LancamentoConta.PREFIXO_REFERENCIA_BOLETO.length());
    var original =
        leitura
            .comprovanteBoleto(
                pagamento,
                conta,
                Long.valueOf(conta),
                referencia,
                TipoLancamento.BOLETO,
                br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento
                    .DEBITO)
            .orElseThrow(
                () ->
                    new NoSuchElementException(
                        "Comprovante original indisponível para esta operação"));

    return new ComprovanteOriginal(
        new ContaDocumento(conta, original.getAgencia(), original.getNumero(), original.getTitular()),
        new LancamentoDocumento(
            referencia,
            original.getInstante(),
            TipoLancamento.BOLETO.name(),
            NaturezaLancamento.DEBITO,
            "Pagamento de boleto | Beneficiário: "
                + original.getBeneficiario()
                + " | Linha digitável: "
                + original.getLinhaDigitavel()
                + " | Valor nominal: "
                + original.getNominal().toPlainString()
                + " | Multa: "
                + original.getMulta().toPlainString()
                + " | Juros: "
                + original.getJuros().toPlainString()
                + " | Desconto: "
                + original.getDesconto().toPlainString(),
            "EFETIVADA",
            original.getValor(),
            Optional.empty(),
            Optional.of(original.getAutenticacao())));
  }
}

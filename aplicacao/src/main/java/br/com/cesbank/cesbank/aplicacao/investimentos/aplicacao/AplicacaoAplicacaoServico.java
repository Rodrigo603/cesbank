package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi.*;
import java.time.*;
import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import dev.sauloaraujo.d5.framework.aplicacao.IConsultaResultado;
import dev.sauloaraujo.d5.framework.aplicacao.impl.AgregadoAplicacaoServicoAbstrato;
import java.math.*;
import java.util.*;

public final class AplicacaoAplicacaoServico
    extends AgregadoAplicacaoServicoAbstrato<
        AplicacaoIdentificador,
        Aplicacao,
        AplicacaoAutorizacoes,
        AplicacaoProjecao,
        AplicacaoConsulta> {
  public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
  private final IAplicacaoAplicacaoRepositorio repositorio;
  private final AplicacaoServico dominio;
  private final Optional<IIndicadoresMercadoConsulta> indicadores;
  private final Optional<ICotacoesMercadoConsulta> cotacoes;

  public AplicacaoAplicacaoServico(
      IAplicacaoAplicacaoRepositorio repositorio,
      AplicacaoServico dominio,
      Optional<IIndicadoresMercadoConsulta> indicadores,
      Optional<ICotacoesMercadoConsulta> cotacoes) {
    super(repositorio, dominio);
    this.repositorio = Objects.requireNonNull(repositorio);
    this.dominio = Objects.requireNonNull(dominio);
    this.indicadores = Objects.requireNonNull(indicadores);
    this.cotacoes = Objects.requireNonNull(cotacoes);
  }

  public PainelMercado mercado(List<String> codigosNegociacao, Instant agora) {
    Objects.requireNonNull(codigosNegociacao);
    Objects.requireNonNull(agora);
    var hoje = agora.atZone(FUSO).toLocalDate();
    var lista = new ArrayList<PainelMercado.Cotacao>();
    cotacoes.ifPresent(
        fonte -> {
          for (var codigo : codigosNegociacao) {
            try {
              lista.add(fonte.detalhar(codigo));
            } catch (RuntimeException erro) {
              continue;
            }
          }
        });
    return new PainelMercado(
        indicadores.map(i -> i.vigentes(hoje)).orElse(List.of()),
        lista,
        dominio.corretagem().formatado(),
        agora.toString());
  }

  @Override
  public IConsultaResultado<AplicacaoProjecao> pesquisar(AplicacaoConsulta consulta) {
    return super.pesquisar(
        Objects.requireNonNull(consulta).paraCliente(dominio.clienteAutenticado()));
  }

  public PosicaoInvestimento posicao() {
    var itens = new ArrayList<PosicaoInvestimento.Item>();
    var totalAplicado = BigDecimal.ZERO;
    var totalAtual = BigDecimal.ZERO;
    for (var linha : repositorio.consolidarPorProduto(dominio.clienteAutenticado())) {
      BigDecimal aplicado;
      BigDecimal atual;
      if (linha.tipoAtivo().isRendaFixa()) {
        aplicado = linha.principal();
        atual = linha.saldoRendaFixa();
      } else {
        aplicado = linha.custoAcoes();
        atual =
            dominio
                .cotacao(linha.codigoNegociacao().orElseThrow())
                .valor()
                .multiply(BigDecimal.valueOf(linha.quantidade()));
      }
      aplicado = centavos(aplicado);
      atual = centavos(atual);
      totalAplicado = totalAplicado.add(aplicado);
      totalAtual = totalAtual.add(atual);
      itens.add(
          new PosicaoInvestimento.Item(
              linha.produto(),
              linha.nome(),
              linha.tipoAtivo(),
              aplicado.toPlainString(),
              atual.subtract(aplicado).toPlainString(),
              atual.toPlainString()));
    }
    return new PosicaoInvestimento(
        itens, totalAplicado.setScale(2).toPlainString(), totalAtual.setScale(2).toPlainString());
  }

  private static BigDecimal centavos(BigDecimal valor) {
    return valor.setScale(Dinheiro.CASAS_DECIMAIS, RoundingMode.HALF_EVEN);
  }
}

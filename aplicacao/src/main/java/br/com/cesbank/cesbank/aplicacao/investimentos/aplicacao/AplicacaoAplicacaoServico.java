package br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao;

import br.com.cesbank.cesbank.aplicacao.investimentos.aplicacao.spi.IAplicacaoAplicacaoRepositorio;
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
  private final IAplicacaoAplicacaoRepositorio repositorio;
  private final AplicacaoServico dominio;

  public AplicacaoAplicacaoServico(
      IAplicacaoAplicacaoRepositorio repositorio, AplicacaoServico dominio) {
    super(repositorio, dominio);
    this.repositorio = Objects.requireNonNull(repositorio);
    this.dominio = Objects.requireNonNull(dominio);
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

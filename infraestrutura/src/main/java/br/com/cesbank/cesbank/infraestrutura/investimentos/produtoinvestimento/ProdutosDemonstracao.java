package br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IProdutoInvestimentoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro;
import java.math.BigDecimal;
import java.util.*;
import org.slf4j.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Order(2)
@ConditionalOnProperty(name = "cesbank.demonstracao.ativa", havingValue = "true", matchIfMissing = true)
public class ProdutosDemonstracao implements ApplicationRunner {
  private static final Logger LOG = LoggerFactory.getLogger(ProdutosDemonstracao.class);
  private final IProdutoInvestimentoRepositorio produtos;
  private final TransactionTemplate transacao;

  public ProdutosDemonstracao(
      IProdutoInvestimentoRepositorio produtos, PlatformTransactionManager gerente) {
    this.produtos = Objects.requireNonNull(produtos);
    this.transacao = new TransactionTemplate(Objects.requireNonNull(gerente));
  }

  @Override
  public void run(ApplicationArguments argumentos) {
    try {
      transacao.executeWithoutResult(
          t -> {
            rendaFixa("CDB Prefixado 12% a.a.", TipoAtivo.CDB, TipoRentabilidade.PREFIXADO, "12.00", 0, "100.00");
            rendaFixa("CDB 110% do CDI", TipoAtivo.CDB, TipoRentabilidade.POS_FIXADO_CDI, "110.00", 90, "500.00");
            rendaFixa("CDB IPCA + 6% a.a.", TipoAtivo.CDB, TipoRentabilidade.HIBRIDO_IPCA, "6.00", 365, "1000.00");
            rendaFixa("Fundo DI", TipoAtivo.FUNDO, TipoRentabilidade.POS_FIXADO_CDI, "100.00", 0, "100.00");
            acao("Petrobras PN", "PETR4");
            acao("Vale ON", "VALE3");
          });
    } catch (RuntimeException erro) {
      LOG.warn("Produtos de demonstração não foram criados: {}", erro.getMessage());
    }
  }

  private void rendaFixa(
      String nome,
      TipoAtivo tipo,
      TipoRentabilidade rentabilidade,
      String taxa,
      int carencia,
      String minimo) {
    incluir(
        new ProdutoInvestimento(
            Optional.empty(),
            nome,
            tipo,
            Optional.of(new Rentabilidade(rentabilidade, new BigDecimal(taxa))),
            carencia > 0 ? Liquidez.CARENCIA : Liquidez.DIARIA,
            carencia,
            Dinheiro.reais(minimo),
            Optional.empty(),
            true));
  }

  private void acao(String nome, String codigo) {
    incluir(
        new ProdutoInvestimento(
            Optional.empty(),
            nome,
            TipoAtivo.ACAO,
            Optional.empty(),
            Liquidez.DIARIA,
            0,
            Dinheiro.reais("10.00"),
            Optional.of(codigo),
            true));
  }

  private void incluir(ProdutoInvestimento produto) {
    if (produtos.existePorNome(produto.getNome(), Optional.empty())) return;
    produtos.incluir(produto);
    LOG.info("Produto de demonstração criado: {}", produto.getNome());
  }
}

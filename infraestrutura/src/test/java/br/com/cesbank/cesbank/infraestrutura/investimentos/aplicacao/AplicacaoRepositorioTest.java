package br.com.cesbank.cesbank.infraestrutura.investimentos.aplicacao;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.investimentos.aplicacao.*;
import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.infraestrutura.investimentos.produtoinvestimento.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class AplicacaoRepositorioTest {
  static final LocalDate DIA = LocalDate.of(2026, 1, 5);
  @Autowired IAplicacaoRepositorioJpa jpa;
  @Autowired IContaBancariaRepositorioJpa contasJpa;
  @Autowired IProdutoInvestimentoRepositorioJpa produtosJpa;
  @Autowired EntityManager em;

  @Test
  void persisteAplicacaoResgateEConsolidaPosicao() {
    var conta =
        new ContaBancariaRepositorio(contasJpa, em)
            .incluir(
                new ContaBancaria(
                    Optional.empty(),
                    "cliente1",
                    DadosBancarios.cesbank("0001", "7777"),
                    TipoConta.CACC,
                    new Titular("João da Silva", "98765432100"),
                    true,
                    Dinheiro.reais("5000.00"),
                    Dinheiro.reais("0.00"),
                    LimitesTransferencia.maximos(), Optional.empty()));
    var produtos = new ProdutoInvestimentoRepositorio(produtosJpa);
    var produto =
        produtos.incluir(
            new ProdutoInvestimento(
                Optional.empty(),
                "CDB Teste",
                TipoAtivo.CDB,
                Optional.of(
                    new Rentabilidade(TipoRentabilidade.PREFIXADO, new BigDecimal("12.00"))),
                Liquidez.CARENCIA,
                90,
                Dinheiro.reais("100.00"),
                Optional.empty(),
                true));
    assertTrue(produtos.existePorNome("cdb teste", Optional.empty()));
    assertFalse(produtos.existePorNome("cdb teste", produto.getIdentificador()));

    var r = new AplicacaoRepositorio(jpa, contasJpa, produtosJpa, em);
    var aplicacao =
        r.incluir(
            Aplicacao.rendaFixa(
                "cliente1",
                conta.getIdentificador().orElseThrow(),
                produto,
                Dinheiro.reais("1000.00"),
                DIA));
    em.flush();
    em.clear();

    var id = aplicacao.getIdentificador().orElseThrow();
    var lida = r.buscarPorIdentificador(id);
    assertEquals(Optional.of(DIA.plusDays(90)), lida.getCarenciaAte());
    assertEquals(List.of(id), r.identificarRendaFixaAtivas());
    assertTrue(r.existePorProduto(produto.getIdentificador().orElseThrow()));

    var linhas = new AplicacaoAplicacaoRepositorio(jpa).consolidarPorProduto("cliente1");
    assertEquals(1, linhas.size());
    assertEquals(0, new BigDecimal("1000.00").compareTo(linhas.getFirst().principal()));
  }
}

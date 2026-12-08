package br.com.cesbank.cesbank.infraestrutura.credito.propostacredito;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.transferencia.*;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.lancamentoconta.LancamentoContaJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.transferencia.TransferenciaJpa;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

@DataJpaTest
class HistoricoMovimentacaoCreditoJpaTest {
  @Autowired EntityManager em;
  @Autowired IHistoricoMovimentacaoCreditoJpa leitura;

  ContaBancariaJpa conta(String cliente, String numero) {
    var c =
        ContaBancariaJpa.de(
            ContaBancaria.abrir(
                "ref-" + numero,
                cliente,
                DadosBancarios.cesbank("0001", numero),
                TipoConta.CACC,
                new Titular("Ana Silva", "52998224725"),
                LimitesTransferencia.maximos()));
    em.persist(c);
    return c;
  }

  void lancar(
      ContaBancariaJpa conta,
      NaturezaLancamento natureza,
      TipoLancamento tipo,
      Instant data,
      String ref) {
    var l =
        new LancamentoConta(
            Optional.empty(),
            new ContaBancariaIdentificador(conta.getIdentificador().toString()),
            natureza,
            tipo,
            Dinheiro.reais("100.00"),
            data,
            ref,
            "Movimentação de teste");
    em.persist(LancamentoContaJpa.de(l, conta));
  }

  @Test
  void isolaClientePeriodoNaturezaEmprestimosETransferenciasProprias() {
    var a = conta("u", "1000000001");
    var b = conta("u", "1000000002");
    var alheia = conta("v", "2000000001");
    var inicio = Instant.parse("2026-09-01T03:00:00Z");
    var fim = Instant.parse("2026-12-01T03:00:00Z");
    var id = new IdentificadorPontaAPonta("E12345678202609011200abcdefghijk");
    var transferencia =
        Transferencia.iniciar(
            id,
            new IdRequisicao(UUID.randomUUID().toString()),
            "u",
            new ContaBancariaIdentificador(a.getIdentificador().toString()),
            new ContaBancariaIdentificador(b.getIdentificador().toString()),
            DestinoTransferencia.porDadosBancarios(b.paraDominio().getDadosBancarios()),
            Dinheiro.reais("100.00"),
            inicio);
    em.persist(TransferenciaJpa.de(transferencia, a, b));
    lancar(a, NaturezaLancamento.CREDITO, TipoLancamento.OUTROS, inicio, "entrada");
    lancar(a, NaturezaLancamento.DEBITO, TipoLancamento.OUTROS, inicio, "saida");
    lancar(a, NaturezaLancamento.CREDITO, TipoLancamento.EMPRESTIMO, inicio, "credito-emprestimo");
    lancar(
        b,
        NaturezaLancamento.CREDITO,
        TipoLancamento.TRANSFERENCIA_MESMA_INSTITUICAO,
        inicio,
        id.toString());
    lancar(alheia, NaturezaLancamento.CREDITO, TipoLancamento.OUTROS, inicio, "alheia");
    lancar(a, NaturezaLancamento.CREDITO, TipoLancamento.OUTROS, fim, "fora");
    em.flush();
    em.clear();
    assertEquals(
        0, new java.math.BigDecimal("100.00").compareTo(leitura.totalCreditos("u", inicio, fim)));
    assertEquals(0, leitura.totalCreditos("inexistente", inicio, fim).signum());
  }
}

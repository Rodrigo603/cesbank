package br.com.cesbank.cesbank.dominio.investimentos.caixinha;

import static org.junit.jupiter.api.Assertions.*;

import br.com.cesbank.cesbank.dominio.investimentos.produtoinvestimento.spi.IIndicadoresConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import io.cucumber.java.pt.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;

public class CaixinhaStepDefinitions {
  private static final ContaBancariaIdentificador CONTA = new ContaBancariaIdentificador("1");
  private BigDecimal cdi = BigDecimal.ZERO;
  private Caixinha caixinha;
  private Instant instante = Instant.parse("2026-01-05T15:00:00Z");
  private RuntimeException erro;
  private Dinheiro devolvido;

  private final IIndicadoresConsulta indicadores = new IIndicadoresConsulta() {
    @Override
    public BigDecimal cdiAnual(LocalDate dia) {
      return cdi;
    }

    @Override
    public BigDecimal ipcaAnual(LocalDate dia) {
      return BigDecimal.ZERO;
    }
  };

  @Dado("o CDI de {string} ao ano")
  public void cdi(String taxa) {
    cdi = new BigDecimal(taxa);
  }

  @Dado("uma caixinha {string} com meta de {string} criada em {string}")
  public void caixinhaComMeta(String nome, String meta, String data) {
    caixinha = Caixinha.criar("cliente", CONTA, nome, Optional.of(Dinheiro.reais(meta)), LocalDate.parse(data));
  }

  @Dado("uma caixinha {string} sem meta criada em {string}")
  public void caixinhaSemMeta(String nome, String data) {
    caixinha = Caixinha.criar("cliente", CONTA, nome, Optional.empty(), LocalDate.parse(data));
  }

  @Quando("crio uma caixinha com nome de {int} caracteres")
  public void nomeLongo(int tamanho) {
    executar(() -> caixinha = Caixinha.criar(
        "cliente", CONTA, "a".repeat(tamanho), Optional.empty(), LocalDate.of(2026, 1, 5)));
  }

  @Dado("guardo {string} na caixinha")
  public void guardo(String valor) {
    caixinha.guardar(Dinheiro.reais(valor), instante);
  }

  @Quando("retiro {string} da caixinha")
  public void retiro(String valor) {
    executar(() -> caixinha.retirar(Dinheiro.reais(valor), instante));
  }

  @Quando("apuro os rendimentos até {string}")
  public void apuro(String data) {
    caixinha.apurar(LocalDate.parse(data), indicadores);
  }

  @Quando("encerro a caixinha")
  public void encerro() {
    devolvido = caixinha.encerrar(instante);
  }

  @Então("a caixinha fica com saldo de {string} e rendimento de {string}")
  public void saldo(String saldo, String rendimento) {
    assertEquals(Dinheiro.reais(saldo), caixinha.getSaldo());
    assertEquals(Dinheiro.reais(rendimento), caixinha.getRendimento());
  }

  @Então("a operação na caixinha é recusada com {string}")
  public void recusada(String mensagem) {
    assertNotNull(erro);
    assertTrue(erro.getMessage().startsWith(mensagem), erro.getMessage());
  }

  @Então("são devolvidos {string} e a caixinha fica encerrada")
  public void devolvidos(String valor) {
    assertEquals(Dinheiro.reais(valor), devolvido);
    assertTrue(caixinha.isEncerrada());
    assertEquals(Dinheiro.reais("0.00"), caixinha.getSaldo());
  }

  @Então("guardar {string} na caixinha é recusado com {string}")
  public void guardarRecusado(String valor, String mensagem) {
    executar(() -> caixinha.guardar(Dinheiro.reais(valor), instante));
    recusada(mensagem);
  }

  private void executar(Runnable acao) {
    try {
      acao.run();
    } catch (RuntimeException e) {
      erro = e;
    }
  }
}

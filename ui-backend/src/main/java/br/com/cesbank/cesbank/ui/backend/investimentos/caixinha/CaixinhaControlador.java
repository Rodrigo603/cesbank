package br.com.cesbank.cesbank.ui.backend.investimentos.caixinha;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.investimentos.caixinha.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import dev.sauloaraujo.d5.framework.ui.Backend;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "investimentos/caixinha")
public class CaixinhaControlador {
  private final CaixinhaServico dominio;
  private final ContaBancariaAplicacaoServico contas;

  public CaixinhaControlador(CaixinhaServico dominio, ContaBancariaAplicacaoServico contas) {
    this.dominio = Objects.requireNonNull(dominio);
    this.contas = Objects.requireNonNull(contas);
  }

  public record PedidoCaixinha(String conta, String nome, @Nullable BigDecimal meta) {}

  public record PedidoValor(BigDecimal valor) {}

  public record MovimentoResumo(TipoMovimentoCaixinha tipo, BigDecimal valor, Instant instante) {}

  public record CaixinhaResumo(
      String identificador,
      String conta,
      String nome,
      @Nullable BigDecimal meta,
      BigDecimal saldo,
      BigDecimal rendimento,
      LocalDate criadaEm,
      LocalDate apuradoAte,
      boolean encerrada,
      List<MovimentoResumo> movimentos) {
    static CaixinhaResumo de(Caixinha c) {
      return new CaixinhaResumo(
          c.getIdentificador().orElseThrow().toString(),
          c.getConta().toString(),
          c.getNome(),
          c.getMeta().map(Dinheiro::valor).orElse(null),
          c.getSaldo().valor(),
          c.getRendimento().valor(),
          c.getCriadaEm(),
          c.getApuradoAte(),
          c.isEncerrada(),
          c.getMovimentos().reversed().stream()
              .map(m -> new MovimentoResumo(m.tipo(), m.valor().valor(), m.instante()))
              .toList());
    }
  }

  @GetMapping
  @Transactional(readOnly = true)
  public Map<String, Object> pesquisar() {
    return Map.of(
        "caixinhas", dominio.pesquisar(Instant.now()).stream().map(CaixinhaResumo::de).toList(),
        "contas",
        contas.pesquisar(new ContaBancariaConsulta(
            Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(100))));
  }

  @GetMapping("{id}")
  @Transactional(readOnly = true)
  public CaixinhaResumo consultar(@PathVariable String id) {
    return CaixinhaResumo.de(dominio.consultar(new CaixinhaIdentificador(id), Instant.now()));
  }

  @PostMapping
  @Transactional
  public CaixinhaResumo criar(@RequestBody PedidoCaixinha pedido) {
    var meta = Optional.ofNullable(pedido.meta()).map(v -> new Dinheiro(v, Dinheiro.REAL));
    return CaixinhaResumo.de(dominio.criar(
        new ContaBancariaIdentificador(pedido.conta()), pedido.nome(), meta, Instant.now()));
  }

  @PostMapping("{id}/guardar")
  @Transactional
  public CaixinhaResumo guardar(@PathVariable String id, @RequestBody PedidoValor pedido) {
    return CaixinhaResumo.de(dominio.guardar(
        new CaixinhaIdentificador(id), new Dinheiro(pedido.valor(), Dinheiro.REAL), Instant.now()));
  }

  @PostMapping("{id}/retirar")
  @Transactional
  public CaixinhaResumo retirar(@PathVariable String id, @RequestBody PedidoValor pedido) {
    return CaixinhaResumo.de(dominio.retirar(
        new CaixinhaIdentificador(id), new Dinheiro(pedido.valor(), Dinheiro.REAL), Instant.now()));
  }

  @PostMapping("{id}/encerrar")
  @Transactional
  public Map<String, BigDecimal> encerrar(@PathVariable String id) {
    return Map.of("valor", dominio.encerrar(new CaixinhaIdentificador(id), Instant.now()).valor());
  }
}

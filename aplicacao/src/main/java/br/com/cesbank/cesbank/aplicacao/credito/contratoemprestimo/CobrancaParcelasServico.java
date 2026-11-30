package br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import java.time.*;
import java.util.*;

/** Caso de uso F9 para o executor de vencimentos; não implementa o agendador genérico F4. */
public final class CobrancaParcelasServico {
  private final IContratoEmprestimoRepositorio contratos;
  private final IOperacoesContaIntegracao operacoes;

  public CobrancaParcelasServico(
      IContratoEmprestimoRepositorio contratos, IOperacoesContaIntegracao operacoes) {
    this.contratos = Objects.requireNonNull(contratos);
    this.operacoes = Objects.requireNonNull(operacoes);
  }

  public int processar(Instant instante) {
    Objects.requireNonNull(instante);
    var data = instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate();
    int processadas = 0;
    for (var encontrado : contratos.comParcelasVencidas(data)) {
      var id = encontrado.getIdentificador().orElseThrow();
      contratos.bloquear(id);
      var c = contratos.buscarPorIdentificador(id);
      for (var p : c.getParcelas())
        if (p.pendente() && !p.vencimento().isAfter(data)) {
          var r =
              operacoes.debitar(
                  c.getConta(),
                  c.valorCobranca(p.numero(), data),
                  "parcela:"
                      + c.getIdentificador().orElseThrow()
                      + ":"
                      + p.numero()
                      + ":"
                      + p.vencimento());
          c.registrarCobranca(p.numero(), r.situacao(), r.operacao(), instante);
          contratos.alterar(c);
          processadas++;
          if (!r.situacao().equals("EFETIVADO")) break;
        }
    }
    return processadas;
  }
}

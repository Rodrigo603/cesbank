package br.com.cesbank.cesbank.dominio.operacoesbancarias.limitesconta;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import dev.sauloaraujo.d5.framework.dominio.IAgregado;
import java.time.LocalDateTime;
import java.util.*;
import org.apache.commons.lang3.Validate;

public final class LimitesConta implements IAgregado<LimitesContaIdentificador> {
  private final Optional<LimitesContaIdentificador> identificador;
  private final ContaBancariaIdentificador conta;
  private final ClienteLimites cliente;
  private ValoresLimites valoresVigentes;
  private final List<AlteracaoLimites> alteracoes;

  public LimitesConta(
      Optional<LimitesContaIdentificador> identificador,
      ContaBancariaIdentificador conta,
      ClienteLimites cliente,
      ValoresLimites valoresVigentes,
      List<AlteracaoLimites> alteracoes) {
    this.identificador = Objects.requireNonNull(identificador);
    this.conta = Objects.requireNonNull(conta);
    this.cliente = Objects.requireNonNull(cliente);
    this.valoresVigentes = Objects.requireNonNull(valoresVigentes);
    this.alteracoes = new ArrayList<>(Objects.requireNonNull(alteracoes));
  }

  public void solicitar(ValoresLimites solicitados, LocalDateTime instante, LocalDateTime vigencia) {
    Objects.requireNonNull(solicitados);
    Objects.requireNonNull(instante);
    Objects.requireNonNull(vigencia);
    var aumentou = false;
    var reduziu = false;
    for (var tipo : TipoLimite.values()) {
      var anterior = valor(tipo, valoresVigentes);
      var solicitado = valor(tipo, solicitados);
      aumentou |= solicitado.maiorQue(anterior);
      reduziu |= anterior.maiorQue(solicitado);
    }
    Validate.isTrue(!(aumentou && reduziu), "A solicitação mistura aumento e redução");
    if (aumentou) {
      alteracoes.replaceAll(a ->
          a.situacao() == SituacaoAlteracaoLimites.PENDENTE
              ? new AlteracaoLimites(a.limite(), a.valorAnterior(), a.valorSolicitado(),
                  a.solicitadaEm(), a.vigenciaEm(), SituacaoAlteracaoLimites.SUBSTITUIDA,
                  a.confirmada())
              : a);
    }
    for (var tipo : TipoLimite.values()) {
      var anterior = valor(tipo, valoresVigentes);
      var solicitado = valor(tipo, solicitados);
      if (!anterior.equals(solicitado)) {
        alteracoes.add(new AlteracaoLimites(tipo, anterior, solicitado, instante,
            Optional.of(vigencia), SituacaoAlteracaoLimites.PENDENTE));
      }
    }
  }

  public void confirmar(ConfirmacaoSegundoFator confirmacao, LocalDateTime instante,
      LocalDateTime vigenciaAumento) {
    Objects.requireNonNull(confirmacao);
    Objects.requireNonNull(instante);
    Objects.requireNonNull(vigenciaAumento);
    var possuiPendente = alteracoes.stream()
        .anyMatch(a -> a.situacao() == SituacaoAlteracaoLimites.PENDENTE);
    Validate.validState(possuiPendente, "Não há alteração pendente");
    var novos = new EnumMap<TipoLimite, br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro>(TipoLimite.class);
    for (var i = 0; i < alteracoes.size(); i++) {
      var alteracao = alteracoes.get(i);
      if (alteracao.situacao() != SituacaoAlteracaoLimites.PENDENTE) continue;
      var aumento = alteracao.valorSolicitado().maiorQue(alteracao.valorAnterior());
      if (!aumento) {
        novos.put(alteracao.limite(), alteracao.valorSolicitado());
      }
      alteracoes.set(i, new AlteracaoLimites(alteracao.limite(), alteracao.valorAnterior(),
          alteracao.valorSolicitado(), alteracao.solicitadaEm(),
          aumento ? Optional.of(vigenciaAumento) : Optional.of(instante),
          aumento ? SituacaoAlteracaoLimites.PENDENTE : SituacaoAlteracaoLimites.VIGENTE,
          true));
    }
    valoresVigentes = aplicar(valoresVigentes, novos);
  }

  public void confirmar(ConfirmacaoSegundoFator confirmacao, LocalDateTime instante) {
    var vigencia = alteracoes.stream()
        .filter(a -> a.situacao() == SituacaoAlteracaoLimites.PENDENTE)
        .map(AlteracaoLimites::vigenciaEm)
        .flatMap(Optional::stream)
        .findFirst()
        .orElse(instante);
    confirmar(confirmacao, instante, vigencia);
  }

  public void efetivar(LocalDateTime referencia) {
    Objects.requireNonNull(referencia);
    var novos = new EnumMap<TipoLimite, br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro>(TipoLimite.class);
    for (var i = 0; i < alteracoes.size(); i++) {
      var a = alteracoes.get(i);
      if (a.situacao() == SituacaoAlteracaoLimites.PENDENTE
          && a.confirmada()
          && a.vigenciaEm().orElseThrow().compareTo(referencia) <= 0) {
        novos.put(a.limite(), a.valorSolicitado());
        alteracoes.set(i, new AlteracaoLimites(a.limite(), a.valorAnterior(), a.valorSolicitado(),
            a.solicitadaEm(), Optional.of(referencia), SituacaoAlteracaoLimites.VIGENTE));
      }
    }
    valoresVigentes = aplicar(valoresVigentes, novos);
  }

  private static br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro valor(
      TipoLimite tipo, ValoresLimites valores) {
    return switch (tipo) {
      case DIARIO -> valores.diario();
      case POR_TRANSACAO -> valores.porTransacao();
      case NOTURNO -> valores.noturno();
      case SAQUE -> valores.saque();
    };
  }

  private static ValoresLimites aplicar(ValoresLimites v,
      Map<TipoLimite, br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.Dinheiro> novos) {
    return new ValoresLimites(novos.getOrDefault(TipoLimite.DIARIO, v.diario()),
        novos.getOrDefault(TipoLimite.POR_TRANSACAO, v.porTransacao()),
        novos.getOrDefault(TipoLimite.NOTURNO, v.noturno()),
        novos.getOrDefault(TipoLimite.SAQUE, v.saque()));
  }

  @Override public Optional<LimitesContaIdentificador> getIdentificador() { return identificador; }
  public ContaBancariaIdentificador getConta() { return conta; }
  public ClienteLimites getCliente() { return cliente; }
  public ValoresLimites getValoresVigentes() { return valoresVigentes; }
  public List<AlteracaoLimites> getAlteracoes() { return List.copyOf(alteracoes); }
}

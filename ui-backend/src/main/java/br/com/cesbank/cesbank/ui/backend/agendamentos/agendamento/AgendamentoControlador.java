package br.com.cesbank.cesbank.ui.backend.agendamentos.agendamento;

import br.com.cesbank.cesbank.aplicacao.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.ExecucaoBoletoAgendado;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.transferencia.ExecucaoTransferenciaAgendada;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.*;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.LinhaDigitavel;
import dev.sauloaraujo.d5.framework.ui.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Backend.PREFIXO + "agendamentos/agendamento")
public class AgendamentoControlador
    extends AgregadoControladorAbstrato<
        AgendamentoIdentificador,
        Agendamento,
        AgendamentoAutorizacoes,
        AgendamentoProjecao,
        AgendamentoConsulta> {
  private final AgendamentoServico dominio;
  private final AgendamentoAplicacaoServico aplicacao;

  public AgendamentoControlador(AgendamentoServico dominio, AgendamentoAplicacaoServico aplicacao) {
    super(dominio, aplicacao);
    this.dominio = Objects.requireNonNull(dominio);
    this.aplicacao = Objects.requireNonNull(aplicacao);
  }

  public record Alteracao(TipoPagamento tipo, String destino, BigDecimal valor, LocalDate data) {}

  @GetMapping("autorizacoes")
  public AgendamentoAutorizacoes autorizacoes() {
    return dominio.criarAutorizacoes(Optional.empty());
  }

  @Override
  @GetMapping("inclusao")
  public Map<String, Object> inclusao() {
    dominio.validarProgramacaoDisponivel();
    return Map.of(
        "hoje",
        LocalDate.now(OcorrenciaExecucao.FUSO),
        "frequencias",
        Frequencia.values(),
        "tipos",
        TipoPagamento.values(),
        "autorizacoes",
        dominio.criarAutorizacoes(Optional.empty()));
  }

  /** Comando específico: o navegador não escolhe cliente, estado, transação ou tentativas. */
  @PostMapping("programar")
  public Map<String, String> programar(@RequestBody PedidoAgendamento pedido) {
    dominio.validarProgramacaoDisponivel();
    validarDestino(pedido.tipo(), pedido.destino());
    var salvo = dominio.programar(pedido, Instant.now());
    return Map.of("identificador", salvo.getIdentificador().orElseThrow().toString());
  }

  @GetMapping("{identificador}/visualizacao")
  public Map<String, Object> visualizar(@PathVariable AgendamentoIdentificador identificador) {
    var s = dominio.buscar(identificador);
    var r = new LinkedHashMap<String, Object>();
    r.put("identificador", identificador.toString());
    r.put("conta", s.getConta());
    r.put("encerrado", s.isEncerrado());
    r.put("frequencia", s.getRegra().frequencia());
    r.put("diaUtilAnterior", s.getRegra().diaUtilAnterior());
    r.put(
        "ocorrencias",
        aplicacao.historico(identificador).stream().map(AgendamentoControlador::recurso).toList());
    r.put("hoje", LocalDate.now(OcorrenciaExecucao.FUSO));
    r.put("autorizacoes", dominio.criarAutorizacoes(Optional.of(identificador)));
    return r;
  }

  @GetMapping("{identificador}/ocorrencia/{ocorrencia}/alteracao")
  public Map<String, Object> alteracao(
      @PathVariable AgendamentoIdentificador identificador,
      @PathVariable OcorrenciaExecucaoIdentificador ocorrencia) {
    var r = recurso(aplicacao.ocorrencia(identificador, ocorrencia));
    r.put("autorizacoes", dominio.criarAutorizacoes(Optional.of(identificador)));
    return r;
  }

  @PostMapping("{identificador}/ocorrencia/{ocorrencia}/alterar")
  public void alterar(
      @PathVariable AgendamentoIdentificador identificador,
      @PathVariable OcorrenciaExecucaoIdentificador ocorrencia,
      @RequestBody Alteracao envio) {
    var anterior = aplicacao.ocorrencia(identificador, ocorrencia);
    if (envio.tipo() != anterior.tipo() || !anterior.destino().equals(envio.destino()))
      validarDestino(envio.tipo(), envio.destino());
    dominio.alterar(
        identificador,
        ocorrencia,
        new DadosPagamento(envio.tipo(), envio.destino(), envio.valor()),
        envio.data(),
        Instant.now());
  }

  @PostMapping("{identificador}/ocorrencia/{ocorrencia}/cancelar")
  public void cancelar(
      @PathVariable AgendamentoIdentificador identificador,
      @PathVariable OcorrenciaExecucaoIdentificador ocorrencia) {
    dominio.cancelar(identificador, ocorrencia, Instant.now());
  }

  @PostMapping("{identificador}/encerrar")
  public void encerrar(@PathVariable AgendamentoIdentificador identificador) {
    dominio.encerrar(identificador, Instant.now());
  }

  private static void validarDestino(TipoPagamento tipo, String destino) {
    // Os formatos canônicos são validados pelos mesmos objetos usados na execução.
    if (tipo == TipoPagamento.BOLETO) {
      if (!destino.startsWith(ExecucaoBoletoAgendado.PREFIXO_DESTINO)) new LinhaDigitavel(destino);
    } else if (destino.startsWith("f2:")) {
      ExecucaoTransferenciaAgendada.destino(tipo, destino);
    }
  }

  static Map<String, Object> recurso(AgendamentoProjecao.Ocorrencia o) {
    var r = new LinkedHashMap<String, Object>();
    r.put("identificador", o.identificador());
    r.put("numero", o.numero());
    r.put("nominal", o.nominal());
    r.put("execucao", o.execucao());
    r.put("tipo", o.tipo());
    r.put("destino", o.destino());
    r.put("valor", o.valor());
    r.put("situacao", o.situacao());
    r.put("tentativas", o.tentativas());
    r.put("transacao", o.transacao().orElse(null));
    r.put("avisoConfirmado", o.avisoConfirmado());
    return r;
  }
}

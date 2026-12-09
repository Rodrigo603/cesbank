package br.com.cesbank.cesbank.aplicacao.credito.propostacredito;

import br.com.cesbank.cesbank.aplicacao.credito.contratoemprestimo.spi.IClienteCreditoConsulta;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.*;
import br.com.cesbank.cesbank.dominio.credito.contratoemprestimo.spi.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.*;
import br.com.cesbank.cesbank.dominio.credito.propostacredito.spi.*;
import java.math.*;
import java.time.*;
import java.util.*;

public final class PropostaCreditoAplicacaoServico {
  private final IPropostaCreditoRepositorio propostas;
  private final IContratoEmprestimoRepositorio contratos;
  private final IParametrosCredito parametros;
  private final IDadosAnaliseCredito dados;
  private final IClienteCreditoConsulta identidade;

  public PropostaCreditoAplicacaoServico(
      IPropostaCreditoRepositorio propostas,
      IContratoEmprestimoRepositorio contratos,
      IParametrosCredito parametros,
      IDadosAnaliseCredito dados,
      IClienteCreditoConsulta identidade) {
    this.propostas = Objects.requireNonNull(propostas);
    this.contratos = Objects.requireNonNull(contratos);
    this.parametros = Objects.requireNonNull(parametros);
    this.dados = Objects.requireNonNull(dados);
    this.identidade = Objects.requireNonNull(identidade);
  }

  public PoliticaCredito politica() {
    return parametros.vigente(identidade.clienteAutenticado());
  }

  public PropostaCredito simular(
      BigDecimal valor, int meses, LocalDate primeiro, Instant instante) {
    return simular(propostas, parametros, identidade, valor, meses, primeiro, instante);
  }

  public static PropostaCredito simular(
      IPropostaCreditoRepositorio propostas,
      IParametrosCredito parametros,
      IClienteCreditoConsulta identidade,
      BigDecimal valor,
      int meses,
      LocalDate primeiro,
      Instant instante) {
    Objects.requireNonNull(propostas);
    Objects.requireNonNull(parametros);
    Objects.requireNonNull(identidade);
    Objects.requireNonNull(instante);
    var cliente = identidade.clienteAutenticado();
    var politica = parametros.vigente(cliente);
    var condicoes =
        politica.condicoes(
            valor, meses, instante.atZone(ZoneId.of("America/Sao_Paulo")).toLocalDate(), primeiro);
    return propostas.incluir(
        new PropostaCredito(
            Optional.empty(),
            cliente,
            condicoes,
            politica,
            instante.plusSeconds(Math.multiplyExact(politica.validadeMinutos(), 60L)),
            "SIMULADA",
            Optional.empty(),
            Optional.empty()));
  }

  public PropostaCredito buscar(PropostaCreditoIdentificador id) {
    return buscarPropria(propostas, identidade, id);
  }

  public static PropostaCredito buscarPropria(
      IPropostaCreditoRepositorio propostas,
      IClienteCreditoConsulta identidade,
      PropostaCreditoIdentificador id) {
    var p = propostas.buscarPorIdentificador(Objects.requireNonNull(id));
    if (!p.getCliente().equals(identidade.clienteAutenticado()))
      throw new SecurityException("Proposta de outro cliente");
    return p;
  }

  public PropostaCredito analisar(PropostaCreditoIdentificador id, Instant instante) {
    var p = buscar(id);
    propostas.bloquearCliente(p.getCliente());
    p = buscar(id);
    org.apache.commons.lang3.Validate.validState(
        p.getSituacao().equals("SIMULADA"), "Proposta já analisada");
    var d = dados.consultar(p.getCliente());
    var contrato =
        contratos.incluir(
            ContratoEmprestimo.emAnalise(
                p.getCliente(), id.toString(), p.getCondicoes(), p.getPolitica(), instante));
    p.analisar(
        d.rendaMensal(),
        ContratoEmprestimo.comprometimentoMensal(contratos.ativosDoCliente(p.getCliente())),
        d.mediaMovimentacao(),
        !d.restricoes().isEmpty(),
        instante);
    contrato.decidirAnalise(p.getCondicoes(), p.getDecisao().orElseThrow());
    contratos.alterar(contrato);
    propostas.alterar(p);
    return p;
  }
}
